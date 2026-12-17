package com.hikari.app.music

import com.hikari.app.data.Logs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Method
import java.lang.reflect.Modifier
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.Continuation
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.jvm.functions.Function1

/**
 * Reflective adapter over InnerTubeX (com.metrolist.innertubex 0.4.1), the
 * extractor VxMusic uses first. The published artifact is built with a newer
 * Kotlin metadata version than this app, so its public API is called
 * reflectively; every failure returns null and the direct-client /
 * NewPipe racers remain the fallback. Logic ported from VxMusic's
 * InnerTubeXStreamExtractor (same runtime construction, hints and
 * per-video failed-profile cooldown), minus auth (Hikari is login-free)
 * and minus HLS (Hikari's music data source is progressive-only).
 */
object InnerTubeXExtractor {
    private const val TAG = "HikariMusicX"

    data class XStream(
        val url: String,
        val ua: String,
        val codec: String,
        val bitrateKbps: Int,
        val profile: String,
    )

    private val failedProfilesUntil = ConcurrentHashMap<String, Long>()
    private var runtimeFailed = false

    private class RuntimeStack(val innerTube: Any, val extractor: Any)

    @Volatile
    private var runtime: RuntimeStack? = null

    private fun runtime(): RuntimeStack? {
        runtime?.let { return it }
        if (runtimeFailed) return null
        return synchronized(this) {
            runtime?.let { return it }
            val created = runCatching { createRuntime() }
                .onFailure {
                    runtimeFailed = true
                    Logs.log(TAG, "InnerTubeX unavailable, legacy resolver remains fallback: " + it.message)
                }
                .getOrNull()
            runtime = created
            created
        }
    }

    /** Blocking (call from a background thread): resolves [videoId] or null. */
    fun resolveBlocking(videoId: String, visitorData: String?): XStream? =
        runBlocking(Dispatchers.IO) { resolve(videoId, visitorData) }

    private suspend fun resolve(videoId: String, visitorData: String?): XStream? = withContext(Dispatchers.IO) {
        val stack = runtime() ?: run {
            Logs.log(TAG, "innertubex runtime unavailable for $videoId")
            return@withContext null
        }
        try {
            setProperty(stack.innerTube, "VisitorData", visitorData)
            setProperty(stack.innerTube, "Cookie", null)
            setProperty(stack.innerTube, "UseLoginForBrowse", false)

            val hints = newInstance("com.metrolist.innertubex.extraction.ContentHints")
            val withCapabilities = hints.javaClass.methods.firstOrNull {
                it.name == "withStreamCapabilities" && it.parameterCount == 3
            } ?: run {
                Logs.log(TAG, "innertubex withStreamCapabilities missing")
                return@withContext null
            }
            // Progressive HTTP only: SABR/segmented transports stay out.
            val constrainedHints = withCapabilities.invoke(hints, true, false, false)
            val audioQuality = enumValue("com.metrolist.innertubex.extraction.AudioQuality", "HIGH")
            val now = System.currentTimeMillis()
            failedProfilesUntil.entries.removeIf { it.value <= now }
            val excludedProfiles = failedProfilesUntil
                .filter { (key, expiry) -> key.startsWith("$videoId|") && expiry > now }
                .mapTo(mutableSetOf()) { it.key.substringAfterLast('|') }
            val extractMethod = stack.extractor.javaClass.methods.firstOrNull {
                it.name == "extract" && it.parameterCount == 6
            } ?: run {
                Logs.log(TAG, "innertubex extract method missing")
                return@withContext null
            }
            Logs.log(TAG, "innertubex extract start for $videoId excludedProfiles=${excludedProfiles.size}")
            val extracted = withTimeout(12_000L) {
                invokeSuspend(
                    receiver = stack.extractor,
                    method = extractMethod,
                    arguments = arrayOf(
                        videoId,
                        constrainedHints,
                        excludedProfiles,
                        audioQuality,
                        UUID.randomUUID().toString().replace("-", ""),
                    ),
                )
            } ?: run {
                Logs.log(TAG, "innertubex extract returned null for $videoId")
                return@withContext null
            }
            extracted.toXStream(videoId)
        } catch (e: TimeoutCancellationException) {
            // The library suspend call never resumed (cipher/QuickJS mismatch
            // can strand it forever); fail this race entry instead of hanging
            // a Dispatchers.IO thread for every song.
            Logs.log(TAG, "innertubex extract timeout for $videoId (12s)")
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (error: LinkageError) {
            logDiagnostics(videoId, error)
            Logs.log(TAG, "InnerTubeX extraction unavailable for " + videoId.take(32) + " (" + error.javaClass.simpleName + ")")
            null
        } catch (error: Exception) {
            logDiagnostics(videoId, error)
            Logs.log(TAG, "InnerTubeX extraction failed for " + videoId.take(32) + " (" + error.javaClass.simpleName + ")")
            null
        }
    }

    /** A rejected candidate must not win the next resolution again (VxMusic). */
    fun reportFailure(videoId: String, profile: String?) {
        val p = profile?.removePrefix("INNERTUBEX:")?.takeIf { it.isNotBlank() } ?: return
        failedProfilesUntil["$videoId|$p"] = System.currentTimeMillis() + 60_000L
    }

    private fun Any.toXStream(videoId: String): XStream? {
        val url = readString(this, "getAudioUrl").orEmpty()
        if (url.isBlank() || url.startsWith("sabr:", ignoreCase = true)) return null
        val mime = readString(this, "getMimeType")?.substringBefore(';')?.trim().orEmpty()
        val isHls = mime.equals("application/x-mpegurl", true) ||
            url.substringBefore('?').endsWith(".m3u8", true)
        if (isHls) {
            Logs.log(TAG, "innertubex candidate filtered: HLS mime=$mime")
            return null
        }
        if (!mime.startsWith("audio/", true)) {
            Logs.log(TAG, "innertubex candidate filtered: non-audio mime=$mime")
            return null
        }
        if (mime.lowercase() !in setOf("audio/webm", "audio/mp4", "audio/m4a", "audio/ogg", "audio/mpeg")) {
            Logs.log(TAG, "innertubex candidate filtered: unsupported mime=$mime")
            return null
        }
        if (!url.startsWith("https://", true)) {
            Logs.log(TAG, "innertubex candidate filtered: non-https url")
            return null
        }

        val rawHeaders = (readValue(this, "getHeaders") as? Map<*, *>)
            ?.mapNotNull { (name, value) ->
                val key = name as? String
                val headerValue = value as? String
                if (key.isNullOrBlank() || headerValue.isNullOrBlank()) null else key to headerValue
            }
            ?.toMap()
            .orEmpty()
        val clientName = readString(this, "getClientName").orEmpty()
        val profileId = readString(this, "getProfileId").orEmpty()
        val ua = rawHeaders.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
            ?: diagnosticUserAgent(readValue(this, "getStreamDiagnostics"), clientName, profileId)
            ?: ""
        val profile = profileId.ifBlank { clientName.ifBlank { "INNERTUBEX" } }
        return XStream(
            url = url,
            ua = ua,
            codec = readString(this, "getCodecs").orEmpty(),
            bitrateKbps = ((readInt(this, "getBitrate") ?: 0) + 500) / 1000,
            profile = profile,
        )
    }

    private fun createRuntime(): RuntimeStack {
        val httpClient = createKtorHttpClient()
        val repository = companionCall(
            "com.metrolist.innertubex.cipher.PlayerConfigRepository",
            "disabled",
        )
        val configStore = constructWithDefaults(
            "com.metrolist.innertubex.cipher.RemotePlayerConfigStore",
            arrayOf(httpClient, repository),
            defaultMask = 4,
        )
        val innerTube = constructWithDefaults(
            "com.metrolist.innertubex.InnerTube",
            arrayOf(httpClient),
            defaultMask = 6,
        )
        val cipher = constructWithDefaults(
            "com.metrolist.innertubex.cipher.YouTubeCipherService",
            arrayOf(httpClient, configStore),
            defaultMask = 4,
        )
        val parser = constructWithDefaults(
            "com.metrolist.innertubex.extraction.YtConfigParserImpl",
            arrayOf(httpClient, innerTube, configStore),
            defaultMask = 8,
        )
        val extractor = constructWithDefaults(
            "com.metrolist.innertubex.extraction.InnerTubeExtractor",
            arrayOf(parser, cipher, innerTube),
            defaultMask = 120,
        )
        return RuntimeStack(innerTube, extractor)
    }

    private fun createKtorHttpClient(): Any {
        val candidates = listOf("io.ktor.client.HttpClientJvmKt", "io.ktor.client.HttpClientKt")
        for (className in candidates) {
            val method = runCatching {
                Class.forName(className).methods.firstOrNull {
                    it.name == "HttpClient" && Modifier.isStatic(it.modifiers) &&
                        (it.parameterCount == 0 ||
                            (it.parameterCount == 1 && Function1::class.java.isAssignableFrom(it.parameterTypes[0])))
                }
            }.getOrNull() ?: continue
            return if (method.parameterCount == 0) {
                method.invoke(null)
            } else {
                method.invoke(null, { _: Any? -> Unit })
            }
        }
        error("Ktor JVM HttpClient factory was not found")
    }

    private suspend fun invokeSuspend(
        receiver: Any,
        method: Method,
        arguments: Array<Any?>,
    ): Any? = suspendCancellableCoroutine { continuation ->
        val completion = object : Continuation<Any?> {
            override val context: CoroutineContext = continuation.context

            override fun resumeWith(result: Result<Any?>) {
                if (result.isSuccess) {
                    val value = result.getOrNull()
                    if (value !== COROUTINE_SUSPENDED && continuation.isActive) continuation.resume(value)
                } else {
                    val error = result.exceptionOrNull() ?: return
                    if (continuation.isActive) continuation.resumeWithException(error)
                }
            }
        }
        try {
            val result = method.invoke(receiver, *(arguments + completion))
            if (result !== COROUTINE_SUSPENDED && continuation.isActive) continuation.resume(result)
        } catch (error: InvocationTargetException) {
            if (continuation.isActive) continuation.resumeWithException(error.targetException)
        } catch (error: Throwable) {
            if (continuation.isActive) continuation.resumeWithException(error)
        }
    }

    private fun companionCall(className: String, methodName: String): Any {
        val companion = Class.forName("$className\$Companion").getField("INSTANCE").get(null)
        return companion.javaClass.getMethod(methodName).invoke(companion)
    }

    private fun constructWithDefaults(
        className: String,
        required: Array<Any?>,
        defaultMask: Int,
    ): Any {
        val type = Class.forName(className)
        val constructor = type.declaredConstructors.firstOrNull { candidate ->
            candidate.parameterCount >= required.size + 2 &&
                candidate.parameterTypes[candidate.parameterCount - 2] == Int::class.javaPrimitiveType &&
                candidate.parameterTypes.last().name == "kotlin.jvm.internal.DefaultConstructorMarker" &&
                required.withIndex().all { (index, value) ->
                    value == null || candidate.parameterTypes[index].isAssignableFrom(value.javaClass)
                }
        } ?: error("No compatible constructor for $className")
        constructor.isAccessible = true
        val originalParameterCount = constructor.parameterCount - 2
        val arguments = arrayOfNulls<Any?>(constructor.parameterCount)
        required.copyInto(arguments)
        arguments[originalParameterCount] = defaultMask
        return constructor.newInstance(*arguments)
    }

    private fun setProperty(instance: Any, suffix: String, value: Any?) {
        instance.javaClass.methods.firstOrNull {
            it.name == "set$suffix" && it.parameterCount == 1
        }?.invoke(instance, value)
    }

    private fun newInstance(className: String): Any =
        Class.forName(className).getDeclaredConstructor().newInstance()

    private fun enumValue(className: String, name: String): Any =
        (Class.forName(className).enumConstants as Array<*>).first { (it as Enum<*>).name == name }!!

    private fun readValue(instance: Any, getter: String): Any? =
        instance.javaClass.methods.firstOrNull { it.name == getter && it.parameterCount == 0 }?.invoke(instance)

    private fun readString(instance: Any, getter: String): String? = readValue(instance, getter) as? String

    private fun readInt(instance: Any, getter: String): Int? = (readValue(instance, getter) as? Number)?.toInt()

    private fun diagnosticUserAgent(diagnostics: Any?, clientName: String, profileId: String): String? {
        val attempts = readValue(diagnostics ?: return null, "getAttempts") as? Iterable<*> ?: return null
        val match = attempts.firstOrNull { attempt ->
            attempt != null &&
                (readString(attempt, "getClientName") == clientName || clientName.isBlank()) &&
                (readString(attempt, "getProfileId") == profileId || profileId.isBlank())
        } ?: return null
        return readString(match, "getUserAgent")?.takeIf { it.isNotBlank() }
    }

    private fun logDiagnostics(videoId: String, error: Throwable) {
        val diagnostics = runCatching { readValue(error, "getDiagnostics") }.getOrNull() ?: return
        val attempts = readValue(diagnostics, "getAttempts") as? Iterable<*> ?: return
        attempts.forEach { attempt ->
            if (attempt == null) return@forEach
            Logs.log(
                TAG,
                "stage=extract videoId=" + videoId.take(32) +
                    " client=" + readString(attempt, "getClientName").orEmpty() +
                    " profile=" + readString(attempt, "getProfileId").orEmpty() +
                    " outcome=" + readString(attempt, "getOutcome").orEmpty(),
            )
        }
    }

}
