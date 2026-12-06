package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import c2cw.bymusic.feature.playing.presentation.VinylLayout

/** Fixed lighting over the tinted pressing. */
internal fun Modifier.pressedVinyl(
    accent: Color,
    haloAlpha: () -> Float = { 1f },
): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val middle = Offset(size.width / 2f, size.height / 2f)
        val label = VinylLayout.PORTRAIT_COVER_FRACTION
        // Keep each pressing's artwork hue all the way from the dark lip to the lit ridge.
        val deepest = lerp(Color.Black, accent, .13f)
        val innerChannel = lerp(deepest, accent, .91f)
        val mainWax = lerp(deepest, accent, .75f)
        val outerWax = lerp(deepest, accent, .48f)
        val grooveSeat = lerp(deepest, accent, .62f)
        val body = Brush.radialGradient(
            0f to portraitLabelColor,
            (label - .003f) to portraitLabelColor,
            label to grooveSeat,
            (label + .024f) to innerChannel,
            .61f to mainWax,
            .71f to lerp(mainWax, deepest, .29f),
            .79f to lerp(mainWax, accent, .22f),
            .875f to mainWax,
            .93f to outerWax,
            .98f to deepest,
            1f to deepest,
            center = middle,
            radius = radius,
        )
        val surface = vinylRing(middle, radius)
        val softLight = lerp(accent, Color.White, .59f)
        // Screen-space lighting falls across the grooves, rather than lighting
        // the entire radius uniformly or outlining it with a neon ring.
        val shade = Brush.sweepGradient(
            *vinylLobeStops(.39f, .025f).map { (position, opacity) ->
                position to deepest.copy(alpha = opacity)
            }.toTypedArray(),
            center = middle,
        )
        val grooveLight = Brush.sweepGradient(
            *vinylLobeStops(.34f, .96f).map { (position, opacity) ->
                position to softLight.copy(alpha = opacity)
            }.toTypedArray(),
            center = middle,
        )
        val shadowCenter = middle + Offset(0f, radius * .040f)
        val shadowRadius = radius * 1.09f
        val shadow = Brush.radialGradient(
            .90f to Color.Black.copy(alpha = .40f),
            .965f to accent.copy(alpha = .087f),
            1f to Color.Transparent,
            center = shadowCenter,
            radius = shadowRadius,
        )
        val fine = Stroke(.44.dp.toPx())
        val seam = Stroke(.62.dp.toPx())
        val grooves = PressedVinylTexture.grooves
        onDrawBehind {
            val haloOpacity = haloAlpha()
            drawCircle(shadow, shadowRadius, shadowCenter, alpha = haloOpacity)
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
        val grain = lerp(accent, Color.White, .70f)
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

/** A very soft moving reflection on the wax; no orbiting particles or trails. */
internal fun Modifier.pressedVinylGlints(
    accent: Color,
    elapsedSeconds: () -> Float,
): Modifier = drawWithCache {
    val radius = size.minDimension / 2f
    val middle = Offset(size.width / 2f, size.height / 2f)
    val surface = vinylRing(middle, radius)
    val light = lerp(accent, Color.White, .29f)
    val sweep = Brush.sweepGradient(
        0f to Color.Transparent,
        .14f to light.copy(alpha = .075f),
        .29f to Color.Transparent,
        1f to Color.Transparent,
        center = middle,
    )
    onDrawBehind {
        clipPath(surface) {
            rotate(PressedVinylTexture.sheenAngle(elapsedSeconds()), pivot = middle) {
                drawCircle(sweep, radius)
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
