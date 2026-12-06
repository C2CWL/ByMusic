@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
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
): Shape = if (morph && !reduceMotion && selection != ArtworkShape.CIRCLE) {
    val selected = remember(selection) { ArtworkShape.toRoundedPolygon(selection) }
    rememberAnimatedShape(playing, MaterialShapes.Circle, selected)
} else {
    ArtworkShape.toShape(playbackArtworkTarget(selection, morph, playing))
}

internal fun playbackArtworkTarget(selection: String, morph: Boolean, playing: Boolean): String =
    if (morph && !playing) ArtworkShape.CIRCLE else selection

/** Reveal the selected mask from outside the mini cover, with no hard switch partway through a drag. */
internal fun revealPlaybackArtworkShape(start: Shape, target: Shape, progress: Float): Shape {
    if (progress <= 0f) return start
    if (progress >= 1f) return target
    return object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
            val expandedScale = 1f + 3f * (1f - progress)
            val expandedSize = Size(size.width * expandedScale, size.height * expandedScale)
            val cutout = Path().apply {
                addOutline(target.createOutline(expandedSize, layoutDirection, density))
                translate(Offset((size.width - expandedSize.width) / 2f, (size.height - expandedSize.height) / 2f))
            }
            val bounds = Path().apply { addOutline(start.createOutline(size, layoutDirection, density)) }
            return Outline.Generic(Path.combine(PathOperation.Intersect, bounds, cutout))
        }
    }
}

internal fun Outline.containsCoverPoint(point: Offset): Boolean = when (this) {
    is Outline.Rectangle -> rect.contains(point)
    else -> {
        val path = Path().apply { addOutline(this@containsCoverPoint) }
        point in PathHitTester(path)
    }
}
