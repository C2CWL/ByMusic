package c2cw.bymusic.core.data.auto

import androidx.media3.common.MediaItem
import c2cw.bymusic.core.data.library.AbstractTracksScanner
import c2cw.bymusic.core.data.mapper.toMediaItem
import c2cw.bymusic.core.domain.model.CuteTrack

class AndroidAutoHelper(abstractTracksScanner: AbstractTracksScanner) {
    internal val tracks = abstractTracksScanner.latestTracks()

    fun getMediaItem(id: String): MediaItem? = tracks.value.firstOrNull { it.mediaId == id }?.toMediaItem()

    fun searchCount(query: String): Int = tracks.value.count { it.matchesQuery(query) }

    fun getChildrenMediaItems(page: Int, pageSize: Int, query: String? = null): List<MediaItem> =
        pageLibraryItems(tracks.value.asSequence().filter { query == null || it.matchesQuery(query) }, page, pageSize)
            .map { it.toMediaItem() }

    private fun CuteTrack.matchesQuery(query: String): Boolean =
        title.contains(query, ignoreCase = true) || artist.contains(query, ignoreCase = true)
}

internal fun <T> pageLibraryItems(items: Sequence<T>, page: Int, pageSize: Int): List<T> {
    if (page < 0 || pageSize <= 0) return emptyList()
    val offset = page.toLong() * pageSize
    if (offset > Int.MAX_VALUE) return emptyList()
    return items.drop(offset.toInt()).take(pageSize).toList()
}
