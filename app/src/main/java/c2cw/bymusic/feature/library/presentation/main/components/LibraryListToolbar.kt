package c2cw.bymusic.feature.library.presentation.main.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import io.github.suqi8.coui.kmp.basic.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.presentation.components.CuteSearchbarDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryListToolbar(
    trackCount: Int,
    onShuffle: () -> Unit,
    onQueue: () -> Unit,
    selecting: Boolean = false,
    onToggleSelection: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var sortExpanded by remember { mutableStateOf(false) }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compact) 0.dp else 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShuffle, enabled = trackCount > 0 && !selecting) {
            Icon(
                painter = painterResource(R.drawable.shuffle),
                contentDescription = stringResource(R.string.shuffle),
                tint = COUITheme.colorScheme.labelPrimary,
            )
        }
        Text(
            text = if (compact) NumberFormat.getIntegerInstance().format(trackCount)
                else pluralStringResource(R.plurals.tracks_plural, trackCount, trackCount),
            style = if (compact) MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
                else COUITheme.textStyles.bodyM,
            color = if (compact) MaterialTheme.colorScheme.onSurface
                else COUITheme.colorScheme.labelPrimary,
        )
        Spacer(modifier = Modifier.weight(1f))
        Box {
            IconButton(onClick = { sortExpanded = true }) {
                Icon(
                    painter = painterResource(if (compact) R.drawable.songs_sort_az else R.drawable.shapes),
                    modifier = Modifier.size(22.dp),
                    contentDescription = stringResource(R.string.library_sort),
                    tint = COUITheme.colorScheme.labelPrimary,
                )
            }
            DropdownMenuPopup(
                expanded = sortExpanded,
                onDismissRequest = { sortExpanded = false },
            ) {
                CuteSearchbarDefaults.TrackSortPopupContent()
            }
        }
        IconButton(onClick = onQueue) {
            Icon(
                painter = painterResource(if (compact) R.drawable.songs_queue else R.drawable.queue),
                modifier = Modifier.size(22.dp),
                contentDescription = stringResource(R.string.queue),
                tint = COUITheme.colorScheme.labelPrimary,
            )
        }
        if (onToggleSelection != null) {
            IconButton(
                modifier = Modifier.semantics { selected = selecting },
                enabled = trackCount > 0 || selecting,
                onClick = onToggleSelection,
            ) {
                Icon(
                    painter = painterResource(if (selecting) R.drawable.close else R.drawable.select_all),
                    contentDescription = stringResource(if (selecting) R.string.cancel else R.string.select),
                    tint = COUITheme.colorScheme.labelPrimary,
                )
            }
        }
    }
}
