package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.PlaybackPageStyle

internal val PlaybackPageStyle.label: Int
    get() = when (this) {
        PlaybackPageStyle.CLASSIC -> R.string.playback_page_classic
        PlaybackPageStyle.VINYL -> R.string.playback_page_vinyl
        PlaybackPageStyle.IMMERSIVE -> R.string.playback_page_immersive
        PlaybackPageStyle.COVER -> R.string.playback_page_cover
    }

private val PlaybackPageStyle.description: Int
    get() = when (this) {
        PlaybackPageStyle.CLASSIC -> R.string.playback_page_classic_desc
        PlaybackPageStyle.VINYL -> R.string.playback_page_vinyl_desc
        PlaybackPageStyle.IMMERSIVE -> R.string.playback_page_immersive_desc
        PlaybackPageStyle.COVER -> R.string.playback_page_cover_desc
    }

@Composable
internal fun PlaybackPagePicker(
    current: PlaybackPageStyle,
    onSelect: (PlaybackPageStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playback_page_style)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                PlaybackPageStyle.entries.forEach { style ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(selected = current == style, role = Role.RadioButton) {
                                onSelect(style)
                                onDismiss()
                            }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = current == style, onClick = null)
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(stringResource(style.label), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(style.description), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } }
    )
}
