package c2cw.bymusic.core.domain.online

import c2cw.bymusic.core.domain.model.CuteTrack
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Independent local favourites for online tracks. Storing the full track snapshot keeps
 * the list usable offline even when a catalogue page or plugin is unavailable; playback
 * still resolves through the normal online resolver when the user taps the track.
 */
object OnlineFavorites {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(track: CuteTrack): String = json.encodeToString(track)

    fun decode(raw: String): CuteTrack? = runCatching {
        json.decodeFromString<CuteTrack>(raw)
    }.getOrNull()?.takeIf { it.isOnline && it.mediaId.isNotBlank() && it.title.isNotBlank() }

    fun contains(values: Set<String>, mediaId: String): Boolean =
        values.any { decode(it)?.mediaId == mediaId }

    fun toggle(values: Set<String>, track: CuteTrack): Set<String> {
        val encoded = encode(track)
        val withoutThis = values.filterNot { decode(it)?.mediaId == track.mediaId }.toSet()
        return if (withoutThis.size == values.size) withoutThis + encoded else withoutThis
    }

    fun tracks(values: Set<String>): List<CuteTrack> = values.mapNotNull(::decode)
        .distinctBy { it.mediaId }
        .sortedBy { it.title.lowercase() }
}
