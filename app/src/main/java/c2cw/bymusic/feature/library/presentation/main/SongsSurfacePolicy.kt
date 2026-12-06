package c2cw.bymusic.feature.library.presentation.main

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal fun songsWallpaperAlpha(opacityPercent: Int): Float =
    opacityPercent.coerceIn(0, 100) / 100f

internal fun activeSongsWallpaper(savedUri: String, enabled: Boolean, alpha: Float): String =
    savedUri.takeIf { enabled && alpha > 0f && it.startsWith("content://") }.orEmpty()

internal fun songsSurfaceColor(themeBackground: Color, wallpaper: String): Color =
    if (wallpaper.isNotEmpty() || themeBackground.luminance() < 0.5f) themeBackground
    else Color(0xFFF1F1F1)
