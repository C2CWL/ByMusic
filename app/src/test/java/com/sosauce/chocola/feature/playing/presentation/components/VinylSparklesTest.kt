package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VinylSparklesTest {

    @Test
    fun layoutIsDeterministicAndSparse() {
        val sparkles = vinylSparkles()
        assertEquals(sparkles, vinylSparkles())
        assertTrue(sparkles.size in 40..80)
        assertEquals(sparkles.size, sparkles.map { it.x to it.y }.toSet().size)
    }

    @Test
    fun particlesStayOnTheOuterRecordAndHaloOutsideBothLabels() {
        val sparkles = vinylSparkles()
        val distances = sparkles.map { hypot(it.x, it.y) }
        assertTrue(distances.all { it in .88f..1.16f })
        assertTrue(distances.any { it < 1f })
        assertTrue(distances.any { it > 1.02f })
        val labelFraction = maxOf(TURNTABLE_LABEL_FRACTION, VinylLayout.PORTRAIT_LABEL_FRACTION)
        sparkles.zip(distances).forEach { (sparkle, distance) ->
            assertTrue(distance - sparkle.radiusFraction > labelFraction)
            assertTrue(distance + sparkle.radiusFraction < 1.16f)
        }
    }

    @Test
    fun particlesVaryInSizeAndBrightnessWithinSubtleBounds() {
        val sparkles = vinylSparkles()
        assertTrue(sparkles.all { it.radiusFraction in 0.0015f..0.0045f && it.alpha in 0.09f..0.54f })
        assertTrue(sparkles.map { it.radiusFraction }.toSet().size > sparkles.size / 2)
        assertTrue(sparkles.map { it.alpha }.toSet().size > sparkles.size / 2)
    }
}
