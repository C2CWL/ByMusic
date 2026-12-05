@file:OptIn(
    ExperimentalMaterial3Api::class, ExperimentalTime::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.sosauce.chocola.feature.playing.presentation.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import kotlin.time.ExperimentalTime

@Composable
fun CuteTimePicker(
    currentTimerTime: Long,
    waitingForTrackEnd: Boolean,
    onDismissRequest: () -> Unit,
    onSetTimer: (hours: Long, minutes: Long, finishCurrentTrack: Boolean) -> Unit,
    onCancelTimer: () -> Unit
) {

    val timePickerState = rememberTimePickerState(
        is24Hour = true
    )
    val hasRunningTimer = currentTimerTime > 0 || waitingForTrackEnd
    var finishCurrentTrack by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        title = {
            Text(
                text = stringResource(R.string.set_sleep_timer)
            )
        },
        icon = {
            Icon(
                painter = painterResource(R.drawable.sleep_timer_filled),
                contentDescription = null
            )
        },
        text = {
            if (hasRunningTimer) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.ongoing_sleep_timer))
                    Text(
                        text = if (waitingForTrackEnd) stringResource(R.string.sleep_wait_for_track_end)
                        else stringResource(R.string.timer_will_end_in) + " " +
                            DateUtils.formatElapsedTime(currentTimerTime / 1000),
                        style = MaterialTheme.typography.labelSmallEmphasized
                    )
                    Button(
                        onClick = onCancelTimer,
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text(stringResource(R.string.cancel_timer))
                    }
                }
            } else {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TimePicker(timePickerState)
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            value = finishCurrentTrack,
                            role = Role.Switch,
                            onValueChange = { finishCurrentTrack = it },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.sleep_finish_current_track),
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                        )
                        Switch(checked = finishCurrentTrack, onCheckedChange = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (hasRunningTimer) {
                        onDismissRequest()
                    } else {
                        onSetTimer(
                            timePickerState.hour.toLong(),
                            timePickerState.minute.toLong(),
                            finishCurrentTrack,
                        )
                    }
                },
                shapes = ButtonDefaults.shapes()
            ) {
                Text(stringResource(R.string.okay))
            }
        },
        dismissButton = {
            if (!hasRunningTimer) {
                TextButton(
                    onClick = onDismissRequest,
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        },
        onDismissRequest = onDismissRequest
    )
}