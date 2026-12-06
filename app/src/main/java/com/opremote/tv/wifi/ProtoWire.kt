package com.opremote.tv.wifi

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * Minimal Protobuf wire-format encoder/decoder for Android TV Remote Protocol v2.
 */
internal object ProtoWire {

    fun writeVarint(out: OutputStream, value: Long) {
        var v = value
        while ((v and 0x7FL.inv()) != 0L) {
            out.write(((v and 0x7FL) or 0x80L).toInt())
            v = v ushr 7
        }
        out.write((v and 0x7FL).toInt())
    }

    fun readVarint(input: InputStream): Long {
        var result = 0L
        var shift = 0
        while (shift < 64) {
            val b = input.read()
            if (b == -1) throw IllegalStateException("EOF while reading varint")
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        throw IllegalStateException("Malformed varint")
    }

    fun writeLengthDelimitedFrame(out: OutputStream, payload: ByteArray) {
        writeVarint(out, payload.size.toLong())
        out.write(payload)
        out.flush()
    }

    fun readLengthDelimitedFrame(input: InputStream): ByteArray {
        val len = readVarint(input).toInt()
        if (len < 0 || len > 1_048_576) {
            throw IllegalStateException("Invalid frame length: $len")
        }
        val buf = ByteArray(len)
        var offset = 0
        while (offset < len) {
            val read = input.read(buf, offset, len - offset)
            if (read == -1) throw IllegalStateException("EOF while reading frame")
            offset += read
        }
        return buf
    }

    fun fieldVarint(out: ByteArrayOutputStream, fieldNumber: Int, value: Long) {
        writeVarint(out, ((fieldNumber shl 3) or 0).toLong())
        writeVarint(out, value)
    }

    fun fieldBytes(out: ByteArrayOutputStream, fieldNumber: Int, data: ByteArray) {
        writeVarint(out, ((fieldNumber shl 3) or 2).toLong())
        writeVarint(out, data.size.toLong())
        out.write(data)
    }

    fun fieldString(out: ByteArrayOutputStream, fieldNumber: Int, text: String) {
        fieldBytes(out, fieldNumber, text.toByteArray(Charsets.UTF_8))
    }

    fun buildMessage(block: ByteArrayOutputStream.() -> Unit): ByteArray {
        val out = ByteArrayOutputStream()
        out.block()
        return out.toByteArray()
    }

    /**
     * Parses top-level fields of a protobuf message into a map of fieldNumber -> list of raw values.
     * Varints are stored as Long, length-delimited as ByteArray.
     */
    fun parseFields(data: ByteArray): Map<Int, List<Any>> {
        val result = mutableMapOf<Int, MutableList<Any>>()
        var pos = 0
        while (pos < data.size) {
            val (tag, nextPos) = readVarintFromArray(data, pos)
            pos = nextPos
            val fieldNumber = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            when (wireType) {
                0 -> {
                    val (v, np) = readVarintFromArray(data, pos)
                    pos = np
                    result.getOrPut(fieldNumber) { mutableListOf() }.add(v)
                }
                2 -> {
                    val (len, np) = readVarintFromArray(data, pos)
                    pos = np
                    val slice = data.copyOfRange(pos, (pos + len.toInt()).coerceAtMost(data.size))
                    pos += len.toInt()
                    result.getOrPut(fieldNumber) { mutableListOf() }.add(slice)
                }
                1 -> pos += 8
                5 -> pos += 4
                else -> break
            }
        }
        return result
    }

    private fun readVarintFromArray(data: ByteArray, start: Int): Pair<Long, Int> {
        var pos = start
        var result = 0L
        var shift = 0
        while (pos < data.size && shift < 64) {
            val b = data[pos++].toInt() and 0xFF
            result = result or ((b and 0x7F).toLong() shl shift)
            if ((b and 0x80) == 0) return result to pos
            shift += 7
        }
        return result to pos
    }
}
