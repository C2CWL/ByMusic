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
import java.util.regex.PatternSyntaxException

fun List<CuteTrack>.search(
    query: String,
    searchSettings: SearchSettings,
): List<CuteTrack> {
    val regexPattern = try {
        query.regex(searchSettings.matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }
    val compactQuery = if (searchSettings.regex) query else query.compactMusicSearchText()
    return filter { track ->
        if (searchSettings.regex) {
            regexPattern.containsMatchIn(track.title) || regexPattern.containsMatchIn(track.artist)
        } else {
            try {
                track.title.compactMusicSearchText().contains(compactQuery, !searchSettings.matchCase)
                        || track.artist.compactMusicSearchText().contains(compactQuery, !searchSettings.matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }
}


fun List<Album>.ordered(
    sort: AlbumSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Album> {
    val regexPattern = try {
        query.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }

    val filtered = this.filter { track ->
        if (regex) {
            regexPattern.containsMatchIn(track.name) || regexPattern.containsMatchIn(track.artist)
        } else {
            try {
                track.name.contains(query, !matchCase)
                        || track.artist.contains(query, !matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }

    return filtered
        .sortedBy {
            when (sort) {
                AlbumSort.NAME -> it.name
                AlbumSort.ARTIST -> it.artist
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
    val regexPattern = try {
        query.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }

    val filtered = this.filter { track ->
        if (regex) {
            regexPattern.containsMatchIn(track.name)
        } else {
            try {
                track.name.contains(query, !matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }

    return when (sort) {
        ArtistSort.NAME -> filtered.sortedBy { it.name }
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
