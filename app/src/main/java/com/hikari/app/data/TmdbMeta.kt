package com.hikari.app.data

import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import com.hikari.app.nuvio.TmdbResolver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

object TmdbMeta {

    /** Drop in-memory TMDB/Cinemeta memos (disk caches untouched). */
    fun clearMemory() {
        logoCache.clear()
        companyLogoCache.clear()
        synchronized(titleCache) { titleCache.clear() }
        seasonMetaCache.clear()
        tvSeasonsCache.clear()
        tvImdbIdCache.clear()
        cinemetaEpsCache.clear()
    }

    private const val IMG = "https://image.tmdb.org/t/p/w500"
    private const val IMG_WIDE = "https://image.tmdb.org/t/p/w1280"
    /** Cast headshots: TMDB's small profile size renders well in a circle. */
    private const val IMG_PROFILE = "https://image.tmdb.org/t/p/w185"

    /** TMDB endpoint segment ("movie" | "tv") for a resolved media type. */
    private fun segment(mediaType: String): String =
        if (mediaType.equals("movie", true)) "movie" else "tv"

    private fun JSONObject.tmdbPath(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key).trim().takeIf { it.isNotBlank() && it != "null" }
    }

    private fun yearOf(o: JSONObject): Int? {
        val raw = o.optString("release_date").ifBlank { o.optString("first_air_date") }
        return raw.take(4).takeIf { it.length == 4 }?.toIntOrNull()
    }

    suspend fun artwork(item: MediaItem): Pair<String?, String?>? {
        // Unified Nuvio-style metadata addons: ask whichever addons are enabled
        // in the user's exact list order (no hardcoded AioMetadata override).
        runCatching { MetaSources.artworkFromAddons(item) }.getOrNull()?.let { return it }
        if (!runCatching { HikariApp.instance.store.tmdbEnabled() }.getOrDefault(true) ||
            !runCatching { HikariApp.instance.store.tmdbModule("artwork") }.getOrDefault(true)) return null
        // User order: TMDB first, then the anime sources (AniList -> Bangumi),
        // then provider art (the callers' fallback). The anime pick no longer
        // wins outright: a cover-only / score-zero / blank-overview hit is NOT
        // usable (the bare case) and TMDB is consulted regardless.
        var animeCover: String? = null
        var animeBanner: String? = null
        when (val pick = runCatching { DonghuaDetails.pick(item) }.getOrNull()) {
            is DonghuaDetails.Pick.Anime -> {
                val a = pick.info
                if ((a.cover != null || a.banner != null) && DonghuaDetails.isUsable(a)) {
                    animeCover = a.cover
                    animeBanner = a.banner
                }
            }
            else -> {}
        }
        val resolved = runCatching { TmdbResolver.resolve(item) }.getOrNull()
            ?: runCatching { TvdbArt.tmdbBridge(item) }.getOrNull()
        var tmdbPoster: String? = null
        var tmdbBackdrop: String? = null
        if (resolved != null) {
            val seg = segment(resolved.mediaType)
            val d = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}", emptyMap())
            if (d != null && isTmdbTrusted(item, d, seg)) {
                tmdbPoster = d.tmdbPath("poster_path")?.let { IMG + it }
                // Animation-gated (see above): only an Animation-genre TMDB
                // entry may supply the landscape for an anime-picked title.
                val animOk = animeCover == null || isAnimationGenres(d)
                if (animOk) {
                    tmdbBackdrop = d.tmdbPath("backdrop_path")?.let { IMG_WIDE + it }
                        ?: bestBackdrop(seg, resolved.tmdbId)
                }
            }
        }
        // User order: TMDB -> TVDB -> AniList/Bangumi. TVDB fills what TMDB
        // missed (or mistrusted) with its own poster + wide banner, keyless.
        var tvdbPoster: String? = null
        var tvdbBanner: String? = null
        runCatching { TvdbArt.lookup(item) }.getOrNull()?.let { tv ->
            tvdbPoster = tv.poster
            tvdbBanner = tv.banner
        }
        // TMDB wins both halves; TVDB fills the gaps; anime cover/banner fill the rest.
        val poster = tmdbPoster ?: tvdbPoster ?: animeCover
        val backdrop = tmdbBackdrop ?: tvdbBanner ?: animeBanner
        if (poster != null || backdrop != null) return poster to backdrop
        // Universal fallback (TMDB -> AniList -> Bangumi): any title TMDB missed
        // gets one anime-source try, so an untagged donghua/anime still resolves.
        runCatching { DonghuaDetails.load(item) }.getOrNull()?.let { a ->
            if (a.cover != null || a.banner != null) return a.cover to a.banner
        }
        return imdbArtwork(item)
    }

    /** True when TMDB's own details call the entry Animation (genre id 16 or
     *  the name "Animation") — the gate that lets a TMDB backdrop stand in
     *  for a missing anime banner (see [artwork]). */
    private fun isAnimationGenres(details: JSONObject): Boolean {
        val genres = details.optJSONArray("genres") ?: return false
        return (0 until genres.length()).any { i ->
            val g = genres.optJSONObject(i) ?: return@any false
            g.optInt("id", 0) == 16 ||
                g.optString("name").equals("animation", ignoreCase = true)
        }
    }

    /** Best-voted extra backdrop from `/images` (null when there is none):
     *  the primary `backdrop_path` is often missing while the title still has
     *  several backdrops. Highest vote average wins, vote count breaks ties;
     *  only sane 16:9-ish frames are considered. Never throws. */
    private suspend fun bestBackdrop(seg: String, tmdbId: String): String? =
        runCatching {
            val d = TmdbResolver.apiGet(
                "/$seg/$tmdbId/images",
                mapOf("include_image_language" to "en,null"),
            ) ?: return null
            val arr = d.optJSONArray("backdrops") ?: return null
            var best: String? = null
            var bestScore = -1.0
            var bestVotes = -1
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val path = o.tmdbPath("file_path") ?: continue
                val ar = o.optDouble("aspect_ratio", 0.0)
                if (ar < 1.3 || ar > 2.4) continue
                val avg = o.optDouble("vote_average", 0.0)
                val votes = o.optInt("vote_count", 0)
                if (avg > bestScore || (avg == bestScore && votes > bestVotes)) {
                    bestScore = avg
                    bestVotes = votes
                    best = IMG_WIDE + path
                }
            }
            best
        }.getOrNull()

    private val logoCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    suspend fun logo(item: MediaItem): String? {
        if (!runCatching { HikariApp.instance.store.tmdbEnabled() }.getOrDefault(true) ||
            !runCatching { HikariApp.instance.store.tmdbModule("artwork") }.getOrDefault(true)) return null
        // Anime pick: TMDB's logo would be the mistranslated title's wordmark.
        if (runCatching { DonghuaDetails.pick(item) }.getOrNull() is DonghuaDetails.Pick.Anime) return null
        val resolved = runCatching { TmdbResolver.resolve(item) }.getOrNull() ?: return null
        val key = resolved.mediaType + "/" + resolved.tmdbId
        logoCache[key]?.let { return it.takeIf { cached -> cached.isNotBlank() } }
        val seg = segment(resolved.mediaType)
        val d = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}/images", emptyMap())
        val best = d?.optJSONArray("logos")?.let { arr ->
            (0 until arr.length())
                .mapNotNull { arr.optJSONObject(it) }
                .filter { it.tmdbPath("file_path") != null }
                .maxByOrNull { o ->
                    o.optDouble("vote_average", 0.0) +
                        (if (o.optString("iso_639_1").equals("en", true)) 10.0 else 0.0)
                }
        }
        val url = best?.tmdbPath("file_path")?.let { IMG + it }
        logoCache[key] = url.orEmpty()
        return url
    }

    private val companyLogoCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Map<String, String>>>()
    private const val COMPANY_LOGO_TTL_MS = 12 * 60 * 60 * 1000L

    /** Production-company/network logos keyed by normalized name, WITHOUT any
     *  metadata toggle gating: the Production row must show real logos even
     *  when TMDB metadata (or every other metadata source) is off. Logo-only
     *  — one small details call, memory-cached — so it never fills text, art
     *  or anything else. Never throws; empty means "keep the initials tiles". */
    suspend fun companyLogos(item: MediaItem): Map<String, String> = withContext(Dispatchers.IO) {
        val key = item.uniqueId
        companyLogoCache[key]?.let { (at, m) ->
            if (System.currentTimeMillis() - at < COMPANY_LOGO_TTL_MS) return@withContext m
        }
        val out = runCatching {
            val resolved = TmdbResolver.resolve(item) ?: return@runCatching emptyMap<String, String>()
            val seg = segment(resolved.mediaType)
            if (seg != "movie" && seg != "tv") return@runCatching emptyMap<String, String>()
            val d = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}", emptyMap())
                ?: return@runCatching emptyMap<String, String>()
            if (!isTmdbTrusted(item, d, seg)) return@runCatching emptyMap<String, String>()
            val m = LinkedHashMap<String, String>()
            for (arrKey in listOf("production_companies", "networks")) {
                val arr = d.optJSONArray(arrKey) ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val logo = o.tmdbPath("logo_path")?.let { IMG + it } ?: continue
                    val name = o.optString("name").trim()
                    if (name.isBlank()) continue
                    m.putIfAbsent(companyKey(name), logo)
                }
            }
            m
        }.getOrDefault(emptyMap())
        companyLogoCache[key] = System.currentTimeMillis() to out
        out
    }

    private val NUMERALS = mapOf(
        "one" to "1", "two" to "2", "three" to "3", "four" to "4", "five" to "5",
        "six" to "6", "seven" to "7", "eight" to "8", "nine" to "9", "ten" to "10",
    )

    /** Company name in match form: lower-cased, punctuation-stripped, no
     *  spaces ("Night Train Media" -> "nighttrainmedia"). The ONE form used
     *  on both sides of the logo backfill — the Production row used to miss
     *  every logo because the map was keyed with spaces and looked up
     *  without. */
    fun companyKey(raw: String): String =
        raw.lowercase().filter { it.isLetterOrDigit() }.takeIf { it.isNotEmpty() }.orEmpty()

    /** Hardened company match: the shared [companyKey] form first (exact),
     *  then a guarded prefix rule so truncated/punctuated variants
     *  ("International Media Funds Ma…" vs "International Media Funds")
     *  still count as the same studio, then the spaced title form for
     *  punctuation-only differences. The prefix rule needs the shorter key
     *  to be at least 12 chars so short names ("Pixar") never fuzzy-match
     *  a longer studio name. Pure string logic — covered by JVM unit tests. */
    fun companyNamesMatch(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return false
        val ka = companyKey(a)
        val kb = companyKey(b)
        if (ka.isNotEmpty() && ka == kb) return true
        if (ka.isNotEmpty() && kb.isNotEmpty()) {
            val short = if (ka.length <= kb.length) ka else kb
            val long = if (ka.length <= kb.length) kb else ka
            if (short.length >= 12 && long.startsWith(short)) return true
        }
        val ta = normalizeTitle(a)
        return ta.isNotEmpty() && ta == normalizeTitle(b)
    }

    /** Logo-map lookup with the same tolerance as [companyNamesMatch]:
     *  exact [companyKey] hit first, then the guarded prefix scan (the map
     *  is keyed spaceless, so the spaced title form cannot apply here).
     *  Null when nothing matches — callers keep the company row as-is. */
    fun companyLogoFor(logoMap: Map<String, String>, name: String): String? {
        if (name.isBlank() || logoMap.isEmpty()) return null
        val k = companyKey(name)
        if (k.isEmpty()) return null
        logoMap[k]?.let { return it }
        if (k.length >= 12) {
            for ((mk, logo) in logoMap) {
                if (mk.length >= 12 && (mk.startsWith(k) || k.startsWith(mk))) return logo
            }
        }
        return null
    }

    /** Lower-cased, punctuation-stripped, numeral-normalised title — the form
     *  used to match a title across sources that punctuate it differently
     *  ("Ramayana: Part Two" vs "Ramayana Part 2"). Also used by the episode
     *  fallback to pick the right hit out of an extension's search results. */
    fun normalizeTitle(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { NUMERALS[it] ?: it }

    fun titleScore(query: String, candidate: String): Int {
        val q = query.trim().lowercase()
        val n = candidate.trim().lowercase()
        if (q.isBlank() || n.isBlank()) return 0
        var best = scorePair(q, n)
        val qn = normalizeTitle(q)
        val nn = normalizeTitle(n)
        if (qn.isNotBlank() && nn.isNotBlank()) best = maxOf(best, scorePair(qn, nn))
        return best
    }

    private fun scorePair(q: String, n: String): Int = when {
        n == q -> 60
        (n.length >= 5 && q.startsWith(n)) || (q.length >= 5 && n.startsWith(q)) -> 40
        (q.length >= 6 && n.contains(q)) || (n.length >= 6 && q.contains(n)) -> 25
        else -> 0
    }

    fun seasonHint(raw: String): Int? {
        SEASON_NUM.find(raw)?.let { m ->
            val digits = m.groupValues[1].ifBlank { m.groupValues[2] }
            digits.toIntOrNull()?.let { return it }
        }
        SEASON_CN.find(raw)?.let { return cnNumber(it.groupValues[1]) }
        return null
    }

    /** Strings that mark season/part [n] inside a name, for matching against a
     *  database entry that titles its seasons its own way ("第二季", "Season 2",
     *  "Part 2"). */
    fun seasonMarkers(n: Int): List<String> {
        val cn = CN_NUMERALS[n] ?: n.toString()
        val ordinal = when {
            n % 100 in 11..13 -> "${n}th"
            n % 10 == 1 -> "${n}st"
            n % 10 == 2 -> "${n}nd"
            n % 10 == 3 -> "${n}rd"
            else -> "${n}th"
        }
        return listOf(
            "season $n", "season$n", "$ordinal season",
            "part $n", "part$n",
            "第${cn}季", "第${n}季", "第${cn}部", "第${n}部", "第${cn}篇", "第${n}篇",
        )
    }

    /** Chinese numeral ("二", "十二", "21") to Int. */
    fun cnNumber(raw: String): Int? {
        val t = raw.trim()
        t.toIntOrNull()?.let { return it }
        if (t.isEmpty()) return null
        if (t == "十") return 10
        if (t.length == 1) return CN_DIGITS[t[0]]
        if (t[0] == '十' && t.length == 2) return CN_DIGITS[t[1]]?.let { 10 + it }
        if (t.length >= 2 && t[1] == '十') {
            val tens = CN_DIGITS[t[0]] ?: return null
            if (t.length == 2) return tens * 10
            if (t.length == 3) return CN_DIGITS[t[2]]?.let { tens * 10 + it }
        }
        return null
    }

    private val CN_DIGITS = mapOf(
        '一' to 1, '二' to 2, '三' to 3, '四' to 4, '五' to 5,
        '六' to 6, '七' to 7, '八' to 8, '九' to 9,
    )
    private val CN_NUMERALS = mapOf(
        1 to "一", 2 to "二", 3 to "三", 4 to "四", 5 to "五", 6 to "六", 7 to "七",
        8 to "八", 9 to "九", 10 to "十", 11 to "十一", 12 to "十二", 13 to "十三",
        14 to "十四", 15 to "十五", 16 to "十六", 17 to "十七", 18 to "十八",
        19 to "十九", 20 to "二十", 21 to "二十一", 22 to "二十二", 23 to "二十三",
    )

    private val SEASON_NUM = Regex(
        "(?i)(?:\\bseason|\\bseries|\\bpart|\\bcour|\\bbook|\\bvolume)\\s*(\\d+)\\b|\\b(\\d+)\\s*(?:st|nd|rd|th)\\s+season\\b"
    )
    private val SEASON_CN = Regex("第\\s*([0-9一二三四五六七八九十]+)\\s*[季部篇]")
    private val SEASON_MARKER = Regex(
        "(?i)\\b(?:season|series|part|cour|book|volume)\\s*\\d+\\b" +
            "|\\b\\d+\\s*(?:st|nd|rd|th)\\s+season\\b" +
            "|第\\s*[0-9一二三四五六七八九十]+\\s*[季部篇]"
    )
    private val BRACKETED = Regex("\\([^)]*\\)|\\[[^\\]]*\\]|（[^）]*）|【[^】]*】")
    private val SPACES = Regex("\\s+")

    private val EPISODE_MARKER = Regex(
        "(?i)\\b(?:episode|epis|ep)\\.?\\s*[-–—]?\\s*\\d{1,4}\\b" +
            "|\\bS\\d{1,2}\\s*[Ee]\\d{1,4}\\b" +
            "|\\b(?:english|eng|hindi|tamil|telugu|malayalam|urdu|bangla|bengali|spanish|arabic|korean)" +
            "\\s+(?:sub(?:title)?s?|subs|dubbed|dub|audio)\\b" +
            "|\\b(?:multi|dual)\\s+audio\\b|(?<!\\d)\\b\\d{3,4}p\\b" +
            "|\\b(?:web[- ]?dl|blu-?ray|hdtv|dvdrip|webrip|hdrip|hdts|x264|x265|h264|h265|hevc|avc|aac|ac3|dts|10bit|8bit|esubs?)\\b",
    )

    fun queryVariants(raw: String): List<String> {
        val t = raw.trim()
        if (t.isBlank()) return emptyList()
        val out = LinkedHashSet<String>()
        out.add(t)
        val flat = t.replace(BRACKETED, " ").replace(SPACES, " ").trim()
        if (flat.isNotBlank()) out.add(flat)
        for (base in listOf(t, flat)) {
            val noEp = base.replace(EPISODE_MARKER, " ").replace(SPACES, " ")
                .trim().trim('-', '–', '—', ':', '：', '|', '.', ',', '_').trim()
            if (noEp.length >= 2) out.add(noEp)
            val noSeason = base.replace(SEASON_MARKER, " ").replace(SPACES, " ")
                .trim().trim('-', '–', '—', ':', '：', '|', '.').trim()
            if (noSeason.length >= 2) out.add(noSeason)
            // …and the combination of the two (a season title that also names
            // the episode): the plainest form of all.
            val plain = noEp.replace(SEASON_MARKER, " ").replace(SPACES, " ")
                .trim().trim('-', '–', '—', ':', '：', '|', '.').trim()
            if (plain.length >= 2) out.add(plain)
            val head = base.substringBefore("：").substringBefore(":")
                .substringBefore(" - ").trim()
            if (head.length >= 2 && head.length < base.length) out.add(head)
        }
        return out.filter { it.length >= 2 }
    }

    private val SEQUEL_TAIL = Regex("(?i)\\s+(?:part\\s+)?(\\d{1,2}|[IVX]{1,4})$")

    /**
     * The show without its trailing sequel number ("Beyond Time's Gaze 2" →
     * "Beyond Time's Gaze"), or null when there is none. TMDB often lists
     * only season 1 while trackers name season 2 outright — the base title
     * is what resolves. Guarded so real numbers stay: needs whitespace
     * before the number, 5+ chars left, number 2..30 (roman II..XXX).
     */
    fun sequelBaseTitle(raw: String): String? {
        val t = raw.trim()
        val m = SEQUEL_TAIL.find(t) ?: return null
        val num = m.groupValues[1].trim().uppercase()
        val n = num.toIntOrNull() ?: mapOf(
            "II" to 2, "III" to 3, "IV" to 4, "V" to 5, "VI" to 6,
            "VII" to 7, "VIII" to 8, "IX" to 9, "X" to 10, "XI" to 11,
            "XII" to 12, "XIII" to 13, "XIV" to 14, "XV" to 15, "XX" to 20,
            "XXX" to 30,
        )[num]
        if (n == null || n < 2 || n > 30) return null
        val base = t.substring(0, m.range.first).trim()
            .trimEnd('-', '–', '—', ':', '：', '|', '.', ',', '_').trim()
        if (base.length < 5) return null
        if (base.length <= num.length + 1) return null
        return base
    }

    private suspend fun imdbArtwork(item: MediaItem): Pair<String?, String?>? {
        val title = item.title.trim()
        if (title.isBlank()) return null
        val q = runCatching {
            java.net.URLEncoder.encode(title.lowercase(), "UTF-8")
        }.getOrNull() ?: return null
        val text = Http.getString(
            "https://v3.sg.media-imdb.com/suggestion/h/$q.json",
            mapOf("Accept" to "application/json")
        ) ?: return null
        val arr = runCatching {
            JSONObject(text).optJSONArray("d")
        }.getOrNull() ?: return null
        val wanted = normalizeTitle(title)
        var best: String? = null
        var bestScore = 0
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val label = normalizeTitle(o.optString("l"))
            if (label.isBlank()) continue
            var score = 0
            if (label == wanted) score += 50
            else if (wanted.length >= 5 && (label.startsWith(wanted) || wanted.startsWith(label))) score += 20
            else continue
            if (item.year != null && o.optString("y") == item.year.toString()) score += 30
            val img = o.optJSONObject("i")?.optString("imageUrl").orEmpty()
            if (img.isBlank()) continue
            if (score > bestScore) {
                bestScore = score
                best = img
            }
        }
        return best?.let { it to null }
    }

    /** TMDB's "similar" titles for [item] (same genre/vibe). [resolvedHint]
     *  skips the fuzzy search when a trusted shelf doc already named the
     *  TMDB row (see [MetaSources.resolveForShelves]). */
    suspend fun similar(
        item: MediaItem,
        limit: Int = 18,
        resolvedHint: TmdbResolver.Resolved? = null,
    ): List<MediaItem> =
        if (runCatching { MetaSources.tmdbOn(item) }.getOrDefault(true) && runCatching { HikariApp.instance.store.tmdbModule("more_like") }.getOrDefault(true)) shelf(item, "similar", limit, resolvedHint) else emptyList()

    /** TMDB's "recommendations" for [item] (what people watched next).
     *  [resolvedHint] skips the fuzzy search when a trusted shelf doc
     *  already named the TMDB row (see [MetaSources.resolveForShelves]). */
    suspend fun related(
        item: MediaItem,
        limit: Int = 18,
        resolvedHint: TmdbResolver.Resolved? = null,
    ): List<MediaItem> =
        if (runCatching { MetaSources.tmdbOn(item) }.getOrDefault(true) && runCatching { HikariApp.instance.store.tmdbModule("more_like") }.getOrDefault(true)) shelf(item, "recommendations", limit, resolvedHint) else emptyList()

    private suspend fun shelf(
        item: MediaItem,
        kind: String,
        limit: Int,
        resolvedHint: TmdbResolver.Resolved? = null,
    ): List<MediaItem> {
        // Anime pick: TMDB's shelves would list the mistranslated title's
        // neighbours (other sitcoms for a donghua), not anime.
        if (runCatching { DonghuaDetails.pick(item) }.getOrNull() is DonghuaDetails.Pick.Anime) return emptyList()
        val resolved = resolvedHint
            ?: runCatching { TmdbResolver.resolve(item) }.getOrNull() ?: return emptyList()
        val seg = segment(resolved.mediaType)
        val data = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}/$kind", emptyMap())
            ?: return emptyList()
        val arr = data.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<MediaItem>(limit)
        for (i in 0 until arr.length()) {
            if (out.size >= limit) break
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id")
            if (id.isBlank() || id == resolved.tmdbId) continue
            val title = o.optString("title").ifBlank { o.optString("name") }.trim()
            if (title.isBlank()) continue
            val type = if (seg == "movie") MediaType.MOVIE else MediaType.SERIES
            val poster = o.tmdbPath("poster_path")?.let { IMG + it }
            val backdrop = o.tmdbPath("backdrop_path")?.let { IMG_WIDE + it }
            // A shelf cell with no art at all reads as a hole in the row, so
            // leave those out rather than padding the shelf with blanks.
            if (poster == null && backdrop == null) continue
            out.add(
                MediaItem(
                    providerId = "tmdb",
                    id = id,
                    title = title,
                    type = type,
                    posterUrl = poster,
                    year = yearOf(o),
                    overview = o.optString("overview").takeIf { it.isNotBlank() },
                    backdropUrl = backdrop,
                    rawType = "tmdb",
                    rating = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                    // The name the extensions index this title under (a shelf is
                    // built from TMDB, so a non-English language renames it).
                    originalTitle = o.optString("original_title")
                        .ifBlank { o.optString("original_name") }
                        .trim()
                        .takeIf { it.isNotBlank() && it != "null" }
                        .orEmpty(),
                    // TMDB's own adult marker (see MediaItem.nsfw).
                    nsfw = o.optBoolean("adult", false),
                )
            )
        }
        return out
    }

    /** A trailer with its sort rank, so the ranking logic stays readable. */
    private data class ScoredTrailer(val score: Int, val trailer: Trailer)

    /** Full TMDB shelf bundle (details, cast, trailers, companies). [resolvedHint]
     *  skips the fuzzy search when a trusted shelf doc already named the
     *  TMDB row (see [MetaSources.resolveForShelves]). */
    suspend fun extras(item: MediaItem, resolvedHint: TmdbResolver.Resolved? = null): TitleExtras? {
        // TMDB master toggle no longer gates modules: each module toggle decides alone.
        val useTrailers = runCatching { HikariApp.instance.store.tmdbModule("trailers") }.getOrDefault(true)
        val useDetails = runCatching { HikariApp.instance.store.tmdbModule("details") }.getOrDefault(true)
        val useBasic = runCatching { HikariApp.instance.store.tmdbModule("basic") }.getOrDefault(true)
        val useCredits = runCatching { HikariApp.instance.store.tmdbModule("credits") }.getOrDefault(true)
        val useProductions = runCatching { HikariApp.instance.store.tmdbModule("productions") }.getOrDefault(true)
        val useNetworks = runCatching { HikariApp.instance.store.tmdbModule("networks") }.getOrDefault(true)
        val useCollections = runCatching { HikariApp.instance.store.tmdbModule("collections") }.getOrDefault(true)
        when (val pick = runCatching { DonghuaDetails.pick(item) }.getOrNull()) {
            is DonghuaDetails.Pick.Anime -> {
                val a = pick.info
                if (a.overview.isNotBlank() || a.score10 > 0.0) {
                    return TitleExtras(
                        details = TitleDetails(
                            year = item.year,
                            rating = a.score10.takeIf { it > 0.0 },
                            voteCount = a.votes.takeIf { it > 0 },
                        ),
                        localizedTitle = a.title,
                        overview = a.overview.takeIf { it.isNotBlank() },
                    )
                }
            }
            else -> {}
        }
        // Universal fallback builder (TMDB -> TVDB -> AniList -> Bangumi): a title TMDB
        // cannot resolve (or mistrusts) gets TVDB first, then the anime sources.
        suspend fun animeFallback(): TitleExtras? {
            runCatching { TvdbArt.lookup(item) }.getOrNull()?.let { tv ->
                if (tv.overviewEng.isNotBlank() || tv.poster != null || tv.banner != null) {
                    return TitleExtras(
                        details = TitleDetails(
                            year = tv.year ?: item.year,
                            rating = null,
                            voteCount = null,
                        ),
                        localizedTitle = tv.title,
                        overview = tv.overviewEng.takeIf { it.isNotBlank() },
                    )
                }
            }
            val a = runCatching { DonghuaDetails.load(item) }.getOrNull() ?: return null
            if (a.overview.isBlank() && a.score10 <= 0.0) return null
            return TitleExtras(
                details = TitleDetails(
                    year = item.year,
                    rating = a.score10.takeIf { it > 0.0 },
                    voteCount = a.votes.takeIf { it > 0 },
                ),
                localizedTitle = a.title,
                overview = a.overview.takeIf { it.isNotBlank() },
            )
        }
        // TMDB off (master or per-kind toggle) means no TMDB network at all:
        // the anime/TVDB fallbacks below still answer, TMDB simply doesn't.
        val tmdbAllowed = runCatching { MetaSources.tmdbOn(item) }.getOrDefault(true)
        val resolved = if (tmdbAllowed) {
            resolvedHint ?: runCatching { TmdbResolver.resolve(item) }.getOrNull()
        } else null
        if (resolved == null) return animeFallback()
        val seg = segment(resolved.mediaType)
        val certKey = if (seg == "movie") "release_dates" else "content_ratings"
        // `videos` is answered in the app's chosen TMDB language TOO, and that
        // is the whole reason the Trailers row can come back with one entry (or
        // none): TMDB only lists videos TAGGED with the requested language, so
        // with, say, Arabic selected it returns the one Arabic trailer and stops
        // — while the same title in English has a dozen. The user's report was
        // exactly that ("in Arabic the movie shows only 1 trailer, in English
        // many"), and it looked like a translation bug rather than a query one.
        // `include_video_language` asks for the chosen language FIRST and English
        // after it, so a localized trailer still leads the row and the English
        // ones fill the rest; `null` catches videos with no language tag at all.
        val query = LinkedHashMap<String, String>()
        val append = buildList {
            if (useCredits) add("credits")
            if (useTrailers) add("videos")
            if (useDetails || useBasic) add(certKey)
            add("external_ids")
        }
        query["append_to_response"] = append.joinToString(",")
        val videoLang = TmdbResolver.contentLanguage.substringBefore('-').lowercase()
        if (videoLang.isNotBlank() && videoLang != "en") {
            query["include_video_language"] = "$videoLang,en,null"
        }
        val d = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}", query) ?: return animeFallback()
        if (!isTmdbTrusted(item, d, seg)) return animeFallback()

        val isMovie = seg == "movie"
        // Movie runtime is one number; a series carries a per-episode list and,
        // as a fallback, the runtime of its most recent episode.
        val runtime = if (isMovie) {
            d.optInt("runtime").takeIf { it > 0 }
        } else {
            d.optJSONArray("episode_run_time")
                ?.let { arr -> (0 until arr.length()).map { arr.optInt(it) }.firstOrNull { it > 0 } }
                ?: d.optJSONObject("last_episode_to_air")?.optInt("runtime")?.takeIf { it > 0 }
        }

        val credits = d.optJSONObject("credits")
        val crew = credits?.optJSONArray("crew")
        val directors = crewNames(crew, setOf("Director"), limit = 2).ifEmpty {
            // Series list their creators separately instead of as crew.
            val cb = d.optJSONArray("created_by")
            (0 until (cb?.length() ?: 0)).mapNotNull { i ->
                cb?.optJSONObject(i)?.optString("name")?.trim()?.takeIf { it.isNotBlank() }
            }
        }
        val writers = crewNames(crew, setOf("Writer", "Screenplay", "Story"), limit = 3)

        val details = if (useDetails || useBasic) TitleDetails(
            status = if (useDetails) d.optString("status").trim().takeIf { it.isNotBlank() } else null,
            runtimeMinutes = if (useDetails) runtime else null,
            year = yearOf(d),
            rating = if (useBasic) d.optDouble("vote_average").takeIf { it > 0.0 } else null,
            voteCount = if (useBasic) d.optInt("vote_count").takeIf { it > 0 } else null,
            certification = if (useDetails) certificationOf(d, seg) else null,
            country = if (useDetails) originCountryOf(d) else null,
            language = if (useDetails) d.optString("original_language").trim()
                .takeIf { it.isNotBlank() }?.uppercase() else null,
            releaseDate = if (useDetails) (if (isMovie) d.optString("release_date") else d.optString("first_air_date"))
                .trim().takeIf { it.length >= 10 } else null,
            director = if (useCredits) directors.takeIf { it.isNotEmpty() }?.joinToString(", ") else null,
            writers = if (useCredits) writers else emptyList(),
            imdbId = d.optJSONObject("external_ids")
                ?.optString("imdb_id")?.trim()
                ?.takeIf { it.startsWith("tt") && it.length >= 8 },
        )?.takeIf { useDetails || useBasic } else null

        val cast = ArrayList<CastMember>(20)
        val castArr = if (useCredits) credits?.optJSONArray("cast") else null
        for (i in 0 until (castArr?.length() ?: 0)) {
            if (cast.size >= 20) break
            val o = castArr?.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isBlank()) continue
            cast.add(
                CastMember(
                    name = name,
                    character = o.optString("character").trim().takeIf { it.isNotBlank() },
                    profileUrl = o.tmdbPath("profile_path")?.let { IMG_PROFILE + it },
                )
            )
        }

        // Anime: the credits list voice actors, whose faces mean nothing to
        // someone who knows the show — the characters do. AniList is asked for
        // them (see [AnimeCast]): the anime index's own id wins outright with
        // no title match at all, otherwise only a confident title+synonym+year
        // match is trusted; anything else keeps TMDB's list, so the row can
        // be wrong in the direction of "still correct, just the actors".
        var castIsCharacters = false
        val animePick = runCatching { DonghuaDetails.pick(item) }.getOrNull()
            as? DonghuaDetails.Pick.Anime
        val displayCast = if ((isAnimeTitle(d) || DonghuaDetails.isAnimeCandidate(item) || animePick != null) && item.title.isNotBlank()) {
            var characters: List<CastMember> = emptyList()
            val animeId = animePick?.info?.source
                ?.takeIf { it.startsWith("anilist:") }
                ?.substringAfter(":")?.toIntOrNull() ?: 0
            if (animeId > 0) {
                characters = AnimeCast.charactersByMediaId(
                    animeId,
                    cacheKey = "tmdb:$seg:${resolved.tmdbId}",
                )
            }
            val queries = LinkedHashSet<String>()
            animePick?.let { p ->
                if (p.info.title.isNotBlank()) queries.add(p.info.title)
            }
            d.optString("original_title").takeIf { it.isNotBlank() }?.let { queries.add(it) }
            d.optString("original_name").takeIf { it.isNotBlank() }?.let { queries.add(it) }
            runCatching { TvdbArt.lookup(item) }.getOrNull()?.let { tv ->
                if (tv.title.isNotBlank()) queries.add(tv.title)
            }
            queries.add(item.title)
            if (item.searchTitle.isNotBlank()) queries.add(item.searchTitle)
            item.allTitles.forEach { if (it.isNotBlank()) queries.add(it) }
            val expanded = ArrayList<String>(16)
            for (q in queries) {
                if (q.isBlank()) continue
                expanded.add(q)
                for (v in queryVariants(q)) {
                    if (v.isBlank() || v == q || expanded.contains(v)) continue
                    expanded.add(v)
                }
            }
            for (q in if (characters.isNotEmpty()) emptyList<String>() else expanded.take(8)) {
                if (q.isBlank()) continue
                characters = AnimeCast.characters(
                    q,
                    yearOf(d),
                    cacheKey = "tmdb:$seg:${resolved.tmdbId}",
                )
                if (characters.isNotEmpty()) break
            }
            if (characters.isNotEmpty()) {
                castIsCharacters = true
                characters
            } else {
                cast
            }
        } else {
            cast
        }

        // Trailers before teasers, official before unofficial — the order the
        // reference clients show them in. `videos` mixes everything together.
        val ranked = ArrayList<ScoredTrailer>(12)
        if (!useTrailers) ranked.clear()
        val vids = d.optJSONObject("videos")?.optJSONArray("results")
        for (i in 0 until (vids?.length() ?: 0)) {
            val o = vids?.optJSONObject(i) ?: continue
            if (!o.optString("site").equals("YouTube", true)) continue
            val key = o.optString("key").trim()
            if (key.isBlank()) continue
            val type = o.optString("type").trim().ifBlank { "Video" }
            val name = o.optString("name").trim().ifBlank { type }
            var score = when {
                type.equals("Trailer", true) -> 30
                type.equals("Teaser", true) -> 20
                else -> 10
            }
            if (o.optBoolean("official")) score += 5
            ranked.add(
                ScoredTrailer(
                    score,
                    Trailer(
                        youtubeKey = key,
                        name = name,
                        type = type,
                        thumbnailUrl = "https://img.youtube.com/vi/$key/hqdefault.jpg",
                    )
                )
            )
        }
        ranked.sortByDescending { it.score }
        val trailers = ranked.take(12).map { it.trailer }

        // ---- Production companies / networks ----
        //
        // Both live in the SAME response (`append_to_response` is not needed for
        // them), so the Production row costs nothing extra. A movie's studios
        // are `production_companies`; a series has both studios and networks, and
        // a network is a different TMDB entity with its own query, which is why
        // [CompanyRef.isNetwork] rides along.
        val companies = ArrayList<CompanyRef>(8)
        fun addCompanies(key: String, isNetwork: Boolean) {
            val arr = d.optJSONArray(key) ?: return
            for (i in 0 until arr.length()) {
                if (companies.size >= 10) return
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                if (companies.any { it.id == id && it.isNetwork == isNetwork }) continue
                companies.add(
                    CompanyRef(
                        id = id,
                        name = name,
                        logoUrl = o.tmdbPath("logo_path")?.let { IMG + it },
                        isNetwork = isNetwork,
                    )
                )
            }
        }
        if (useProductions) addCompanies("production_companies", isNetwork = false)
        if (useNetworks) addCompanies("networks", isNetwork = true)

        val collection = if (useCollections) run {
            val coll = d.optJSONObject("belongs_to_collection") ?: return@run null
            val collId = coll.optString("id").trim()
            if (collId.isBlank()) return@run null
            val cd = TmdbResolver.apiGet("/collection/$collId", emptyMap()) ?: return@run null
            val parts = cd.optJSONArray("parts") ?: return@run null
            val items = ArrayList<MediaItem>(parts.length())
            for (i in 0 until parts.length()) {
                val o = parts.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("title").ifBlank { o.optString("name") }.trim()
                if (id.isBlank() || name.isBlank()) continue
                val poster = o.tmdbPath("poster_path")?.let { IMG + it }
                val backdrop = o.tmdbPath("backdrop_path")?.let { IMG_WIDE + it }
                items.add(
                    MediaItem(
                        providerId = "tmdb",
                        id = id,
                        title = name,
                        type = MediaType.MOVIE,
                        posterUrl = poster,
                        backdropUrl = backdrop,
                        year = yearOf(o),
                        overview = o.optString("overview").takeIf { it.isNotBlank() },
                        rawType = "tmdb",
                        rating = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                        originalTitle = o.optString("original_title").trim()
                            .takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
                        // TMDB's own adult marker (see MediaItem.nsfw).
                        nsfw = o.optBoolean("adult", false),
                    )
                )
            }
            if (items.isEmpty()) return@run null
            TitleCollection(
                id = collId,
                name = cd.optString("name").trim()
                    .ifBlank { coll.optString("name").trim() },
                // Oldest first: a franchise is a series, and "Shrek" then
                // "Shrek 2" is how its own row reads in the reference client.
                items = items.sortedBy { it.year ?: 9999 },
            )
        } else null

        return TitleExtras(
            details = details,
            cast = displayCast,
            trailers = trailers,
            castIsCharacters = castIsCharacters,
            companies = companies,
            collection = collection,
            localizedTitle = d.optString("title").ifBlank { d.optString("name") }
                .trim().takeIf { it.isNotBlank() && it != "null" },
            originalTitle = d.optString("original_title").ifBlank { d.optString("original_name") }
                .trim().takeIf { it.isNotBlank() && it != "null" },
            // The plot summary, in the very same response and therefore in the
            // very same language as [localizedTitle] — see [TitleExtras.overview].
            overview = d.optString("overview").trim()
                .takeIf { it.isNotBlank() && it != "null" },
        )
    }

    suspend fun titles(item: MediaItem): Pair<String, String>? {
        // TMDB off: titles stay as the extension released them.
        if (!runCatching { MetaSources.tmdbOn(item) }.getOrDefault(true)) return null
        val key = item.originalTitle + "\u0001" + item.title + "\u0001" + item.type.name
        synchronized(titleCache) { titleCache[key] }?.let { return it }
        val resolved = runCatching { TmdbResolver.resolve(item) }.getOrNull() ?: return null
        val seg = segment(resolved.mediaType)
        val d = TmdbResolver.apiGet("/$seg/${resolved.tmdbId}", emptyMap()) ?: return null
        val localized = d.optString("title").ifBlank { d.optString("name") }
            .trim().takeIf { it.isNotBlank() && it != "null" }
        val original = d.optString("original_title").ifBlank { d.optString("original_name") }
            .trim().takeIf { it.isNotBlank() && it != "null" }
        if (localized == null && original == null) return null
        val out = (localized ?: original!!) to (original ?: localized!!)
        synchronized(titleCache) { titleCache[key] = out }
        return out
    }

    /** Bounded per-session memo for [titles] — a title is opened over and over. */
    private val titleCache = HashMap<String, Pair<String, String>>()

    suspend fun titlesForId(id: String, type: MediaType): Pair<String, String>? {
        val numeric = id.trim()
        if (numeric.isBlank() || !numeric.all { it.isDigit() }) return null
        val segs = when (type) {
            MediaType.MOVIE -> listOf("movie")
            MediaType.SERIES -> listOf("tv")
            else -> listOf("movie", "tv")
        }
        for (seg in segs) {
            val d = TmdbResolver.apiGet("/$seg/$numeric", emptyMap()) ?: continue
            val localized = d.optString("title").ifBlank { d.optString("name") }
                .trim().takeIf { it.isNotBlank() && it != "null" } ?: continue
            val original = d.optString("original_title").ifBlank { d.optString("original_name") }
                .trim().takeIf { it.isNotBlank() && it != "null" }
            return localized to (original ?: localized)
        }
        return null
    }

    private fun isAnimeTitle(d: JSONObject): Boolean {
        val animated = d.optJSONArray("genres")?.let { arr ->
            (0 until arr.length()).any {
                arr.optJSONObject(it)?.optString("name")?.equals("Animation", true) == true ||
                    arr.optJSONObject(it)?.optInt("id") == 16
            }
        } ?: false
        if (!animated) return false
        val lang = d.optString("original_language").trim().lowercase()
        if (lang == "ja" || lang == "zh") return true
        return d.optJSONArray("origin_country")?.let { arr ->
            (0 until arr.length()).any {
                val c = arr.optString(it).uppercase()
                c == "JP" || c == "CN"
            }
        } ?: false
    }

    private suspend fun isTmdbTrusted(item: MediaItem, d: JSONObject, seg: String): Boolean {
        return runCatching {
            val names = listOf(
                d.optString("title"), d.optString("name"),
                d.optString("original_title"), d.optString("original_name"),
            ).filter { it.isNotBlank() && it != "null" }
            if (names.isEmpty()) return false
            val known = (item.allTitles + queryVariants(item.searchTitle)).distinct().filter { it.isNotBlank() }
            if (known.isEmpty()) return false
            var best = 0
            for (v in known) for (n in names) best = maxOf(best, titleScore(v, n))
            if (best >= 40) {
                if (DonghuaDetails.isAnimeCandidate(item) && !isAnimationGenres(d)) {
                    val lang = d.optString("original_language").lowercase()
                    val countries = (0 until (d.optJSONArray("origin_country")?.length() ?: 0)).map { d.optJSONArray("origin_country")?.optString(it).orEmpty().uppercase() }
                    val east = lang == "ja" || lang == "zh" || countries.any { it == "JP" || it == "CN" }
                    if (!east) return false
                }
                return true
            }
            if (best in 25..39) {
                val raw = d.optString("release_date").ifBlank { d.optString("first_air_date") }
                val y = raw.take(4).toIntOrNull()
                if (item.year != null && item.year > 0 && y != null && kotlin.math.abs(y - item.year) > 2) return false
                if (DonghuaDetails.isAnimeCandidate(item) && !isAnimationGenres(d)) return false
                return true
            }
            val alt = runCatching {
                TmdbResolver.apiGet("/$seg/${d.optString("id")}/alternative_titles", emptyMap())
            }.getOrNull()
            val arr = alt?.optJSONArray("results") ?: alt?.optJSONArray("titles")
            if (arr != null) for (i in 0 until arr.length()) {
                val t = arr.optJSONObject(i)?.optString("title").orEmpty()
                if (t.isBlank()) continue
                for (v in known) if (titleScore(v, t) >= 40) return true
            }
            return false
        }.getOrDefault(false)
    }

    /** Names of the crew members whose `job` is in [jobs], in listing order. */
    private fun crewNames(crew: org.json.JSONArray?, jobs: Set<String>, limit: Int): List<String> {
        if (crew == null) return emptyList()
        val out = ArrayList<String>(limit)
        for (i in 0 until crew.length()) {
            if (out.size >= limit) break
            val o = crew.optJSONObject(i) ?: continue
            if (o.optString("job").trim() !in jobs) continue
            val n = o.optString("name").trim()
            if (n.isNotBlank() && n !in out) out.add(n)
        }
        return out
    }

    private fun certificationOf(d: JSONObject, seg: String): String? {
        val arr = d.optJSONObject(if (seg == "movie") "release_dates" else "content_ratings")
            ?.optJSONArray("results") ?: return null
        val preferred = listOf("US", "GB", "AU", "CA", "IE", "NZ")
        var fallback: String? = null
        var preferredHit: String? = null
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val iso = r.optString("iso_3166_1")
            var cert: String? = null
            if (seg == "movie") {
                val dates = r.optJSONArray("release_dates") ?: continue
                for (j in 0 until dates.length()) {
                    val c = dates.optJSONObject(j)?.optString("certification")?.trim().orEmpty()
                    if (c.isNotBlank()) { cert = c; break }
                }
            } else {
                cert = r.optString("rating").trim().takeIf { it.isNotBlank() }
            }
            if (cert == null) continue
            if (iso == "US") return cert
            if (iso in preferred && preferredHit == null) preferredHit = cert
            if (fallback == null) fallback = cert
        }
        return preferredHit ?: fallback
    }

    data class TmdbEpisodeMeta(
        val season: Int,
        val number: Int,
        val name: String?,
        val overview: String?,
        val stillUrl: String?,
        val rating: Double?,
        val runtimeMinutes: Int?,
        val airDate: String?,
    )

    private val seasonMetaCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, Map<Int, TmdbEpisodeMeta>>>()
    private const val SEASON_META_TTL_MS = 30 * 60 * 1000L

    /** Fetches rich episode metadata (still, overview, rating, runtime, air date) for one TV season
     *  in a single cached call, matching KizaKu's detailed episode rows. */
    suspend fun seasonEpisodes(tmdbTvId: String, seasonNumber: Int): Map<Int, TmdbEpisodeMeta> = withContext(Dispatchers.IO) {
        val key = "$tmdbTvId|$seasonNumber"
        val now = System.currentTimeMillis()
        seasonMetaCache[key]?.let { (at, data) ->
            if (now - at < SEASON_META_TTL_MS) return@withContext data
        }
        val d = TmdbResolver.apiGet("/tv/$tmdbTvId/season/$seasonNumber", emptyMap()) ?: return@withContext emptyMap()
        val arr = d.optJSONArray("episodes") ?: return@withContext emptyMap()
        val out = LinkedHashMap<Int, TmdbEpisodeMeta>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val epNum = o.optInt("episode_number", -1)
            if (epNum <= 0) continue
            val still = o.optString("still_path").takeIf { it.isNotBlank() && it != "null" }
                ?.let { "https://image.tmdb.org/t/p/w500$it" }
            out[epNum] = TmdbEpisodeMeta(
                season = seasonNumber,
                number = epNum,
                name = o.optString("name").trim().takeIf { it.isNotBlank() && it != "null" },
                overview = o.optString("overview").trim().takeIf { it.isNotBlank() && it != "null" },
                stillUrl = still,
                rating = o.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                runtimeMinutes = o.optInt("runtime", 0).takeIf { it > 0 },
                airDate = o.optString("air_date").trim().takeIf { it.isNotBlank() && it != "null" },
            )
        }
        if (out.isNotEmpty()) seasonMetaCache[key] = now to out
        out
    }

    data class TmdbSeasonSummary(
        val seasonNumber: Int,
        val name: String?,
        val episodeCount: Int,
        val posterUrl: String?,
        val overview: String?,
        val airDate: String?,
    )

    private val tvSeasonsCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<TmdbSeasonSummary>>>()
    private val tvImdbIdCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val cinemetaEpsCache = java.util.concurrent.ConcurrentHashMap<String, Pair<Long, List<Episode>>>()

    /** Returns the IMDb id cached by the last [tvSeasons] call for [tmdbTvId], or
     *  fetches `/tv/{id}?append_to_response=external_ids` if not yet cached. */
    suspend fun tvImdbId(tmdbTvId: String): String? = withContext(Dispatchers.IO) {
        if (tmdbTvId.isBlank()) return@withContext null
        tvImdbIdCache[tmdbTvId]?.takeIf { it.isNotBlank() }?.let { return@withContext it }
        val d = TmdbResolver.apiGet("/tv/$tmdbTvId", mapOf("append_to_response" to "external_ids"))
            ?: return@withContext null
        val imdb = d.optJSONObject("external_ids")?.optString("imdb_id")?.trim()
            ?.takeIf { it.startsWith("tt") }
        if (!imdb.isNullOrBlank()) tvImdbIdCache[tmdbTvId] = imdb
        imdb
    }

    fun cachedImdbId(tmdbTvId: String): String? = tvImdbIdCache[tmdbTvId]?.takeIf { it.isNotBlank() }

    /** Fetches all TMDB seasons (including poster art, episode counts, names,
     *  Specials, and `external_ids.imdb_id` for Cinemeta) in one cached call. */
    suspend fun tvSeasons(tmdbTvId: String): List<TmdbSeasonSummary> = withContext(Dispatchers.IO) {
        if (tmdbTvId.isBlank()) return@withContext emptyList()
        val now = System.currentTimeMillis()
        tvSeasonsCache[tmdbTvId]?.let { (at, data) ->
            if (now - at < SEASON_META_TTL_MS) return@withContext data
        }
        val d = TmdbResolver.apiGet("/tv/$tmdbTvId", mapOf("append_to_response" to "external_ids"))
            ?: return@withContext emptyList()
        d.optJSONObject("external_ids")?.optString("imdb_id")?.trim()
            ?.takeIf { it.startsWith("tt") }
            ?.let { tvImdbIdCache[tmdbTvId] = it }
        val arr = d.optJSONArray("seasons") ?: return@withContext emptyList()
        val out = ArrayList<TmdbSeasonSummary>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val sn = o.optInt("season_number", -1)
            val epCount = o.optInt("episode_count", 0)
            if (sn < 0 || epCount <= 0) continue
            val poster = o.tmdbPath("poster_path")?.let { "$IMG$it" }
            out.add(
                TmdbSeasonSummary(
                    seasonNumber = sn,
                    name = o.optString("name").trim().takeIf { it.isNotBlank() && it != "null" },
                    episodeCount = epCount,
                    posterUrl = poster,
                    overview = o.optString("overview").trim().takeIf { it.isNotBlank() && it != "null" },
                    airDate = o.optString("air_date").trim().takeIf { it.isNotBlank() && it != "null" },
                ),
            )
        }
        val sorted = out.sortedWith(compareBy({ if (it.seasonNumber <= 0) Int.MAX_VALUE else it.seasonNumber }))
        if (sorted.isNotEmpty()) tvSeasonsCache[tmdbTvId] = now to sorted
        sorted
    }

    /** KizaKu/Nuvio parity: fetches Stremio Cinemeta series metadata (free,
     *  keyless, TVDB/IMDb season numbering!) so long-running shows like Doraemon
     *  (2005) — which TMDB flattens into 1 giant Season 1 — split cleanly into
     *  Season 0 (Specials), Season 1, Season 2, ..., Season N with full titles,
     *  thumbnails, overviews, and air dates. */
    suspend fun cinemetaSeriesEpisodes(imdbId: String): List<Episode> = withContext(Dispatchers.IO) {
        val id = imdbId.trim()
        if (!id.startsWith("tt")) return@withContext emptyList()
        val now = System.currentTimeMillis()
        cinemetaEpsCache[id]?.let { (at, data) ->
            if (now - at < SEASON_META_TTL_MS) return@withContext data
        }
        val raw = runCatching {
            Http.getString(
                "https://v3-cinemeta.strem.io/meta/series/$id.json",
                mapOf("Accept" to "application/json"),
            )
        }.getOrNull() ?: return@withContext emptyList()
        val metaObj = runCatching { JSONObject(raw).optJSONObject("meta") }.getOrNull()
            ?: return@withContext emptyList()
        val videos = metaObj.optJSONArray("videos") ?: return@withContext emptyList()
        val out = ArrayList<Episode>(videos.length())
        for (i in 0 until videos.length()) {
            val v = videos.optJSONObject(i) ?: continue
            val sn = v.optInt("season", -1)
            val en = v.optInt("episode", v.optInt("number", -1))
            if (sn < 0 || en <= 0) continue
            val name = v.optString("name").ifBlank { v.optString("title") }.trim()
                .takeIf { it.isNotBlank() && it != "null" }
            val thumb = v.optString("thumbnail").trim()
                .takeIf { it.startsWith("http", ignoreCase = true) }
            val overview = v.optString("overview").ifBlank { v.optString("description") }.trim()
                .takeIf { it.isNotBlank() && it != "null" }
            val rel = v.optString("firstAired").ifBlank { v.optString("released") }.trim()
                .takeIf { it.isNotBlank() && it != "null" }
                ?.take(10)
            out.add(
                Episode(
                    number = en,
                    id = "S${sn}E${en}",
                    name = name,
                    image = thumb,
                    season = sn,
                    overview = overview,
                    released = rel,
                ),
            )
        }
        val sorted = out.distinctBy { it.season to it.number }
            .sortedWith(compareBy({ if (it.season <= 0) Int.MAX_VALUE else it.season }, { it.number }))
        if (sorted.isNotEmpty()) cinemetaEpsCache[id] = now to sorted
        sorted
    }

    /** Regroups a flat extension episode list (preserving every `ep.id`) using
     *  Cinemeta's real regular-season episode counts. */
    fun regroupFlatEpisodesByCinemetaSeasons(
        rawList: List<Episode>,
        cinemetaEps: List<Episode>,
    ): List<Episode> {
        if (rawList.size < 2 || cinemetaEps.isEmpty()) return rawList
        if (rawList.map { it.season }.distinct().size > 1) return rawList
        val counts = cinemetaEps
            .filter { it.season > 0 }
            .groupingBy { it.season }
            .eachCount()
            .toSortedMap()
        if (counts.size < 2) return rawList
        val pseudoSeasons = counts.map { (sn, cnt) ->
            TmdbSeasonSummary(sn, "Season $sn", cnt, null, null, null)
        }
        return regroupFlatEpisodesByTmdbSeasons(rawList, pseudoSeasons)
    }

    /** Fallback for mega-shows that are flat on both TMDB and Cinemeta: if
     *  episodes carry air dates spanning multiple years, split them cleanly by
     *  broadcast year (Season 1 = first year, Season 2 = next year, ...). */
    fun groupFlatEpisodesByAirYear(rawList: List<Episode>): List<Episode> {
        if (rawList.size < 80) return rawList
        if (rawList.map { it.season }.distinct().size > 1) return rawList
        val years = rawList.mapNotNull { it.released?.take(4)?.toIntOrNull()?.takeIf { y -> y in 1950..2100 } }
            .distinct()
            .sorted()
        if (years.size < 2) return rawList
        val yearToSeason = years.withIndex().associate { (idx, y) -> y to (idx + 1) }
        val lastSeason = years.size
        var lastKnownSeason = 1
        val counters = HashMap<Int, Int>()
        return rawList.sortedBy { it.number }.map { ep ->
            val y = ep.released?.take(4)?.toIntOrNull()?.takeIf { it in 1950..2100 }
            val sn = if (y != null) yearToSeason[y] ?: lastKnownSeason else lastKnownSeason.coerceAtMost(lastSeason)
            lastKnownSeason = sn
            val en = (counters[sn] ?: 0) + 1
            counters[sn] = en
            ep.copy(season = sn, number = en)
        }
    }

    /** Universal Nuvio-style season grouping for extensions that emit a flat
     *  absolute-numbered list (e.g. Doraemon `1..1555` all marked `season = 1`).
     *  Maps each episode's absolute number onto the matching TMDB season slot
     *  while preserving `ep.id` untouched so every episode remains playable. */
    fun regroupFlatEpisodesByTmdbSeasons(
        rawList: List<Episode>,
        tmdbSeasons: List<TmdbSeasonSummary>,
    ): List<Episode> {
        if (rawList.size < 2) return rawList
        if (rawList.map { it.season }.distinct().size > 1) return rawList
        val regular = tmdbSeasons
            .filter { it.seasonNumber > 0 && it.episodeCount > 0 }
            .sortedBy { it.seasonNumber }
        if (regular.size < 2) return rawList
        val maxEpNum = rawList.maxOfOrNull { it.number } ?: return rawList
        if (maxEpNum <= regular.first().episodeCount && rawList.size <= regular.first().episodeCount) {
            return rawList
        }
        data class RangeSlot(val season: Int, val startAbs: Int, val endAbs: Int, val count: Int)
        val slots = ArrayList<RangeSlot>(regular.size)
        var cursor = 1
        for (s in regular) {
            val end = cursor + s.episodeCount - 1
            slots.add(RangeSlot(s.seasonNumber, cursor, end, s.episodeCount))
            cursor = end + 1
        }
        val last = slots.last()
        return rawList.map { ep ->
            val absNum = ep.number
            if (absNum <= 0) return@map ep
            val slot = slots.firstOrNull { absNum in it.startAbs..it.endAbs }
            if (slot != null) {
                val relNum = absNum - slot.startAbs + 1
                ep.copy(season = slot.season, number = relNum)
            } else if (absNum > last.endAbs) {
                val relNum = last.count + (absNum - last.endAbs)
                ep.copy(season = last.season, number = relNum)
            } else {
                ep
            }
        }
    }

    private fun originCountryOf(d: JSONObject): String? {
        d.optJSONArray("origin_country")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optString(i).trim()
                if (c.isNotBlank()) return c
            }
        }
        val pc = d.optJSONArray("production_countries")
        for (i in 0 until (pc?.length() ?: 0)) {
            val c = pc?.optJSONObject(i)?.optString("iso_3166_1")?.trim()
            if (!c.isNullOrBlank()) return c
        }
        return null
    }
}
