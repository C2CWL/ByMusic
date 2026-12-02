package com.sosauce.chocola.feature.playing.presentation.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitVinylColorsTest {
    @Test
    fun grayAndMissingCoversDontInventASaturatedHue() {
        val neutral = portraitVinylAccent(null)
        for (seed in listOf(Color.Black, Color.Gray, Color.White, Color(0xFF302F31))) {
            assertEquals(neutral, portraitVinylAccent(seed))
        }
    }

    @Test
    fun reflectedLightKeepsTheHueButBoundsIntensity() {
        val blue = portraitVinylAccent(Color(0xFF031238))
        val red = portraitVinylAccent(Color(0xFFFF3300))
        assertTrue(blue.blue > blue.green && blue.green > blue.red)
        assertTrue(red.red > red.green && red.green > red.blue)
        for (accent in listOf(blue, red, portraitVinylAccent(Color.Green))) {
            assertTrue(maxOf(accent.red, accent.green, accent.blue) < .78f)
            assertTrue(minOf(accent.red, accent.green, accent.blue) > .13f)
        }
    }

    @Test
    fun darkPlayGlyphHasAtLeastThreeToOneContrastAcrossCoverHues() {
        val glyphLuminance = Color(0xFF151515).luminance()
        for (hue in 0 until 360 step 5) {
            val accent = portraitVinylAccent(Color.hsv(hue.toFloat(), 1f, 1f))
            val buttonLuminance = portraitPlayButtonColor(accent).luminance()
            val contrast = (buttonLuminance + .05f) / (glyphLuminance + .05f)
            assertTrue("hue $hue has contrast $contrast", contrast >= 3f)
        }
    }
}
