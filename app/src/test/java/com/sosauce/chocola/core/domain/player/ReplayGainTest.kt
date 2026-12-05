package com.sosauce.chocola.core.domain.player

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplayGainTest {
    @Test fun offAndUntaggedAreUnity() {
        val tagged = tags("REPLAYGAIN_TRACK_GAIN" to listOf("-8 dB"))
        assertEquals(1f, tagged.multiplier(ReplayGainMode.OFF), 0f)
        assertEquals(1f, tags().multiplier(ReplayGainMode.ALBUM), 0f)
        assertEquals(ReplayGainMode.OFF, ReplayGainMode.stored("invalid"))
    }

    @Test fun albumUsesAlbumGainAndFallsBackToTrack() {
        val shared = "REPLAYGAIN_TRACK_GAIN" to listOf("-6 DB")
        val both = tags(shared, "REPLAYGAIN_ALBUM_GAIN" to listOf("-12 dB"))
        assertEquals(0.5012f, both.multiplier(ReplayGainMode.TRACK), 0.0001f)
        assertEquals(0.2512f, both.multiplier(ReplayGainMode.ALBUM), 0.0001f)
        assertEquals(0.5012f, tags(shared).multiplier(ReplayGainMode.ALBUM), 0.0001f)
        assertEquals(1f, tags("REPLAYGAIN_ALBUM_GAIN" to listOf("-8 dB")).multiplier(ReplayGainMode.TRACK), 0f)
    }

    @Test fun clipsRequestedGainToKnownPeak() {
        val gain = "REPLAYGAIN_TRACK_GAIN" to listOf("+12.0 dB")
        val withPeak = tags(gain, "REPLAYGAIN_TRACK_PEAK" to listOf("0.5000"))
        assertEquals(2f, withPeak.multiplier(ReplayGainMode.TRACK), 0.0001f)
        val overFullScale = tags(gain, "REPLAYGAIN_TRACK_PEAK" to listOf("1.25"))
        assertEquals(0.8f, overFullScale.multiplier(ReplayGainMode.TRACK), 0.0001f)
        assertEquals(1f, tags(gain).multiplier(ReplayGainMode.TRACK), 0f)
    }

    @Test fun ignoresMalformedValuesAndFindsFirstValidTag() {
        val trackGain = "REPLAYGAIN_TRACK_GAIN"
        val trackPeak = "REPLAYGAIN_TRACK_PEAK"
        val parsed = tags(
            trackGain to listOf("NaN", "Infinity", "+200 dB", "dB", " +.5 dB "),
            trackPeak to listOf("NaN", "0", "-1", "Infinity", "0.5")
        )
        assertEquals(ReplayGainTag(0.5, 0.5), parsed.track)
        assertEquals(1.0593f, parsed.multiplier(ReplayGainMode.TRACK), 0.0001f)
        assertEquals(null, tags(trackGain to listOf("6 dB extra")).track)
    }

    private fun tags(vararg values: Pair<String, List<String>>): ReplayGainTags {
        val map = mapOf(*values)
        return ReplayGainTags.read { map[it].orEmpty().asSequence() }
    }
}
