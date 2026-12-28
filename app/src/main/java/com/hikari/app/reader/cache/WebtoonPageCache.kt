package com.hikari.app.reader.cache

import android.graphics.BitmapFactory
import com.hikari.app.reader.source.MangaSource
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object WebtoonPageCache {

    const val TALL_RATIO = 3f

    fun isTallPage(width: Int, height: Int): Boolean =
        if (width <= 0 || height <= 0) true
        else height.toFloat() > width.toFloat() * TALL_RATIO

    private class InFlightEntry(
        val deferred: CompletableDeferred<File>,
        val job: kotlinx.coroutines.Job,
        val startedAtMs: Long,
    )

    private val inFlight = ConcurrentHashMap<String, InFlightEntry>()
    private val dims = ConcurrentHashMap<String, Pair<Int, Int>>()
    private val animated = ConcurrentHashMap<String, Boolean>()

    // Downloads run in this shared scope so no single caller's cancellation (e.g. a page item
    // scrolling off-screen mid-download) can kill a fetch that other callers are awaiting.
    private val downloadScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private const val STUCK_INFLIGHT_MS = 45_000L

    /** Cancels and clears in-flight downloads that may be wedged on half-open
     *  sockets after the app returns from background (so fresh retries start cleanly). */
    fun cancelStuckInFlight(maxAgeMs: Long = 0L) {
        val now = android.os.SystemClock.elapsedRealtime()
        val it = inFlight.entries.iterator()
        var cleared = 0
        while (it.hasNext()) {
            val e = it.next()
            if (maxAgeMs <= 0L || now - e.value.startedAtMs >= maxAgeMs) {
                if (inFlight.remove(e.key, e.value)) {
                    e.value.job.cancel()
                    e.value.deferred.completeExceptionally(IOException("Download reset after resume"))
                    cleared++
                }
            }
        }
        if (cleared > 0) {
            com.hikari.app.data.Logs.log("Manga", "reset $cleared stuck in-flight page download(s)")
        }
    }

    private const val MAX_CACHE_BYTES = 400L * 1024 * 1024
    private const val EVICT_EVERY_N_WRITES = 25
    private val writesSinceEvict = AtomicInteger(0)

    fun keyFor(imageUrl: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(imageUrl.toByteArray())
            .take(8)
            .joinToString("") { String.format("%02x", it) }
        return digest
    }

    fun targetFile(key: String, dir: File): File = File(dir, "$key.img")

    fun cachedSize(imageUrl: String): Pair<Int, Int>? = dims[keyFor(imageUrl)]

    /** Deletes any cached bytes/metadata for [imageUrl] (e.g. corrupt payload or retry). */
    fun invalidate(imageUrl: String, dir: File) {
        val key = keyFor(imageUrl)
        dims.remove(key)
        animated.remove(key)
        runCatching { targetFile(key, dir).delete() }
        runCatching { File(dir, "$key.tmp").delete() }
    }

    private fun hasValidImageMagic(file: File): Boolean {
        return try {
            java.io.FileInputStream(file).use { fis ->
                val b = ByteArray(16)
                val n = fis.read(b)
                if (n < 4) return false
                val b0 = b[0].toInt() and 0xFF
                val b1 = b[1].toInt() and 0xFF
                val b2 = b[2].toInt() and 0xFF
                val b3 = b[3].toInt() and 0xFF
                // JPEG: FF D8 FF
                if (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF) return true
                // PNG: 89 50 4E 47
                if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) return true
                // GIF: GIF8
                if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) return true
                // BMP: BM
                if (b0 == 0x42 && b1 == 0x4D) return true
                // JXL bare codestream: FF 0A
                if (b0 == 0xFF && b1 == 0x0A) return true
                // WEBP: RIFF....WEBP
                if (n >= 12 &&
                    b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
                    (b[8].toInt() and 0xFF) == 0x57 && (b[9].toInt() and 0xFF) == 0x45 &&
                    (b[10].toInt() and 0xFF) == 0x42 && (b[11].toInt() and 0xFF) == 0x50
                ) return true
                // ISO BMFF (AVIF / HEIF / JXL container): ....ftyp
                if (n >= 12 &&
                    (b[4].toInt() and 0xFF) == 0x66 && (b[5].toInt() and 0xFF) == 0x74 &&
                    (b[6].toInt() and 0xFF) == 0x79 && (b[7].toInt() and 0xFF) == 0x70
                ) {
                    val brand = String(b, 8, 4, Charsets.US_ASCII).lowercase()
                    if (brand in setOf("avif", "avis", "heic", "heix", "hevc", "heim", "mif1", "msf1", "jxl ")) {
                        return true
                    }
                }
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun isValidImageFile(file: File, key: String? = null): Boolean {
        if (!file.isFile || file.length() < 16L) return false
        if (!hasValidImageMagic(file)) return false
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, opts)
            val ok = opts.outWidth >= 8 && opts.outHeight >= 8
            if (ok && key != null) dims[key] = Pair(opts.outWidth, opts.outHeight)
            ok
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun fileFor(
        desc: MangaSource.PageDescriptor,
        source: MangaSource,
        dir: File,
        forceRefresh: Boolean = false,
    ): File {
        val key = keyFor(desc.imageUrl)
        val target = targetFile(key, dir)
        if (forceRefresh) {
            invalidate(desc.imageUrl, dir)
        } else if (target.exists()) {
            // Fast RAM hit when already validated in this session (avoids redundant disk decode).
            if (dims.containsKey(key) && target.isFile && target.length() >= 16L) return target
            if (isValidImageFile(target, key)) return target
            // Never return a previously saved HTML/403/blank/corrupt payload as a valid image.
            invalidate(desc.imageUrl, dir)
        }

        val existing = inFlight[key]
        if (existing != null) {
            val age = android.os.SystemClock.elapsedRealtime() - existing.startedAtMs
            if (age < STUCK_INFLIGHT_MS && existing.job.isActive) {
                return existing.deferred.await()
            }
            if (inFlight.remove(key, existing)) {
                existing.job.cancel()
                existing.deferred.completeExceptionally(IOException("Stale download timed out"))
            }
        }

        val deferred = CompletableDeferred<File>()
        val startedAt = android.os.SystemClock.elapsedRealtime()
        lateinit var entry: InFlightEntry
        val job = downloadScope.launch(start = kotlinx.coroutines.CoroutineStart.LAZY) {
            try {
                val downloaded = kotlinx.coroutines.withTimeout(STUCK_INFLIGHT_MS) {
                    withContext(Dispatchers.IO) {
                        dir.mkdirs()
                        val tmp = File(dir, "$key.tmp")
                        tmp.delete()
                        var lastErr: Throwable? = null
                        for (attempt in 0 until 2) {
                            try {
                                source.downloadPageImage(desc, tmp)
                                lastErr = null
                                break
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (e: Throwable) {
                                lastErr = e
                                tmp.delete()
                                if (attempt == 0) kotlinx.coroutines.delay(180L)
                            }
                        }
                        if (lastErr != null) throw lastErr
                        if (!hasValidImageMagic(tmp)) {
                            tmp.delete()
                            throw IOException("Non-image payload (HTML/blocked/blank) for ${desc.imageUrl.take(80)}")
                        }
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeFile(tmp.absolutePath, opts)
                        if (opts.outWidth < 8 || opts.outHeight < 8) {
                            tmp.delete()
                            throw IOException("Blank or corrupt image payload for ${desc.imageUrl.take(80)}")
                        }
                        dims[key] = Pair(opts.outWidth, opts.outHeight)
                        if (!tmp.renameTo(target)) {
                            tmp.copyTo(target, overwrite = true)
                            tmp.delete()
                        }
                        target
                    }
                }
                maybeEvict(dir)
                deferred.complete(downloaded)
            } catch (e: Throwable) {
                deferred.completeExceptionally(
                    if (e is CancellationException) IOException("Download cancelled") else e,
                )
            } finally {
                inFlight.remove(key, entry)
            }
        }
        entry = InFlightEntry(deferred, job, startedAt)
        val winner = inFlight.putIfAbsent(key, entry)
        if (winner != null) {
            job.cancel()
            return winner.deferred.await()
        }
        job.start()
        return deferred.await()
    }

    /** Cheap intrinsic pixel size of a page's image file (bounds-only decode, cached). */
    suspend fun dimensions(desc: MangaSource.PageDescriptor, dir: File): Pair<Int, Int>? {
        val key = keyFor(desc.imageUrl)
        dims[key]?.let { return it }
        val f = targetFile(key, dir)
        if (!f.exists() || f.length() == 0L) return null
        return withContext(Dispatchers.IO) {
            if (!hasValidImageMagic(f)) {
                invalidate(desc.imageUrl, dir)
                return@withContext null
            }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            val d = if (opts.outWidth >= 8 && opts.outHeight >= 8) {
                Pair(opts.outWidth, opts.outHeight)
            } else {
                invalidate(desc.imageUrl, dir)
                null
            }
            if (d != null) dims[key] = d
            d
        }
    }

    suspend fun meta(desc: MangaSource.PageDescriptor, dir: File): PageMeta? {
        val key = keyFor(desc.imageUrl)
        dims[key]?.let { d ->
            val anim = animated[key] ?: withContext(Dispatchers.IO) {
                val f = targetFile(key, dir)
                if (f.exists() && f.length() > 0) isAnimatedFile(f).also { animated[key] = it } else false
            }
            return PageMeta(d.first, d.second, anim, isTallPage(d.first, d.second))
        }
        val f = targetFile(key, dir)
        if (!f.exists() || f.length() == 0L) return null
        return withContext(Dispatchers.IO) {
            if (!hasValidImageMagic(f)) {
                invalidate(desc.imageUrl, dir)
                return@withContext null
            }
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, opts)
            val d = if (opts.outWidth >= 8 && opts.outHeight >= 8) {
                Pair(opts.outWidth, opts.outHeight)
            } else {
                invalidate(desc.imageUrl, dir)
                null
            }
            if (d == null) {
                null
            } else {
                dims[key] = d
                val anim = isAnimatedFile(f)
                animated[key] = anim
                PageMeta(d.first, d.second, anim, isTallPage(d.first, d.second))
            }
        }
    }

    suspend fun prime(desc: MangaSource.PageDescriptor, dir: File) {
        meta(desc, dir)
    }

    /** True if [file] looks like an animated GIF or animated WebP (cheap 32-byte header read). */
    private fun isAnimatedFile(file: File): Boolean {
        return try {
            val bytes = ByteArray(32)
            val raf = java.io.RandomAccessFile(file, "r")
            try {
                val n = raf.read(bytes)
                if (n < 12) return false
                val head = String(bytes, 0, n.coerceAtMost(12), Charsets.US_ASCII)
                if (head.startsWith("GIF8")) return true
                if (head.startsWith("RIFF") && n >= 12 && head.substring(8, 12) == "WEBP") {
                    if (n >= 24 && head.substring(12, 16) == "VP8X") {
                        return (bytes[20].toInt() and 0x02) != 0
                    }
                }
                false
            } finally {
                raf.close()
            }
        } catch (e: Exception) {
            false
        }
    }

    /** Deletes the oldest cache files when the directory exceeds the size cap (runs rarely). */
    private fun maybeEvict(dir: File) {
        if (writesSinceEvict.incrementAndGet() < EVICT_EVERY_N_WRITES) return
        writesSinceEvict.set(0)
        val files = dir.listFiles()?.filter { it.name.endsWith(".img") } ?: return
        val total = files.sumOf { it.length() }
        if (total <= MAX_CACHE_BYTES) return
        // Delete oldest-first until the cache is back under half its cap.
        val sorted = files.sortedBy { it.lastModified() }
        var toFree = total - (MAX_CACHE_BYTES / 2)
        for (f in sorted) {
            if (toFree <= 0) break
            toFree -= f.length()
            f.delete()
        }
    }
}

/** Everything a page holder needs to render a page once its bytes are on disk. */
data class PageMeta(
    val width: Int,
    val height: Int,
    val isAnimated: Boolean,
    val isTall: Boolean,
)
