package c2cw.bymusic.feature.playing.presentation.components

import android.content.ClipData
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import kotlinx.coroutines.launch

/** Returns null when the current track has no copyable fields. */
@Composable
internal fun rememberTrackInfoCopyAction(track: CuteTrack): (() -> Unit)? {
    val current = remember(track.title, track.artist, track.album) {
        TrackInfoCopyText(track.title, track.artist, track.album)
    }
    // Keep the song the user opened, even if playback changes before they pick a field.
    var selected by remember { mutableStateOf<TrackInfoCopyText?>(null) }
    selected?.let {
        TrackInfoCopyDialog(it, onDismiss = { selected = null })
    }
    return if (current.hasContent) ({ selected = current }) else null
}

@Composable
private fun TrackInfoCopyDialog(info: TrackInfoCopyText, onDismiss: () -> Unit) {
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val choices = listOf(
        R.string.track_copy_title to info.title,
        R.string.track_copy_artist to info.artist,
        R.string.track_copy_title_artist to info.titleAndArtist,
        R.string.track_copy_album to info.album,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.track_copy_info)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for ((label, value) in choices) {
                    if (value == null) continue
                    TextButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(context.getString(label), value)))
                                // Android 13 and later already show system clipboard feedback.
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                    Toast.makeText(context, R.string.track_copy_done, Toast.LENGTH_SHORT).show()
                                }
                                onDismiss()
                            }
                        },
                    ) {
                        Text(stringResource(label))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        },
    )
}
