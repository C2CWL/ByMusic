package com.sosauce.chocola.core.domain.player

internal object LocalCrossfadePolicy {
    const val DURATION_MS = 4_000L
    const val PREPARE_MS = 5_000L

    // Generic content providers can proxy cloud storage. Only prefetch from known local sources.
    fun isLocal(scheme: String?, authority: String?, ownAuthority: String): Boolean = when (scheme) {
        "file" -> authority.isNullOrEmpty()
        "content" -> authority == "media" || authority == "com.android.externalstorage.documents" ||
            authority == ownAuthority
        else -> false
    }

    fun eligible(
        sourceId: String,
        targetId: String,
        sourceAlbum: String?,
        targetAlbum: String?,
        shuffle: Boolean,
        repeatOne: Boolean,
        speed: Float,
    ): Boolean = sourceId.isNotBlank() && targetId.isNotBlank() && sourceId != targetId &&
        !shuffle && !repeatOne && speed == 1f &&
        (sourceAlbum.isNullOrBlank() || !sourceAlbum.equals(targetAlbum, ignoreCase = true))

    fun progress(remainingMs: Long, fadeWindowMs: Long): Float =
        (1f - remainingMs.toFloat() / fadeWindowMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
}
