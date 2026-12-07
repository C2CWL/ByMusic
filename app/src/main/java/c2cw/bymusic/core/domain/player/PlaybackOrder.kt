package c2cw.bymusic.core.domain.player

import androidx.media3.common.Player

/** UI playback modes. These only change traversal; they never replace or seek the queue. */
internal enum class PlaybackOrder(val repeatMode: Int, val shuffle: Boolean) {
    SEQUENTIAL(Player.REPEAT_MODE_OFF, false),
    LOOP_QUEUE(Player.REPEAT_MODE_ALL, false),
    LOOP_TRACK(Player.REPEAT_MODE_ONE, false),
    SHUFFLE(Player.REPEAT_MODE_OFF, true);

    fun next(): PlaybackOrder = entries[(ordinal + 1) % entries.size]

    fun applyTo(player: Player) {
        // Clear the conflicting flag first, even when a saved older version had both on.
        if (!shuffle && player.shuffleModeEnabled) player.shuffleModeEnabled = false
        if (player.repeatMode != repeatMode) player.repeatMode = repeatMode
        if (shuffle && !player.shuffleModeEnabled) player.shuffleModeEnabled = true
    }

    companion object {
        fun from(repeatMode: Int, shuffle: Boolean): PlaybackOrder = when {
            repeatMode == Player.REPEAT_MODE_ONE -> LOOP_TRACK
            shuffle -> SHUFFLE
            repeatMode == Player.REPEAT_MODE_ALL -> LOOP_QUEUE
            else -> SEQUENTIAL
        }
    }
}
