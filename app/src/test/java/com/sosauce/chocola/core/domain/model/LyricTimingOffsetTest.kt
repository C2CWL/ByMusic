package com.sosauce.chocola.core.domain.model

import com.sosauce.chocola.feature.lyrics.presentation.LyricsTapTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricTimingOffsetTest {
    private val raw = listOf(
        Lyrics(
            timestamp = 500,
            lineLyrics = "ab",
            id = 12,
            endTimestamp = 1500,
            words = listOf(LyricWord("a", 500, 800), LyricWord("b", 800, 1500, phonetic = "bee")),
            translation = "translation",
            phonetic = "phonetic"
        )
    )

    @Test fun delayShiftsLineWordsAndTapTogether() {
        val shifted = LyricTimingOffset.apply(raw, 100).single()
        assertEquals(600, shifted.timestamp)
        assertEquals(1600, shifted.endTimestamp)
        assertEquals(900, shifted.words[1].start)
        assertEquals(1600, shifted.words[1].end)
        assertEquals(820L, LyricsTapTarget.seekTargetMs(shifted, listOf(0..0, 1..1), 1))
        assertEquals(raw.single().id, shifted.id)
        assertEquals(raw.single().translation, shifted.translation)
        assertEquals(raw.single().phonetic, shifted.phonetic)
        assertEquals("bee", shifted.words[1].phonetic)
        assertEquals(500, raw.single().timestamp)
    }

    @Test fun advanceKeepsPreZeroTimingButClampsPlayerSeek() {
        val shifted = LyricTimingOffset.apply(raw, -700).single()
        assertEquals(-200, shifted.timestamp)
        assertEquals(100, shifted.words[1].start)
        assertEquals(0L, LyricsTapTarget.seekTargetMs(shifted, emptyList(), null))
    }

    @Test fun zeroResetUsesOriginalAndLimitsAreDefensive() {
        assertSame(raw, LyricTimingOffset.apply(raw, 0))
        assertEquals(10_500, LyricTimingOffset.apply(raw, Int.MAX_VALUE).single().timestamp)
        assertEquals(-9_500, LyricTimingOffset.apply(raw, Int.MIN_VALUE).single().timestamp)
        assertEquals(Int.MAX_VALUE, LyricTimingOffset.apply(listOf(Lyrics(Int.MAX_VALUE)), 100).single().timestamp)
    }

    @Test fun trackKeysAreStableAndDoNotRevealUriOrSharePluginOffsets() {
        val local = LyricTimingOffset.trackKey("12", "content://library/12", false)!!
        assertEquals(local, LyricTimingOffset.trackKey("13", "content://library/12", false))
        assertNotEquals(local, LyricTimingOffset.trackKey("12", "content://other/12", false))
        assertEquals(null, LyricTimingOffset.trackKey("", "", false))
        val online = LyricTimingOffset.trackKey("online:plugin:12", "https://changing/file", true)!!
        assertEquals(online, LyricTimingOffset.trackKey("online:plugin:12", "https://changed/file", true))
        assertNotEquals(online, LyricTimingOffset.trackKey("online:other:12", "https://changing/file", true))
        assertTrue(LyricTimingOffset.preferenceSuffix(local).matches(Regex("[0-9a-f]{64}")))
        assertNotEquals(LyricTimingOffset.preferenceSuffix(local), LyricTimingOffset.preferenceSuffix(online))
    }
}
