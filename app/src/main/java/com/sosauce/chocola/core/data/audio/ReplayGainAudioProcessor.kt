package com.sosauce.chocola.core.data.audio

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor.AudioFormat
import androidx.media3.common.audio.AudioProcessor.StreamMetadata
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.roundToInt

@UnstableApi
internal class ReplayGainAudioProcessor : BaseAudioProcessor() {
    @Volatile
    var multiplier: Float = 1f

    private var current = 1f
    private var target = 1f
    private var rampFrames = 0

    override fun onConfigure(inputAudioFormat: AudioFormat): AudioFormat =
        when (inputAudioFormat.encoding) {
            C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT -> inputAudioFormat
            else -> AudioFormat.NOT_SET
        }

    override fun onFlush(streamMetadata: StreamMetadata) {
        current = multiplier
        target = current
        rampFrames = 0
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        // Media3 can poll with the same shared EMPTY_BUFFER used by BaseAudioProcessor.
        // An empty poll must not replace pending output or try to copy the buffer to itself.
        if (!inputBuffer.hasRemaining()) return
        val output = replaceOutputBuffer(inputBuffer.remaining())
        val next = multiplier
        if (next != target) {
            target = next
            rampFrames = (inputAudioFormat.sampleRate / 50).coerceAtLeast(1)
        }
        val floatPcm = inputAudioFormat.encoding == C.ENCODING_PCM_FLOAT
        while (rampFrames > 0 && inputBuffer.hasRemaining()) {
            current += (target - current) / rampFrames
            rampFrames--
            if (rampFrames == 0) current = target
            repeat(inputAudioFormat.channelCount) { writeSample(inputBuffer, output, floatPcm) }
        }
        if (current == 1f) {
            // Off and untagged tracks copy samples unchanged without per-sample arithmetic.
            output.put(inputBuffer)
        } else {
            while (inputBuffer.hasRemaining()) writeSample(inputBuffer, output, floatPcm)
        }
        output.flip()
    }

    private fun writeSample(input: ByteBuffer, output: ByteBuffer, floatPcm: Boolean) {
        if (floatPcm) {
            output.putFloat((input.float * current).coerceIn(-1f, 1f))
        } else {
            output.putShort((input.short * current).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort())
        }
    }
}
