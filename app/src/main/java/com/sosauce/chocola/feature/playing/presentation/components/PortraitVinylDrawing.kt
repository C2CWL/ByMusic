package com.sosauce.chocola.feature.playing.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import kotlin.math.cos
import kotlin.math.sin

/** Fixed lighting over the tinted pressing. */
internal fun Modifier.pressedVinyl(
    accent: Color,
    haloAlpha: () -> Float = { 1f },
): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val middle = Offset(size.width / 2f, size.height / 2f)
        val label = VinylLayout.PORTRAIT_COVER_FRACTION
        val rim = lerp(Color.Black, accent, .30f)
        val body = Brush.radialGradient(
            0f to portraitLabelColor,
            label to portraitLabelColor,
            (label + .005f) to accent,
            .68f to lerp(Color.Black, accent, .94f),
            .83f to lerp(Color.Black, accent, .78f),
            .94f to lerp(Color.Black, accent, .48f),
            .98f to rim,
            1f to lerp(Color.Black, rim, .42f),
            center = middle,
            radius = radius,
        )
        val surface = vinylRing(middle, radius)
        val dark = lerp(Color.Black, accent, .12f)
        val shade = Brush.sweepGradient(
            *vinylLobeStops(.62f, 0f).map { (position, opacity) ->
                position to dark.copy(alpha = opacity)
            }.toTypedArray(),
            center = middle,
        )
        val grooveColor = lerp(accent, Color.White, .70f)
        val grooveLight = Brush.sweepGradient(
            *vinylLobeStops(.38f, 1f).map { (position, opacity) ->
                position to grooveColor.copy(alpha = opacity)
            }.toTypedArray(),
            center = middle,
        )
        val haloRadius = radius * 1.065f
        val halo = Brush.radialGradient(
            0f to Color.Transparent,
            .92f to accent.copy(alpha = 0f),
            .94f to accent.copy(alpha = .21f),
            .97f to accent.copy(alpha = .075f),
            1f to accent.copy(alpha = 0f),
            center = middle,
            radius = haloRadius,
        )
        val shadowCenter = middle + Offset(0f, radius * .03f)
        val shadowRadius = radius * 1.06f
        val shadow = Brush.radialGradient(
            .93f to Color.Black.copy(alpha = .35f),
            1f to Color.Transparent,
            center = shadowCenter,
            radius = shadowRadius,
        )
        val fine = Stroke(.4.dp.toPx())
        val seam = Stroke(.6.dp.toPx())
        val grooves = PressedVinylTexture.grooves
        onDrawBehind {
            val haloOpacity = haloAlpha()
            drawCircle(shadow, shadowRadius, shadowCenter, alpha = haloOpacity)
            drawCircle(halo, haloRadius, alpha = haloOpacity)
            drawCircle(body, radius)
            clipPath(surface) {
                drawCircle(shade, radius)
                for (index in grooves.indices) {
                    val groove = grooves[index]
                    drawCircle(
                        grooveLight,
                        radius * groove.radius,
                        alpha = groove.alpha,
                        style = if (groove.seam) seam else fine,
                    )
                }
            }
        }
    }

/** Tiny matte flecks embedded in the pressing. */
internal fun Modifier.pressedVinylGrain(accent: Color = portraitVinylTint(null)): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val grain = lerp(accent, Color.White, .58f)
        val specks = PressedVinylTexture.grain
        onDrawBehind {
            for (index in specks.indices) {
                val speck = specks[index]
                drawCircle(
                    grain,
                    radius = radius * speck.size,
                    center = center + Offset(speck.x, speck.y) * radius,
                    alpha = speck.alpha,
                )
            }
        }
    }

/** Screen-space reflections driven by the shared clock, including during playback pauses. */
internal fun Modifier.pressedVinylGlints(
    accent: Color,
    elapsedSeconds: () -> Float,
): Modifier {
    val lights = PressedVinylLights()
    return drawWithCache {
        val radius = size.minDimension / 2f
        val radiusDp = radius / density
        val middle = Offset(size.width / 2f, size.height / 2f)
        val surface = vinylRing(middle, radius)
        val light = lerp(accent, Color.White, .78f)
        val sweep = Brush.sweepGradient(
            0f to light.copy(alpha = 0f),
            .0625f to light.copy(alpha = .11f),
            .125f to light.copy(alpha = 0f),
            1f to light.copy(alpha = 0f),
            center = middle,
        )
        val tail = Stroke(.65.dp.toPx(), cap = StrokeCap.Round)
        val headRadius = .43.dp.toPx()
        val radiansPerDegree = (kotlin.math.PI / 180).toFloat()
        val tailSegments = 8
        onDrawBehind {
            val elapsed = elapsedSeconds()
            lights.update(elapsed, radiusDp)
            clipPath(surface) {
                val strength = .8f - .2f * cos(elapsed * (60f * radiansPerDegree))
                rotate((elapsed * 32f) % 360f, pivot = middle) {
                    drawCircle(sweep, radius, alpha = strength)
                }
            }
            for (comet in lights.comets) {
                val strength = comet.alpha
                val track = radius * comet.radius
                val topLeft = middle - Offset(track, track)
                val bounds = Size(track * 2f, track * 2f)
                val segment = comet.tail / tailSegments
                for (index in 0 until tailSegments) {
                    val fraction = (index + 1f) / tailSegments
                    drawArc(
                        color = light,
                        startAngle = comet.angle - comet.tail + segment * index,
                        sweepAngle = segment,
                        useCenter = false,
                        topLeft = topLeft,
                        size = bounds,
                        alpha = strength * fraction * fraction * .42f,
                        style = tail,
                    )
                }
                val angle = comet.angle * radiansPerDegree
                val head = middle + Offset(cos(angle), sin(angle)) * track
                drawCircle(light, headRadius * 2f, head, alpha = strength * .18f)
                drawCircle(light, headRadius, head, alpha = strength)
            }
            for (dust in lights.dust) {
                val opacity = dust.alpha
                val point = middle + Offset(dust.x, dust.y) * radius
                val dot = dust.size * density
                if (opacity > .45f) drawCircle(light, dot * 1.9f, point, alpha = opacity * .16f)
                drawCircle(light, dot, point, alpha = opacity)
            }
        }
    }
}

private fun vinylRing(middle: Offset, radius: Float): Path =
    Path().apply {
        fillType = PathFillType.EvenOdd
        addOval(Rect(center = middle, radius = radius))
        addOval(Rect(center = middle, radius = radius * VinylLayout.PORTRAIT_COVER_FRACTION))
    }

private fun vinylLobeStops(dark: Float, bright: Float): List<Pair<Float, Float>> {
    val fill = (TurntableSheen.FILL_LOBE_DEGREES + 23f) / 360f
    val key = (TurntableSheen.KEY_LOBE_DEGREES + 23f) / 360f
    val shoulder = (dark + bright) / 2f
    return listOf(
        0f to dark,
        fill - .12f to shoulder,
        fill to bright,
        fill + .12f to shoulder,
        .5f to dark,
        key - .12f to shoulder,
        key to bright,
        key + .12f to shoulder,
        1f to dark,
    )
}
