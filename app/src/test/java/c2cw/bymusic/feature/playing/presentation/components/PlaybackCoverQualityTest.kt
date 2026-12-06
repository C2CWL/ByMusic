package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import org.junit.Assert.*
import org.junit.Test

class PlaybackCoverQualityTest {
    @Test fun thumbnailAndLargeSlotsUseDifferentDecodePolicies() {
        assertNull(playbackCoverDecodeSidePx(144))
        assertEquals(768, playbackCoverDecodeSidePx(768))
        assertEquals(1536, playbackCoverDecodeSidePx(2160))
    }

    @Test fun localMediaStoreThumbnailCanBeReplacedByEmbeddedCover() {
        val audio = "content://media/external/audio/media/42"
        assertTrue(shouldReadEmbeddedPlaybackCover(false, audio, "$audio/albumart"))
        assertTrue(shouldReadEmbeddedPlaybackCover(false, "file:///music/one.flac", null))
        assertFalse(shouldReadEmbeddedPlaybackCover(false, audio, "content://selected/cover"))
        assertFalse(shouldReadEmbeddedPlaybackCover(true, audio, null))
        assertFalse(shouldReadEmbeddedPlaybackCover(false, "https://example.com/song", null))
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
