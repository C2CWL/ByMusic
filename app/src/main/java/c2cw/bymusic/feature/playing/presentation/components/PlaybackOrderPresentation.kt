package c2cw.bymusic.feature.playing.presentation.components

import c2cw.bymusic.R
import c2cw.bymusic.core.domain.player.PlaybackOrder

internal val PlaybackOrder.iconRes: Int
    get() = when (this) {
        PlaybackOrder.SEQUENTIAL -> R.drawable.playback_order_sequential
        PlaybackOrder.LOOP_QUEUE -> R.drawable.repeat
        PlaybackOrder.LOOP_TRACK -> R.drawable.repeat_one
        PlaybackOrder.SHUFFLE -> R.drawable.shuffle
    }

internal val PlaybackOrder.labelRes: Int
    get() = when (this) {
        PlaybackOrder.SEQUENTIAL -> R.string.playback_order_sequential
        PlaybackOrder.LOOP_QUEUE -> R.string.playback_order_loop_queue
        PlaybackOrder.LOOP_TRACK -> R.string.playback_order_loop_track
        PlaybackOrder.SHUFFLE -> R.string.playback_order_shuffle
    }
