package c2cw.bymusic.feature.settings.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import com.sosauce.chocola.app.LAUNCHER_ART_CORNER_FRACTION
import com.sosauce.chocola.app.LAUNCHER_ART_FACE_FRACTION
import com.sosauce.chocola.app.LauncherIcon
import com.sosauce.chocola.app.chooseLauncherIcon
import com.sosauce.chocola.app.displayLabel
import com.sosauce.chocola.app.displayedLauncherIcon
import com.sosauce.chocola.app.launcherIcons
import com.sosauce.chocola.feature.settings.presentation.components.SettingsChoicePanel
import com.sosauce.chocola.feature.settings.presentation.components.SettingsChoiceRow
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable

@Composable
fun LauncherIconSetting() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val selected = displayedLauncherIcon(context)
    SettingsClickable(
        title = stringResource(R.string.launcher_icon),
        description = selected.displayLabel(),
        icon = R.drawable.shapes,
        onClick = { open = true }
    )
    if (open) SettingsChoicePanel(stringResource(R.string.launcher_icon), { open = false }) {
        Text(
            stringResource(R.string.launcher_icon_delay),
            color = COUITheme.colorScheme.labelSecondary,
            style = COUITheme.textStyles.caption,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
        launcherIcons.forEach { icon ->
            SettingsChoiceRow(
                title = icon.displayLabel(),
                selected = selected == icon,
                onClick = { chooseLauncherIcon(context, icon); open = false },
                leading = { LauncherArtPreview(icon, 44.dp) },
            )
        }
    }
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
