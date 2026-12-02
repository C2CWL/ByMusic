package com.sosauce.chocola.core.domain.player

import androidx.media3.common.Player
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.OnlinePlaybackUri
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackCheckpointTest {
    private val local = CuteTrack(mediaId = "1", uriString = "content://media/external/audio/media/1", durationMillis = 180_000)
    private val onlineId = OnlineMediaId("plugin", "track")

    @Test
    fun `legacy migration preserves a duplicate occurrence and ignores changes to favorites`() {
        val old =
            MusicState(
                loadedMedias = listOf(local, local.copy(title = "duplicate")),
                track = local.copy(isFavorite = true),
                mediaIndex = 1,
                position = 45_000,
                repeatMode = Player.REPEAT_MODE_ALL,
                shuffle = true,
                speed = 1.5f,
            )
        val legacy = Json.decodeFromString<MusicState>(Json.encodeToString(old))
        val result = PlaybackCheckpoint.fromLegacy(legacy).forRestore()
        assertEquals(PlaybackCheckpoint(old.loadedMedias, 1, 45_000, Player.REPEAT_MODE_ALL, true, 1.5f), result)
    }

    @Test
    fun `restore removes nonpersistent sources and rebuilds the online placeholder`() {
        val signed = "https://example.invalid/song.mp3?signature=test"
        val online = CuteTrack(mediaId = onlineId.encode(), uriString = signed)
        val state = PlaybackCheckpoint(listOf(local.copy(uriString = signed), local, online), 2, 12_000).forRestore()
        assertEquals(listOf(local, online.copy(uriString = OnlinePlaybackUri.of(onlineId))), state.queue)
        assertEquals(1, state.index)
        assertEquals(12_000L, state.positionMs)
        assertFalse(Json.encodeToString(state).contains("signature="))
    }

    @Test
    fun `missing current item cannot carry its position into a different song`() {
        val state = PlaybackCheckpoint(listOf(local), index = 99, positionMs = 90_000).forRestore()
        assertEquals(PlaybackCheckpoint(listOf(local)), state)
    }

    @Test
    fun `completed item starts from the beginning and invalid settings are normalized`() {
        val state = PlaybackCheckpoint(listOf(local), positionMs = 180_000, repeatMode = 99, speed = -1f, pitch = Float.NaN)
        assertEquals(PlaybackCheckpoint(listOf(local)), state.forRestore())
    }
}
