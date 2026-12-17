package com.hikari.app.universal

import com.hikari.app.net.Http

/** User-agent bridge for the disguised-HLS interceptor: the app has no
 *  per-host solved-user-agent store, so requests fall back to the app UA. */
internal object UniversalCookieJar {
    fun getUserAgentForHost(url: String?): String? = null
    fun getEffectiveUserAgent(url: String?): String = Http.UA
}
