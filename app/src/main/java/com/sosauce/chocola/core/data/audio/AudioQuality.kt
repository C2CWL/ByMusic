package com.sosauce.chocola.core.data.audio

import com.sosauce.chocola.R
import java.util.Locale

/** Audio stream facts needed by the UI. Bitrate is stored in bits per second. */
data class AudioInfo(
    val format: String = "",
    val bitRate: Int = 0,
    val sampleRate: Int = 0,
    val bitDepth: Int = 0,
    val channels: Int = 0,
    val durationMillis: Long = 0L,
    val sampleMimeType: String? = null,
    val codecs: String? = null,
)

enum class AudioQuality(val labelRes: Int) {
    HI_RES(R.string.quality_hi_res),
    LOSSLESS(R.string.quality_lossless),
    LOSSY(R.string.quality_lossy),
    UNKNOWN(R.string.quality_unknown),
}

private val mpeg4AudioCodec = Regex("^mp4a\\.40\\.(\\d+)$")
// MPEG-4 AAC Main/LC/SSR/LTP, HE-AAC, ER variants, HE-AAC v2, and AAC-ELD.
private val aacAudioObjectTypes = setOf(1, 2, 3, 4, 5, 17, 19, 20, 23, 29, 39)
private val mpeg2AacCodecs = setOf("mp4a.66", "mp4a.67", "mp4a.68")

private fun identifiedCodec(info: AudioInfo): String? {
    val sampleMime = info.sampleMimeType.orEmpty().substringBefore(';').trim().lowercase(Locale.ROOT)
    val codecs = info.codecs.orEmpty().split(',').map { it.trim().lowercase(Locale.ROOT) }
    return when {
        sampleMime in setOf("audio/flac", "audio/x-flac") || "flac" in codecs -> "FLAC"
        sampleMime in setOf("audio/alac", "audio/x-alac") || "alac" in codecs -> "ALAC"
        sampleMime in setOf("audio/raw", "audio/pcm") -> "PCM"
        sampleMime in setOf("audio/ape", "audio/x-ape") -> "APE"
        sampleMime in setOf("audio/dsd", "audio/x-dsd") -> "DSD"
        sampleMime in setOf("audio/mp3", "audio/mpeg") || "mp3" in codecs -> "MP3"
        sampleMime in setOf("audio/aac", "audio/aac-adts", "audio/mp4a-latm", "audio/x-aac") ||
            codecs.any {
                it in mpeg2AacCodecs ||
                    mpeg4AudioCodec.matchEntire(it)?.groupValues?.get(1)?.toIntOrNull() in aacAudioObjectTypes
            } -> "AAC"
        sampleMime == "audio/opus" || "opus" in codecs -> "Opus"
        sampleMime == "audio/vorbis" || "vorbis" in codecs -> "Vorbis"
        sampleMime in setOf("audio/ac3", "audio/ac-3") || "ac-3" in codecs -> "AC-3"
        sampleMime in setOf("audio/eac3", "audio/e-ac-3", "audio/eac3-joc") || "ec-3" in codecs -> "E-AC-3"
        sampleMime in setOf("audio/ac4", "audio/ac-4") || "ac-4" in codecs -> "AC-4"
        sampleMime in setOf("audio/amr", "audio/3gpp", "audio/amr-wb") -> "AMR"
        else -> null
    }
}

/** A known container is useful detail, but it is not proof of its underlying codec. */
fun audioCodecLabel(info: AudioInfo): String? = identifiedCodec(info) ?: when (
    info.format.trim().removePrefix(".").lowercase(Locale.ROOT)
) {
    "m4a" -> "M4A"
    "mp4" -> "MP4"
    "mp4a" -> "MPEG-4 Audio"
    "mp3" -> "MP3"
    "flac" -> "FLAC"
    "wav", "wave" -> "WAV"
    "ogg", "oga" -> "Ogg"
    "aiff", "aif" -> "AIFF"
    "wma" -> "WMA"
    "aac" -> "AAC"
    "opus" -> "Opus"
    "ape" -> "APE"
    "amr" -> "AMR"
    "alac" -> "ALAC"
    "dsd", "dsf", "dff" -> "DSD"
    else -> if (info.codecs?.trim()?.startsWith("mp4a", ignoreCase = true) == true) "MPEG-4 Audio" else null
}

fun detectAudioQuality(info: AudioInfo): AudioQuality = when (identifiedCodec(info)) {
    "FLAC", "ALAC", "PCM", "APE", "DSD" ->
        if (info.bitDepth > 16 || info.sampleRate > 48_000) AudioQuality.HI_RES
        else AudioQuality.LOSSLESS
    "MP3", "AAC", "Opus", "Vorbis", "AC-3", "E-AC-3", "AC-4", "AMR" -> AudioQuality.LOSSY
    else -> AudioQuality.UNKNOWN
}
