package com.sosauce.chocola.feature.playing.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TurntableSheenTest {

    @Test
    fun lobeStopsAscendInsideZeroToOneAndPeakAtTheTwoFixedAngles() {
        for (halfWidth in listOf(TurntableSheen.WIDE_HALF_WIDTH, TurntableSheen.NARROW_HALF_WIDTH, 0.12f)) {
            val stops = TurntableSheen.lobeStops(halfWidth)
            assertEquals(0f, stops.first().first, 0f)
            assertEquals(1f, stops.last().first, 0f)
            assertEquals(0f, stops.first().second, 0f)
            assertEquals(0f, stops.last().second, 0f)
            stops.zipWithNext().forEach { (a, b) -> assertTrue("$a !< $b", a.first < b.first) }
            assertTrue(stops.all { it.second in 0f..1f })
            val key = stops.first { it.second == 1f }
            assertEquals(TurntableSheen.KEY_LOBE_DEGREES / 360f, key.first, 1e-6f)
            val fill = stops.first { it.second == TurntableSheen.FILL_LOBE_STRENGTH }
            assertEquals(TurntableSheen.FILL_LOBE_DEGREES / 360f, fill.first, 1e-6f)
        }
    }

    @Test
    fun oledDimsTheSheenByAboutTwentyPercentAndTheHaloMore() {
        assertEquals(1f, TurntableSheen.intensity(oled = false), 0f)
        assertEquals(0.8f, TurntableSheen.intensity(oled = true), 1e-6f)
        assertTrue(TurntableSheen.haloIntensity(oled = true) < TurntableSheen.haloIntensity(oled = false))
    }

    @Test
    fun groovesAreFineUnevenAndBoundedToTheRecord() {
        val radius = TurntableGrooves.radius
        assertEquals(TurntableGrooves.COUNT, radius.size)
        radius.toList().zipWithNext().forEach { (a, b) -> assertTrue(a < b) }
        assertTrue(radius.first() > TURNTABLE_LABEL_FRACTION)
        assertTrue(radius.last() < 1f)
        assertTrue(TurntableGrooves.alpha.all { it > 0f && it <= 0.15f })
        assertTrue(TurntableGrooves.alpha.toSet().size > TurntableGrooves.COUNT / 2)
        for (i in 0 until TurntableGrooves.DUST_COUNT) {
            val d = kotlin.math.hypot(TurntableGrooves.dustX[i], TurntableGrooves.dustY[i])
            assertTrue(d >= TurntableGrooves.INNER - 1e-4f && d <= TurntableGrooves.OUTER + 1e-4f)
            assertTrue(TurntableGrooves.dustAlpha[i] <= 0.2f)
        }
    }
}
