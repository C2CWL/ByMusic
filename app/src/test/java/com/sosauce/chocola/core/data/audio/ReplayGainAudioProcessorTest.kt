package com.sosauce.chocola.core.data.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessingPipeline
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.util.UnstableApi
import com.google.common.collect.ImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

@UnstableApi
class ReplayGainAudioProcessorTest {
    @Test
    fun `pipeline can poll before the first stereo or six-channel PCM buffer`() {
        for (channels in listOf(2, 6)) {
            val pipeline = AudioProcessingPipeline(ImmutableList.of(ReplayGainAudioProcessor()))
            pipeline.configure(AudioFormat(44_100, channels, C.ENCODING_PCM_16BIT))
            pipeline.flush(StreamMetadata.DEFAULT)

            // Media3 queues its shared EMPTY_BUFFER when polling a new pipeline.
            assertFalse(pipeline.output.hasRemaining())
            val samples = ShortArray(channels) { (it * 3_000 - 6_000).toShort() }
            val input = pcm16(*samples)
            pipeline.queueInput(input)
            assertFalse(input.hasRemaining())
            val output = pipeline.output
            samples.forEach { assertEquals(it.toInt(), output.short.toInt()) }
            assertFalse(output.hasRemaining())
            assertFalse(pipeline.output.hasRemaining())
            pipeline.queueEndOfStream()
            assertTrue(pipeline.isEnded)
        }
    }

    @Test
    fun `empty input does not replace pending audio or reset configured gain`() {
        val processor = ReplayGainAudioProcessor().apply {
            multiplier = 0.5f
            configure(AudioFormat(44_100, 2, C.ENCODING_PCM_16BIT))
            flush(StreamMetadata.DEFAULT)
        }
        processor.queueInput(pcm16(10_000, -10_000))
        processor.queueInput(AudioProcessor.EMPTY_BUFFER)
        val output = processor.output
        assertEquals(5_000, output.short.toInt())
        assertEquals(-5_000, output.short.toInt())
        assertFalse(output.hasRemaining())
    }

    private fun pcm16(vararg samples: Short): ByteBuffer =
        ByteBuffer.allocateDirect(samples.size * Short.SIZE_BYTES).order(ByteOrder.nativeOrder())
            .apply {
                samples.forEach { putShort(it) }
                flip()
            }
}
