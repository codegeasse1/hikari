package com.hikari.app.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.hikari.app.data.AppStore
import com.hikari.app.data.Logs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Scheduled self-update for the Hikari APK.
 *
 * Runs at most once a day on launch, honours the Wi-Fi-only rule, checks the
 * GitHub release, downloads the matching APK and hands it to the system
 * installer. The in-app Update dialog remains the manual path; this is the
 * "leave it on and it stays current" path.
 */
object AppAutoUpdate {

    private const val TAG = "AppAutoUpdate"
    private const val INTERVAL_MS = 24L * 60 * 60 * 1000

    suspend fun runIfDue(context: Context, store: AppStore): Boolean =
        withContext(Dispatchers.IO) {
            val enabled = runCatching { store.appAutoUpdate() }.getOrDefault(false)
            if (!enabled) return@withContext false
            val now = System.currentTimeMillis()
            val last = runCatching { store.appAutoUpdateAt() }.getOrDefault(0L)
            if (last > 0L && now - last < INTERVAL_MS) return@withContext false
            val wifiOnly = runCatching { store.appAutoUpdateWifiOnly() }.getOrDefault(true)
            if (wifiOnly && !isUnmeteredWifi(context)) return@withContext false

            val status = runCatching { Updater.checkForUpdate() }.getOrNull()
            runCatching { store.setAppAutoUpdateAt(now) }
            if (status == null || !status.available) return@withContext false
            Logs.log(TAG, "downloading v${status.latestVersion} (on v${status.currentVersion})")
            val apk = Updater.download(context, onProgress = { _, _ -> }, url = status.apkUrl)
                .getOrNull() ?: return@withContext false
            if (!Updater.canInstall(context)) {
                // The user must grant "Install unknown apps" once. Open that
                // screen now; the next run installs without it.
                Logs.log(TAG, "install permission missing — opening the grant screen")
                runCatching { Updater.openInstallSettings(context) }
                return@withContext false
            }
            val opened = runCatching { Updater.install(context, apk) }.getOrDefault(false)
            Logs.log(TAG, if (opened) "installer opened" else "installer could not open")
            opened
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
