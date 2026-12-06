package c2cw.bymusic.feature.playing.presentation.components

private const val STANDARD_COVER_PX = 1024
private const val MAX_FULL_COVER_PX = 1536
internal const val MAX_EMBEDDED_COVER_BYTES = 8 * 1024 * 1024

/** Decode once per measured endpoint, not at the current animation frame's dimensions. */
internal fun playbackCoverDecodeSidePx(sidePx: Int, fullScreen: Boolean): Int? = when {
    !fullScreen -> null
    sidePx <= STANDARD_COVER_PX -> STANDARD_COVER_PX
    else -> MAX_FULL_COVER_PX
}

internal fun playbackCoverMemoryKey(artUri: String, sidePx: Int): String =
    "playback-cover/full/v2/$sidePx/$artUri"

/** A rotating square must fit inside the original square, not zoom past it. */
internal fun containedCoverRotationScale(degrees: Float): Float {
    if (!degrees.isFinite()) return 1f
    val radians = Math.toRadians((degrees % 360).toDouble())
    return (1.0 / (kotlin.math.abs(kotlin.math.sin(radians)) +
        kotlin.math.abs(kotlin.math.cos(radians)))).toFloat()
}

/** Don't replace explicitly supplied artwork or open a network URI as a local file. */
internal fun shouldReadEmbeddedPlaybackCover(isOnline: Boolean, mediaUri: String, coverUri: String?): Boolean =
    !isOnline &&
        (mediaUri.startsWith("content://", ignoreCase = true) || mediaUri.startsWith("file://", ignoreCase = true)) &&
        (coverUri.isNullOrBlank() || coverUri == "$mediaUri/albumart")
