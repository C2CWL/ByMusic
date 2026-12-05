package com.sosauce.chocola.feature.splash.presentation

import androidx.annotation.ColorRes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import com.sosauce.chocola.R
import com.sosauce.chocola.feature.splash.BrandSplashStyle
import com.sosauce.chocola.feature.splash.DiscGeometry

@ColorRes
internal fun BrandSplashStyle.accentResource() = when (this) {
    BrandSplashStyle.Classic, BrandSplashStyle.Royal -> R.color.splash_royal_accent
    BrandSplashStyle.Refined -> R.color.splash_refined_accent
    BrandSplashStyle.Obsidian -> R.color.splash_obsidian_accent
}

@ColorRes
internal fun BrandSplashStyle.darkResource() = when (this) {
    BrandSplashStyle.Classic, BrandSplashStyle.Royal -> R.color.splash_royal_dark
    BrandSplashStyle.Refined -> R.color.splash_refined_dark
    BrandSplashStyle.Obsidian -> R.color.splash_obsidian_dark
}

internal fun DrawScope.drawSplashArtwork(
    style: BrandSplashStyle,
    disc: DiscGeometry,
    progress: Float,
    accent: Color,
    dark: Color,
) {
    val a = BrandSplashStyle.artworkAlpha(progress)
    if (a == 0f || disc.radius <= 0f) return
    val c = Offset(disc.centerX, disc.centerY)
    val r = disc.radius
    val fine = (r * 0.006f).coerceAtLeast(1f)
    drawRect(
        brush = Brush.radialGradient(listOf(dark, Color.Black), c, size.maxDimension * 0.61f),
        alpha = a
    )

    when (style) {
        BrandSplashStyle.Royal -> {
            // Champagne-gold foil, cut radial grooves and a single sweeping reflection.
            drawCircle(dark, r, c, alpha = a)
            drawCircle(
                Brush.sweepGradient(
                    0f to accent.copy(alpha = 0.10f),
                    0.30f to accent.copy(alpha = 0.06f),
                    0.52f to accent.copy(alpha = 0.39f),
                    0.65f to accent.copy(alpha = 0.11f),
                    1f to accent.copy(alpha = 0.10f),
                    center = c
                ),
                r, c, alpha = a
            )
            for (i in 0..12) {
                drawCircle(accent, r * (0.53f + i * 0.032f), c, a * 0.26f, style = Stroke(fine * 0.55f))
            }
            drawCircle(accent, r, c, a * 0.75f, style = Stroke(fine))
            val arcProgress = BrandSplashStyle.wordmarkAlpha(progress)
            drawArc(accent, -132f, 170f * arcProgress, false,
                Offset(c.x - r * 1.08f, c.y - r * 1.08f), Size(r * 2.16f, r * 2.16f),
                alpha = a * 0.56f, style = Stroke(fine))
            drawCircle(accent, r * 0.22f, c, a * 0.8f, style = Stroke(fine))
            drawCircle(accent, fine * 2f, c, a)
        }
        BrandSplashStyle.Refined -> {
            // Ink, tracing paper and a quiet line that writes a record groove.
            drawCircle(dark, r, c, alpha = a)
            drawCircle(accent, r * 0.95f, c, a * 0.36f, style = Stroke(fine))
            drawCircle(accent, r * 0.46f, c, a * 0.37f, style = Stroke(fine))
            val d = r * 1.12f
            drawArc(accent, 178f, 305f * progress, false,
                Offset(c.x - d, c.y - d), Size(d * 2, d * 2),
                alpha = a * 0.87f, style = Stroke(fine))
            val half = r * 0.49f * progress
            drawLine(accent, Offset(c.x - half, c.y), Offset(c.x + half, c.y), fine, alpha = a * 0.75f)
            drawCircle(accent, fine * 2.6f, c, a)
        }
        BrandSplashStyle.Obsidian -> {
            // Angular dark glass replaces the drawn circle; a cool edge travels across facets.
            val left = Offset(c.x - r, c.y - r * 0.12f)
            val top = Offset(c.x - r * 0.25f, c.y - r)
            val right = Offset(c.x + r, c.y - r * 0.46f)
            val bottom = Offset(c.x + r * 0.41f, c.y + r)
            val face = facet(left, top, right, bottom)
            val ridge = Offset(c.x + r * 0.18f, c.y - r * 0.11f)
            drawPath(face, dark, alpha = a)
            drawPath(facet(top, right, ridge), accent, alpha = a * 0.16f)
            drawPath(facet(left, ridge, bottom), accent, alpha = a * 0.10f)
            clipPath(face) {
                val x = c.x + (progress * 2.8f - 1.4f) * r
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.Transparent, accent.copy(alpha = 0.35f), Color.Transparent),
                        Offset(x - r * 0.28f, c.y - r * 0.4f),
                        Offset(x + r * 0.28f, c.y + r * 0.4f)
                    ),
                    topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2), alpha = a
                )
            }
            drawPath(face, accent, alpha = a * 0.72f, style = Stroke(fine))
            drawLine(accent, top, bottom, fine, alpha = a * 0.28f)
        }
        BrandSplashStyle.Classic -> Unit
    }
}

private fun facet(a: Offset, b: Offset, c: Offset, d: Offset = c) = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    if (d != c) lineTo(d.x, d.y)
    close()
}
