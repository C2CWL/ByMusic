package c2cw.bymusic.feature.playing.presentation.components

private const val FULL_COVER_THRESHOLD_PX = 256
private const val MAX_FULL_COVER_PX = 1536
internal const val MAX_EMBEDDED_COVER_BYTES = 8 * 1024 * 1024

/** Decode once per measured endpoint, not at the current animation frame's dimensions. */
internal fun playbackCoverDecodeSidePx(sidePx: Int): Int? =
    sidePx.takeIf { it >= FULL_COVER_THRESHOLD_PX }?.coerceAtMost(MAX_FULL_COVER_PX)

/** Don't replace explicitly supplied artwork or open a network URI as a local file. */
internal fun shouldReadEmbeddedPlaybackCover(isOnline: Boolean, mediaUri: String, coverUri: String?): Boolean =
    !isOnline &&
        (mediaUri.startsWith("content://", ignoreCase = true) || mediaUri.startsWith("file://", ignoreCase = true)) &&
        (coverUri.isNullOrBlank() || coverUri == "$mediaUri/albumart")
