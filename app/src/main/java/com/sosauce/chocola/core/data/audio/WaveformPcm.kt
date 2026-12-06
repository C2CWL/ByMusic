package com.sosauce.chocola.core.data.audio

import java.nio.ByteBuffer
import kotlin.math.abs

/** Decoder sample encodings, separate from Android for PCM regression tests. */
internal enum class WaveformPcm(val bytesPerSample: Int) {
    SIGNED_16(2),
    SIGNED_24_PACKED(3),
    SIGNED_32(4),
    FLOAT(4);

    fun amplitude(output: ByteBuffer, offset: Int): Float {
        val value = when (this) {
            SIGNED_16 -> output.getShort(offset) / 32768f
            // Android's packed 24-bit PCM uses three bytes, least significant first.
            // Keep the high byte signed so samples below zero retain their sign.
            SIGNED_24_PACKED -> {
                val sample = (output.get(offset).toInt() and 255) or
                    ((output.get(offset + 1).toInt() and 255) shl 8) or
                    (output.get(offset + 2).toInt() shl 16)
                sample / 8388608f
            }
            SIGNED_32 -> output.getInt(offset) / 2147483648f
            FLOAT -> output.getFloat(offset)
        }
        return if (value.isFinite()) abs(value) else 0f
    }
}
