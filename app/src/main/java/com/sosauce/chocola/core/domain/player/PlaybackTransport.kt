package com.sosauce.chocola.core.domain.player

import androidx.annotation.OptIn
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util

/** The request to play survives buffering and temporary audio-focus loss. */
internal fun isPlaybackRequested(
    playWhenReady: Boolean,
    @Player.State playbackState: Int,
): Boolean = playWhenReady && (playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_READY)

@OptIn(UnstableApi::class)
internal fun Player.playOrPause() {
    if (isPlaybackRequested(playWhenReady, playbackState)) {
        Util.handlePauseButtonAction(this)
    } else {
        // Media3 prepares an idle/failed player and rewinds an ended item before playing.
        Util.handlePlayButtonAction(this)
    }
}
