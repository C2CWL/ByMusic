package c2cw.bymusic.core.domain.player

internal object LocalCrossfadePolicy {
    const val DURATION_MS = 4_000L
    const val PREPARE_MS = 5_000L
    const val MIN_FADE_MS = 750L
    const val GAPLESS_PRELOAD_US = 3_000_000L

    // Limit overlap to half of either track so the overlap cannot swallow most of a short track.
    fun window(sourceDurationMs: Long, targetDurationMs: Long): Long =
        minOf(DURATION_MS, sourceDurationMs / 2L, targetDurationMs / 2L)
            .takeIf { it >= MIN_FADE_MS } ?: 0L

    fun gaplessPreload(enabled: Boolean, hasLocalNext: Boolean, willCrossfade: Boolean): Boolean =
        enabled && hasLocalNext && !willCrossfade

    // Generic content providers can proxy cloud storage. Only prefetch from known local sources.
    fun isLocal(scheme: String?, authority: String?, encodedPath: String?, ownAuthority: String): Boolean =
        when (scheme) {
            "file" -> authority.isNullOrEmpty() && encodedPath?.startsWith('/') == true
            "content" -> when (authority) {
                "media" -> encodedPath?.let(MEDIASTORE_AUDIO::matches) == true
                "com.android.externalstorage.documents", ownAuthority -> true
                "com.android.providers.media.documents" -> encodedPath?.let(MEDIA_DOCUMENT_AUDIO::matches) == true
                "com.android.providers.downloads.documents" -> encodedPath?.let(RAW_DOWNLOAD::matches) == true
                else -> false
            }
            else -> false
        }

    // With repeat-all, index 0 can legitimately be the next item after the last one.
    fun hasNextItem(sourceIndex: Int, targetIndex: Int, itemCount: Int): Boolean =
        sourceIndex in 0 until itemCount && targetIndex in 0 until itemCount && sourceIndex != targetIndex

    fun eligible(
        sourceId: String,
        targetId: String,
        sourceAlbum: String?,
        targetAlbum: String?,
        shuffle: Boolean,
        repeatOne: Boolean,
        speed: Float,
    ): Boolean {
        val knownAlbum = sourceAlbum.knownAlbum()
        return sourceId.isNotBlank() && targetId.isNotBlank() && sourceId != targetId &&
            !shuffle && !repeatOne && speed == 1f &&
            (knownAlbum == null || !knownAlbum.equals(targetAlbum.knownAlbum(), ignoreCase = true))
    }

    fun progress(remainingMs: Long, fadeWindowMs: Long): Float =
        (1f - remainingMs.toFloat() / fadeWindowMs.coerceAtLeast(1L)).coerceIn(0f, 1f)

    // MediaStore and our document importer use this sentinel for absent metadata.
    // Two tracks with no album are not two tracks on the same album.
    private fun String?.knownAlbum(): String? =
        this?.trim()?.takeUnless { it.isEmpty() || it.equals("<unknown>", ignoreCase = true) }

    private val MEDIASTORE_AUDIO = Regex("/[^/]+/audio/media/[0-9]+")
    private val MEDIA_DOCUMENT_AUDIO = Regex("/document/audio(?:%3a|:)[0-9]+", RegexOption.IGNORE_CASE)
    private val RAW_DOWNLOAD = Regex("/document/raw(?:%3a|:)%2f[^/]+", RegexOption.IGNORE_CASE)
}
