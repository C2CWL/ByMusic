package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VinylSparklesTest {

    @Test
    fun layoutIsDeterministicAndSpreadAcrossTheRecord() {
        val sparkles = vinylSparkles()
        assertEquals(sparkles, vinylSparkles())
        assertTrue(sparkles.size in 800..1100)
        assertEquals(sparkles.size, sparkles.map { it.x to it.y }.toSet().size)
        val distances = sparkles.map { hypot(it.x.toDouble(), it.y.toDouble()) }
        // The field covers the grooves, not just a ring at the rim.
        assertTrue(distances.count { it < .5 } > sparkles.size / 8)
        assertTrue(distances.count { it > .85 } > sparkles.size / 8)
    }

    @Test
    fun particlesStayOutsideTheCoverAndInsideTheRim() {
        val sparkles = vinylSparkles()
        val labelFraction = maxOf(TURNTABLE_LABEL_FRACTION, VinylLayout.PORTRAIT_LABEL_FRACTION) / 2f
        sparkles.forEach { sparkle ->
            val distance = hypot(sparkle.x, sparkle.y)
            assertTrue(distance - sparkle.radiusFraction > labelFraction)
            assertTrue(distance + sparkle.radiusFraction < 1.02f)
        }
    }

    @Test
    fun particlesVaryAndEachKeepsItsOwnTwinkle() {
        val sparkles = vinylSparkles()
        assertTrue(sparkles.all {
            it.radiusFraction in 0.0004f..0.006f &&
                it.alpha in 0.15f..0.99f &&
                it.periodSeconds in 2.3f..6.8f &&
                it.phase in 0f..1f &&
                it.orbitTurnsPerSecond in -0.02f..0.02f &&
                it.orbitTurnsPerSecond != 0f
        })
        assertTrue(sparkles.map { it.radiusFraction }.toSet().size > sparkles.size / 2)
        assertTrue(sparkles.map { it.periodSeconds }.toSet().size > sparkles.size / 2)
        assertTrue(sparkles.count { it.orbitTurnsPerSecond > 0f } > sparkles.size / 3)
        assertTrue(sparkles.count { it.orbitTurnsPerSecond < 0f } > sparkles.size / 3)
    }
}
