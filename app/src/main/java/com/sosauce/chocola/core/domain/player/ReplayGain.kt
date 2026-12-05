package com.sosauce.chocola.core.domain.player

import kotlin.math.pow

internal enum class ReplayGainMode {
    OFF, TRACK, ALBUM;

    companion object {
        fun stored(value: String?) = entries.firstOrNull { it.name == value } ?: OFF
    }
}

internal data class ReplayGainTag(val decibels: Double, val peak: Double?)

internal data class ReplayGainTags(val track: ReplayGainTag? = null, val album: ReplayGainTag? = null) {
    fun multiplier(mode: ReplayGainMode): Float {
        val tag = when (mode) {
            ReplayGainMode.OFF -> null
            ReplayGainMode.TRACK -> track
            ReplayGainMode.ALBUM -> album ?: track
        } ?: return 1f

        val requested = 10.0.pow(tag.decibels / 20.0)
        // No peak tag means no headroom is known. Still allow attenuation.
        val headroom = 1.0 / (tag.peak ?: 1.0)
        return minOf(requested, headroom).toFloat()
    }

    companion object {
        private val gainPattern = Regex("""([+-]?(?:\d+(?:\.\d*)?|\.\d+))\s*(?:dB)?""", RegexOption.IGNORE_CASE)

        fun read(readValues: (String) -> Sequence<String>): ReplayGainTags {
            fun readTag(scope: String): ReplayGainTag? {
                val decibels = readValues("REPLAYGAIN_${scope}_GAIN")
                    .mapNotNull { value ->
                        gainPattern.matchEntire(value.trim())?.groupValues?.get(1)?.toDoubleOrNull()
                            ?.takeIf { it in -60.0..24.0 }
                    }
                    .firstOrNull() ?: return null
                val peak = readValues("REPLAYGAIN_${scope}_PEAK")
                    .mapNotNull { it.trim().toDoubleOrNull()?.takeIf { peak -> peak.isFinite() && peak > 0.0 } }
                    .firstOrNull()
                return ReplayGainTag(decibels, peak)
            }
            return ReplayGainTags(track = readTag("TRACK"), album = readTag("ALBUM"))
        }
    }
}
