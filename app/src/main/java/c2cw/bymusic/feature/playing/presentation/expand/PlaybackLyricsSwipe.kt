package c2cw.bymusic.feature.playing.presentation.expand

import kotlin.math.abs

internal enum class PlaybackSwipeMode(val storedValue: String) {
    LYRICS("lyrics"),
    TRACKS("tracks"),
    SPLIT("cover_lyrics");

    fun target(startsOnCover: Boolean): PlaybackSwipeTarget = when (this) {
        LYRICS -> PlaybackSwipeTarget.OPEN_LYRICS
        TRACKS -> PlaybackSwipeTarget.TRACK
        SPLIT -> if (startsOnCover) PlaybackSwipeTarget.OPEN_LYRICS_EITHER_DIRECTION else PlaybackSwipeTarget.TRACK
    }

    companion object {
        fun fromStored(value: String?, legacySwipeToTrack: Boolean): PlaybackSwipeMode =
            entries.firstOrNull { it.storedValue == value }
                ?: if (legacySwipeToTrack) TRACKS else LYRICS
    }
}

internal enum class PlaybackSwipeTarget { OPEN_LYRICS, OPEN_LYRICS_EITHER_DIRECTION, TRACK, CLOSE_LYRICS }

internal fun playbackCoverHit(x: Float, y: Float, bounds: SheetRect, round: Boolean): Boolean {
    if (bounds.width <= 0f || bounds.height <= 0f ||
        x !in bounds.left..bounds.right || y !in bounds.top..bounds.bottom
    ) return false
    if (!round) return true
    val dx = (x - bounds.centerX) / (bounds.width * .5f)
    val dy = (y - bounds.centerY) / (bounds.height * .5f)
    return dx * dx + dy * dy <= 1f
}

/** Logical forward is a left swipe in LTR, a right swipe in RTL. */
internal fun isPlaybackSwipeForward(dx: Float, rtl: Boolean): Boolean = (dx < 0f) != rtl

internal fun acceptsPlaybackSwipe(
    dx: Float,
    dy: Float,
    threshold: Float,
    showingLyrics: Boolean,
    rtl: Boolean,
    changesTrack: Boolean = false,
): Boolean {
    if (abs(dx) < threshold || abs(dx) <= abs(dy) * 1.25f) return false
    if (changesTrack && !showingLyrics) return true
    return isPlaybackSwipeForward(dx, rtl) != showingLyrics
}


internal fun PlaybackSwipeTarget.accepts(dx: Float, dy: Float, threshold: Float, rtl: Boolean) =
    acceptsPlaybackSwipe(
        dx = dx,
        dy = dy,
        threshold = threshold,
        showingLyrics = this == PlaybackSwipeTarget.CLOSE_LYRICS,
        rtl = rtl,
        changesTrack = this == PlaybackSwipeTarget.TRACK ||
            this == PlaybackSwipeTarget.OPEN_LYRICS_EITHER_DIRECTION,
    )
