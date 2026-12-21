package com.hikari.app.reader.source

import com.hikari.app.net.Http
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.online.HttpSource
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class HikariPageSource(
    override val id: String,
    override val name: String,
) : MangaSource {

    @Volatile
    var httpSource: HttpSource? = null

    override suspend fun downloadPageImage(page: MangaSource.PageDescriptor, target: File): File =
        withContext(Dispatchers.IO) {
            // Offline chapters carry the local file as the image URL (see
            // MangaOffline): serve it straight from disk, no network.
            val local = File(page.imageUrl)
            if (!page.imageUrl.startsWith("http") && local.isFile) {
                target.parentFile?.mkdirs()
                local.copyTo(target, overwrite = true)
                return@withContext target
            }
            val ext = httpSource
            if (ext == null) return@withContext downloadPlain(page, target)
            val spage = Page(0, url = page.pageUrl, imageUrl = page.imageUrl)
            val response = ext.getImage(spage)
            val body = response.body
                ?: throw IOException("Empty image body for ${page.imageUrl.take(80)}")
            try {
                if (!response.isSuccessful) {
                    throw IOException("HTTP ${response.code} for ${page.imageUrl.take(80)}")
                }
                target.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    target.outputStream().use { out -> input.copyTo(out) }
                }
            } finally {
                body.close()
            }
            target
        }

    private fun sanitizeHeader(raw: String): String {
        val sb = StringBuilder(raw.length)
        for (ch in raw) {
            val code = ch.code
            if (code in 0x20..0x7E) sb.append(ch)
            else if (code != 0x0A && code != 0x0D) {
                for (b in ch.toString().toByteArray(Charsets.UTF_8)) {
                    sb.append('%')
                    sb.append("0123456789ABCDEF"[(b.toInt() ushr 4) and 0xF])
                    sb.append("0123456789ABCDEF"[b.toInt() and 0xF])
                }
            }
        }
        return sb.toString()
    }

    /** The fallback for a source with no `HttpSource` behind it: the URL and the
     *  headers the source itself gave us, through the app's own client (with
     *  non-ASCII header sanitization + one quick retry on slow CDNs). */
    private fun downloadPlain(page: MangaSource.PageDescriptor, target: File): File {
        target.parentFile?.mkdirs()
        val rawHdr = headers[page.imageUrl].orEmpty()
        val safeHdr = rawHdr.mapValues { (_, v) -> sanitizeHeader(v) }
        var ok = Http.downloadTo(page.imageUrl, target, safeHdr)
        if (!ok) {
            target.delete()
            // Retry once with pageUrl as Referer in case the first CDN edge timed out or rejected
            val retryHdr = LinkedHashMap<String, String>(safeHdr)
            if (page.pageUrl.startsWith("http", true)) {
                retryHdr["Referer"] = sanitizeHeader(page.pageUrl)
            }
            ok = Http.downloadTo(page.imageUrl, target, retryHdr)
        }
        if (!ok) {
            target.delete()
            throw IOException("Couldn't fetch the page image (${page.imageUrl.take(80)})")
        }
        return target
    }

    /** image URL -> the headers the source asked for that page, used only by
     *  [downloadPlain]. */
    @Volatile
    private var headers: Map<String, Map<String, String>> = emptyMap()

    /** Replaces the known page headers — called when the reader's chapters change. */
    fun setHeaders(byImageUrl: Map<String, Map<String, String>>) {
        headers = byImageUrl
    }

    override fun coverImageModel(coverUrl: String): Any =
        httpSource?.let { ExtensionCoverImage(coverUrl, it) } ?: coverUrl
}
