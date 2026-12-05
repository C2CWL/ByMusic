package com.sosauce.chocola.core.domain.model

import java.security.MessageDigest

internal object LyricTimingOffset {
    const val StepMs = 100
    const val LimitMs = 10_000

    fun clamp(offsetMs: Int): Int = offsetMs.coerceIn(-LimitMs, LimitMs)

    /** Keep local URIs and online provider IDs in separate namespaces. */
    fun trackKey(mediaId: String, uri: String, online: Boolean): String? = when {
        mediaId.isBlank() -> null
        online -> "online:$mediaId"
        uri.isNotBlank() -> "local-uri:$uri"
        else -> "local-id:$mediaId"
    }

    /** Don't expose plugin IDs or local paths in the preferences key. */
    fun preferenceSuffix(trackKey: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(trackKey.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /**
     * Positive values delay both line and word timing. Negative values may put
     * timing before zero, which means the lyric is already in progress at playhead zero.
     * Keep original IDs and metadata so offsets never mutate the source or reset row identity.
     */
    fun apply(source: List<Lyrics>, offsetMs: Int): List<Lyrics> {
        val offset = clamp(offsetMs)
        if (offset == 0 || source.isEmpty()) return source
        fun shift(time: Int): Int =
            (time.toLong() + offset).coerceIn(Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()).toInt()
        return source.map { line ->
            line.copy(
                timestamp = shift(line.timestamp),
                endTimestamp = line.endTimestamp?.let(::shift),
                words = line.words.map { word -> word.copy(start = shift(word.start), end = shift(word.end)) }
            )
        }
    }
}
