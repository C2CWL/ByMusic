package c2cw.bymusic.feature.library.presentation.main.components

import android.content.Context
import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import com.sosauce.chocola.core.data.audio.AudioInfoReader
import com.sosauce.chocola.core.data.audio.AudioQuality
import com.sosauce.chocola.core.data.audio.detectAudioQuality
import c2cw.bymusic.core.domain.model.CuteTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SongBadge(
    @StringRes val label: Int,
    @StringRes val description: Int,
    val lightInk: Color,
    val darkInk: Color,
) {
    HiRes(R.string.local_badge_hi_res, R.string.quality_hi_res, Color(0xFF715000), Color(0xFFECC775)),
    Lossless(R.string.local_badge_sq, R.string.quality_lossless, Color(0xFF24547B), Color(0xFFA8CEF1)),
    HighQuality(R.string.local_badge_hq, R.string.local_song_high_quality, Color(0xFF76506D), Color(0xFFD5B5CF)),
    None(0, 0, Color.Unspecified, Color.Unspecified),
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
                AudioQuality.LOSSY -> if (info.bitRate >= 319_000) SongBadge.HighQuality else SongBadge.None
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
    val qualityDescription = stringResource(badge.description)
    Text(
        text = stringResource(badge.label),
        modifier = Modifier
            .border(.5.dp, ink.copy(alpha = if (dark) .40f else .35f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp)
            .clearAndSetSemantics { contentDescription = qualityDescription },
        color = ink,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.Medium,
            letterSpacing = .15.sp,
        ),
        maxLines = 1,
    )
}
