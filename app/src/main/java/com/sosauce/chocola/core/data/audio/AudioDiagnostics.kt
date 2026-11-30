package com.sosauce.chocola.core.data.audio

import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink.AudioTrackConfig
import com.sosauce.chocola.core.data.diagnostics.DiagLogger
import kotlin.OptIn

/** Low-frequency, deduplicated diagnostics for the existing Media3 audio path. */
@OptIn(UnstableApi::class)
object AudioDiagnostics {
    private const val TAG = "AudioDiagnostics"
    private const val WINDOW_MS = 10_000L
    private const val MAX_KEYS = 64
    private val seen = LinkedHashMap<String, Long>()

    fun analyticsListener(am: AudioManager?): AnalyticsListener {
        logOutputs(am)
        return object : AnalyticsListener {
            override fun onAudioDecoderInitialized(
                e: AnalyticsListener.EventTime,
                name: String,
                atMs: Long,
                initMs: Long
            ) {
                log("decoder|$name", "decoder=$name init=${initMs}ms")
            }

            override fun onAudioInputFormatChanged(
                e: AnalyticsListener.EventTime,
                format: Format,
                reuse: DecoderReuseEvaluation?
            ) {
                logInput(format)
            }

            override fun onAudioSinkError(e: AnalyticsListener.EventTime, error: Exception) {
                logError("sink|${error.javaClass.simpleName}|${error.message}",
                    "sinkError type=${error.javaClass.simpleName} message=${error.message ?: "-"}", error)
            }

            override fun onAudioCodecError(e: AnalyticsListener.EventTime, error: Exception) {
                logError("codec|${error.javaClass.simpleName}|${error.message}",
                    "codecError type=${error.javaClass.simpleName} message=${error.message ?: "-"}", error)
            }

            override fun onAudioTrackInitialized(
                e: AnalyticsListener.EventTime,
                config: AudioTrackConfig
            ) {
                logTrack(config)
                logOutputs(am)
            }
        }
    }

    private fun enabled(): Boolean = DiagLogger.isRecordingEnabled()

    private fun logInput(f: Format) {
        if (!enabled()) return
        val mime = f.sampleMimeType ?: f.codecs ?: "unknown"
        val detail = "mime=$mime codecs=${f.codecs ?: "-"} rate=${pos(f.sampleRate)} " +
            "ch=${pos(f.channelCount)} pcm=${enc(f.pcmEncoding)} depth=${depth(f.pcmEncoding)}"
        log("input|$detail", "inputFormat $detail", flush = true)
    }

    private fun logTrack(c: AudioTrackConfig) {
        if (!enabled()) return
        val detail = "sink=AudioTrack enc=${enc(c.encoding)} depth=${depth(c.encoding)} " +
            "rate=${pos(c.sampleRate)} channelConfig=${c.channelConfig} " +
            "tunneling=${c.tunneling} offload=${c.offload} buffer=${c.bufferSize}"
        log("track|$detail", "audioTrack $detail", flush = true)
    }

    private fun logOutputs(am: AudioManager?) {
        if (!enabled()) return
        if (am == null) return log("output|null", "outputDevices unavailable")
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        if (devices.isEmpty()) return log("output|none", "outputDevices none")
        devices.forEach { d ->
            val rawName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                d.productName?.toString()?.trim()
            } else {
                null
            }
            val name = rawName
                ?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotEmpty() } ?: "-"
            val detail = "type=${deviceType(d.type)} id=${d.id} name=$name"
            log("output|$detail", "outputDevice $detail")
        }
    }

    private fun log(key: String, message: String, flush: Boolean = false) {
        if (!enabled() || !dedup(key)) return
        DiagLogger.i(TAG, message)
        if (flush) DiagLogger.flushBestEffort(200)
    }

    private fun logError(key: String, message: String, error: Throwable) {
        if (!enabled() || !dedup(key)) return
        DiagLogger.e(TAG, message, error)
        DiagLogger.flushBestEffort(200)
    }

    @Synchronized
    private fun dedup(key: String): Boolean {
        val now = System.currentTimeMillis()
        val last = seen[key]
        if (last != null && now - last < WINDOW_MS) return false
        seen[key] = now
        while (seen.size > MAX_KEYS) {
            val oldest = seen.keys.firstOrNull() ?: return true
            seen.remove(oldest)
        }
        return true
    }

    private fun pos(value: Int): String = if (value > 0) value.toString() else "n/a"

    private fun enc(value: Int): String = when (value) {
        C.ENCODING_PCM_8BIT -> "pcm8"
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> "pcm16"
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> "pcm24"
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> "pcm32"
        C.ENCODING_PCM_FLOAT, C.ENCODING_PCM_FLOAT_BIG_ENDIAN -> "float"
        C.ENCODING_INVALID -> "n/a"
        else -> "raw($value)"
    }

    private fun depth(value: Int): String = when (value) {
        C.ENCODING_PCM_8BIT -> "8"
        C.ENCODING_PCM_16BIT, C.ENCODING_PCM_16BIT_BIG_ENDIAN -> "16"
        C.ENCODING_PCM_24BIT, C.ENCODING_PCM_24BIT_BIG_ENDIAN -> "24"
        C.ENCODING_PCM_32BIT, C.ENCODING_PCM_32BIT_BIG_ENDIAN -> "32"
        else -> "n/a"
    }

    private fun deviceType(type: Int): String = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "speaker"
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "wired"
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "btSco"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "btA2dp"
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET,
        AudioDeviceInfo.TYPE_USB_ACCESSORY -> "usb"

        AudioDeviceInfo.TYPE_HDMI, AudioDeviceInfo.TYPE_HDMI_ARC -> "hdmi"
        AudioDeviceInfo.TYPE_UNKNOWN -> "unknown"
        else -> "raw($type)"
    }
}
