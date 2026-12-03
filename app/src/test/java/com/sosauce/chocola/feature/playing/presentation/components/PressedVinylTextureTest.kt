package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import org.junit.Assert.assertSame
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
    fun movingLightsStayInBoundsAndReuseSlotsAcrossRespawns() {
        val lights = PressedVinylLights()
        val dust = lights.dust.copyOf()
        val comets = lights.comets.copyOf()
        assertTrue(dust.size in 60..90)
        assertTrue(comets.size in 3..5)
        repeat(900) { frame ->
            lights.update(frame / 30f, radiusDp = 180f)
            for (index in comets.indices) {
                val comet = lights.comets[index]
                assertSame(comets[index], comet)
                assertTrue(comet.radius in .55f..0.94f)
                assertTrue(PressedVinylTexture.grooves.any { it.radius == comet.radius })
                assertTrue(comet.speed in 20f..70f && comet.angle >= 0f && comet.angle < 360f)
                assertTrue(comet.alpha in 0f..0.85f && comet.age < comet.lifetime)
            }
            for (index in dust.indices) {
                val particle = lights.dust[index]
                assertSame(dust[index], particle)
                assertTrue(particle.radius in VinylLayout.PORTRAIT_COVER_FRACTION..1.08f)
                assertTrue(particle.alpha in 0f..0.9f && particle.age < particle.lifetime)
            }
        }
    }
}
