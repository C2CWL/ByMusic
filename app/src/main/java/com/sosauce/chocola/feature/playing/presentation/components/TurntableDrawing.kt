package com.sosauce.chocola.feature.playing.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Turntable state that outlives one composed page. The expand overlay keeps a
 * single instance so the transition can draw the record at the exact angle the settled page shows.
 */
@Stable
internal class TurntableSharedState {
    val rotation: Animatable<Float, AnimationVector1D> = Animatable(0f)
}

internal val LocalTurntableShared = staticCompositionLocalOf<TurntableSharedState?> { null }

/**
 * True while the page is composed but hidden under the expand transition. The
 * record then holds still (no spin), like the transition does.
 */
internal val LocalTurntableMotionPaused = compositionLocalOf { false }

/** Record fills this fraction of the artwork box, anchored to its start edge. */
internal const val TURNTABLE_DISC_FRACTION = 0.91f

/** Center label (the round cover) as a fraction of the record. */
internal const val TURNTABLE_LABEL_FRACTION = 0.55f

private fun isOledSurface(surface: Color): Boolean = surface.luminance() < TurntableSheen.OLED_LUMINANCE

/**
 * Vinyl body that spins: a dark record lightly tinted by the cover, fine
 * grooves of uneven brightness and faint dust. No highlight here; light does
 * not turn with the record (see [turntableSheen]). Everything that does not
 * depend on the draw is built once per size and color.
 */
internal fun Modifier.turntableVinyl(surface: Color, accent: Color): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val oled = isOledSurface(surface)
        val tint = if (oled) 0.7f else 1f
        val body =
            Brush.radialGradient(
                0f to surface,
                0.54f to lerp(surface, accent, 0.10f * tint),
                0.60f to lerp(surface, accent, 0.24f * tint),
                0.80f to lerp(surface, accent, 0.17f * tint),
                0.96f to lerp(surface, accent, 0.27f * tint),
                1f to lerp(surface, accent, 0.12f * tint),
                radius = radius,
            )
        val grooveColor = lerp(accent, Color.White, 0.35f)
        val grooveStroke = Stroke(width = 0.35.dp.toPx())
        val dustColor = lerp(accent, Color.White, 0.6f)
        val dustUnit = 0.7.dp.toPx()
        val rimColor = accent.copy(alpha = 0.16f)
        val rimStroke = Stroke(0.6.dp.toPx())
        onDrawBehind {
            drawCircle(body)
            for (index in 0 until TurntableGrooves.COUNT) {
                drawCircle(
                    color = grooveColor,
                    radius = radius * TurntableGrooves.radius[index],
                    alpha = TurntableGrooves.alpha[index] * tint,
                    style = grooveStroke,
                )
            }
            for (index in 0 until TurntableGrooves.DUST_COUNT) {
                drawCircle(
                    color = dustColor,
                    radius = dustUnit * TurntableGrooves.dustSize[index],
                    center = Offset(
                        center.x + TurntableGrooves.dustX[index] * radius,
                        center.y + TurntableGrooves.dustY[index] * radius,
                    ),
                    alpha = TurntableGrooves.dustAlpha[index] * tint,
                )
            }
            drawCircle(rimColor, radius * 0.995f, style = rimStroke)
        }
    }

private fun sheenBrush(light: Color, peak: Float, halfWidth: Float, center: Offset): Brush {
    val stops =
        TurntableSheen.lobeStops(halfWidth)
            .map { (at, strength) -> at to light.copy(alpha = (peak * strength).coerceIn(0f, 1f)) }
            .toTypedArray()
    return Brush.sweepGradient(*stops, center = center)
}

/**
 * Fixed sheen over the grooves (does not spin): two soft fan highlights, a
 * thin lit edge on the light side. Place it over the record, same size, without
 * rotation. Brushes and strokes are built once per size and color; drawing
 * a frame allocates nothing.
 */
internal fun Modifier.turntableSheen(
    surface: Color,
    accent: Color,
    portrait: Boolean = false,
): Modifier =
    drawWithCache {
        val radius = size.minDimension / 2f
        val k = TurntableSheen.intensity(isOledSurface(surface)) * if (portrait) .28f else 1f
        val light = lerp(accent, Color.White, 0.55f)
        val middle = Offset(size.width / 2f, size.height / 2f)
        val wide = sheenBrush(light, 0.15f * k, TurntableSheen.WIDE_HALF_WIDTH, middle)
        val narrow = sheenBrush(lerp(light, Color.White, 0.5f), 0.20f * k, TurntableSheen.NARROW_HALF_WIDTH, middle)
        val rim = sheenBrush(light, 0.55f * k, 0.12f, middle)
        val wideStroke = Stroke(radius * 0.42f)
        val narrowCore = Stroke(radius * 0.10f)
        val narrowSoft = Stroke(radius * 0.24f)
        val rimStroke = Stroke(0.9.dp.toPx())
        onDrawBehind {
            drawCircle(wide, radius * 0.775f, style = wideStroke)
            drawCircle(narrow, radius * 0.80f, alpha = 0.5f, style = narrowSoft)
            drawCircle(narrow, radius * 0.80f, style = narrowCore)
            drawCircle(rim, radius * 0.99f, style = rimStroke)

        }
    }

/**
 * Soft halo around the record, in artwork-box space (the record is anchored
 * to the start edge at [TURNTABLE_DISC_FRACTION]). It fades out with no hard
 * edge and is a little brighter on the light side. Built once per size/color.
 */
internal fun Modifier.turntableHalo(surface: Color, accent: Color): Modifier =
    drawWithCache {
        val discRadius = size.minDimension * TURNTABLE_DISC_FRACTION / 2f
        val discCenter = Offset(size.width * TURNTABLE_DISC_FRACTION / 2f, size.height / 2f)
        val k = TurntableSheen.haloIntensity(isOledSurface(surface))
        val haloRadius = discRadius * 1.22f
        val halo =
            Brush.radialGradient(
                0f to accent.copy(alpha = 0.22f * k),
                0.80f to accent.copy(alpha = 0.26f * k),
                0.86f to accent.copy(alpha = 0.13f * k),
                0.93f to accent.copy(alpha = 0.045f * k),
                1f to accent.copy(alpha = 0f),
                center = discCenter,
                radius = haloRadius,
            )
        val lightCenter = discCenter - Offset(discRadius * 0.12f, discRadius * 0.12f)
        val lightRadius = discRadius * 1.16f
        val lit = lerp(accent, Color.White, 0.4f)
        val lightSide =
            Brush.radialGradient(
                0f to lit.copy(alpha = 0f),
                0.78f to lit.copy(alpha = 0.07f * k),
                1f to lit.copy(alpha = 0f),
                center = lightCenter,
                radius = lightRadius,
            )
        onDrawBehind {
            drawCircle(halo, haloRadius, discCenter)
            drawCircle(lightSide, lightRadius, lightCenter)
        }
    }

/** Tonearm, in artwork-box space. */
internal fun DrawScope.drawTurntableArm(
    armAngle: Float,
    surface: Color,
    metal: Color,
) {
    val unit = size.minDimension
    val pivot = Offset(size.width * .88f, size.height * .13f)
    rotate(armAngle, pivot) {
        val arm =
            Path().apply {
                moveTo(pivot.x, pivot.y)
                cubicTo(unit * .87f, unit * 0.36f, unit * 0.82f, unit * 0.61f, unit * 0.69f, unit * 0.74f)
            }
        drawPath(arm, surface.copy(alpha = 0.7f), style = Stroke(unit * 0.023f, cap = StrokeCap.Round))
        drawPath(arm, lerp(surface, metal, 0.6f), style = Stroke(unit * 0.013f, cap = StrokeCap.Round))
        drawPath(arm, metal.copy(alpha = 0.55f), style = Stroke(unit * 0.003f, cap = StrokeCap.Round))
        rotate(39f, Offset(unit * 0.69f, unit * 0.74f)) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(metal, lerp(surface, metal, 0.5f))),
                topLeft = Offset(unit * 0.661f, unit * 0.702f),
                size = Size(unit * 0.058f, unit * 0.12f),
                cornerRadius = CornerRadius(unit * 0.012f),
            )
            drawLine(metal, Offset(unit * 0.68f, unit * 0.822f), Offset(unit * 0.68f, unit * 0.84f), unit * 0.005f)
        }
        drawCircle(surface, unit * 0.066f, pivot)
        drawCircle(
            Brush.radialGradient(listOf(metal, lerp(surface, metal, 0.6f)), center = pivot, radius = unit * 0.05f),
            unit * 0.05f,
            pivot,
        )
        drawCircle(metal.copy(alpha = 0.45f), unit * 0.024f, pivot, style = Stroke(unit * 0.002f))
    }
}

private const val PORTRAIT_HALO_RADIUS = 1.14f

/** Normalized positions keep the same grooves across sizes, colors and track swaps. */
private object PortraitVinylTexture {
    const val GROOVE_COUNT = 138
    val grooveRadius = FloatArray(GROOVE_COUNT)
    val grooveAlpha = FloatArray(GROOVE_COUNT)

    init {
        val random = Random(719)
        for (index in 0 until GROOVE_COUNT) {
            // Grooves start just outside the cover label (~0.24 of the disc radius)
            // and run to the rim, matching the reference disc.
            grooveRadius[index] = .26f + (index + random.nextFloat() * .6f) / GROOVE_COUNT * .73f
            grooveAlpha[index] = if (index % 11 == 0) .19f else .035f + random.nextFloat() * .075f
        }
    }
}

private val portraitVinylSparkles = vinylSparkles()

/** The body, soft outer glow and sparkles share the cover's rotation layer. */
internal fun Modifier.portraitVinyl(
    accent: Color,
    haloAlpha: () -> Float = { 1f },
): Modifier = drawWithCache {
    val radius = size.minDimension / 2f
    val tint = portraitVinylTint(accent)
    val inner = lerp(Color.Black, lerp(tint, turntableSteelShadow, .52f), .65f)
    val body = Brush.radialGradient(
        0f to inner,
        .48f to inner,
        .65f to lerp(inner, tint, .26f),
        .9f to lerp(inner, tint, .66f),
        .985f to tint,
        1f to lerp(tint, inner, .25f),
        radius = radius,
    )
    val haloRadius = radius * PORTRAIT_HALO_RADIUS
    val halo = Brush.radialGradient(
        0f to tint.copy(alpha = 0f),
        .84f to tint.copy(alpha = 0f),
        1f / PORTRAIT_HALO_RADIUS to tint.copy(alpha = .41f),
        .94f to tint.copy(alpha = .14f),
        1f to tint.copy(alpha = 0f),
        radius = haloRadius,
    )
    val groove = lerp(tint, turntableLabelWhite, .52f)
    val grooveStroke = Stroke(.34.dp.toPx())
    // Leave room beyond the record for the halo particles and their antialiased edges.
    val sparkleSide = ceil(radius * 2f * 1.16f).toInt().coerceAtLeast(1)
    val sparkleSize = Size(sparkleSide.toFloat(), sparkleSide.toFloat())
    val sparkleTint = lerp(tint, turntableLabelWhite, .65f)
    val sparkles = ImageBitmap(sparkleSide, sparkleSide)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(sparkles), sparkleSize) {
        for (sparkle in portraitVinylSparkles) {
            drawCircle(
                color = sparkleTint,
                radius = sparkle.radiusFraction * radius,
                center = center + Offset(sparkle.x * radius, sparkle.y * radius),
                alpha = sparkle.alpha,
            )
        }
    }
    val sparkleOrigin = Offset(
        (size.width - sparkleSize.width) / 2f,
        (size.height - sparkleSize.height) / 2f,
    )
    onDrawBehind {
        val haloOpacity = haloAlpha()
        if (haloOpacity > 0f) drawCircle(halo, haloRadius, alpha = haloOpacity)
        drawCircle(body, radius)
        val texture = PortraitVinylTexture
        for (index in 0 until texture.GROOVE_COUNT) {
            drawCircle(
                groove,
                radius * texture.grooveRadius[index],
                alpha = texture.grooveAlpha[index],
                style = grooveStroke,
            )
        }
        drawImage(sparkles, topLeft = sparkleOrigin)
    }
}

internal fun Modifier.portraitTonearm(accent: Color, angle: () -> Float): Modifier = drawWithCache {
    val unit = size.minDimension
    // Pivot sits just outside the disc's upper-right edge. At the on-disc angle the
    // straight arm lands the stylus outside the cover label (see TurntableMotion).
    val pivot = Offset(size.width * .93f, size.height * .115f)
    val tint = portraitVinylTint(accent)
    val brass = lerp(tint, turntableSteelShadow, .28f)
    val bright = lerp(brass, turntableLabelWhite, .5f)
    val dark = lerp(brass, Color.Black, .5f)

    val plateWidth = unit * .105f
    val plateOrigin = pivot - Offset(plateWidth / 2f, unit * .055f)
    val plateSize = Size(plateWidth, unit * .145f)
    val plateCorners = CornerRadius(plateWidth * .5f)
    val plate = Brush.verticalGradient(
        listOf(turntableSteelShadow.copy(alpha = .72f), Color.Black.copy(alpha = .62f)),
        startY = plateOrigin.y,
        endY = plateOrigin.y + plateSize.height,
    )

    val pivotRadius = unit * .034f
    val hub = Brush.radialGradient(
        0f to bright,
        .55f to brass,
        1f to dark,
        center = pivot - Offset(pivotRadius * .28f, pivotRadius * .28f),
        radius = pivotRadius * 1.25f,
    )
    val recessRadius = pivotRadius * .42f
    val recess = Brush.radialGradient(
        listOf(dark, brass),
        center = pivot - Offset(0f, recessRadius * .2f),
        radius = recessRadius * 1.2f,
    )

    // Straight tonearm. Length and lean put the stylus on the grooves, just
    // outside the cover label, when the arm is down (see TurntableMotion).
    val armAngle = 26f
    val armLength = unit * .62f
    val armEnd = Offset(
        pivot.x - armLength * sin(Math.toRadians(armAngle.toDouble())).toFloat(),
        pivot.y + armLength * cos(Math.toRadians(armAngle.toDouble())).toFloat(),
    )
    val tubeWidth = unit * .013f
    val shadowOffset = unit * .01f

    val headWidth = unit * .078f
    val headHeight = unit * .046f
    val headOrigin = Offset(armEnd.x - headWidth * .62f, armEnd.y - headHeight * .5f)
    val headCorners = CornerRadius(unit * .012f)
    val cartridge = Brush.linearGradient(
        0f to bright, .35f to brass, .8f to brass, 1f to dark,
        start = headOrigin,
        end = headOrigin + Offset(headWidth, headHeight),
    )
    val stylusOffset = Offset(-headWidth * .06f, headHeight * .55f)

    onDrawBehind {
        val degrees = angle() - TurntableMotion.ARM_REST_DEGREES
        val mirror = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        scale(scaleX = mirror, scaleY = 1f) {
            drawRoundRect(
                Color.Black.copy(alpha = .22f),
                plateOrigin + Offset(shadowOffset, shadowOffset), plateSize, plateCorners,
            )
            drawRoundRect(plate, plateOrigin, plateSize, plateCorners)
            rotate(degrees, pivot) {
                translate(shadowOffset, shadowOffset) {
                    drawLine(Color.Black.copy(alpha = .18f), pivot, armEnd, strokeWidth = tubeWidth * 2.4f, cap = StrokeCap.Round)
                }
                drawLine(dark, pivot, armEnd, strokeWidth = tubeWidth, cap = StrokeCap.Round)
                drawLine(bright, pivot, armEnd, strokeWidth = tubeWidth * .45f, cap = StrokeCap.Round, alpha = .55f)
                rotate(armAngle, armEnd) {
                    drawRoundRect(
                        Color.Black.copy(alpha = .2f),
                        headOrigin + Offset(shadowOffset, shadowOffset),
                        Size(headWidth, headHeight),
                        headCorners,
                    )
                    drawRoundRect(cartridge, headOrigin, Size(headWidth, headHeight), headCorners)
                    drawCircle(dark, unit * .008f, armEnd + stylusOffset)
                }
                drawCircle(Color.Black.copy(alpha = .25f), pivotRadius * 1.08f, pivot + Offset(0f, unit * .004f))
                drawCircle(hub, pivotRadius, pivot)
                drawCircle(recess, recessRadius, pivot)
            }
        }
    }
}
