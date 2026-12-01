package com.sosauce.chocola.core.presentation.player

import com.sosauce.chocola.core.domain.model.Lyrics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object LyricsDisplayStore {
    private val _lyrics = MutableStateFlow<Pair<String?, List<Lyrics>>>(null to emptyList())
    val lyrics = _lyrics.asStateFlow()

    private val _line = MutableStateFlow("")
    val line = _line.asStateFlow()

    private val _lockscreenVisible = MutableStateFlow(false)
    val lockscreenVisible = _lockscreenVisible.asStateFlow()

    fun setLyrics(mediaId: String?, lyrics: List<Lyrics>) {
        _lyrics.value = mediaId to lyrics
        if (lyrics.isEmpty()) setLine("")
    }

    fun clearLyrics(mediaId: String? = null) {
        val currentMediaId = _lyrics.value.first
        if (mediaId == null || currentMediaId == null || currentMediaId == mediaId) {
            _lyrics.value = null to emptyList()
            setLine("")
        }
    }

    fun updatePosition(mediaId: String?, positionMs: Long) {
        val (storedMediaId, storedLyrics) = _lyrics.value
        if (storedLyrics.isEmpty()) {
            setLine("")
            return
        }
        if (storedMediaId != null && mediaId != null && storedMediaId != mediaId) {
            setLine("")
            return
        }
        val index = LyricsPositionClock.currentLineIndex(
            positionMs.coerceAtLeast(0L),
            storedLyrics.map { it.timestamp }
        )
        setLine(storedLyrics.getOrNull(index)?.displayText().orEmpty())
    }

    fun setLockscreenVisible(visible: Boolean) {
        if (_lockscreenVisible.value != visible) _lockscreenVisible.value = visible
    }

    private fun setLine(value: String) {
        if (_line.value != value) _line.value = value
    }

    private fun Lyrics.displayText(): String {
        val primary = lineLyrics.trim()
        val secondary = translation?.trim()
        return when {
            primary.isEmpty() -> secondary.orEmpty()
            secondary.isNullOrEmpty() -> primary
            else -> "$primary\n$secondary"
        }
    }
}
