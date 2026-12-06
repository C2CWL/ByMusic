package com.sosauce.chocola.core.data.audio

import java.net.URI
import kotlin.math.abs
import kotlin.math.sqrt

internal const val WAVEFORM_BAR_COUNT = 96
internal const val WAVEFORM_MAX_DURATION_MS = 10 * 60 * 1_000L

/** Do not send opaque content providers, online plugin URLs, or cloud picker handles to a decoder. */
internal fun isLocalWaveformUri(value: String): Boolean {
    if (value.length > 2_048) return false
    val uri = runCatching { URI(value) }.getOrNull() ?: return false
    if (uri.rawQuery != null || uri.rawFragment != null) return false
    if (uri.scheme == "file") {
        return uri.rawAuthority.isNullOrEmpty() && uri.path?.startsWith('/') == true
    }
    if (uri.scheme != "content") return false
    val segments = uri.rawPath.orEmpty().split('/').drop(1)
    return when (uri.rawAuthority) {
        "media" -> segments.size == 4 &&
            segments[0].isNotEmpty() && segments[1] == "audio" && segments[2] == "media" &&
            segments[3].toLongOrNull()?.let { it >= 0 } == true
        "com.android.externalstorage.documents" ->
            segments.size == 2 && segments[0] == "document" && segments[1].isNotEmpty() ||
                segments.size == 4 && segments[0] == "tree" && segments[1].isNotEmpty() &&
                segments[2] == "document" && segments[3].isNotEmpty()
        "com.android.providers.media.documents" -> segments.size == 2 &&
            segments[0] == "document" && MEDIA_DOCUMENT_AUDIO.matches(segments[1])
        "com.android.providers.downloads.documents" -> segments.size == 2 &&
            segments[0] == "document" && RAW_DOWNLOAD.matches(segments[1])
        else -> false
    }
}

private val MEDIA_DOCUMENT_AUDIO = Regex("audio(?:%3a|:)[0-9]+", RegexOption.IGNORE_CASE)
private val RAW_DOWNLOAD = Regex("raw(?:%3a|:)(?:%2f).+", RegexOption.IGNORE_CASE)

/** Fixed-size peak envelope across presentation timestamps; no decoded PCM is kept in memory. */
internal class WaveformEnvelope(private val durationUs: Long) {
    private val peaks = FloatArray(WAVEFORM_BAR_COUNT)
    private val populated = BooleanArray(WAVEFORM_BAR_COUNT)

    fun add(timeUs: Long, amplitude: Float) {
        if (timeUs !in 0..durationUs || !amplitude.isFinite()) return
        val index = ((timeUs * peaks.size) / durationUs).toInt().coerceAtMost(peaks.lastIndex)
        populated[index] = true
        peaks[index] = maxOf(peaks[index], abs(amplitude).coerceAtMost(1f))
    }

    fun finish(): FloatArray? {
        if (populated.count { it } < peaks.size * 9 / 10) return null
        val peak = peaks.max()
        if (peak <= 0f) return peaks.copyOf()
        return FloatArray(peaks.size) { sqrt(peaks[it] / peak) }
    }
}
