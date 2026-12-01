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
    /** Seconds for one brightness pulse. Each speck keeps its own pace. */
    val periodSeconds: Float,
    /** Where in its cycle this speck starts, 0..1. */
    val phase: Float,
    /** Turns per second along its groove. Slow enough that the field drifts, not spins. */
    val orbitTurnsPerSecond: Float,
)

/**
 * Starlight over the portrait record. Specks cover the groove area (just
 * outside the cover label out to the rim). Most stay visible and only pulse;
 * each one also crawls along its groove, so the field keeps drifting after
 * playback stops. A fixed seed keeps the same sky across sizes and track changes.
 */
internal fun vinylSparkles(): List<VinylSparkle> {
    val random = Random(7193)
    val count = 920
    return List(count) { index ->
        val angle = 2 * PI * random.nextFloat()
        // sqrt spreads points by area, so the middle of the disc is not empty.
        val distance = sqrt(.30f * .30f + random.nextFloat() * (.985f * .985f - .30f * .30f))
        val prominent = index % 46 == 0
        val brightness = random.nextFloat()
        val direction = if (random.nextBoolean()) 1f else -1f
        VinylSparkle(
            x = cos(angle).toFloat() * distance,
            y = sin(angle).toFloat() * distance,
            // Specks must stay a visible size on screen (a fraction of the disc radius).
            radiusFraction = if (prominent) .0036f + random.nextFloat() * .0020f else .0013f + random.nextFloat() * .0016f,
            alpha = if (prominent) {
                .66f + brightness * .30f
            } else {
                .24f + brightness * .40f
            },
            periodSeconds = 2.4f + random.nextFloat() * 4.2f,
            phase = random.nextFloat(),
            orbitTurnsPerSecond = direction * (.004f + random.nextFloat() * .014f),
        )
    }
}
