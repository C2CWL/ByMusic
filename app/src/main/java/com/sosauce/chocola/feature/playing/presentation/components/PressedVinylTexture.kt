package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** A deterministic pressing shared by the player and the lyrics transition. */
internal object PressedVinylTexture {
    data class Groove(
        val radius: Float,
        val alpha: Float,
        val seam: Boolean,
    )

    data class Speck(
        val x: Float,
        val y: Float,
        val size: Float,
        val alpha: Float,
    )

    val grooves =
        Random(719).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .028f
            val count = 122
            val seams = setOf(2, 11, 29, 54, 81, 103, 115)
            List(count) { index ->
                val fraction = (index + random.nextFloat() * .42f) / count
                val seam = index in seams
                Groove(
                    radius = inner + fraction * (.978f - inner),
                    alpha = if (seam) .070f + random.nextFloat() * .040f else .022f + random.nextFloat() * .048f,
                    seam = seam,
                )
            }
        }

    val grain =
        Random(7193).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .050f
            val outer = .959f
            List(270) { index ->
                val angle = random.nextDouble() * 2 * PI
                val distance = sqrt(inner * inner + random.nextFloat() * (outer * outer - inner * inner))
                val coarse = index % 34 == 0
                Speck(
                    x = cos(angle).toFloat() * distance,
                    y = sin(angle).toFloat() * distance,
                    size = if (coarse) .0018f + random.nextFloat() * .0012f else .00065f + random.nextFloat() * .0012f,
                    alpha = if (coarse) .10f + random.nextFloat() * .12f else .020f + random.nextFloat() * .060f,
                )
            }
        }

    /** The reflection lags far behind the rotating label. */
    fun sheenAngle(seconds: Float): Float = (seconds.coerceAtLeast(0f) * 8f) % 360f
}
