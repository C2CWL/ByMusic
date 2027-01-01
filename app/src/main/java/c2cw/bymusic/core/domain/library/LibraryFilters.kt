package c2cw.bymusic.core.domain.library

import c2cw.bymusic.core.domain.model.Album
import c2cw.bymusic.core.domain.model.AlbumSort
import c2cw.bymusic.core.domain.model.Artist
import c2cw.bymusic.core.domain.model.ArtistSort
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.model.SearchSettings
import c2cw.bymusic.core.domain.util.compactMusicSearchText
import c2cw.bymusic.core.domain.util.regex
import c2cw.bymusic.core.domain.util.thenIf
import java.text.Normalizer
import java.util.regex.PatternSyntaxException

private val accentsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

internal fun String.unaccent() =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(accentsRegex, "")

private fun matcher(query: String, regex: Boolean, matchCase: Boolean, compact: Boolean): (String) -> Boolean {
    fun clean(text: String) = text.unaccent().let { if (compact) it.compactMusicSearchText() else it }
    val cleanQuery = clean(query)
    if (!regex) return { clean(it).contains(cleanQuery, ignoreCase = !matchCase) }

    val pattern = try {
        cleanQuery.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        return { false }
    }
    return { pattern.containsMatchIn(clean(it)) }
}

fun List<CuteTrack>.search(
    query: String,
    searchSettings: SearchSettings,
): List<CuteTrack> {
    val matches = matcher(query, searchSettings.regex, searchSettings.matchCase, compact = !searchSettings.regex)
    return filter { track -> matches(track.title) || matches(track.artist) }
}


fun List<Album>.ordered(
    sort: AlbumSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Album> {
    val matches = matcher(query, regex, matchCase, compact = false)

    return filter { track -> matches(track.name) || matches(track.artist) }
        .sortedBy {
            when (sort) {
                AlbumSort.NAME -> it.name.unaccent()
                AlbumSort.ARTIST -> it.artist.unaccent()
            }
        }.thenIf(!ascending) { asReversed() }
}

fun List<Artist>.ordered(
    sort: ArtistSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Artist> {
    val matches = matcher(query, regex, matchCase, compact = false)
    val filtered = filter { matches(it.name) }

    return when (sort) {
        ArtistSort.NAME -> filtered.sortedBy { it.name.unaccent() }
        ArtistSort.NB_ALBUMS -> filtered.sortedBy { it.numberAlbums }
        ArtistSort.NB_TRACKS -> filtered.sortedBy { it.tracks.size }
    }.thenIf(!ascending) { asReversed() }
}

fun List<CuteTrack>.orderAlbumTrackNumber(): List<CuteTrack> {
    return sortedWith(
        compareBy(
            { it.trackNumber == 0 },
            { it.trackNumber }
        )
    )
}

fun List<CuteTrack>.sortByAlbum(): List<CuteTrack> {
    return sortedWith(compareBy({ it.album }, { it.trackNumber }))
}
