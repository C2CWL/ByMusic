package com.sosauce.chocola.feature.playing.presentation.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

internal data class VinylSparkle(
    val x: Float,
    val y: Float,
    val radiusFraction: Float,
    val alpha: Float,
    /** Seconds for one fade in and out. Each speck keeps its own pace. */
    val periodSeconds: Float,
    /** Where in its cycle this speck starts, 0..1. */
    val phase: Float,
)

/**
 * Starlight over the spinning record. Specks cover the groove area (just
 * outside the cover label out to the rim) and each one fades on its own
 * clock, so the field keeps moving after playback stops. A fixed seed keeps
 * the same sky across sizes and track changes.
 */
internal fun vinylSparkles(): List<VinylSparkle> {
    val random = Random(7193)
    val count = 260
    return List(count) { index ->
        val angle = 2 * PI * random.nextFloat()
        // sqrt spreads points by area, so the middle of the disc is not empty.
        val distance = sqrt(.28f * .28f + random.nextFloat() * (.99f * .99f - .28f * .28f))
        val prominent = index % 18 == 0
        val brightness = random.nextFloat()
        VinylSparkle(
            x = cos(angle).toFloat() * distance,
            y = sin(angle).toFloat() * distance,
            radiusFraction = if (prominent) .0032f + random.nextFloat() * .0024f else .0011f + random.nextFloat() * .0016f,
            alpha = if (prominent) {
                .55f + brightness * .4f
            } else {
                .10f + brightness * brightness * .42f
            },
            periodSeconds = 1.6f + random.nextFloat() * 2.6f,
            phase = random.nextFloat(),
        )
    }
}
