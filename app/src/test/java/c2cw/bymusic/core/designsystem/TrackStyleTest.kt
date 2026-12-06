package c2cw.bymusic.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackStyleTest {
    @Test
    fun removedWaveformSelectionUsesTheStraightTrack() {
        assertEquals(TrackStyle.STRAIGHT, TrackStyle.fromStored("Waveform"))
    }

    @Test
    fun remainingStylesKeepTheirSelection() {
        assertEquals(TrackStyle.WAVY, TrackStyle.fromStored(TrackStyle.WAVY))
        assertEquals(TrackStyle.STRAIGHT, TrackStyle.fromStored(TrackStyle.STRAIGHT))
    }
}
