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

    data class Glint(
        val x: Float,
        val y: Float,
        val size: Float,
        val period: Float,
        val phase: Float,
        val peak: Float,
    ) {
        fun intensity(seconds: Float): Float {
            val cycle = (seconds / period + phase) % 1f
            val wave = .5f - .5f * cos((cycle * 2 * PI)).toFloat()
            // A short, smooth peak; most points stay barely lit most of the time.
            return peak * (.13f + .87f * wave * wave * wave)
        }
    }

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
                    alpha = if (seam) .068f + random.nextFloat() * .047f else .019f + random.nextFloat() * .048f,
                    seam = seam,
                )
            }
        }

    val grain =
        Random(7193).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .050f
            val outer = .959f
            List(430) { index ->
                val angle = random.nextDouble() * 2 * PI
                val distance = sqrt(inner * inner + random.nextFloat() * (outer * outer - inner * inner))
                val coarse = index % 34 == 0
                Speck(
                    x = cos(angle).toFloat() * distance,
                    y = sin(angle).toFloat() * distance,
                    size = if (coarse) .0018f + random.nextFloat() * .0012f else .00065f + random.nextFloat() * .0012f,
                    alpha = if (coarse) .13f + random.nextFloat() * .11f else .024f + random.nextFloat() * .105f,
                )
            }
        }

    // Small reflected points sit on actual grooves, never wandering over the label.
    val glints =
        Random(3518).let { random ->
            val tracks = grooves.filter { it.radius in .58f..0.94f }
            List(56) { index ->
                val angle = random.nextDouble() * 2 * PI
                val distance = tracks[random.nextInt(tracks.size)].radius
                val bright = index % 9 == 0
                Glint(
                    x = cos(angle).toFloat() * distance,
                    y = sin(angle).toFloat() * distance,
                    size = if (bright) .0022f + random.nextFloat() * .0007f else .0014f + random.nextFloat() * .0007f,
                    period = 4.4f + random.nextFloat() * 4.8f,
                    phase = random.nextFloat(),
                    peak = if (bright) .43f + random.nextFloat() * .12f else .17f + random.nextFloat() * .21f,
                )
            }
        }
}
