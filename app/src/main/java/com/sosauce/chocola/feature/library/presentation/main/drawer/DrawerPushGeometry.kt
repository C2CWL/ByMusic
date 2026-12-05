package com.sosauce.chocola.feature.library.presentation.main.drawer

import kotlin.math.roundToInt

internal fun pushDrawerWidthPx(viewportWidth: Int, minimumWidth: Int, maximumWidth: Int): Int =
    (viewportWidth * 0.47f).roundToInt()
        .coerceIn(minimumWidth, maximumWidth)
        .coerceAtMost(viewportWidth)

/** Uses the very same rounded edge as the moving sheet so there is no seam mid-swipe. */
internal fun drawerPushOffsetPx(sheetOffset: Int, closedAnchor: Float): Int {
    if (!closedAnchor.isFinite() || closedAnchor >= 0f) return 0
    val width = (-closedAnchor).roundToInt()
    return (width + sheetOffset).coerceIn(0, width)
}
