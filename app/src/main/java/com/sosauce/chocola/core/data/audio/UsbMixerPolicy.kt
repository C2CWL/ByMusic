package com.sosauce.chocola.core.data.audio

/** A match describes the PCM actually sent to AudioTrack, not the source file's advertised quality. */
internal data class UsbPcmFormat(val encoding: Int, val sampleRate: Int, val channelMask: Int)

internal data class UsbMixerProfile<T>(
    val platformProfile: T,
    val bitPerfect: Boolean,
    val format: UsbPcmFormat,
)

internal fun <T> exactUsbMixerProfile(
    output: UsbPcmFormat,
    supported: List<UsbMixerProfile<T>>,
): T? = supported.firstOrNull { it.bitPerfect && it.format == output }?.platformProfile
