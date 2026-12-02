// Copyright (C) 2026 Don PELY
// SPDX-License-Identifier: GPL-3.0-or-later

package isdm.core.media.muxer.transmux.mkv

import java.io.RandomAccessFile

/**
 * Minimal EBML reader over a [RandomAccessFile]: element IDs, variable-size integers (data sizes /
 * track numbers) and the primitive leaf values Matroska uses. The file position advances as bytes
 * are consumed, so callers navigate by remembering / seeking positions.
 */
class EbmlReader(private val raf: RandomAccessFile) {

    fun position(): Long = raf.filePointer
    fun seek(p: Long) { raf.seek(p) }
    fun length(): Long = raf.length()

    /** Reads an element ID (marker bits kept, so it matches the [Ebml] constants). -1 at EOF. */
    fun readId(): Long {
        val first = raf.read()
        if (first < 0) return -1
        var len = 1
        var mask = 0x80
        while (len < 4 && (first and mask) == 0) { mask = mask ushr 1; len++ }
        var value = first.toLong() and 0xFF
        for (i in 1 until len) {
            val b = raf.read(); if (b < 0) return -1
            value = (value shl 8) or (b.toLong() and 0xFF)
        }
        return value
    }

    /** Reads a size / count vint (marker stripped). Returns -1 for the reserved "unknown size". */
    fun readSize(): Long {
        val vl = readVintWithLen() ?: return -1
        val allOnes = (1L shl (7 * vl[1].toInt())) - 1
        return if (vl[0] == allOnes) -1 else vl[0]
    }

    /** Reads a vint, returning [value (marker stripped), length in bytes], or null at EOF. */
    fun readVintWithLen(): LongArray? {
        val first = raf.read()
        if (first < 0) return null
        var len = 1
        var mask = 0x80
        while (len < 8 && (first and mask) == 0) { mask = mask ushr 1; len++ }
        var value = (first and (mask - 1)).toLong()
        for (i in 1 until len) {
            val b = raf.read(); if (b < 0) return null
            value = (value shl 8) or (b.toLong() and 0xFF)
        }
        return longArrayOf(value, len.toLong())
    }

    fun readUInt(len: Int): Long {
        var v = 0L
        for (i in 0 until len) v = (v shl 8) or (raf.read().toLong() and 0xFF)
        return v
    }

    fun readFloat(len: Int): Double {
        val bits = readUInt(len)
        return when (len) {
            4 -> java.lang.Float.intBitsToFloat(bits.toInt()).toDouble()
            8 -> java.lang.Double.longBitsToDouble(bits)
            else -> 0.0
        }
    }

    fun readString(len: Int): String = String(readBytes(len), Charsets.UTF_8).trimEnd('\u0000')

    fun readBytes(len: Int): ByteArray {
        val b = ByteArray(len)
        raf.readFully(b)
        return b
    }

    /** Reads up to [len] bytes into [dst] at [off]; returns the number read (-1 at EOF). */
    fun readBytesInto(dst: ByteArray, off: Int, len: Int): Int = raf.read(dst, off, len)

    /** Reads a signed 16-bit big-endian value (SimpleBlock/Block relative timecode). */
    fun readS16(): Int {
        val hi = raf.read(); val lo = raf.read()
        val v = ((hi and 0xFF) shl 8) or (lo and 0xFF)
        return if (v >= 0x8000) v - 0x10000 else v
    }

    fun skip(bytes: Long) { raf.seek(raf.filePointer + bytes) }
}
