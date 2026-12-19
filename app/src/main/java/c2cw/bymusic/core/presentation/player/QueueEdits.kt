package c2cw.bymusic.core.presentation.player

import androidx.media3.common.Player
import c2cw.bymusic.core.domain.model.CuteTrack

internal fun Player.queueIds() = List(mediaItemCount) { getMediaItemAt(it).mediaId }

internal fun Player.matchesItem(index: Int, mediaId: String) =
    index in 0 until mediaItemCount && getMediaItemAt(index).mediaId == mediaId

internal fun queueAdditions(ids: List<String>, tracks: List<CuteTrack>): List<CuteTrack> {
    val seen = ids.toHashSet()
    return tracks.filter { seen.add(it.mediaId) }
}

internal data class NextEdit(val from: Int?, val to: Int)

internal fun planNext(ids: List<String>, current: Int, target: String): NextEdit? {
    if (ids.isEmpty()) return NextEdit(null, 0)
    if (current !in ids.indices || ids[current] == target) return null
    // Prefer an upcoming copy. Moving an earlier item shifts the current item left.
    val from = (current + 1 until ids.size).firstOrNull { ids[it] == target }
        ?: ids.indexOf(target).takeIf { it >= 0 }
    return NextEdit(from, if (from != null && from < current) current else current + 1)
}
