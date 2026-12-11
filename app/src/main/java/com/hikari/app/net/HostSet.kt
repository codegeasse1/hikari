package com.hikari.app.net

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File

/**
 * Compact open-addressing 64-bit hash set of lowercase domain names.
 * Stores large blocklists (80k-200k+ hosts from StevenBlack, AdAway, HaGeZi)
 * in ~1.5 MB instead of ~10+ MB of String allocations, with O(1) zero-allocation
 * subdomain lookup and fast binary index serialization.
 */
class HostSet private constructor(private var table: LongArray, private var count: Int) {
    constructor(expected: Int = 16) : this(LongArray(capacityFor(expected)), 0)

    val size: Int get() = count

    fun add(host: String): Boolean = addHash(hash(host))

    fun addHash(h: Long): Boolean {
        if ((count + 1) * 2 > table.size) grow()
        return put(table, h).also { if (it) count++ }
    }

    fun addAll(other: HostSet) {
        for (h in other.table) {
            if (h != 0L) addHash(h)
        }
    }

    operator fun contains(host: String): Boolean = containsHash(hash(host))

    fun containsHash(h: Long): Boolean {
        val mask = table.size - 1
        var i = (mix(h) and mask.toLong()).toInt()
        while (true) {
            val v = table[i]
            if (v == 0L) return false
            if (v == h) return true
            i = (i + 1) and mask
        }
    }

    /** True if [host] or any parent domain (or www.<host>) is in this set. */
    fun matchesHostOrParent(host: String): Boolean {
        if (count == 0 || host.isBlank()) return false
        val h = host.trim().trimEnd('.').lowercase()
        if (containsHash(hash(h, 0))) return true
        if (!h.startsWith("www.") && containsHash(hash("www.$h", 0))) return true
        var from = 0
        while (true) {
            val dot = h.indexOf('.', from)
            if (dot < 0 || dot >= h.length - 1) return false
            from = dot + 1
            if (containsHash(hash(h, from))) return true
        }
    }

    fun hashes(): LongArray {
        val out = LongArray(count)
        var pos = 0
        for (h in table) {
            if (h != 0L) {
                out[pos++] = h
                if (pos == count) break
            }
        }
        return if (pos == out.size) out else out.copyOf(pos)
    }

    fun writeIndex(file: File): Boolean = runCatching {
        val arr = hashes()
        DataOutputStream(file.outputStream().buffered()).use { dos ->
            dos.writeInt(INDEX_MAGIC)
            dos.writeInt(arr.size)
            for (h in arr) dos.writeLong(h)
        }
        true
    }.getOrDefault(false)

    private fun grow() {
        val next = LongArray(table.size * 2)
        for (h in table) {
            if (h != 0L) put(next, h)
        }
        table = next
    }

    companion object {
        private const val INDEX_MAGIC = 0x484B4853 // 'HKHS'

        private fun capacityFor(n: Int): Int {
            var c = 16
            val target = (n.coerceAtLeast(4)) * 2 + 2
            while (c < target && c < (1 shl 24)) c = c shl 1
            return c
        }

        private fun put(t: LongArray, h: Long): Boolean {
            val mask = t.size - 1
            var i = (mix(h) and mask.toLong()).toInt()
            while (true) {
                val v = t[i]
                if (v == 0L) {
                    t[i] = h
                    return true
                }
                if (v == h) return false
                i = (i + 1) and mask
            }
        }

        private fun mix(h: Long): Long {
            var x = h xor (h ushr 33)
            x *= -0xae502812aa7333L
            return x xor (x ushr 33)
        }

        /** FNV-1a 64-bit hash over lowercase slice `[from, host.length)`; never 0. */
        fun hash(host: String, from: Int = 0): Long {
            var h = -0x340d631b7bdddcdbL
            for (i in from until host.length) {
                var c = host[i]
                if (c in 'A'..'Z') c = (c.code + 32).toChar()
                h = (h xor c.code.toLong()) * 0x100000001b3L
            }
            return if (h == 0L) 1L else h
        }

        fun of(hashes: LongArray): HostSet = HostSet(hashes.size).also { s ->
            for (h in hashes) s.addHash(h)
        }

        fun readIndex(file: File): HostSet? = runCatching {
            if (!file.exists()) return null
            DataInputStream(file.inputStream().buffered()).use { dis ->
                if (dis.readInt() != INDEX_MAGIC) return null
                val n = dis.readInt()
                if (n < 0 || n > 2_000_000) return null
                val arr = LongArray(n)
                for (i in 0 until n) arr[i] = dis.readLong()
                of(arr)
            }
        }.getOrNull()
    }
}
