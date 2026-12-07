package c2cw.bymusic.core.domain.util

internal fun String.compactMusicSearchText(): String =
    if (none(Char::isWhitespace)) this else filterNot(Char::isWhitespace)

private val musicNumberBoundary = Regex("(?<=[0-9])(?=[A-Za-z])|(?<=[A-Za-z])(?=[0-9])")

internal fun String.musicSearchSpacingAlternative(): String? =
    replace(musicNumberBoundary, " ").takeIf { it != this }
