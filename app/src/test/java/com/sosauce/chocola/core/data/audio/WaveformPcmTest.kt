package com.sosauce.chocola.core.data.audio

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class WaveformPcmTest {
    @Test fun readsSignedPacked24BitWithoutConsumingAdjacentSamples() {
        val buffer = ByteBuffer.wrap(byteArrayOf(0, 0, -128, 0, 0, 64))
        assertEquals(3, WaveformPcm.SIGNED_24_PACKED.bytesPerSample)
        assertEquals(1f, WaveformPcm.SIGNED_24_PACKED.amplitude(buffer, 0), 0f)
        assertEquals(.5f, WaveformPcm.SIGNED_24_PACKED.amplitude(buffer, 3), 0f)
    }

    @Test fun reads32BitIntegerAndFloatWithAbsoluteOffsets() {
        val buffer = ByteBuffer.allocate(12).order(ByteOrder.nativeOrder())
        buffer.putInt(4, Int.MIN_VALUE / 2)
        buffer.putFloat(8, -.25f)
        assertEquals(.5f, WaveformPcm.SIGNED_32.amplitude(buffer, 4), 0f)
        assertEquals(.25f, WaveformPcm.FLOAT.amplitude(buffer, 8), 0f)
        buffer.putFloat(8, Float.NaN)
        assertEquals(0f, WaveformPcm.FLOAT.amplitude(buffer, 8), 0f)
    }
}
