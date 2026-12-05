package com.sosauce.chocola.feature.library.presentation.main.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerPushGeometryTest {
    @Test
    fun phonePanelUsesFortySevenPercentWithBounds() {
        assertEquals(188, pushDrawerWidthPx(400, 160, 280))
        assertEquals(169, pushDrawerWidthPx(360, 160, 280))
        assertEquals(280, pushDrawerWidthPx(740, 160, 280))
        assertEquals(120, pushDrawerWidthPx(120, 160, 280))
    }

    @Test
    fun offscreenAndOpenAnchorsAreZeroAndFullWidth() {
        assertEquals(0, drawerPushOffsetPx(-180, -180f))
        assertEquals(180, drawerPushOffsetPx(0, -180f))
        assertEquals(0, drawerPushOffsetPx(0, Float.NaN))
    }

    @Test
    fun contentTracksTheSheetEdgeNotJustTheSettledState() {
        assertEquals(1, drawerPushOffsetPx(-179, -180f))
        assertEquals(50, drawerPushOffsetPx(-130, -180f))
        assertEquals(179, drawerPushOffsetPx(-1, -180f))
        assertEquals(0, drawerPushOffsetPx(-220, -180f))
        assertEquals(180, drawerPushOffsetPx(1, -180f))
    }
}
