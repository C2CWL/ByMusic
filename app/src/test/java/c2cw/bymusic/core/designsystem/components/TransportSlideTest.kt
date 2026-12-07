package c2cw.bymusic.core.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import c2cw.bymusic.core.designsystem.NowPlayingButton
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransportSlideTest {
    private val targets = listOf(
        NowPlayingButton.PREVIOUS to Rect(0f, 0f, 48f, 48f),
        NowPlayingButton.REWIND to Rect(50f, 0f, 98f, 48f),
        NowPlayingButton.PLAY_PAUSE to Rect(100f, 0f, 160f, 48f),
        NowPlayingButton.NEXT to Rect(162f, 0f, 210f, 48f),
    )

    @Test fun selectsTheActualSlotUnderThePointer() {
        assertEquals(NowPlayingButton.PREVIOUS, transportHit(Offset(20f, 24f), targets))
        assertEquals(NowPlayingButton.PLAY_PAUSE, transportHit(Offset(122f, 24f), targets))
        assertEquals(NowPlayingButton.NEXT, transportHit(Offset(170f, 24f), targets))
    }

    @Test fun givesNoSelectionInGapsOnSeekButtonsOrOutside() {
        assertNull(transportHit(Offset(49f, 24f), targets))
        assertNull(transportHit(Offset(72f, 24f), targets))
        assertNull(transportHit(Offset(175f, 70f), targets))
        assertNull(transportHit(Offset(175f, -1f), targets))
        assertNull(transportHit(Offset(211f, 24f), targets))
    }

    @Test fun doesNotReturnAHiddenSlotOrExtendItsBounds() {
        val visible = targets.filterNot { it.first == NowPlayingButton.NEXT }
        assertNull(transportHit(Offset(174f, 24f), visible))
        assertEquals(NowPlayingButton.PLAY_PAUSE, transportHit(Offset(115f, 24f), visible))
    }
}
