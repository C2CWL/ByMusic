package com.sosauce.chocola.feature.settings.presentation

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.sosauce.chocola.R
import com.sosauce.chocola.core.presentation.preferences.rememberAodEnableGestures
import com.sosauce.chocola.core.presentation.preferences.rememberAodShowControls
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSection
import com.sosauce.chocola.feature.settings.presentation.components.SettingsRowDivider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

@Composable
fun ColumnScope.AodSettings(
    onToggleAod: (Boolean) -> Unit
) {
    var enableGestures by rememberAodEnableGestures()
    var showControls by rememberAodShowControls()

    SettingsSection {
        SettingsClickable(
            title = stringResource(R.string.start_aod),
            icon = R.drawable.brightness_medium,
            onClick = { onToggleAod(true) }
        )
    }

    SettingsSection {
        SettingsSwitch(
            title = stringResource(R.string.enable_gestures),
            description = stringResource(R.string.enable_gestures_desc),
            checked = enableGestures,
            onCheckedChange = { enableGestures = !enableGestures }
        )
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.show_controls),
            checked = showControls,
            onCheckedChange = { showControls = !showControls }
        )
    }
}
