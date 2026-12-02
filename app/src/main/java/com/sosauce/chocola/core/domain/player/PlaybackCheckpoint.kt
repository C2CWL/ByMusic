package com.sosauce.chocola.core.domain.player

import androidx.media3.common.Player
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.OnlinePlaybackUri
import kotlinx.serialization.Serializable
import java.net.URI

/** Durable queue state. Never stores a resolved stream URL or its request headers. */
@Serializable
internal data class PlaybackCheckpoint(
    val queue: List<CuteTrack> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val speed: Float = 1f,
    val pitch: Float = 1f,
) {
    fun forRestore(): PlaybackCheckpoint {
        val entries =
            queue.mapIndexedNotNull { originalIndex, track ->
                persistentPlaybackUri(track.mediaId, track.uriText)?.let { originalIndex to track.copy(uriString = it) }
            }
        val selected = entries.indexOfFirst { it.first == index }
        val position = positionMs.coerceAtLeast(0)
        val duration = entries.getOrNull(selected)?.second?.durationMillis ?: 0L
        return copy(
            queue = entries.map { it.second },
            index = selected.coerceAtLeast(0),
            positionMs = if (selected < 0 || (duration > 0 && position >= duration)) 0 else position,
            repeatMode =
                when (repeatMode) {
                    Player.REPEAT_MODE_ONE, Player.REPEAT_MODE_ALL -> repeatMode
                    else -> Player.REPEAT_MODE_OFF
                },
            speed = speed.takeIf { it.isFinite() && it > 0f } ?: 1f,
            pitch = pitch.takeIf { it.isFinite() && it > 0f } ?: 1f,
        )
    }

    companion object {
        fun fromLegacy(state: MusicState): PlaybackCheckpoint {
            val queue = state.loadedMedias
            val matches = { track: CuteTrack ->
                track.mediaId == state.track.mediaId && track.uriText == state.track.uriText
            }
            val index =
                if (queue.getOrNull(state.mediaIndex)?.let(matches) == true) {
                    state.mediaIndex
                } else {
                    queue.indexOfFirst(matches)
                }
            return PlaybackCheckpoint(queue, index, state.position, state.repeatMode, state.shuffle, state.speed, state.pitch)
        }
    }
}

internal fun persistentPlaybackUri(
    mediaId: String,
    uri: String,
): String? {
    OnlineMediaId.parse(mediaId)?.let { return OnlinePlaybackUri.of(it) }
    val parsed =
        try {
            URI(uri)
        } catch (_: java.net.URISyntaxException) {
            return null
        }
    return when {
        parsed.scheme == "content" && !parsed.rawAuthority.isNullOrBlank() -> uri
        parsed.scheme == "file" && parsed.path?.startsWith('/') == true -> uri
        else -> null
    }
}
