package c2cw.bymusic.feature.playing.presentation.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackInfoCopyTextTest {
    @Test
    fun copiesIndividualFieldsAndReadableTitleArtistPair() {
        val info = TrackInfoCopyText("  稻香  ", "周杰伦", "魔杰座")
        assertEquals("稻香", info.title)
        assertEquals("周杰伦", info.artist)
        assertEquals("魔杰座", info.album)
        assertEquals("稻香 - 周杰伦", info.titleAndArtist)
    }

    @Test
    fun omitsUnknownArtistWithoutHidingKnownTitle() {
        val info = TrackInfoCopyText("Song", " <UNKNOWN> ", "")
        assertTrue(info.hasContent)
        assertEquals("Song", info.title)
        assertNull(info.artist)
        assertNull(info.album)
        assertNull(info.titleAndArtist)
    }

    @Test
    fun doesNotOfferCopyWhenAllFieldsAreMissing() {
        assertFalse(TrackInfoCopyText("", " ", "<unknown>").hasContent)
    }
}
