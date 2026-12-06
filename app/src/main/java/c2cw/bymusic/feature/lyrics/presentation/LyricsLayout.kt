package c2cw.bymusic.feature.lyrics.presentation

/**
 * Pure layout math for the lyrics page. These values keep the current line in the
 * center of the page, reserve space for system insets and the
 * control bar, and let the first and last lines reach that same focus point.
 */
object LyricsLayout {
    const val HorizontalPaddingDp = 24
    const val HeaderArtworkDp = 52
    const val CompactHeaderArtworkDp = 40
    const val HeaderArtworkCornerDp = 8
    const val HeaderVerticalPaddingDp = 8
    const val ControlBarMinHeightDp = 80
    const val ControlBarBottomGapDp = 16
    const val FadeHeightDp = 32
    const val AutoScrollResumeMs = 4_000L

    const val FocusFraction = 0.5f

    fun headerHeightDp(isLandscape: Boolean): Int {
        val artwork = if (isLandscape) CompactHeaderArtworkDp else HeaderArtworkDp
        return artwork + HeaderVerticalPaddingDp * 2
    }

    fun reservedBottomDp(navigationBarDp: Int): Int =
        ControlBarMinHeightDp + ControlBarBottomGapDp + navigationBarDp.coerceAtLeast(0)

    fun lyricsViewportHeight(
        totalHeight: Int,
        topInset: Int,
        headerHeight: Int,
        reservedBottom: Int
    ): Int = (totalHeight - topInset.coerceAtLeast(0) - headerHeight.coerceAtLeast(0) - reservedBottom.coerceAtLeast(0))
        .coerceAtLeast(0)

    /** Translate a fixed page-center coordinate to the lyric viewport. */
    fun focusY(viewportHeight: Int, pageCenter: Int? = null): Int =
        (pageCenter ?: viewportHeight / 2).coerceIn(0, viewportHeight.coerceAtLeast(0))

    /**
     * A lazy item's offset is relative to the start of content (after top padding).
     * Scroll by the distance between that item's measured center and the fixed anchor.
     */
    fun centerDelta(itemOffset: Int, itemHeight: Int, beforePadding: Int, focusY: Int): Float =
        itemOffset + beforePadding + itemHeight / 2f - focusY

    fun estimatedScrollOffset(lineHeight: Int, beforePadding: Int, focusY: Int): Int =
        beforePadding - focusY + lineHeight.coerceAtLeast(0) / 2

    fun currentLineIndex(positionMs: Long, timestampsMs: List<Int>): Int {
        if (timestampsMs.isEmpty()) return -1
        return timestampsMs.indexOfLast { positionMs >= it }
    }
}
