package com.sosauce.chocola.core.domain.player

import androidx.compose.runtime.Stable
import androidx.media3.common.Player
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.model.Lyrics
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient

@Stable
@Serializable
data class MusicState(
    val track: CuteTrack = CuteTrack(),
    val isPlaying: Boolean = false,
    /** User intent to play (Player.playWhenReady); stays true while a new track buffers. */
    val playWhenReady: Boolean = false,
    @Transient val playbackState: Int = Player.STATE_IDLE,
    val duration: Long = 0L,
    val position: Long = 0L,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val isPlayerReady: Boolean = false,
    val sleepTimerRemainingDuration: Long = 0,
    val sleepTimerWaitingForTrackEnd: Boolean = false,
    val mediaIndex: Int = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val loadedMedias: List<CuteTrack> = emptyList(),
    val audioSessionAudio: Int = 0,
    val lyrics: List<Lyrics> = emptyList(),
) {
    val showPauseButton: Boolean
        get() = isPlaybackRequested(playWhenReady, playbackState)
}
