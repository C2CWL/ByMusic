package com.sosauce.chocola.core.data.audio

import android.content.Context
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink

/** Keeps Media3's default output; optional effects run in the same PCM chain. */
@UnstableApi
internal class PlaybackRenderersFactory(
    context: Context,
    private vararg val audioProcessors: AudioProcessor,
    private val outputProvider: AudioOutputProvider? = null,
) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean,
    ): AudioSink = DefaultAudioSink.Builder(context)
        .setEnableFloatOutput(enableFloatOutput)
        .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
        .setAudioProcessors(arrayOf(*audioProcessors))
        .apply { outputProvider?.let { setAudioOutputProvider(it) } }
        .build()
}
