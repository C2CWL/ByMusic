package com.sosauce.chocola.feature.playing.presentation.expand

import kotlin.math.abs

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
