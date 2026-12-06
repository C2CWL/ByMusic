package c2cw.bymusic.feature.settings.presentation

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import c2cw.bymusic.R
import c2cw.bymusic.core.data.diagnostics.DiagBootstrap
import c2cw.bymusic.core.data.diagnostics.DiagLogger
import c2cw.bymusic.core.data.diagnostics.DiagShare
import c2cw.bymusic.core.presentation.preferences.rememberDiagLoggingEnabled
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsGroup
import com.sosauce.chocola.feature.settings.presentation.components.SettingsRowDivider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
fun ColumnScope.SettingsDiagnostics() {
    val context = LocalContext.current
    val colors = COUITheme.colorScheme
    var loggingEnabled by rememberDiagLoggingEnabled()
    var confirmClear by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(loggingEnabled) {
        if (loggingEnabled) DiagBootstrap.ensureReady(context)
    }

    val statusColor = if (loggingEnabled) colors.primary else colors.labelSecondary
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(7.dp).background(statusColor, CircleShape))
        Text(
            text = stringResource(if (loggingEnabled) R.string.diag_status_recording else R.string.diag_status_off),
            style = COUITheme.textStyles.bodyM,
            color = statusColor,
        )
    }
    SettingsGroup {
        SettingsSwitch(
            title = stringResource(R.string.diag_logging),
            description = stringResource(R.string.diag_logging_desc),
            checked = loggingEnabled,
            onCheckedChange = { loggingEnabled = it },
        )
        SettingsRowDivider()
        SettingsClickable(
            title = stringResource(R.string.export_diag_logs),
            icon = R.drawable.share_filled,
            onClick = { DiagShare.share(context) },
        )
        SettingsRowDivider()
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button, onClick = { confirmClear = true })
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                painterResource(R.drawable.trash_rounded), null,
                Modifier.size(24.dp), tint = colors.error,
            )
            Text(
                stringResource(R.string.diag_clear_logs),
                style = COUITheme.textStyles.bodyM,
                color = colors.error,
            )
        }
    }
    Text(
        text = stringResource(R.string.diag_local_privacy),
        style = COUITheme.textStyles.caption,
        color = colors.labelSecondary,
        modifier = Modifier.padding(horizontal = 8.dp),
    )

    if (confirmClear) {
        Dialog(onDismissRequest = { confirmClear = false }) {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(colors.cardBackground).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(R.string.diag_clear_logs),
                    style = COUITheme.textStyles.headlineS,
                    color = colors.labelPrimary,
                )
                Text(
                    stringResource(R.string.diag_clear_logs_desc),
                    style = COUITheme.textStyles.bodyM,
                    color = colors.labelSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        stringResource(android.R.string.cancel),
                        style = COUITheme.textStyles.buttonM,
                        color = colors.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(colors.press).clickable(role = Role.Button) { confirmClear = false }
                            .padding(horizontal = 4.dp, vertical = 13.dp),
                    )
                    Text(
                        stringResource(R.string.diag_clear_action),
                        style = COUITheme.textStyles.buttonM,
                        color = colors.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                            .background(colors.error.copy(alpha = .12f))
                            .clickable(role = Role.Button) {
                                confirmClear = false
                                DiagLogger.clearLogs()
                                Toast.makeText(context, R.string.diag_logs_cleared, Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 4.dp, vertical = 13.dp),
                    )
                }
            }
        }
    }
}
