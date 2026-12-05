package com.sosauce.chocola.feature.settings.presentation

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.app.LAUNCHER_ART_CORNER_FRACTION
import com.sosauce.chocola.app.LAUNCHER_ART_FACE_FRACTION
import com.sosauce.chocola.app.LauncherIcon
import com.sosauce.chocola.app.component
import com.sosauce.chocola.app.displayedLauncherIcon
import com.sosauce.chocola.app.onLauncherIconChanged
import com.sosauce.chocola.app.launcherIcons
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable

@Composable
fun LauncherIconSetting() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val selected = displayedLauncherIcon(context)
    SettingsClickable(
        title = stringResource(R.string.launcher_icon),
        description = selected.label,
        icon = R.drawable.shapes,
        onClick = { open = true }
    )
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.launcher_icon)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
                Text(stringResource(R.string.launcher_icon_delay))
                launcherIcons.forEach { icon ->
                    val isSelected = selected == icon
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = {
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
                                onLauncherIconChanged(icon)
                                open = false
                            }
                        ).padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        LauncherArtPreview(icon, 48.dp)
                        Text(icon.label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) } }
    )
}


@Composable
internal fun LauncherArtPreview(icon: LauncherIcon, size: Dp) {
    Image(
        painter = painterResource(icon.image),
        contentDescription = null,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * LAUNCHER_ART_CORNER_FRACTION))
            .graphicsLayer {
                scaleX = 1f / LAUNCHER_ART_FACE_FRACTION
                scaleY = scaleX
            },
    )
}
