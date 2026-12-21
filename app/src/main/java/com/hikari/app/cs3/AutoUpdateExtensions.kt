package com.hikari.app.cs3

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.hikari.app.HikariApp
import com.hikari.app.data.AppStore

/**
 * The master gate every silent extension updater asks before touching the
 * network.
 *
 * Hikari has silently refreshed CloudStream and Nuvio extensions on launch for
 * a long time. That behaviour is kept, but it (and the new Aniyomi updater) is
 * now controlled by Settings → Sources & Extensions → Auto-update extensions,
 * with an optional Wi-Fi-only rule. Turning the switch off stops all of them;
 * manual Update buttons are unaffected.
 */
object AutoUpdateExtensions {

    /** True when silent updates are allowed right now (switch on, and on an
     *  unmetered Wi-Fi network when the Wi-Fi-only rule is set). */
    suspend fun allowed(app: HikariApp, store: AppStore): Boolean {
        val enabled = runCatching { store.autoUpdateExtensions() }.getOrDefault(false)
        if (!enabled) return false
        val wifiOnly = runCatching { store.autoUpdateWifiOnly() }.getOrDefault(false)
        if (wifiOnly) return isUnmeteredWifi(app)
        return true
    }

    private fun isUnmeteredWifi(context: Context): Boolean = runCatching {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }.getOrDefault(false)
}
