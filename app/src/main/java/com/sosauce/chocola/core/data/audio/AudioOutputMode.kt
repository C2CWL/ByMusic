package com.sosauce.chocola.core.data.audio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class AudioOutputMode(val storedValue: String, val oboeApi: Int? = null) {
    SYSTEM("system"),
    USB_MIXER("usb_mixer"),
    OBOE_AUTO("oboe_auto", 0),
    OBOE_AAUDIO("oboe_aaudio", 1),
    OBOE_OPENSL("oboe_opensles", 2),
    OBOE_USB_EXCLUSIVE("oboe_usb_exclusive", 1);

    companion object {
        fun parse(stored: String?): AudioOutputMode = entries.find { it.storedValue == stored } ?: SYSTEM
    }
}


internal enum class OutputFallbackReason {
    StreamFormat,
    NoMatchingUsbProfile,
    AndroidRefused,
    UnconfirmedPreference,
    NativeLibraryUnavailable,
    NativeOpenRejected,
    NativeDisconnected,
    AudioTrackInit,
    ExplicitRoute,
}

internal sealed interface UsbAudioStatus {
    data object Idle : UsbAudioStatus
    data object ProcessingEnabled : UsbAudioStatus
    data object NoUsbRoute : UsbAudioStatus
    data class Fallback(val reason: OutputFallbackReason) : UsbAudioStatus
    data class PreferenceAccepted(val sampleRate: Int) : UsbAudioStatus
    data class NativeMode(val exclusive: Boolean, val sampleRate: Int) : UsbAudioStatus
}

internal object AudioOutputState {
    private val _status = MutableStateFlow<UsbAudioStatus>(UsbAudioStatus.Idle)
    val status = _status.asStateFlow()
    fun publish(status: UsbAudioStatus) { _status.value = status }
    fun clearNativeMode() {
        val previous = _status.value
        if (previous is UsbAudioStatus.NativeMode) _status.compareAndSet(previous, UsbAudioStatus.Idle)
    }
}
