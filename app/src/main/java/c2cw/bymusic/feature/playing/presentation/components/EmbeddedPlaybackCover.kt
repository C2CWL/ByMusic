package c2cw.bymusic.feature.playing.presentation.components

import android.media.MediaMetadataRetriever
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import c2cw.bymusic.core.domain.model.CuteTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun rememberEmbeddedPlaybackCover(track: CuteTrack, fullCover: Boolean): ByteArray? {
    val enabled = fullCover && shouldReadEmbeddedPlaybackCover(track.isOnline, track.uriText, track.artUri)
    val context = LocalContext.current.applicationContext
    var cover by remember(context, track.mediaId, track.uriText, enabled) { mutableStateOf<ByteArray?>(null) }
    LaunchedEffect(context, track.mediaId, track.uriText, enabled) {
        if (enabled) {
            // MediaStore's /albumart is a useful fallback, but may be a cached thumbnail.
            cover = withContext(Dispatchers.IO) {
                val retriever = try {
                    MediaMetadataRetriever()
                } catch (_: RuntimeException) {
                    return@withContext null
                }
                try {
                    retriever.setDataSource(context, track.uri)
                    retriever.embeddedPicture?.takeIf { it.isNotEmpty() && it.size <= MAX_EMBEDDED_COVER_BYTES }
                } catch (_: RuntimeException) {
                    null
                } catch (_: java.io.IOException) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
    }
    return cover
}
