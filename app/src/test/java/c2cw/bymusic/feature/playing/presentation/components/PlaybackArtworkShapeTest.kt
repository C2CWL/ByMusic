package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import c2cw.bymusic.core.designsystem.ArtworkShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackArtworkShapeTest {
    @Test
    fun portraitVinylDefaultIsCircularButOtherSelectedShapesStayAvailable() {
        assertEquals(ArtworkShape.CIRCLE, portraitVinylCoverSelection(ArtworkShape.ROUNDED))
        assertEquals(ArtworkShape.CIRCLE, portraitVinylCoverSelection(ArtworkShape.CIRCLE))
        assertEquals("flower", portraitVinylCoverSelection("flower"))
    }

    @Test
    fun portraitVinylCircleUsesTheNativeRoundOutlineAndFillsTheLabelBounds() {
        val mask = checkNotNull(nativePortraitVinylCircleShape(ArtworkShape.CIRCLE, portraitVinyl = true))
        assertSame(CircleShape, mask)
        assertNull(nativePortraitVinylCircleShape(ArtworkShape.CIRCLE, portraitVinyl = false))
        assertNull(nativePortraitVinylCircleShape(ArtworkShape.COOKIE_9, portraitVinyl = true))
        val outline = mask.createOutline(Size(96f, 96f), LayoutDirection.Ltr, Density(1f)) as Outline.Rounded
        assertEquals(0f, outline.roundRect.left, 0f)
        assertEquals(96f, outline.roundRect.right, 0f)
        assertEquals(48f, outline.roundRect.topLeftCornerRadius.x, 0f)
    }

    @Test
    fun togglingPlaybackChangesShapeOnlyWhenMorphIsEnabled() {
        val selected = ArtworkShape.COOKIE_9
        assertEquals(ArtworkShape.CIRCLE, playbackArtworkTarget(selected, morph = true, playing = false))
        assertEquals(selected, playbackArtworkTarget(selected, morph = true, playing = true))
        assertEquals(selected, playbackArtworkTarget(selected, morph = false, playing = false))
        assertEquals(selected, playbackArtworkTarget(selected, morph = false, playing = true))
    }

    @Test
    fun dockAndExpandedEndpointsUseTheirExactMasks() {
        val dock = RoundedCornerShape(10)
        assertSame(dock, revealPlaybackArtworkShape(dock, CircleShape, 0f))
        assertSame(CircleShape, revealPlaybackArtworkShape(dock, CircleShape, 1f))
    }

    @Test
    fun invalidProgressOrGeometryDoesNotBuildAPath() {
        val dock = RoundedCornerShape(10)
        val reveal = revealPlaybackArtworkShape(dock, CircleShape, .5f)
        assertSame(dock, revealPlaybackArtworkShape(dock, CircleShape, Float.NaN))
        for (size in listOf(Size.Zero, Size.Unspecified, Size(Float.POSITIVE_INFINITY, 50f))) {
            assertEquals(Outline.Rectangle(Rect.Zero), reveal.createOutline(size, LayoutDirection.Ltr, Density(1f)))
        }
        assertNull(expandedArtworkRevealSize(Size(Float.MAX_VALUE, 50f), .5f))
        assertEquals(Size(250f, 200f), expandedArtworkRevealSize(Size(100f, 80f), .5f))
    }

    @Test
    fun emptyExpandedMaskFallsBackWithoutDiscardingAValidCustomMask() {
        val size = Size(64f, 64f)
        val density = Density(1f)
        val bounds = Outline.Rectangle(Rect(0f, 0f, 64f, 64f))
        val valid = Outline.Rectangle(Rect(4f, 4f, 60f, 60f))
        fun shape(outline: Outline): Shape = object : Shape {
            override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = outline
        }
        val fallback = shape(bounds)
        val empty = visiblePlaybackArtworkShape(shape(Outline.Rectangle(Rect.Zero)), fallback)
        val custom = visiblePlaybackArtworkShape(shape(valid), fallback)
        assertSame(bounds, empty.createOutline(size, LayoutDirection.Ltr, density))
        assertSame(valid, custom.createOutline(size, LayoutDirection.Ltr, density))
    }

    @Test
    fun rejectedPathKeepsAWorkingOutlineInsteadOfThrowing() {
        val dock = Outline.Rectangle(Rect(0f, 0f, 64f, 64f))
        val revealed = Outline.Rectangle(Rect(4f, 4f, 60f, 60f))
        assertSame(dock, artworkOutlineOrFallback(dock) { null })
        assertSame(dock, artworkOutlineOrFallback(dock) { throw IllegalArgumentException("Path.combine() failed.") })
        assertSame(revealed, artworkOutlineOrFallback(dock) { revealed })
    }
}
