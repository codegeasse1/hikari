package eu.kanade.tachiyomi.network

/**
 * Host copy of Aniyomi's network preferences, handed to old extensions that
 * were built against upstream's two-argument `NetworkHelper(Context,
 * NetworkPreferences)` (see [NetworkHelper]'s secondary constructor).
 *
 * Only the surface old extensions actually read is kept: whether verbose
 * HTTP logging is on. Hikari logs through its own [com.hikari.app.data.Logs],
 * so this stays off.
 */
class NetworkPreferences {

    fun verboseLogging(): Boolean = false
}
