package c2cw.bymusic.feature.playing.presentation.components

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
    fun waxKeepsWarmHueAndMapsCyanToDeepBlue() {
        val cyan = portraitVinylTint(Color.hsv(180f, .8f, .8f))
        assertTrue(cyan.blue > cyan.green && cyan.green > cyan.red)
        assertTrue(cyan.green < .4f)
        assertTrue(cyan.luminance() < .13f)
        val red = portraitVinylTint(Color.Red)
        val expected = Color.hsv(0f, .86f, .58f)
        assertEquals(expected.red, red.red, .01f)
        assertEquals(expected.green, red.green, .01f)
        assertEquals(expected.blue, red.blue, .01f)
    }

    @Test
    fun missingAndNeutralCoversUseSubduedSlateFallbacks() {
        assertEquals(Color(0xFF243755), portraitVinylTint(null))
        assertEquals(Color(0xFF293546), portraitVinylTint(Color.Gray))
    }

    @Test
    fun recordSpindleButtonAndFooterKeepTheArtworkHueRatherThanDefaultingToBlue() {
        val copperSeed = Color(0xFFC07645)
        val coolSeed = Color(0xFF2356A1)
        val renderers = listOf(
            { seed: Color -> portraitVinylTint(seed) },
            { seed: Color -> portraitPlayButtonColor(portraitVinylAccent(seed)) },
            { seed: Color -> portraitVinylMetalColor(portraitVinylAccent(seed)) },
            { seed: Color -> portraitVinylFooterColor(portraitVinylAccent(seed)) },
        )
        for (render in renderers) {
            val warm = render(copperSeed)
            val cool = render(coolSeed)
            assertTrue("copper: $warm", warm.red > warm.green && warm.green > warm.blue)
            assertTrue("blue: $cool", cool.blue > cool.green && cool.green > cool.red)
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
