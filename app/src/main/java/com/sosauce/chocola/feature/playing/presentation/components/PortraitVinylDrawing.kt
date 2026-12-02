package com.sosauce.chocola.feature.playing.presentation.components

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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.feature.playing.presentation.VinylLayout

/** Fixed lighting over charcoal vinyl; only the artwork and surface grain rotate. */
internal fun Modifier.pressedVinyl(
    accent: Color,
    haloAlpha: () -> Float = { 1f },
): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val middle = Offset(size.width / 2f, size.height / 2f)
        val label = VinylLayout.PORTRAIT_COVER_FRACTION
        val edge = Color(0xFF0A0D12)
        val body =
            Brush.radialGradient(
                0f to portraitLabelColor,
                label to portraitLabelColor,
                label + .012f to edge,
                label + .048f to Color(0xFF1B212B),
                .77f to Color(0xFF171C25),
                .92f to Color(0xFF121720),
                1f to edge,
                center = middle,
                radius = radius,
            )
        val playingSurface =
            Path().apply {
                fillType = PathFillType.EvenOdd
                addOval(Rect(center = middle, radius = radius * .989f))
                addOval(Rect(center = middle, radius = radius * label))
            }
        val key =
            Brush.radialGradient(
                0f to accent.copy(alpha = .64f),
                .40f to accent.copy(alpha = .40f),
                .75f to accent.copy(alpha = .11f),
                1f to accent.copy(alpha = 0f),
                center = middle + Offset(-.19f, -.56f) * radius,
                radius = radius * 1.19f,
            )
        val fillColor = lerp(accent, Color(0xFFA3B1C5), .70f)
        val fill =
            Brush.radialGradient(
                0f to fillColor.copy(alpha = .28f),
                .42f to fillColor.copy(alpha = .16f),
                1f to fillColor.copy(alpha = 0f),
                center = middle + Offset(.75f, .14f) * radius,
                radius = radius * .69f,
            )
        val rimFalloff =
            Brush.radialGradient(
                0f to edge.copy(alpha = 0f),
                .79f to edge.copy(alpha = 0f),
                .94f to edge.copy(alpha = .28f),
                1f to edge.copy(alpha = .88f),
                center = middle,
                radius = radius,
            )
        val haloRadius = radius * 1.10f
        val halo =
            Brush.radialGradient(
                0f to accent.copy(alpha = 0f),
                .89f to accent.copy(alpha = 0f),
                .91f to accent.copy(alpha = .095f),
                1f to accent.copy(alpha = 0f),
                center = middle,
                radius = haloRadius,
            )
        val grooveColor = Color(0xFFB7C6D9)
        val grooveLight =
            Brush.sweepGradient(
                0f to grooveColor.copy(alpha = .80f),
                .17f to grooveColor.copy(alpha = .43f),
                .44f to grooveColor.copy(alpha = .24f),
                .72f to grooveColor,
                .90f to grooveColor.copy(alpha = .65f),
                1f to grooveColor.copy(alpha = .80f),
                center = middle,
            )
        val fine = Stroke(.31.dp.toPx())
        val seam = Stroke(.62.dp.toPx())
        onDrawBehind {
            val haloOpacity = haloAlpha()
            if (haloOpacity > 0f) drawCircle(halo, haloRadius, alpha = haloOpacity)
            drawCircle(body, radius)
            clipPath(playingSurface) {
                drawCircle(key, radius)
                drawCircle(fill, radius)
                drawCircle(rimFalloff, radius)
                for (groove in PressedVinylTexture.grooves) {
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

/** Tiny matte flecks pressed into the disc, not a separate moving star field. */
internal fun Modifier.pressedVinylGrain(): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val grain = Color(0xFFC6D3E3)
        onDrawBehind {
            val middle = center
            for (speck in PressedVinylTexture.grain) {
                drawCircle(
                    grain,
                    radius = radius * speck.size,
                    center = middle + Offset(speck.x, speck.y) * radius,
                    alpha = speck.alpha,
                )
            }
        }
    }

/** Pinpoint reflections on the rotating groove layer. No independent orbit. */
internal fun Modifier.pressedVinylGlints(
    accent: Color,
    elapsedSeconds: () -> Float,
): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val light = lerp(accent, Color(0xFFE3EBF4), .78f)
        val middle = Offset(size.width / 2f, size.height / 2f)
        val centers = PressedVinylTexture.glints.map { middle + Offset(it.x, it.y) * radius }
        onDrawBehind {
            val elapsed = elapsedSeconds()
            PressedVinylTexture.glints.forEachIndexed { index, glint ->
                val strength = glint.intensity(elapsed)
                val point = centers[index]
                val dot = radius * glint.size
                drawCircle(light, dot, point, alpha = strength)
                if (strength > .26f) {
                    drawCircle(light, dot * 2.15f, point, alpha = (strength - .26f) * .26f)
                }
            }
        }
    }
