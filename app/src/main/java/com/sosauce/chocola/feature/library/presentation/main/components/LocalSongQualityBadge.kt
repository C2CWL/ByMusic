package com.sosauce.chocola.feature.library.presentation.main.components

import android.content.Context
import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.data.audio.AudioInfoReader
import com.sosauce.chocola.core.data.audio.AudioQuality
import com.sosauce.chocola.core.data.audio.detectAudioQuality
import com.sosauce.chocola.core.domain.model.CuteTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SongBadge(
    @StringRes val label: Int,
    val lightInk: Color,
    val darkInk: Color,
) {
    HiRes(R.string.quality_hi_res, Color(0xFF785200), Color(0xFFF7D07B)),
    Lossless(R.string.quality_lossless, Color(0xFF1D5794), Color(0xFF9FC9FC)),
    HighQuality(R.string.local_song_high_quality, Color(0xFF8B4423), Color(0xFFF0AA85)),
    Lossy(R.string.quality_lossy, Color(0xFF5C6069), Color(0xFFC5C8D0)),
    None(0, Color.Unspecified, Color.Unspecified),
}

private object SongBadgeCache {
    private data class Key(val id: String, val uri: String, val durationMs: Long)
    private val cache = LruCache<Key, SongBadge>(384)
    private val dispatcher = Dispatchers.IO.limitedParallelism(2)

    suspend fun read(context: Context, track: CuteTrack): SongBadge {
        if (track.isOnline || track.uri.scheme !in setOf("content", "file")) return SongBadge.None
        val key = Key(track.mediaId, track.uriText, track.durationMillis)
        cache.get(key)?.let { return it }

        return withContext(dispatcher) {
            cache.get(key)?.let { return@withContext it }
            val info = try {
                AudioInfoReader.readPlaybackFormat(context, track)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Inaccessible providers can recover; do not persist a failed lookup.
                return@withContext SongBadge.None
            }
            val badge = when (detectAudioQuality(info)) {
                AudioQuality.HI_RES -> SongBadge.HiRes
                AudioQuality.LOSSLESS -> SongBadge.Lossless
                AudioQuality.LOSSY -> if (info.bitRate >= 319_000) SongBadge.HighQuality else SongBadge.Lossy
                AudioQuality.UNKNOWN -> SongBadge.None
            }
            cache.put(key, badge)
            badge
        }
    }
}

@Composable
internal fun LocalSongQualityBadge(track: CuteTrack) {
    val context = LocalContext.current.applicationContext
    val badge by produceState(SongBadge.None, track.mediaId, track.uriText, track.durationMillis) {
        value = SongBadge.None
        value = SongBadgeCache.read(context, track)
    }
    if (badge == SongBadge.None) return

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val ink = if (dark) badge.darkInk else badge.lightInk
    Text(
        text = stringResource(badge.label),
        modifier = Modifier
            .background(ink.copy(alpha = if (dark) 0.15f else 0.10f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        color = ink,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        maxLines = 1,
    )
}
