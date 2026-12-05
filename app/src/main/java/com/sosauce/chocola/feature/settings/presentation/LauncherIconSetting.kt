package com.sosauce.chocola.feature.settings.presentation

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.app.component
import com.sosauce.chocola.app.currentLauncherIcon
import com.sosauce.chocola.app.launcherIcons
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable

@Composable
fun LauncherIconSetting() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var selected by remember {
        mutableStateOf(currentLauncherIcon(context).alias)
    }
    SettingsClickable(
        title = stringResource(R.string.launcher_icon),
        description = launcherIcons.first { it.alias == selected }.label,
        icon = R.drawable.system_theme,
        onClick = { open = true }
    )
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.launcher_icon)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.launcher_icon_delay))
                launcherIcons.forEach { icon ->
                    Row(Modifier.fillMaxWidth().clickable {
                        val pm = context.packageManager
                        val changes = launcherIcons.map {
                            val component = it.component(context)
                            val state = if (it == icon) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                            component to state
                        }
                        if (Build.VERSION.SDK_INT >= 33) {
                            pm.setComponentEnabledSettings(changes.map { (component, state) ->
                                PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
                            })
                        } else {
                            // Enable the new entry first so the app always has a launcher entry.
                            changes.sortedBy { if (it.second == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) 0 else 1 }
                                .forEach { (component, state) -> pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP) }
                        }
                        selected = icon.alias
                        open = false
                    }.padding(vertical = 8.dp)) {
                        RadioButton(selected = selected == icon.alias, onClick = null)
                        Image(painterResource(icon.image), null, Modifier.size(48.dp))
                        Text(icon.label, Modifier.padding(12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) } }
    )
}
