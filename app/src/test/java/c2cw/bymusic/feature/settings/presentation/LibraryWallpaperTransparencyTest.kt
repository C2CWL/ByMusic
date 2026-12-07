package c2cw.bymusic.feature.settings.presentation

import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryWallpaperTransparencyTest {
    @Test
    fun sliderEndpointsMapToFullyShownAndFullyHidden() {
        assertEquals(100, complementWallpaperPercent(0))
        assertEquals(0, complementWallpaperPercent(100))
    }

    @Test
    fun existingOpacitySettingKeepsItsVisualEffect() {
        assertEquals(78, complementWallpaperPercent(22))
        for (savedOpacity in 0..100) {
            assertEquals(savedOpacity, complementWallpaperPercent(complementWallpaperPercent(savedOpacity)))
        }
    }
}
