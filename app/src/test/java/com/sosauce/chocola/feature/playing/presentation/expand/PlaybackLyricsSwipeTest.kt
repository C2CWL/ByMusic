package com.sosauce.chocola.feature.playing.presentation.expand

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackLyricsSwipeTest {
    @Test
    fun swipeMovesBetweenPagesAndMirrorsInRtl() {
        assertTrue(isPlaybackLyricsSwipe(-80f, 3f, 48f, showingLyrics = false, rtl = false))
        assertTrue(isPlaybackLyricsSwipe(80f, 3f, 48f, showingLyrics = true, rtl = false))
        assertTrue(isPlaybackLyricsSwipe(80f, 3f, 48f, showingLyrics = false, rtl = true))
        assertTrue(isPlaybackLyricsSwipe(-80f, 3f, 48f, showingLyrics = true, rtl = true))
        assertFalse(isPlaybackLyricsSwipe(80f, 3f, 48f, showingLyrics = false, rtl = false))
    }

    @Test
    fun shortDiagonalAndVerticalGesturesDoNotSwitch() {
        assertFalse(isPlaybackLyricsSwipe(-35f, 0f, 48f, false, false))
        assertFalse(isPlaybackLyricsSwipe(-80f, 70f, 48f, false, false))
        assertFalse(isPlaybackLyricsSwipe(-80f, 110f, 48f, false, false))
    }
}
