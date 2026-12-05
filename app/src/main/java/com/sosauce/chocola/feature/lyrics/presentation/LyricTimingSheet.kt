package com.sosauce.chocola.feature.lyrics.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.domain.model.LyricTimingOffset
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricTimingSheet(
    currentOffsetMs: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by rememberSaveable(currentOffsetMs) { mutableIntStateOf(currentOffsetMs) }
    val step = LyricTimingOffset.StepMs
    val limit = LyricTimingOffset.LimitMs
    val title = stringResource(R.string.lyric_timing_title)
    val valueLabel = when {
        draft < 0 -> stringResource(R.string.lyric_timing_current_earlier, abs(draft))
        draft > 0 -> stringResource(R.string.lyric_timing_current_later, draft)
        else -> stringResource(R.string.lyric_timing_current_synced)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.lyric_timing_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                valueLabel,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Slider(
                value = draft.toFloat(),
                onValueChange = { draft = LyricTimingOffset.clamp((it / step).roundToInt() * step) },
                valueRange = -limit.toFloat()..limit.toFloat(),
                modifier = Modifier.semantics {
                    contentDescription = title
                    stateDescription = valueLabel
                },
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = { draft = LyricTimingOffset.clamp(draft - step) },
                    enabled = draft > -limit,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.lyric_timing_earlier, step)) }
                OutlinedButton(
                    onClick = { draft = LyricTimingOffset.clamp(draft + step) },
                    enabled = draft < limit,
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.lyric_timing_later, step)) }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { draft = 0 }, enabled = draft != 0) {
                    Text(stringResource(R.string.lyric_timing_reset))
                }
                Button(onClick = { onSave(draft) }, enabled = draft != currentOffsetMs) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}
