package c2cw.bymusic.feature.library.presentation.main

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class SongsSurfacePolicyTest {
    @Test
    fun storedPicturesAreOptIn() {
        val uri = "content://photos/example"
        assertEquals("", activeSongsWallpaper(uri, enabled = false))
        assertEquals(uri, activeSongsWallpaper(uri, enabled = true))
        assertEquals("", activeSongsWallpaper("file:///photo.jpg", enabled = true))
    }

    @Test
    fun defaultIsNeutralInLightModeAndPreservesDarkBackgrounds() {
        val light = Color(0xFFEFF1FA)
        val dark = Color(0xFF141418)
        assertEquals(Color(0xFFF1F1F1), songsSurfaceColor(light, ""))
        assertEquals(dark, songsSurfaceColor(dark, ""))
        assertEquals(Color.Black, songsSurfaceColor(Color.Black, ""))
        assertEquals(light, songsSurfaceColor(light, "content://photos/example"))
    }
}
