@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathHitTester
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import c2cw.bymusic.core.designsystem.ArtworkShape
import com.sosauce.nekobites.animations.rememberAnimatedShape

@Composable
internal fun rememberPlaybackArtworkShape(
    selection: String,
    morph: Boolean,
    playing: Boolean,
    reduceMotion: Boolean,
    portraitVinyl: Boolean = false,
): Shape = if (morph && !reduceMotion && selection != ArtworkShape.CIRCLE) {
    val selected = remember(selection) { ArtworkShape.toRoundedPolygon(selection) }
    rememberAnimatedShape(playing, MaterialShapes.Circle, selected)
} else {
    val target = playbackArtworkTarget(selection, morph, playing)
    nativePortraitVinylCircleShape(target, portraitVinyl) ?: ArtworkShape.toShape(target)
}

/** The printed label must fill a true circle; the Material polygon has slightly cut-in edges. */
internal fun nativePortraitVinylCircleShape(selection: String, portraitVinyl: Boolean): Shape? =
    CircleShape.takeIf { portraitVinyl && selection == ArtworkShape.CIRCLE }

/** The record defaults to a circular print without changing other playback styles. */
internal fun portraitVinylCoverSelection(selection: String): String =
    if (selection == ArtworkShape.ROUNDED) ArtworkShape.CIRCLE else selection

internal fun playbackArtworkTarget(selection: String, morph: Boolean, playing: Boolean): String =
    if (morph && !playing) ArtworkShape.CIRCLE else selection

/** Some animated/custom paths can briefly produce an empty outline; keep the cover visible. */
internal fun visiblePlaybackArtworkShape(target: Shape, fallback: Shape): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        if (!size.isUsableArtworkSize()) return Outline.Rectangle(Rect.Zero)
        return artworkOutlineOrFallback(fallback.createOutline(size, layoutDirection, density)) {
            target.createOutline(size, layoutDirection, density).takeIf { outline ->
                when (outline) {
                    is Outline.Generic -> outline.path.getBounds().size.isUsableArtworkSize()
                    is Outline.Rectangle -> outline.rect.size.isUsableArtworkSize()
                    is Outline.Rounded -> Size(outline.roundRect.width, outline.roundRect.height).isUsableArtworkSize()
                }
            }
        }
    }
}

/** Reveal the selected mask from outside the mini cover, with no hard switch partway through a drag. */
internal fun revealPlaybackArtworkShape(start: Shape, target: Shape, progress: Float): Shape {
    if (!progress.isFinite() || progress <= 0f) return start
    if (progress >= 1f) return target
    return object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            if (!size.isUsableArtworkSize()) return Outline.Rectangle(Rect.Zero)

            val startOutline = artworkOutlineOrFallback(Outline.Rectangle(Rect(Offset.Zero, size))) {
                start.createOutline(size, layoutDirection, density)
            }
            val expandedSize = expandedArtworkRevealSize(size, progress) ?: return startOutline
            return artworkOutlineOrFallback(startOutline) {
                val cutout = Path().apply {
                    addOutline(target.createOutline(expandedSize, layoutDirection, density))
                    translate(Offset((size.width - expandedSize.width) / 2f, (size.height - expandedSize.height) / 2f))
                }
                val bounds = Path().apply { addOutline(startOutline) }
                val intersection = Path()
                // The platform can reject the intersection of animated outlines. Unlike Path.combine,
                // op gives us a failure result; keep the dock mask rather than crashing a frame.
                if (intersection.op(bounds, cutout, PathOperation.Intersect) &&
                    intersection.getBounds().size.isUsableArtworkSize()
                ) Outline.Generic(intersection) else null
            }
        }
    }
}

internal inline fun artworkOutlineOrFallback(fallback: Outline, create: () -> Outline?): Outline = try {
    create() ?: fallback
} catch (_: IllegalArgumentException) {
    fallback
}

internal fun expandedArtworkRevealSize(size: Size, progress: Float): Size? {
    if (!size.isUsableArtworkSize() || !progress.isFinite()) return null
    val scale = 1f + 3f * (1f - progress.coerceIn(0f, 1f))
    return Size(size.width * scale, size.height * scale).takeIf { it.isUsableArtworkSize() }
}

private fun Size.isUsableArtworkSize(): Boolean = this != Size.Unspecified &&
    width.isFinite() && width > 0f && height.isFinite() && height > 0f

internal fun Outline.containsCoverPoint(point: Offset): Boolean = when (this) {
    is Outline.Rectangle -> rect.contains(point)
    else -> {
        val path = Path().apply { addOutline(this@containsCoverPoint) }
        point in PathHitTester(path)
    }
}
