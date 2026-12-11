package com.hikari.app.player

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.ConcurrentHashMap

/**
 * Playback-side handling for media a WebView captured.
 *
 * A browser sends a pile of "client hint"/fetch-metadata headers
 * (`sec-ch-ua`, `sec-ch-ua-platform`, `sec-fetch-*`, `Accept`, …) that
 * describe the BROWSER, not the media. Forwarding them onto an OkHttp
 * request is worse than sending nothing: anti-hotlink / bot checks compare
 * them with the User-Agent, and a Windows UA carrying Android client hints
 * (or the reverse) is exactly the "403 with every header variant" class we
 * kept seeing on signed file hosts.
 *
 * The reference client forwards only what the stream actually needs:
 * User-Agent, Referer, Origin, Cookie, Authorization and `x-*` headers
 * (excluding `x-requested-with`). Everything else is dropped here.
 */
object CapturedHeaders {

    private val DROP = setOf(
        "accept", "accept-encoding", "accept-language", "cache-control", "pragma",
        "connection", "keep-alive", "dnt", "upgrade-insecure-requests", "save-data",
        "te", "trailer", "transfer-encoding", "proxy-connection", "expect",
    )

    fun forPlayback(h: Map<String, String>): Map<String, String> {
        val out = LinkedHashMap<String, String>(h.size)
        for ((rawKey, value) in h) {
            if (value.isBlank()) continue
            if (!isStreamHeader(rawKey)) continue
            out[rawKey] = value
        }
        return out
    }

    /** True for a header the player may carry over from a capture at all. */
    fun isStreamHeader(name: String): Boolean {
        val k = name.trim().lowercase()
        if (k in DROP || k.startsWith("sec-ch-") || k.startsWith("sec-fetch-")) return false
        if (k == "x-requested-with") return false
        if (k.startsWith("x-")) return true
        return k == "user-agent" || k == "referer" || k == "origin" ||
            k == "cookie" || k == "authorization" || k == "range"
    }
}

/**
 * Session cookies for playback. A signed file host may answer a redirect hop
 * with `Set-Cookie` and then require it on the following request; OkHttp's
 * data source keeps no jar, so those cookies were being lost. Mirrors the
 * reference client: an in-memory store, merged with (never replacing) the
 * Cookie header the capture carried.
 */
class SessionCookieInterceptor : Interceptor {

    private val store = ConcurrentHashMap<String, String>()

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        val host = request.url.host.lowercase()
        val saved = store[host]
        if (!saved.isNullOrBlank()) {
            val existing = request.header("Cookie").orEmpty()
            val existingNames = existing.split(';')
                .map { it.substringBefore('=').trim() }
                .filter { it.isNotBlank() }
                .toSet()
            val extra = saved.split(';')
                .map { it.trim() }
                .filter { it.isNotBlank() && it.substringBefore('=').trim() !in existingNames }
                .joinToString("; ")
            if (extra.isNotBlank()) {
                request = request.newBuilder()
                    .header("Cookie", listOfNotNull(existing.takeIf { it.isNotBlank() }, extra).joinToString("; "))
                    .build()
            }
        }
        val response = chain.proceed(request)
        val setCookies = response.headers("Set-Cookie")
        if (setCookies.isNotEmpty()) {
            val merged = LinkedHashMap<String, String>()
            saved?.split(';')?.forEach { part ->
                val t = part.trim()
                if (t.contains('=')) merged[t.substringBefore('=').trim()] = t.substringAfter('=').trim()
            }
            for (raw in setCookies) {
                val pair = raw.substringBefore(';').trim()
                if (!pair.contains('=')) continue
                val name = pair.substringBefore('=').trim()
                val value = pair.substringAfter('=').trim()
                if (name.isNotBlank()) merged[name] = value
            }
            if (merged.isNotEmpty()) {
                if (store.size > 300) store.keys.take(store.size - 300).forEach { store.remove(it) }
                store[host] = merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
            }
        }
        return response
    }
}
