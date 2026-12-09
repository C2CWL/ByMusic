package c2cw.bymusic.feature.playing.presentation

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImmersiveOverlayTest {
    @Test
    fun lightAndDarkChromeStayReadableOverExtremeArtwork() {
        val light = immersiveOverlayAlphas(dark = false, oled = false)
        val dark = immersiveOverlayAlphas(dark = true, oled = false)
        val lightPage = Color(0xFFF9F8FC)
        val darkPage = Color(0xFF19181C)
        for (alpha in listOf(light.top, light.middle, light.bottom)) {
            val behindText = lightPage.copy(alpha = alpha).compositeOver(Color.Black)
            assertTrue(contrast(Color(0xFF201F24), behindText) >= 4.5f)
        }
        for (alpha in listOf(dark.top, dark.middle, dark.bottom)) {
            val behindText = darkPage.copy(alpha = alpha).compositeOver(Color.White)
            assertTrue(contrast(Color(0xFFF6F5FA), behindText) >= 4.5f)
        }
    }

    @Test
    fun oledMakesOnlyTheBottomOpaqueAndDoesNotAffectLightMode() {
        val oled = immersiveOverlayAlphas(dark = true, oled = true)
        val dark = immersiveOverlayAlphas(dark = true, oled = false)
        assertEquals(dark.top, oled.top, 0f)
        assertEquals(dark.middle, oled.middle, 0f)
        assertEquals(1f, oled.bottom, 0f)
        assertEquals(immersiveOverlayAlphas(false, false), immersiveOverlayAlphas(false, true))
    }

    private fun contrast(a: Color, b: Color): Float {
        val low = minOf(a.luminance(), b.luminance())
        val high = maxOf(a.luminance(), b.luminance())
        return (high + .05f) / (low + .05f)
    }
}
