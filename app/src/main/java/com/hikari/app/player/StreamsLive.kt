package com.hikari.app.player

import com.hikari.app.data.ContentRepository
import com.hikari.app.data.Episode
import com.hikari.app.data.MediaItem
import com.hikari.app.data.StreamSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

object StreamsLive {
    private val sessions = ConcurrentHashMap<String, MutableStateFlow<List<StreamSource>>>()
    private val episodes = ConcurrentHashMap<String, MutableStateFlow<Episode?>>()
    /** The exact title + episode a session was opened for. [append] stamps
     *  every late server with it, and the player drops anything that does not
     *  match — the hard stop for "tap E44, play E34". */
    private data class SessionIdentity(val item: MediaItem, val episode: Episode?)
    private val identities = ConcurrentHashMap<String, SessionIdentity>()
    private val dones = ConcurrentHashMap<String, MutableStateFlow<Boolean>>()
    private val refreshes = ConcurrentHashMap<String, MutableStateFlow<Int>>()
    private val refreshGenerations = ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicInteger>()
    private val searchJobs = ConcurrentHashMap<String, kotlinx.coroutines.Job>()

    fun registerSearchJob(id: String, job: kotlinx.coroutines.Job) {
        if (!isActive(id)) {
            job.cancel()
            return
        }
        val prev = searchJobs.put(id, job)
        if (prev != null && prev != job) prev.cancel()
    }

    /** The video's background-sweep hold key, per session (see
     *  [ContentRepository.holdSweepFor]). */
    private val sweepKeys = ConcurrentHashMap<String, String>()

    /** The title each session's sweep belongs to, so the player can hand the
     *  sweep back to the hold when it closes (see [pauseSweep]). */
    private val sweepOwners = ConcurrentHashMap<String, Pair<MediaItem, Episode?>>()

    fun holdSweep(id: String, item: MediaItem, episode: Episode?) {
        sweepOwners[id] = item to episode
        sweepKeys[id] = ContentRepository.holdSweepFor(item, episode)
        com.hikari.app.data.SearchScope.serverPageOpen = true
    }

    /** Playback really started: let the held sweep run. */
    fun releaseSweep(id: String?) {
        if (id == null) return
        ContentRepository.releaseHeldSweepKey(sweepKeys.remove(id))
    }

    fun pauseSweep(id: String?) {
        if (id == null) return
        val owner = sweepOwners[id] ?: return
        ContentRepository.pauseSweepFor(owner.first, owner.second)
    }

    fun flow(id: String): MutableStateFlow<List<StreamSource>> =
        sessions.computeIfAbsent(id) { MutableStateFlow(emptyList()) }

    /** Create this tap's session up front. The search appends into it; the
     *  player subscribes to it. Sessions are never created implicitly
     *  anymore (see [append]): a closed page's late servers must not
     *  resurrect its session and its "still searching" state. */
    fun begin(id: String) {
        sessions.computeIfAbsent(id) { MutableStateFlow(emptyList()) }
    }

    /** Open the session with the exact title/episode every server must belong
     *  to. Kept as a separate overload so existing callers keep working. */
    fun begin(id: String, item: MediaItem, episode: Episode?) {
        begin(id)
        identities[id] = SessionIdentity(item, episode)
        if (episode != null) setEpisode(id, episode)
    }

    /** The identity this session was opened for, if any. */
    fun identityOf(id: String): Pair<MediaItem, Episode?>? =
        identities[id]?.let { it.item to it.episode }

    /** Stamp a server row with this session's exact title/episode. */
    private fun stamp(id: String, s: StreamSource): StreamSource {
        val meta = identities[id] ?: return s
        val ep = meta.episode
        return s.copy(
            mediaId = s.mediaId.ifBlank { meta.item.id },
            mediaType = s.mediaType.ifBlank { meta.item.type.name },
            season = if (s.season > 0) s.season else (ep?.season ?: 0),
            episode = if (s.episode > 0) s.episode else (ep?.number ?: 0),
            episodeId = s.episodeId.ifBlank { ep?.id.orEmpty() },
            requestedTitle = s.requestedTitle.ifBlank { meta.item.title },
            requestedYear = if (s.requestedYear > 0) s.requestedYear else (meta.item.year ?: 0),
            extractionId = s.extractionId.ifBlank { id },
        )
    }

    /** Read the session WITHOUT creating it (unlike [flow]): after [abandon]
     *  there is nothing to read, and a read must not bring it back. */
    fun peek(id: String): List<StreamSource> = sessions[id]?.value.orEmpty()

    /** True while this tap's session is still alive (see [abandon]). */
    fun isActive(id: String): Boolean = sessions.containsKey(id)

    // Backpressure cap: a big title's sweep can offer hundreds of servers
    // across retries; an unbounded session list pins them all (plus their
    // headers/art) until the player closes. 250 keeps every realistic title
    // whole (the OOM title had ~104) while bounding the worst case.
    private const val SESSION_SERVER_CAP = 2000

    fun append(id: String, sources: List<StreamSource>) {
        if (sources.isEmpty()) return
        // No resurrection: once [abandon]/[remove] drops a closed page's
        // session, its late servers die with it instead of recreating the
        // session (which would wedge serverPageOpen on forever). The tap
        // creates its session up front via [begin].
        val flow = sessions[id] ?: return
        val stamped = sources.map { stamp(id, it) }
        flow.update { (it + stamped).distinctBy { s -> s.infoHash ?: s.url }.take(SESSION_SERVER_CAP) }
    }

    /** The episode the detail screen settled on for this session. Sent when a
     *  Play tap happened before the origin addon finished listing episodes, so
     *  the already-open player can adopt the right episode (title card, resume
     *  key and watch-history entry) instead of treating it as a movie. */
    fun episodeFlow(id: String): MutableStateFlow<Episode?> =
        episodes.computeIfAbsent(id) { MutableStateFlow<Episode?>(null) }

    fun setEpisode(id: String, episode: Episode) {
        episodeFlow(id).value = episode
        identities[id]?.let { identities[id] = it.copy(episode = episode) }
    }

    /** True once the detail screen's source search has finished (whether or not
     *  it found anything). The instantly-opened player uses this to stop
     *  waiting and report "no sources" the moment the search really is over. */
    fun doneFlow(id: String): MutableStateFlow<Boolean> =
        dones.computeIfAbsent(id) { MutableStateFlow(false) }

    fun markDone(id: String) {
        doneFlow(id).value = true
    }

    fun refreshFlow(id: String): MutableStateFlow<Int> =
        refreshes.computeIfAbsent(id) { MutableStateFlow(0) }

    fun refreshGeneration(id: String): Int =
        refreshGenerations[id]?.get() ?: 0

    fun requestRefresh(id: String) {
        dones[id]?.value = false
        val flow = refreshFlow(id)
        flow.value = flow.value + 1
    }

    /** Explicit server-page refresh: clears previously emitted server links so
     *  the server page never keeps dead/expired rows, resets completion, bumps
     *  the generation counter, and triggers a fresh live extraction. */
    fun resetForRefresh(id: String) {
        refreshGenerations.computeIfAbsent(id) { java.util.concurrent.atomic.AtomicInteger(0) }.incrementAndGet()
        sessions[id]?.value = emptyList()
        dones[id]?.value = false
        requestRefresh(id)
    }

    private val originSettled = ConcurrentHashMap<String, MutableStateFlow<Boolean>>()

    fun originSettledFlow(id: String): MutableStateFlow<Boolean> =
        originSettled.computeIfAbsent(id) { MutableStateFlow(false) }

    fun settleOrigin(id: String) {
        originSettledFlow(id).value = true
    }

    private val statuses = ConcurrentHashMap<String, MutableStateFlow<String?>>()

    fun statusFlow(id: String): MutableStateFlow<String?> =
        statuses.computeIfAbsent(id) { MutableStateFlow(null) }

    fun setStatus(id: String, text: String?) {
        statusFlow(id).value = text
    }

    fun remove(id: String, holdSweep: Boolean = false) {
        if (holdSweep) pauseSweep(id) else releaseSweep(id)
        val owner = sweepOwners[id]
        if (owner != null) {
            // Remember disabled: next Play re-searches live from zero.
            runCatching { ContentRepository.forgetLiveServers(owner.first, owner.second) }
        }
        sessions.remove(id)
        episodes.remove(id)
        identities.remove(id)
        dones.remove(id)
        refreshes.remove(id)
        refreshGenerations.remove(id)
        statuses.remove(id)
        originSettled.remove(id)
        sweepKeys.remove(id)
        sweepOwners.remove(id)
        searchJobs.remove(id)?.cancel()
        if (sessions.isEmpty()) com.hikari.app.data.SearchScope.serverPageOpen = false
    }

    /** Full stop: the server page closed without playback (or the player
     *  closed). Unlike [remove], this releases NOTHING and pauses nothing:
     *  the sweep job is cancelled, its pending work is dropped, and the
     *  session is gone — no late server may resurrect it (see [append]).
     *  The next Play re-searches live from zero. */
    fun abandon(id: String?) {
        if (id == null) return
        val owner = sweepOwners[id]
        if (owner != null) {
            runCatching { ContentRepository.abandonSweepFor(owner.first, owner.second) }
            runCatching { ContentRepository.forgetLiveServers(owner.first, owner.second) }
        }
        sessions.remove(id)
        episodes.remove(id)
        identities.remove(id)
        dones.remove(id)
        refreshes.remove(id)
        refreshGenerations.remove(id)
        statuses.remove(id)
        originSettled.remove(id)
        sweepKeys.remove(id)
        sweepOwners.remove(id)
        searchJobs.remove(id)?.cancel()
        if (sessions.isEmpty()) {
            com.hikari.app.data.SearchScope.serverPageOpen = false
            // Nothing is waiting for a server page or a player now: stop every
            // background sweep, not just this session's. This is the
            // "player closed but it kept searching" leak.
            runCatching { ContentRepository.cancelAllSweeps() }
            // …and the foreground/cross passes, not just the sweeps.
            runCatching { ContentRepository.cancelAllSearches() }
        }
    }
}
