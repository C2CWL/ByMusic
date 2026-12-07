package c2cw.bymusic.feature.playing.presentation.components

import c2cw.bymusic.core.domain.player.PlaybackOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackOrderControlTest {
    @Test fun stationaryHoldLeavesMenuOpenForTap() {
        assertEquals(PlaybackOrderRelease(null, true), playbackOrderRelease(false, null))
    }

    @Test fun slideOnlyCommitsTheModeAtRelease() {
        PlaybackOrder.entries.forEach { mode ->
            assertEquals(PlaybackOrderRelease(mode, false), playbackOrderRelease(true, mode))
        }
    }

    @Test fun draggingOutOfTheMenuCancelsTheSelection() {
        assertEquals(PlaybackOrderRelease(null, false), playbackOrderRelease(true, null))
    }
}
