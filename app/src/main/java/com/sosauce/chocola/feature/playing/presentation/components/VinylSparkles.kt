package com.sosauce.chocola.feature.playing.presentation.components

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal data class VinylSparkle(
    val x: Float,
    val y: Float,
    val radiusFraction: Float,
    val alpha: Float,
)

internal fun vinylSparkles(): List<VinylSparkle> {
    val random = Random(7193)
    val count = 56
    return List(count) { index ->
        val inHalo = index % 3 == 0
        val angle = 2 * PI * (index + random.nextFloat()) / count
        val distance = if (inHalo) {
            1f + random.nextFloat() * .15f
        } else {
            .88f + random.nextFloat() * .14f
        }
        val brightness = random.nextFloat()
        VinylSparkle(
            x = cos(angle).toFloat() * distance,
            y = sin(angle).toFloat() * distance,
            radiusFraction = .0015f + random.nextFloat() * .003f,
            alpha = (.16f + brightness * brightness * .38f) * if (inHalo) .6f else 1f,
        )
    }
}
