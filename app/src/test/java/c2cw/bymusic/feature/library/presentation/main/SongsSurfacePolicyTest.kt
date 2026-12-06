package c2cw.bymusic.feature.library.presentation.main

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class SongsSurfacePolicyTest {
    @Test
    fun storedPicturesAreOptIn() {
        val uri = "content://photos/example"
        assertEquals("", activeSongsWallpaper(uri, enabled = false, alpha = 1f))
        assertEquals(uri, activeSongsWallpaper(uri, enabled = true, alpha = 1f))
        assertEquals("", activeSongsWallpaper("file:///photo.jpg", enabled = true, alpha = 1f))
    }

    @Test
    fun zeroHidesTheWallpaperAndOpacityIsClamped() {
        assertEquals("", activeSongsWallpaper("content://photos/example", enabled = true, alpha = 0f))
        assertEquals(0f, songsWallpaperAlpha(-1), 0f)
        assertEquals(0.22f, songsWallpaperAlpha(22), 0.0001f)
        assertEquals(1f, songsWallpaperAlpha(105), 0f)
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
