package com.sosauce.chocola.core.data.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * PlaybackService and the ViewModel run in the same process and access this on the player looper.
 * Media3 pauses at the item boundary without playing into the next item. The flag is one-shot;
 * choosing another track manually cancels it.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal object SleepAtTrackEnd : Player.Listener {
    private var player: ExoPlayer? = null
    private val waiting = MutableStateFlow(false)
    val pending = waiting.asStateFlow()

    fun attach(current: ExoPlayer) {
        if (player === current) return
        cancel()
        player?.removeListener(this)
        player = current
        current.addListener(this)
    }

    fun detach(current: Player) {
        if (player !== current) return
        cancel()
        current.removeListener(this)
        player = null
    }

    fun arm(): Boolean {
        val current = player ?: return false
        if (!current.playWhenReady || current.currentMediaItem == null ||
            current.isCurrentMediaItemLive || current.playbackState == Player.STATE_IDLE ||
            current.playbackState == Player.STATE_ENDED
        ) return false
        waiting.value = true
        current.setPauseAtEndOfMediaItems(true)
        return true
    }

    fun cancel() {
        if (!waiting.value) return
        waiting.value = false
        player?.setPauseAtEndOfMediaItems(false)
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) cancel()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (mediaItem == null || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK ||
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED
        ) cancel()
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_ENDED) cancel()
    }

    override fun onPlayerError(error: PlaybackException) = cancel()
}
