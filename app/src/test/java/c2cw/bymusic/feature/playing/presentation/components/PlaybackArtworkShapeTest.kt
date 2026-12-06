package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import c2cw.bymusic.core.designsystem.ArtworkShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PlaybackArtworkShapeTest {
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
}
