package com.sosauce.chocola.feature.settings.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun SettingsClickable(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    baseShape: Shape = RoundedCornerShape(10.dp),
) {
    SettingsRow(title, description, icon, modifier.clip(baseShape), onClick = onClick)
}

@Composable
internal fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    baseShape: Shape = RoundedCornerShape(10.dp),
    enabled: Boolean = true,
) {
    SettingsRow(
        title, description, icon,
        modifier.clip(baseShape).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
        endActions = { Switch(checked = checked, onCheckedChange = null) },
    )
}

@Composable
private fun SettingsRow(
    title: String,
    description: String?,
    @DrawableRes icon: Int?,
    modifier: Modifier,
    onClick: (() -> Unit)? = null,
    endActions: @Composable (RowScope.() -> Unit)? = null,
) {
    BasicComponent(
        modifier = modifier.background(COUITheme.colorScheme.cardBackground),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        title = title,
        summary = description,
        startAction = if (icon == null) null else {
            { Icon(painterResource(icon), null, Modifier.padding(end = 16.dp).size(24.dp)) }
        },
        endActions = endActions,
        onClick = onClick,
    )
}
