package com.hikari.app.net

/**
 * Content-first media sniffing: magic bytes and manifest markers are
 * checked before the Content-Type, and the URL only as a last hint.
 * Also guards non-video bytes (images, fonts, stylesheets) so a CDN
 * pixel is never handed to the player as a "video".
 */
object MediaSniff {

    fun isMediaBytes(head: ByteArray): Boolean {
        if (head.isEmpty()) return false
        fun at(i: Int) = if (i < head.size) head[i].toInt() and 0xFF else -1
        fun ascii(from: Int, len: Int) =
            if (from + len <= head.size) String(head, from, len, Charsets.ISO_8859_1) else ""
        // MPEG-TS sync packets (0x47 every 188 bytes).
        if (at(0) == 0x47 && at(188) == 0x47) return true
        when (ascii(4, 4)) {
            "ftyp", "moov", "moof", "styp", "mdat", "free" -> return true
        }
        val brand = ascii(8, 4)
        if (ascii(4, 4) == "ftyp" && (brand.startsWith("M4A") || brand.startsWith("M4B"))) return true
        // EBML (MKV / WebM).
        if (at(0) == 0x1A && at(1) == 0x45 && at(2) == 0xDF && at(3) == 0xA3) return true
        // FLV.
        if (ascii(0, 3) == "FLV") return true
        // RIFF AVI.
        if (ascii(0, 4) == "RIFF" && ascii(8, 4) == "AVI ") return true
        // MPEG-PS pack header.
        if (at(0) == 0x00 && at(1) == 0x00 && at(2) == 0x01 && at(3) == 0xBA) return true
        // Audio containers / frames.
        if (ascii(0, 3) == "ID3") return true
        if (ascii(0, 4) == "fLaC") return true
        if (ascii(0, 4) == "OggS") return true
        if (ascii(0, 5) == "#!AMR") return true
        if (at(0) == 0x0B && at(1) == 0x77) return true
        if (at(0) == 0xFF && (at(1) and 0xF6) == 0xF0) return true
        if (at(0) == 0xFF && (at(1) and 0xE0) == 0xE0) return true
        return false
    }

    fun isImageOrFont(contentType: String?, head: ByteArray): Boolean {
        val ct = (contentType ?: "").substringBefore(';').trim().lowercase()
        if (ct.startsWith("image/") || ct.startsWith("font/") ||
            ct == "text/css" || ct == "application/font-woff" ||
            ct == "application/font-sfnt" || ct == "application/vnd.ms-fontobject"
        ) return true
        if (head.size >= 8 &&
            head[0] == 0x89.toByte() && head[1] == 0x50.toByte() &&
            head[2] == 0x4E.toByte() && head[3] == 0x47.toByte()
        ) return true
        if (head.size >= 3 &&
            head[0] == 0xFF.toByte() && head[1] == 0xD8.toByte() && head[2] == 0xFF.toByte()
        ) return true
        if (head.size >= 6) {
            val six = String(head, 0, 6, Charsets.ISO_8859_1)
            if (six == "GIF87a" || six == "GIF89a") return true
        }
        if (head.size >= 12 &&
            head[0] == 0x52.toByte() && head[1] == 0x49.toByte() &&
            head[2] == 0x46.toByte() && head[3] == 0x46.toByte() &&
            head[8] == 0x57.toByte() && head[9] == 0x45.toByte() &&
            head[10] == 0x42.toByte() && head[11] == 0x50.toByte()
        ) return true
        if (head.size >= 4) {
            val four = String(head, 0, 4, Charsets.ISO_8859_1)
            if (four == "wOFF" || four == "wOF2" || four == "OTTO") return true
            if (head[0] == 0x00.toByte() && head[1] == 0x01.toByte() &&
                head[2] == 0x00.toByte() && head[3] == 0x00.toByte()
            ) return true
        }
        return false
    }

    fun isWebPageText(head: String): Boolean {
        val t = head.trimStart().take(4096).lowercase()
        return t.startsWith("<!doctype") || t.startsWith("<html") ||
            t.contains("<head") || t.contains("<body")
    }
}
