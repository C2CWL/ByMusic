package c2cw.bymusic.core.domain.online

import c2cw.bymusic.core.domain.model.CuteTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineFavoritesTest {
    private val track = CuteTrack(
        mediaId = OnlineMediaId("bymusic.kugou", "abc:123").encode(),
        title = "Song",
        artist = "Artist",
        album = "Album",
        durationMillis = 42_000,
    )

    @Test
    fun storedTrackRoundTrips() {
        val decoded = OnlineFavorites.decode(OnlineFavorites.encode(track))
        assertEquals(track.mediaId, decoded?.mediaId)
        assertEquals(track.title, decoded?.title)
        assertEquals(track.artist, decoded?.artist)
    }

    @Test
    fun toggleAddsAndRemovesByMediaId() {
        val added = OnlineFavorites.toggle(emptySet(), track)
        assertTrue(OnlineFavorites.contains(added, track.mediaId))
        assertEquals(1, OnlineFavorites.tracks(added).size)

        val removed = OnlineFavorites.toggle(added, track.copy(title = "Renamed"))
        assertFalse(OnlineFavorites.contains(removed, track.mediaId))
        assertTrue(removed.isEmpty())
    }

    @Test
    fun malformedAndLocalTracksAreIgnored() {
        assertEquals(null, OnlineFavorites.decode("not json"))
        assertEquals(null, OnlineFavorites.decode(OnlineFavorites.encode(track.copy(mediaId = "123"))))
    }
}
