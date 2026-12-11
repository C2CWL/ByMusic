package c2cw.bymusic.feature.playing.presentation.components

internal class TrackInfoCopyText(rawTitle: String, rawArtist: String, rawAlbum: String) {
    val title = rawTitle.knownMetadata()
    val artist = rawArtist.knownMetadata()
    val album = rawAlbum.knownMetadata()
    val titleAndArtist = if (title != null && artist != null) "$title - $artist" else null
    val hasContent = title != null || artist != null || album != null

    private fun String.knownMetadata(): String? =
        trim().takeUnless { it.isEmpty() || it.equals("<unknown>", ignoreCase = true) }
}
