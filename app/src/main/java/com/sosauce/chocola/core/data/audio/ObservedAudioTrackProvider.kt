package com.sosauce.chocola.core.data.audio

import android.media.AudioRouting
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.AudioTrackAudioOutput
import androidx.media3.exoplayer.audio.ForwardingAudioOutput
import androidx.media3.exoplayer.audio.ForwardingAudioOutputProvider

/**
 * Read the route from the exact AudioTrack that Media3 built. Android's predicted
 * route and the list of attached devices are not substitutes for its actual route.
 */
@UnstableApi
internal class ObservedAudioTrackProvider(
    delegate: AudioOutputProvider,
) : ForwardingAudioOutputProvider(delegate) {
    override fun getAudioOutput(config: AudioOutputProvider.OutputConfig): AudioOutput {
        val output = super.getAudioOutput(config)
        val track = (output as? AudioTrackAudioOutput)?.audioTrack ?: return output
        fun observation(): OutputObservation {
            val route = runCatching {
                if (Build.VERSION.SDK_INT >= 36) track.routedDevices else listOfNotNull(track.routedDevice)
            }.getOrDefault(emptyList())
            return OutputObservation(
                OutputBackend.AudioTrack,
                runCatching { track.sampleRate }.getOrNull()?.takeIf { it > 0 },
                route.mapNotNull { it.productName?.toString()?.trim()?.takeIf(String::isNotEmpty) }.distinct(),
            )
        }

        val observed = playbackOutputObservations.open(observation())
        val callback = AudioRouting.OnRoutingChangedListener { observed.update(observation()) }
        val registered = runCatching {
            track.addOnRoutingChangedListener(callback, Handler(Looper.getMainLooper()))
        }.isSuccess
        return object : ForwardingAudioOutput(output) {
            override fun play() {
                super.play()
                observed.update(observation())
            }

            override fun release() {
                observed.close()
                if (registered) runCatching { track.removeOnRoutingChangedListener(callback) }
                super.release()
            }
        }
    }
}
