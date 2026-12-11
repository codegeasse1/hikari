package com.hikari.app.net

import java.util.concurrent.ConcurrentHashMap

/**
 * Header-profile ladder for refused file hosts.
 *
 * Some file hosts refuse a media request with 401/403/405/407/410/428/451
 * (or hide the refusal behind 400/404/406/418/5xx, or answer a media link
 * with a web page) when the request does not look like the client they
 * expect: a browser (Origin + fetch metadata), the site root as Referer,
 * the file host's own root as Referer, no Referer at all, a media-player
 * UA, VLC, or the host's own web player. This object hands out those
 * variants one at a time, remembers the step that unlocked each host, and
 * tries the remembered step first next time.
 */
object HeaderLadder {

    /** HTTP codes worth retrying with different headers. */
    val ACCESS_CODES = setOf(401, 403, 405, 407, 410, 428, 451)

    /** Codes that sometimes also mean "wrong headers" on file hosts. */
    val HINT_CODES = setOf(400, 404, 406, 418, 500, 502, 503)

    enum class Step(val label: String) {
        BROWSER("Retrying like a browser"),
        SITE_REFERER("Retrying with the site as referer"),
        SELF_REFERER("Retrying with the host as referer"),
        NO_REFERER("Retrying without referer"),
        PLAYER_UA("Retrying as a media player"),
        VLC_UA("Retrying as VLC"),
        SELF_BROWSER("Retrying like the host's own web player"),
    }

    const val BROWSER_UA = Http.UA
    const val PLAYER_UA = "ExoPlayerLib/1.7.1"
    const val VLC_UA = "VLC/3.6.4 LibVLC/3.6.4"

    private val FETCH_HEADERS = mapOf(
        "Accept" to "*/*",
        "Accept-Language" to "en-US,en;q=0.9",
        "Sec-Fetch-Dest" to "empty",
        "Sec-Fetch-Mode" to "cors",
    )

    private val siteFor = ConcurrentHashMap<String, String>()
    private val tried = ConcurrentHashMap<String, MutableSet<Step>>()
    private val learnedHosts = ConcurrentHashMap<String, Step>()

    @Volatile
    private var store: android.content.SharedPreferences? = null

    fun attach(context: android.content.Context) {
        val prefs = context.applicationContext.getSharedPreferences("header_ladder", android.content.Context.MODE_PRIVATE)
        store = prefs
        prefs.all.forEach { (host, v) ->
            runCatching { Step.valueOf(v.toString()) }.getOrNull()?.let { learnedHosts[host] = it }
        }
    }

    fun learn(url: String, step: Step) {
        val host = hostOf(url) ?: return
        if (learnedHosts.put(host, step) != step) runCatching {
            store?.edit()?.putString(host, step.name)?.apply()
        }
    }

    fun learned(url: String): Step? = hostOf(url)?.let { learnedHosts[it] }

    fun forgetLearned() {
        learnedHosts.clear()
        runCatching { store?.edit()?.clear()?.apply() }
    }

    fun hostOf(url: String?): String? =
        url?.substringAfter("://", "")?.substringBefore('/')?.substringBefore('?')
            ?.substringAfterLast('@')?.lowercase()?.takeIf { it.isNotBlank() }

    fun hint(url: String, siteUrl: String?) {
        if (!siteUrl.isNullOrBlank()) siteFor[url] = siteUrl
    }

    fun reset(url: String) {
        tried.remove(url)
    }

    fun appliesTo(url: String?): Boolean {
        val u = url?.lowercase() ?: return false
        if (!u.startsWith("http://") && !u.startsWith("https://")) return false
        val hp = hostOf(u) ?: return false
        val h = if (hp.startsWith("[")) hp.substringBefore(']') + "]" else hp.substringBefore(':')
        return h != "127.0.0.1" && h != "localhost" && h != "[::1]"
    }

    fun ordered(url: String): List<Step> {
        val first = learned(url) ?: return Step.entries
        return listOf(first) + Step.entries.filter { it != first }
    }

    fun next(url: String, headers: Map<String, String>, siteUrl: String? = null): Pair<Step, Map<String, String>>? {
        if (!appliesTo(url)) return null
        val done = tried.getOrPut(url) { mutableSetOf() }
        synchronized(done) {
            for (step in ordered(url)) {
                if (step in done) continue
                val v = variant(url, headers, step, siteUrl ?: siteFor[url]) ?: continue
                if (v == headers) continue
                done += step
                return step to v
            }
        }
        return null
    }

    fun variant(url: String, headers: Map<String, String>, step: Step, siteUrl: String?): Map<String, String>? {
        val referer = headers.entries.firstOrNull { it.key.equals("Referer", true) }?.value?.takeIf { it.isNotBlank() }
        val origin = headers.entries.firstOrNull { it.key.equals("Origin", true) }?.value?.takeIf { it.isNotBlank() }
        return when (step) {
            Step.BROWSER -> {
                val o = origin ?: originOf(referer) ?: originOf(siteUrl) ?: originOf(url)
                val out = LinkedHashMap(headers)
                out.putIfAbsent("User-Agent", BROWSER_UA)
                if (o != null) {
                    out["Origin"] = o
                    out["Sec-Fetch-Site"] = siteRelation(o, url)
                }
                FETCH_HEADERS.forEach { (k, v) -> out.putIfAbsent(k, v) }
                out
            }
            Step.SITE_REFERER -> {
                val site = originOf(siteUrl) ?: return null
                if (originOf(referer) == site) return null
                val out = LinkedHashMap(headers)
                out["Referer"] = site + "/"
                out["Origin"] = site
                FETCH_HEADERS.forEach { (k, v) -> out.putIfAbsent(k, v) }
                out
            }
            Step.SELF_REFERER -> {
                val self = originOf(url) ?: return null
                if (originOf(referer) == self) return null
                val out = LinkedHashMap(headers)
                out["Referer"] = self + "/"
                out["Origin"] = self
                FETCH_HEADERS.forEach { (k, v) -> out.putIfAbsent(k, v) }
                out["Sec-Fetch-Site"] = "same-origin"
                out
            }
            Step.NO_REFERER -> {
                if (referer == null && origin == null) return null
                LinkedHashMap(headers).apply {
                    entries.removeAll { it.key.equals("Referer", true) || it.key.equals("Origin", true) }
                }
            }
            Step.PLAYER_UA -> {
                val out = LinkedHashMap(headers)
                out.entries.removeAll { it.key.startsWith("Sec-Fetch", true) }
                out["User-Agent"] = PLAYER_UA
                out
            }
            Step.VLC_UA -> {
                val out = LinkedHashMap(headers)
                out.entries.removeAll { it.key.startsWith("Sec-Fetch", true) }
                out["User-Agent"] = VLC_UA
                out
            }
            Step.SELF_BROWSER -> {
                val self = originOf(url) ?: return null
                val out = LinkedHashMap(headers)
                out["User-Agent"] = BROWSER_UA
                out["Referer"] = self + "/"
                out["Origin"] = self
                FETCH_HEADERS.forEach { (k, v) -> out.putIfAbsent(k, v) }
                out["Sec-Fetch-Site"] = "same-origin"
                out
            }
        }
    }

    internal fun originOf(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val u = java.net.URI(url)
            val scheme = u.scheme?.lowercase()?.takeIf { it == "http" || it == "https" } ?: return null
            val host = u.host?.takeIf { it.isNotBlank() } ?: return null
            val port = if (u.port > 0) ":" + u.port else ""
            scheme + "://" + host + port
        }.getOrNull()
    }

    private fun siteRelation(origin: String, url: String): String {
        val a = originOf(origin)?.substringAfter("://")?.substringBefore(':') ?: return "cross-site"
        val b = originOf(url)?.substringAfter("://")?.substringBefore(':') ?: return "cross-site"
        fun base(h: String) = h.split('.').takeLast(2).joinToString(".")
        return when {
            a == b -> "same-origin"
            base(a) == base(b) -> "same-site"
            else -> "cross-site"
        }
    }
}
