package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import org.junit.Assert.*
import org.junit.Test

class PlaybackCoverQualityTest {
    @Test fun thumbnailAndLargeSlotsUseDifferentDecodePolicies() {
        assertNull(playbackCoverDecodeSidePx(144, fullScreen = false))
        val portrait = playbackCoverDecodeSidePx(820, fullScreen = true)!!
        val transient = playbackCoverDecodeSidePx(144, fullScreen = true)!!
        val landscape = playbackCoverDecodeSidePx(760, fullScreen = true)!!
        assertEquals(1024, portrait)
        assertEquals(portrait, transient)
        assertEquals(portrait, landscape)
        val original = "content://art/42"
        assertEquals(playbackCoverMemoryKey(original, portrait), playbackCoverMemoryKey(original, landscape))
        assertNotEquals(original, playbackCoverMemoryKey(original, portrait))
        assertNotEquals(playbackCoverMemoryKey(original, portrait), playbackCoverMemoryKey("content://art/43", portrait))
        assertNotEquals(playbackCoverMemoryKey(original, portrait), playbackCoverMemoryKey(original, 1536))
        assertEquals(1536, playbackCoverDecodeSidePx(2160, fullScreen = true))
    }

    @Test fun localMediaStoreThumbnailCanBeReplacedByEmbeddedCover() {
        val audio = "content://media/external/audio/media/42"
        assertTrue(shouldReadEmbeddedPlaybackCover(false, audio, "$audio/albumart"))
        assertTrue(shouldReadEmbeddedPlaybackCover(false, "file:///music/one.flac", null))
        assertFalse(shouldReadEmbeddedPlaybackCover(false, audio, "content://selected/cover"))
        assertFalse(shouldReadEmbeddedPlaybackCover(true, audio, null))
        assertFalse(shouldReadEmbeddedPlaybackCover(false, "https://example.com/song", null))
    }

    @Test fun rotatingSquareNeverGrowsPastItsSlot() {
        assertEquals(1f, containedCoverRotationScale(0f), .0001f)
        assertEquals(1f, containedCoverRotationScale(90f), .0001f)
        assertEquals(.7071068f, containedCoverRotationScale(45f), .0001f)
        for (angle in -360..360 step 3) {
            val radians = Math.toRadians(angle.toDouble())
            val bounds = kotlin.math.abs(kotlin.math.sin(radians)) + kotlin.math.abs(kotlin.math.cos(radians))
            assertTrue(bounds * containedCoverRotationScale(angle.toFloat()) <= 1.0001)
        }
    }

    @Test fun fittingNonSquareArtworkKeepsEveryEdgeInTheSlot() {
        val slot = Size(760f, 760f)
        for (photo in listOf(Size(1024f, 640f), Size(640f, 1024f), Size(1024f, 1024f))) {
            val scale = ContentScale.Fit.computeScaleFactor(photo, slot)
            assertEquals(scale.scaleX, scale.scaleY, .0001f)
            assertTrue(photo.width * scale.scaleX <= slot.width + .001f)
            assertTrue(photo.height * scale.scaleY <= slot.height + .001f)
            if (photo.width != photo.height) {
                val crop = ContentScale.Crop.computeScaleFactor(photo, slot)
                assertTrue(photo.width * crop.scaleX > slot.width || photo.height * crop.scaleY > slot.height)
            }
        }
    }
}
