package c2cw.bymusic.feature.settings.presentation

/** The renderer and the saved preference still use opacity; the settings slider uses transparency. */
internal fun complementWallpaperPercent(percent: Int): Int = 100 - percent.coerceIn(0, 100)
