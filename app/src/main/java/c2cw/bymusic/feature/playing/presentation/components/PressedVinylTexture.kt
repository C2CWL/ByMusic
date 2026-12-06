package c2cw.bymusic.feature.playing.presentation.components

import c2cw.bymusic.feature.playing.presentation.VinylLayout
import kotlin.math.PI
import kotlin.math.abs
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
            val count = 103
            val seams = setOf(2, 10, 18, 30, 42, 58, 66, 81, 91, 99)
            List(count) { index ->
                val fraction = (index + random.nextFloat() * .42f) / count
                val seam = index in seams
                Groove(
                    radius = inner + fraction * (.978f - inner),
                    alpha = if (seam) .22f + random.nextFloat() * .10f else .045f + random.nextFloat() * .085f,
                    seam = seam,
                )
            }
        }

    val grain =
        Random(7193).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .050f
            val outer = .959f
            List(560) { index ->
                val angle = random.nextDouble() * 2 * PI
                val distance = sqrt(inner * inner + random.nextFloat() * (outer * outer - inner * inner))
                val coarse = index % 8 == 0
                // Upper-left / lower-right glancing light catches the static surface dust.
                val light = (.60 + .40 * abs(cos(angle - PI / 4))).toFloat()
                Speck(
                    x = cos(angle).toFloat() * distance,
                    y = sin(angle).toFloat() * distance,
                    size = if (coarse) .0026f + random.nextFloat() * .0015f else .0012f + random.nextFloat() * .0018f,
                    alpha = light * (if (coarse) .23f + random.nextFloat() * .23f else .09f + random.nextFloat() * .19f),
                )
            }
        }

    /** The reflection lags far behind the rotating label. */
    fun sheenAngle(seconds: Float): Float = (seconds.coerceAtLeast(0f) * 8f) % 360f
}
