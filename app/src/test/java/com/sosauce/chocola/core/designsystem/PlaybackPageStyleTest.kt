package com.sosauce.chocola.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPageStyleTest {
    @Test
    fun existingTurntablePreferenceKeepsItsLayout() {
        assertEquals(PlaybackPageStyle.VINYL, PlaybackPageStyle.restore(null, true))
        assertEquals(PlaybackPageStyle.CLASSIC, PlaybackPageStyle.restore(null, false))
        assertEquals(PlaybackPageStyle.VINYL, PlaybackPageStyle.restore(null, null))
    }

    @Test
    fun explicitSelectionWinsAndRoundTrips() {
        PlaybackPageStyle.entries.forEach { style ->
            assertEquals(style, PlaybackPageStyle.restore(style.id, false))
            assertEquals(style, PlaybackPageStyle.restore(style.id, true))
        }
    }

    @Test
    fun unsupportedStoredStyleFallsBackToExistingPreference() {
        assertEquals(PlaybackPageStyle.CLASSIC, PlaybackPageStyle.restore("future", false))
        assertEquals(PlaybackPageStyle.VINYL, PlaybackPageStyle.restore("future", true))
    }
}
