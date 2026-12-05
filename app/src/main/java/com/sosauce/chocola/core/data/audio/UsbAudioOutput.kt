package com.sosauce.chocola.core.data.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioMixerAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.audio.AudioOutput
import androidx.media3.exoplayer.audio.AudioOutputProvider
import androidx.media3.exoplayer.audio.ForwardingAudioOutput
import androidx.media3.exoplayer.audio.ForwardingAudioOutputProvider

/**
 * Offers the precise Media3 PCM output format to Android's USB mixer. This does not
 * pin the device, bypass the Android routing policy, or claim an exclusive session.
 */
@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@UnstableApi
internal class UsbAudioOutput(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lock = Any()
    private var requested = false
    private var processingEnabled = false
    private var registered = false

    private class Lease(
        val attributes: AudioAttributes,
        val device: AudioDeviceInfo,
        val profile: AudioMixerAttributes,
    )

    private var current: Lease? = null
    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            synchronized(lock) {
                val lease = current ?: return
                if (removedDevices.any { it.id == lease.device.id }) {
                    releaseLocked(lease, UsbAudioStatus.NoUsbRoute)
                }
            }
        }
    }

    fun updatePreference(enabled: Boolean, processingEnabled: Boolean) {
        synchronized(lock) {
            if (requested == enabled && this.processingEnabled == processingEnabled) return
            requested = enabled
            this.processingEnabled = processingEnabled
            if (!enabled || processingEnabled) {
                val fallback = if (enabled) UsbAudioStatus.ProcessingEnabled else UsbAudioStatus.Idle
                releaseLocked(current, fallback)
            }
            if (enabled && !registered) {
                registered = runCatching {
                    audioManager.registerAudioDeviceCallback(deviceCallback, mainHandler)
                }.isSuccess
            } else if (!enabled && registered) {
                audioManager.unregisterAudioDeviceCallback(deviceCallback)
                registered = false
            }
        }
    }

    fun close() = updatePreference(enabled = false, processingEnabled = false)

    fun provider(fallback: AudioOutputProvider): AudioOutputProvider = object : ForwardingAudioOutputProvider(fallback) {
        override fun getAudioOutput(config: AudioOutputProvider.OutputConfig): AudioOutput {
            val lease = requestFor(config) ?: return super.getAudioOutput(config)
            val output = try {
                super.getAudioOutput(config)
            } catch (_: AudioOutputProvider.InitializationException) {
                release(lease, UsbAudioStatus.Fallback(OutputFallbackReason.AudioTrackInit))
                // A DAC or route can disappear between negotiation and AudioTrack initialization.
                return super.getAudioOutput(config)
            }
            return object : ForwardingAudioOutput(output) {
                override fun release() {
                    try {
                        super.release()
                    } finally {
                        this@UsbAudioOutput.release(lease, UsbAudioStatus.Idle)
                    }
                }
            }
        }
    }

    private fun requestFor(config: AudioOutputProvider.OutputConfig): Lease? = synchronized(lock) {
        if (!requested || processingEnabled) return@synchronized null
        releaseLocked(current, UsbAudioStatus.Idle)
        if (config.isOffload || config.isTunneling || config.virtualDeviceId != C.INDEX_UNSET ||
            !Util.isEncodingLinearPcm(config.encoding)
        ) {
            AudioOutputState.publish(UsbAudioStatus.Fallback(OutputFallbackReason.StreamFormat))
            return@synchronized null
        }

        val attributes = config.audioAttributes.platformAudioAttributes
        // Look at the intended media route, not all connected devices: never steal playback
        // from a Bluetooth device or opt into a duplicated/multi-device output.
        val device = runCatching {
            audioManager.getAudioDevicesForAttributes(attributes).singleOrNull()?.takeIf {
                it.isSink && (it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET)
            }
        }.getOrNull()
        if (device == null) {
            AudioOutputState.publish(UsbAudioStatus.NoUsbRoute)
            return@synchronized null
        }
        val output = UsbPcmFormat(config.encoding, config.sampleRate, config.channelMask)
        val profile = runCatching {
            exactUsbMixerProfile(output, audioManager.getSupportedMixerAttributes(device).map {
                UsbMixerProfile(
                    it,
                    it.mixerBehavior == AudioMixerAttributes.MIXER_BEHAVIOR_BIT_PERFECT,
                    UsbPcmFormat(it.format.encoding, it.format.sampleRate, it.format.channelMask)
                )
            })
        }.getOrNull()
        if (profile == null) {
            AudioOutputState.publish(UsbAudioStatus.Fallback(OutputFallbackReason.NoMatchingUsbProfile))
            return@synchronized null
        }

        if (!setPreferred(attributes, device, profile)) {
            AudioOutputState.publish(UsbAudioStatus.Fallback(OutputFallbackReason.AndroidRefused))
            return@synchronized null
        }

        val lease = Lease(attributes, device, profile)
        current = lease
        if (runCatching { audioManager.getPreferredMixerAttributes(attributes, device) }.getOrNull() != profile) {
            releaseLocked(lease, UsbAudioStatus.Fallback(OutputFallbackReason.UnconfirmedPreference))
            return@synchronized null
        }
        AudioOutputState.publish(UsbAudioStatus.PreferenceAccepted(config.sampleRate))
        lease
    }

    @SuppressLint("MissingPermission") // Normal permission declared in the manifest.
    private fun setPreferred(attributes: AudioAttributes, device: AudioDeviceInfo, profile: AudioMixerAttributes): Boolean =
        runCatching { audioManager.setPreferredMixerAttributes(attributes, device, profile) }.getOrDefault(false)

    private fun release(lease: Lease, next: UsbAudioStatus) = synchronized(lock) {
        releaseLocked(lease, next)
    }

    @SuppressLint("MissingPermission")
    private fun releaseLocked(lease: Lease?, next: UsbAudioStatus) {
        // Media3 can finish releasing the previous track after preparing its replacement.
        if (lease !== current) return
        current = null
        if (lease != null) {
            runCatching {
                if (audioManager.getPreferredMixerAttributes(lease.attributes, lease.device) == lease.profile) {
                    audioManager.clearPreferredMixerAttributes(lease.attributes, lease.device)
                }
            }
        }
        AudioOutputState.publish(next)
    }

}
