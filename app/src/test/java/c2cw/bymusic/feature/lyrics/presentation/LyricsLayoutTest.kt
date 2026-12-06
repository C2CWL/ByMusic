package c2cw.bymusic.feature.lyrics.presentation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsLayoutTest {

    @Test
    fun viewportSubtractsStatusHeaderAndControlInsets() {
        val viewport = LyricsLayout.lyricsViewportHeight(
            totalHeight = 2000,
            topInset = 80,
            headerHeight = 68,
            reservedBottom = 160
        )
        assertEquals(2000 - 80 - 68 - 160, viewport)
        assertTrue(viewport > 0)
    }

    @Test
    fun reservedBottomIncludesNavigationBar() {
        val noNav = LyricsLayout.reservedBottomDp(navigationBarDp = 0)
        val withNav = LyricsLayout.reservedBottomDp(navigationBarDp = 48)
        assertEquals(LyricsLayout.ControlBarMinHeightDp + LyricsLayout.ControlBarBottomGapDp, noNav)
        assertEquals(noNav + 48, withNav)
        assertTrue(withNav > noNav)
    }

    @Test
    fun pageCenterWinsOverViewportCenterWhenHeaderAndFooterDiffer() {
        assertEquals(450, LyricsLayout.focusY(800, pageCenter = 450))
        assertEquals(400, LyricsLayout.focusY(800))
        assertEquals(800, LyricsLayout.focusY(800, pageCenter = 900))
        assertEquals(0, LyricsLayout.focusY(0, pageCenter = 900))
    }

    @Test
    fun eachMeasuredLineCentersOnTheSameAnchorDespiteWrapping() {
        val center = 470
        val beforePadding = 500
        for (height in listOf(42, 81, 156, 301)) {
            val delta = LyricsLayout.centerDelta(200, height, beforePadding, center)
            assertEquals(delta, 200 + beforePadding + height / 2f - center, 0.01f)
            val offset = LyricsLayout.estimatedScrollOffset(height, beforePadding, center)
            assertTrue(kotlin.math.abs(LyricsLayout.centerDelta(-offset, height, beforePadding, center)) <= .5f)
        }
    }

    @Test
    fun controlBarReservationIsIndependentOfLyricsViewport() {
        val total = 1600
        val reserved = LyricsLayout.reservedBottomDp(24)
        val viewport = LyricsLayout.lyricsViewportHeight(total, 60, 68, reserved)
        assertEquals(total, 60 + 68 + viewport + reserved)
        assertTrue(reserved >= LyricsLayout.ControlBarMinHeightDp)
    }

    @Test
    fun currentLineIndexUsesInclusiveStartAndDoesNotChooseFutureLines() {
        val times = listOf(0, 1000, 2500)
        assertEquals(-1, LyricsLayout.currentLineIndex(0, emptyList()))
        assertEquals(0, LyricsLayout.currentLineIndex(0, times))
        assertEquals(0, LyricsLayout.currentLineIndex(999, times))
        assertEquals(1, LyricsLayout.currentLineIndex(1000, times))
        assertEquals(1, LyricsLayout.currentLineIndex(2499, times))
        assertEquals(2, LyricsLayout.currentLineIndex(2500, times))
        assertEquals(0, LyricsLayout.currentLineIndex(200, times))
    }

    @Test
    fun headerIsShorterInLandscape() {
        assertTrue(LyricsLayout.headerHeightDp(isLandscape = true) < LyricsLayout.headerHeightDp(isLandscape = false))
    }
}
