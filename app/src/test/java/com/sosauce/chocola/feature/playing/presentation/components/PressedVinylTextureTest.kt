package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class PressedVinylTextureTest {
    @Test
    fun fineGroovesStartAfterTheLabelAndLeaveARim() {
        val grooves = PressedVinylTexture.grooves
        assertTrue(grooves.zipWithNext().all { (inner, outer) -> inner.radius < outer.radius })
        assertTrue(grooves.first().radius > VinylLayout.PORTRAIT_COVER_FRACTION + .02f)
        assertTrue(grooves.last().radius < .99f)
        assertTrue(grooves.count { it.seam } in 4..10)
        assertTrue(grooves.all { it.alpha in .01f..0.12f })
    }

    @Test
    fun grainIsFineAndNeverTouchesTheLabelOrRim() {
        val grain = PressedVinylTexture.grain
        assertTrue(grain.isNotEmpty())
        assertTrue(grain.count { it.alpha > .13f } < grain.size / 15)
        assertTrue(
            grain.all {
                val radius = hypot(it.x, it.y)
                radius - it.size > VinylLayout.PORTRAIT_COVER_FRACTION && radius + it.size < .98f &&
                    it.size in .0005f..0.003f && it.alpha in .02f..0.24f
            },
        )
    }

    @Test
    fun reflectionMovesSlowlyAndWrapsWithoutAJump() {
        assertEquals(0f, PressedVinylTexture.sheenAngle(-1f), .001f)
        assertEquals(8f, PressedVinylTexture.sheenAngle(1f), .001f)
        assertEquals(180f, PressedVinylTexture.sheenAngle(22.5f), .001f)
        assertEquals(0f, PressedVinylTexture.sheenAngle(45f), .001f)
        assertEquals(8f, PressedVinylTexture.sheenAngle(46f), .001f)
    }
}
