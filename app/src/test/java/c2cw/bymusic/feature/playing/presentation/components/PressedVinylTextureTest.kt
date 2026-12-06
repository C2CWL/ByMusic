package c2cw.bymusic.feature.playing.presentation.components

import c2cw.bymusic.feature.playing.presentation.VinylLayout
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
        assertTrue(grooves.count { it.seam } in 8..12)
        assertTrue(grooves.filter { it.seam }.all { it.alpha in .22f..0.32f })
        assertTrue(grooves.filterNot { it.seam }.all { it.alpha in .045f..0.13f })
    }

    @Test
    fun grainIsFineAndNeverTouchesTheLabelOrRim() {
        val grain = PressedVinylTexture.grain
        assertTrue(grain.size in 500..650)
        assertTrue(grain.count { it.alpha >= .24f && it.size >= .0026f } >= 30)
        assertTrue(grain.count { it.alpha > .34f } < grain.size / 7)
        assertTrue(
            grain.all {
                val radius = hypot(it.x, it.y)
                radius - it.size > VinylLayout.PORTRAIT_COVER_FRACTION && radius + it.size < .98f &&
                    it.size in .0012f..0.0041f && it.alpha in .05f..0.46f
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
