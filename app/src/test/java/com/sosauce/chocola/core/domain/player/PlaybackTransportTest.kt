package com.sosauce.chocola.core.domain.player

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class PlaybackTransportTest {
    @Test
    fun `buffering with a play request can still be paused`() {
        assertTrue(isPlaybackRequested(playWhenReady = true, playbackState = Player.STATE_BUFFERING))
        assertFalse(isPlaybackRequested(playWhenReady = false, playbackState = Player.STATE_BUFFERING))
    }

    @Test
    fun `ready playback follows the play request`() {
        assertTrue(isPlaybackRequested(playWhenReady = true, playbackState = Player.STATE_READY))
        assertFalse(isPlaybackRequested(playWhenReady = false, playbackState = Player.STATE_READY))
    }

    @Test
    fun `failed or completed playback offers play again`() {
        assertFalse(isPlaybackRequested(playWhenReady = true, playbackState = Player.STATE_IDLE))
        assertFalse(isPlaybackRequested(playWhenReady = true, playbackState = Player.STATE_ENDED))
    }

    @Test
    fun `pause targets the current request instead of starting playback again`() {
        assertEquals(listOf("pause"), toggle(Player.STATE_BUFFERING, playWhenReady = true))
        assertEquals(listOf("play"), toggle(Player.STATE_BUFFERING, playWhenReady = false))
    }

    @Test
    fun `play prepares an idle item and restarts a completed item`() {
        assertEquals(listOf("prepare", "play"), toggle(Player.STATE_IDLE, playWhenReady = true))
        assertEquals(listOf("seekToDefaultPosition", "play"), toggle(Player.STATE_ENDED, playWhenReady = true))
    }

    private fun toggle(
        state: Int,
        playWhenReady: Boolean,
    ): List<String> {
        val calls = mutableListOf<String>()
        val player =
            Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, _ ->
                when (method.name) {
                    "getPlaybackState" -> {
                        state
                    }

                    "getPlayWhenReady" -> {
                        playWhenReady
                    }

                    "isCommandAvailable" -> {
                        true
                    }

                    "prepare", "seekToDefaultPosition", "play", "pause" -> {
                        calls.add(method.name)
                        null
                    }

                    else -> {
                        error("Unexpected Player call: ${method.name}")
                    }
                }
            } as Player
        player.playOrPause()
        return calls
    }
}
