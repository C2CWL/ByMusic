package c2cw.bymusic.core.domain.player

import androidx.compose.runtime.Stable
import androidx.media3.common.Player
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.model.Lyrics
import c2cw.bymusic.core.domain.model.LyricTimingOffset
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
    @Transient val queueIndices: List<Int> = emptyList(),
    val loadedMedias: List<CuteTrack> = emptyList(),
    val audioSessionAudio: Int = 0,
    val lyrics: List<Lyrics> = emptyList(),
    @Transient val lyricTimingOffsetMs: Int = 0,
    @Transient internal val sourceLyrics: List<Lyrics> = emptyList(),
) {
    internal fun withSourceLyrics(source: List<Lyrics>): MusicState =
        copy(sourceLyrics = source, lyrics = LyricTimingOffset.apply(source, lyricTimingOffsetMs))

    internal fun withLyricTimingOffset(offsetMs: Int): MusicState {
        val offset = LyricTimingOffset.clamp(offsetMs)
        if (lyricTimingOffsetMs == offset) return this
        return copy(lyricTimingOffsetMs = offset, lyrics = LyricTimingOffset.apply(sourceLyrics, offset))
    }

    internal val playbackOrder: PlaybackOrder
        get() = PlaybackOrder.from(repeatMode, shuffle)

    val showPauseButton: Boolean
        get() = isPlaybackRequested(playWhenReady, playbackState)
}
