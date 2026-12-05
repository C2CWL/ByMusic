package com.sosauce.chocola.core.data.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.ForwardingAudioOutputProvider
import androidx.media3.exoplayer.analytics.PlayerId
import java.nio.ByteBuffer
import kotlin.math.min

@UnstableApi
internal class NativeAudioOutput(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    @Volatile private var failedMode: AudioOutputMode? = null
    @Volatile private var mode: AudioOutputMode = AudioOutputMode.SYSTEM
    @Volatile private var effectsEnabled: Boolean = false

    fun updatePreference(next: AudioOutputMode, effectsEnabled: Boolean) {
        if (next != mode) {
            failedMode = null
            AudioOutputState.publish(UsbAudioStatus.Idle)
        }
        mode = next
        this.effectsEnabled = effectsEnabled
    }

    fun provider(fallback: AudioOutputProvider): AudioOutputProvider =
        object : ForwardingAudioOutputProvider(fallback) {
            override fun getAudioOutput(config: AudioOutputProvider.OutputConfig): AudioOutput {
                val selected = mode
                val api = selected.oboeApi ?: return super.getAudioOutput(config)
                if (selected == failedMode) return super.getAudioOutput(config)
                if (config.isOffload || config.isTunneling ||
                    config.virtualDeviceId != C.INDEX_UNSET || config.usePlaybackParameters
                ) return fallbackFor(config, OutputFallbackReason.StreamFormat)
                val channels = Integer.bitCount(config.channelMask)
                if (channels !in 1..2 || config.sampleRate <= 0 ||
                    config.encoding !in listOf(C.ENCODING_PCM_16BIT, C.ENCODING_PCM_FLOAT)
                ) return fallbackFor(config, OutputFallbackReason.StreamFormat)

                val exclusive = selected == AudioOutputMode.OBOE_USB_EXCLUSIVE
                // Keep platform audio effects on AudioTrack; never advertise exclusive USB
                // when application-selected processing is enabled.
                if (effectsEnabled) {
                    AudioOutputState.publish(UsbAudioStatus.ProcessingEnabled)
                    return super.getAudioOutput(config)
                }
                val dacId = if (exclusive) {
                    usbRoute(config)?.id ?: run {
                        AudioOutputState.publish(UsbAudioStatus.NoUsbRoute)
                        return super.getAudioOutput(config)
                    }
                } else 0
                val output = try {
                    if (!OboeBridge.available) return fallbackFor(config, OutputFallbackReason.NativeLibraryUnavailable)
                    OboePcmOutput.open(
                        api, config, channels, dacId, exclusive, audioManager,
                    ) { reason ->
                        failedMode = selected
                        AudioOutputState.publish(UsbAudioStatus.Fallback(reason))
                    }
                } catch (_: LinkageError) {
                    return fallbackFor(config, OutputFallbackReason.NativeLibraryUnavailable)
                } catch (_: RuntimeException) {
                    null
                } ?: return fallbackFor(config, OutputFallbackReason.NativeOpenRejected)
                AudioOutputState.publish(UsbAudioStatus.NativeMode(exclusive, output.getSampleRate()))
                return FallbackOboeOutput(
                    output,
                    openFallback = { openSystemOutput(config) },
                    keepNative = { selected == mode && !effectsEnabled },
                )
            }
            private fun fallbackFor(
                config: AudioOutputProvider.OutputConfig,
                reason: OutputFallbackReason,
            ): AudioOutput {
                AudioOutputState.publish(UsbAudioStatus.Fallback(reason))
                return super.getAudioOutput(config)
            }
            private fun openSystemOutput(config: AudioOutputProvider.OutputConfig): AudioOutput =
                super.getAudioOutput(config)
        }

    private fun usbRoute(config: AudioOutputProvider.OutputConfig): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            audioManager.getAudioDevicesForAttributes(config.audioAttributes.platformAudioAttributes)
                .singleOrNull()?.takeIf {
                    it.isSink && (it.type == AudioDeviceInfo.TYPE_USB_DEVICE || it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
                }
        }.getOrNull()
    }
}

@UnstableApi
private class OboePcmOutput(
    private val openStream: () -> Long,
    private var handle: Long,
    private val rate: Int,
    private val bytesPerFrame: Int,
    private val audioManager: AudioManager?,
    private val onFailure: (OutputFallbackReason) -> Unit,
    private val onRelease: () -> Unit = { AudioOutputState.clearNativeMode() },
) : AudioOutput {
    private val listeners = mutableSetOf<AudioOutput.Listener>()
    private var writtenFrames = 0L
    private var readFrames = 0L
    private var positionReported = false
    private var playing = false
    private var stopping = false
    private var released = false
    private var failed = false
    private var volume = 1f
    private var deviceIds = emptyList<Int>()
    private var deviceNames = emptyList<String>()
    private var nextRouteCheckMillis = 0L
    private val observed = playbackOutputObservations.open(nativeObservation())

    private fun nativeObservation(): OutputObservation {
        // A diagnostics failure must not interrupt a working output.
        val facts = if (handle != 0L) runCatching { OboeBridge.outputFacts(handle) }.getOrNull() else null
        val backend = when (facts?.getOrNull(0)) {
            1 -> OutputBackend.AAudio
            2 -> OutputBackend.OpenSLES
            else -> OutputBackend.Oboe
        }
        val ids = facts?.drop(4)?.filter { it > 0 }.orEmpty()
        if (ids != deviceIds || (ids.isNotEmpty() && deviceNames.isEmpty())) {
            deviceIds = ids
            deviceNames = if (ids.isEmpty()) emptyList() else runCatching {
                val devices = audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
                ids.mapNotNull { id ->
                    devices.singleOrNull { it.id == id }?.productName?.toString()?.trim()
                        ?.takeIf(String::isNotEmpty)
                }.distinct()
            }.getOrDefault(emptyList())
        }
        return OutputObservation(
            backend,
            facts?.getOrNull(1)?.takeIf { it > 0 },
            deviceNames,
            facts?.getOrNull(2)?.takeIf { it >= 0 }?.let { it == 1 },
            facts?.getOrNull(3)?.takeIf { it > 0 },
        )
    }

    private fun refreshObservation(now: Long = SystemClock.elapsedRealtime()) {
        nextRouteCheckMillis = now + 2_000L
        observed.update(nativeObservation())
    }

    override fun play() {
        if (!released && !failed && !playing) {
            stopping = false
            playing = OboeBridge.start(handle)
            if (!playing) markFailed() else refreshObservation()
        }
    }

    override fun pause() {
        if (!playing || released || failed) return
        if (!OboeBridge.pause(handle)) markFailed()
        playing = false
    }

    override fun write(buffer: ByteBuffer, encodedAccessUnitCount: Int, presentationTimeUs: Long): Boolean {
        if (failed || released) throw AudioOutput.WriteException(-1, true)
        if (!buffer.hasRemaining()) return true
        if (!buffer.isDirect || buffer.remaining() % bytesPerFrame != 0) {
            markFailed()
            throw AudioOutput.WriteException(-1, true)
        }
        val frames = min(buffer.remaining() / bytesPerFrame, 256)
        val sent = OboeBridge.write(handle, buffer, buffer.position(), frames, volume)
        if (sent < 0 || sent > frames) {
            markFailed()
            throw AudioOutput.WriteException(sent, true)
        }
        if (sent > 0) {
            writtenFrames += sent
            buffer.position(buffer.position() + sent * bytesPerFrame)
        }
        return !buffer.hasRemaining()
    }

    override fun flush() {
        if (failed || released) return
        // Reopen rather than assuming that both AAudio and OpenSL ES implement
        // an identical, synchronous pause/flush operation.
        OboeBridge.close(handle)
        handle = openStream()
        writtenFrames = 0
        readFrames = 0
        positionReported = false
        stopping = false
        if (handle == 0L || (playing && !OboeBridge.start(handle))) markFailed()
        else refreshObservation()
    }

    override fun stop() {
        // Media3 must be able to observe final playout before calling release.
        stopping = true
    }

    override fun release() {
        if (released) return
        released = true
        observed.close()
        if (handle != 0L) OboeBridge.close(handle)
        handle = 0L
        val callbacks = listeners.toList()
        listeners.clear()
        onRelease()
        callbacks.forEach { it.onReleased() }
    }

    override fun setVolume(volume: Float) {
        this.volume = if (volume.isFinite()) volume.coerceIn(0f, 1f) else 1f
    }
    override fun isOffloadedPlayback() = false
    override fun getAudioSessionId(): Int = C.AUDIO_SESSION_ID_UNSET
    override fun getSampleRate() = rate
    override fun getBufferSizeInFrames() = if (failed || released) 0L else OboeBridge.bufferFrames(handle)
    override fun getPositionUs(): Long {
        if (!failed && !released) {
            val position = OboeBridge.positionFrames(handle)
            if (position >= 0L) readFrames = position.coerceIn(readFrames, writtenFrames)
            else markFailed()
            if (playing && !positionReported && readFrames > 0L) {
                positionReported = true
                refreshObservation()
                listeners.toList().forEach { it.onPositionAdvancing(System.currentTimeMillis()) }
            } else if (playing && !failed) {
                // Route can switch between already-connected devices, with the
                // same Oboe stream. Throttle this read even when position is hot.
                val now = SystemClock.elapsedRealtime()
                if (now >= nextRouteCheckMillis) refreshObservation(now)
            }
            if (playing && stopping && readFrames >= writtenFrames) pause()
        }
        // After a device failure let Media3 drain/recreate rather than waiting forever.
        return (if (failed) writtenFrames else readFrames) * 1_000_000L / rate
    }

    // If an unplug drops the last native buffers, Media3 still counts the submitted
    // frames. Carry that count forward to AudioTrack so end-of-stream can drain.
    fun submittedPositionUs(): Long = writtenFrames * 1_000_000L / rate

    override fun getPlaybackParameters(): PlaybackParameters = PlaybackParameters.DEFAULT
    override fun isStalled(): Boolean = failed
    override fun addListener(listener: AudioOutput.Listener) { listeners += listener }
    override fun removeListener(listener: AudioOutput.Listener) { listeners -= listener }
    override fun setPlaybackParameters(playbackParams: PlaybackParameters) = Unit
    override fun setOffloadDelayPadding(delayInFrames: Int, paddingInFrames: Int) = Unit
    override fun setOffloadEndOfStream() = Unit
    override fun attachAuxEffect(effectId: Int) = Unit
    override fun setAuxEffectSendLevel(level: Float) = Unit
    override fun setPreferredDevice(preferredDevice: AudioDeviceInfo?) {
        // If Android requests an explicit route after native setup, recreate
        // with the platform provider, which understands routing changes.
        if (preferredDevice != null) markFailed(OutputFallbackReason.ExplicitRoute)
    }

    override fun canReuseAudioOutput(
        currentConfig: AudioOutputProvider.OutputConfig,
        newFormat: AudioOutputProvider.FormatConfig,
        newConfig: AudioOutputProvider.OutputConfig,
    ): Boolean = !failed && currentConfig == newConfig

    private fun markFailed(reason: OutputFallbackReason = OutputFallbackReason.NativeDisconnected) {
        if (failed) return
        failed = true
        observed.close()
        onFailure(reason)
    }

    companion object {
        fun open(
            api: Int,
            config: AudioOutputProvider.OutputConfig,
            channels: Int,
            dacId: Int,
            exclusive: Boolean,
            audioManager: AudioManager?,
            onFailure: (OutputFallbackReason) -> Unit,
        ): OboePcmOutput? {
            if (!OboeBridge.available) return null
            val floatEncoding = config.encoding == C.ENCODING_PCM_FLOAT
            val open = {
                OboeBridge.open(api, config.sampleRate, channels, floatEncoding, dacId, exclusive)
            }
            val cli = open()
            if (cli == 0L) return null
            val frameBytes = channels * if (floatEncoding) 4 else 2
            return OboePcmOutput(open, cli, config.sampleRate, frameBytes, audioManager, onFailure)
        }
    }
}

/**
 * Keep Media3's tracked output stable and retry unconsumed bytes through AudioTrack
 * if the native stream faults, an explicit route arrives or the mode is disabled.
 */
@UnstableApi
private class FallbackOboeOutput(
    private val oboe: OboePcmOutput,
    private val openFallback: () -> AudioOutput,
    private val keepNative: () -> Boolean,
) : AudioOutput {
    private var delegate: AudioOutput = oboe
    private val listeners = mutableSetOf<AudioOutput.Listener>()
    private var offsetUs = 0L
    private var started = false
    private var volume = 1f
    private var preferredDevice: AudioDeviceInfo? = null
    private var playerId: PlayerId? = null
    private var detachedNative = false

    override fun play() {
        started = true
        delegate.play()
    }

    override fun pause() {
        started = false
        delegate.pause()
    }

    override fun write(buffer: ByteBuffer, encodedAccessUnitCount: Int, presentationTimeUs: Long): Boolean {
        if (delegate === oboe && !keepNative()) useAudioTrack()
        return try {
            delegate.write(buffer, encodedAccessUnitCount, presentationTimeUs)
        } catch (e: AudioOutput.WriteException) {
            if (delegate !== oboe) throw e
            useAudioTrack()
            delegate.write(buffer, encodedAccessUnitCount, presentationTimeUs)
        }
    }

    private fun useAudioTrack() {
        if (delegate !== oboe) return
        if (!detachedNative) {
            offsetUs = oboe.submittedPositionUs()
            listeners.forEach(oboe::removeListener)
            oboe.release()
            detachedNative = true
        }
        // The normal provider retains AudioTrack's supported format and routing.
        val fallback = try {
            openFallback()
        } catch (_: AudioOutputProvider.InitializationException) {
            throw AudioOutput.WriteException(-1, true)
        }
        delegate = fallback
        listeners.forEach(fallback::addListener)
        fallback.setVolume(volume)
        fallback.setPreferredDevice(preferredDevice)
        playerId?.let(fallback::setPlayerId)
        if (started) fallback.play()
    }

    override fun flush() {
        offsetUs = 0L
        delegate.flush()
    }
    override fun stop() = delegate.stop()
    override fun release() {
        if (delegate === oboe && detachedNative) {
            val callbacks = listeners.toList()
            listeners.clear()
            callbacks.forEach { it.onReleased() }
        } else {
            delegate.release()
        }
    }
    override fun setVolume(volume: Float) {
        this.volume = volume
        delegate.setVolume(volume)
    }
    override fun isOffloadedPlayback() = delegate.isOffloadedPlayback()
    override fun getAudioSessionId() = delegate.audioSessionId
    override fun getSampleRate() = delegate.sampleRate
    override fun getBufferSizeInFrames() = delegate.bufferSizeInFrames
    override fun getPositionUs(): Long = offsetUs + delegate.positionUs
    override fun getPlaybackParameters(): PlaybackParameters = delegate.playbackParameters
    override fun isStalled() = delegate.isStalled
    override fun addListener(listener: AudioOutput.Listener) {
        listeners += listener
        delegate.addListener(listener)
    }
    override fun removeListener(listener: AudioOutput.Listener) {
        listeners -= listener
        delegate.removeListener(listener)
    }
    override fun setPlaybackParameters(playbackParams: PlaybackParameters) = delegate.setPlaybackParameters(playbackParams)
    override fun setOffloadDelayPadding(delayInFrames: Int, paddingInFrames: Int) =
        delegate.setOffloadDelayPadding(delayInFrames, paddingInFrames)
    override fun setOffloadEndOfStream() = delegate.setOffloadEndOfStream()
    override fun attachAuxEffect(effectId: Int) = delegate.attachAuxEffect(effectId)
    override fun setAuxEffectSendLevel(level: Float) = delegate.setAuxEffectSendLevel(level)
    override fun setPreferredDevice(preferredDevice: AudioDeviceInfo?) {
        this.preferredDevice = preferredDevice
        delegate.setPreferredDevice(preferredDevice)
    }
    override fun setPlayerId(playerId: PlayerId) {
        this.playerId = playerId
        delegate.setPlayerId(playerId)
    }
    override fun canReuseAudioOutput(
        currentConfig: AudioOutputProvider.OutputConfig,
        newFormat: AudioOutputProvider.FormatConfig,
        newConfig: AudioOutputProvider.OutputConfig,
    ): Boolean = keepNative() && delegate.canReuseAudioOutput(currentConfig, newFormat, newConfig)
}

// Preserved by an explicit R8 rule so JNI works in the enhanced release APK.
private object OboeBridge {
    val available = runCatching { System.loadLibrary("bymusic_oboe") }.isSuccess
    external fun open(api: Int, rate: Int, channels: Int, floatEncoding: Boolean, deviceId: Int, exclusive: Boolean): Long
    external fun start(handle: Long): Boolean
    external fun pause(handle: Long): Boolean
    external fun close(handle: Long)
    external fun write(handle: Long, data: ByteBuffer, byteOffset: Int, frames: Int, gain: Float): Int
    external fun positionFrames(handle: Long): Long
    external fun bufferFrames(handle: Long): Long
    external fun outputFacts(handle: Long): IntArray?
}
