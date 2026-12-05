package com.sosauce.chocola.feature.playing.presentation.expand

import kotlin.math.abs

/** Logical forward is a left swipe in LTR, a right swipe in RTL. */
internal fun isPlaybackLyricsSwipe(
    dx: Float,
    dy: Float,
    threshold: Float,
    showingLyrics: Boolean,
    rtl: Boolean,
): Boolean {
    if (abs(dx) < threshold || abs(dx) <= abs(dy) * 1.25f) return false
    val forward = (dx < 0f) != rtl
    return forward != showingLyrics
}
