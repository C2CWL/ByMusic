package c2cw.bymusic.feature.playing.presentation.expand

import org.junit.Assert.assertEquals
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

    @Test
    fun `legacy switches and explicit choices resolve without rewriting preferences`() {
        assertEquals(PlaybackSwipeMode.LYRICS, PlaybackSwipeMode.fromStored(null, false))
        assertEquals(PlaybackSwipeMode.TRACKS, PlaybackSwipeMode.fromStored("", true))
        assertEquals(PlaybackSwipeMode.TRACKS, PlaybackSwipeMode.fromStored("invalid", true))
        for (mode in PlaybackSwipeMode.entries) {
            assertEquals(mode, PlaybackSwipeMode.fromStored(mode.storedValue, false))
            assertEquals(mode, PlaybackSwipeMode.fromStored(mode.storedValue, true))
        }
    }

    @Test
    fun `split mode opens lyrics from either direction on cover but otherwise skips tracks`() {
        val onCover = PlaybackSwipeMode.SPLIT.target(startsOnCover = true)
        assertEquals(PlaybackSwipeTarget.OPEN_LYRICS_EITHER_DIRECTION, onCover)
        assertTrue(onCover.accepts(-80f, 0f, 48f, rtl = false))
        assertTrue(onCover.accepts(80f, 0f, 48f, rtl = true))
        assertFalse(onCover.accepts(80f, 80f, 48f, rtl = false))
        assertEquals(PlaybackSwipeTarget.TRACK, PlaybackSwipeMode.SPLIT.target(startsOnCover = false))
        assertEquals(PlaybackSwipeTarget.TRACK, PlaybackSwipeMode.TRACKS.target(startsOnCover = true))
        assertEquals(PlaybackSwipeTarget.OPEN_LYRICS, PlaybackSwipeMode.LYRICS.target(startsOnCover = false))
        assertTrue(PlaybackSwipeTarget.CLOSE_LYRICS.accepts(80f, 0f, 48f, rtl = false))
        assertFalse(PlaybackSwipeTarget.CLOSE_LYRICS.accepts(-80f, 0f, 48f, rtl = false))
    }

    @Test
    fun `round artwork corners and points outside the cover keep page gestures`() {
        val bounds = SheetRect(10f, 30f, 110f, 130f)
        assertTrue(playbackCoverHit(60f, 80f, bounds, round = true))
        assertFalse(playbackCoverHit(12f, 32f, bounds, round = true))
        assertTrue(playbackCoverHit(12f, 32f, bounds, round = false))
        assertFalse(playbackCoverHit(0f, 80f, bounds, round = false))
    }
}
