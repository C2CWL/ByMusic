package com.sosauce.chocola.feature.playing.presentation.expand

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackLyricsSwipeTest {
    @Test
    fun swipeMovesBetweenPagesAndMirrorsInRtl() {
        assertTrue(acceptsPlaybackSwipe(-80f, 3f, 48f, showingLyrics = false, rtl = false))
        assertTrue(acceptsPlaybackSwipe(80f, 3f, 48f, showingLyrics = true, rtl = false))
        assertTrue(acceptsPlaybackSwipe(80f, 3f, 48f, showingLyrics = false, rtl = true))
        assertTrue(acceptsPlaybackSwipe(-80f, 3f, 48f, showingLyrics = true, rtl = true))
        assertFalse(acceptsPlaybackSwipe(80f, 3f, 48f, showingLyrics = false, rtl = false))
    }

    @Test
    fun trackSwitchModeAcceptsBothDirectionsOnlyOnThePlaybackPage() {
        assertTrue(acceptsPlaybackSwipe(-80f, 0f, 48f, false, false, changesTrack = true))
        assertTrue(acceptsPlaybackSwipe(80f, 0f, 48f, false, false, changesTrack = true))
        assertFalse(acceptsPlaybackSwipe(-80f, 0f, 48f, true, false, changesTrack = true))
        assertTrue(acceptsPlaybackSwipe(80f, 0f, 48f, true, false, changesTrack = true))
    }

    @Test
    fun shortDiagonalAndVerticalGesturesDoNotSwitch() {
        assertFalse(acceptsPlaybackSwipe(-35f, 0f, 48f, false, false))
        assertFalse(acceptsPlaybackSwipe(-80f, 70f, 48f, false, false))
        assertFalse(acceptsPlaybackSwipe(-80f, 110f, 48f, false, false))
    }
}
