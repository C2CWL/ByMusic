package com.sosauce.chocola.core.data.playback

import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.sosauce.chocola.core.data.mapper.toSnapshot
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.online.OnlineTracks
import com.sosauce.chocola.core.domain.player.PlaybackCheckpoint
import com.sosauce.chocola.core.domain.player.persistentPlaybackUri

/** Build a restorable queue from the service player, not the controller's shuffled UI list. */
@OptIn(UnstableApi::class)
internal class PlaybackQueue {
    private var queue: List<CuteTrack>? = null
    private var savedIndices = IntArray(0)

    fun invalidate() {
        queue = null
    }

    fun capture(
        player: Player,
        library: () -> List<CuteTrack>,
    ): PlaybackCheckpoint {
        val tracks = queue ?: readQueue(player, library()).also { queue = it }
        val index = savedIndices.getOrElse(player.currentMediaItemIndex) { -1 }
        return PlaybackCheckpoint(
            queue = tracks,
            index = index.coerceAtLeast(0),
            positionMs = if (index < 0 || player.playbackState == Player.STATE_ENDED) 0 else player.currentPosition.coerceAtLeast(0),
            repeatMode = player.repeatMode,
            shuffle = player.shuffleModeEnabled,
            speed = player.playbackParameters.speed,
            pitch = player.playbackParameters.pitch,
        )
    }

    private fun readQueue(
        player: Player,
        library: List<CuteTrack>,
    ): List<CuteTrack> {
        val byId = library.associateBy { it.mediaId }
        savedIndices = IntArray(player.mediaItemCount) { -1 }
        return buildList {
            for (i in savedIndices.indices) {
                val item = player.getMediaItemAt(i)
                val rawUri =
                    item.localConfiguration
                        ?.uri
                        ?.toString()
                        .orEmpty()
                val uri = persistentPlaybackUri(item.mediaId, rawUri) ?: continue
                val track =
                    item.localConfiguration?.tag as? CuteTrack
                        ?: byId[item.mediaId]?.takeIf { it.uriText == uri }
                        ?: OnlineTracks.fromSnapshot(item.toSnapshot())
                        ?: item.toTrack(uri)
                savedIndices[i] = size
                add(track.copy(uriString = uri))
            }
        }
    }
}

@OptIn(UnstableApi::class)
internal fun MediaItem.toTrack(uri: String = localConfiguration?.uri?.toString().orEmpty()): CuteTrack =
    CuteTrack(
        mediaId = mediaId,
        uriString = uri,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString().orEmpty(),
        artUri = mediaMetadata.artworkUri?.toString(),
        durationMillis = mediaMetadata.durationMs ?: 0,
    )
