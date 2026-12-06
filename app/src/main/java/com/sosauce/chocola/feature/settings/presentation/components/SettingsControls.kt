package com.sosauce.chocola.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

/** Settings controls share neutral surfaces and a small accent instead of filled Material tiles. */
@Composable
internal fun SettingsPicker(
    title: String? = null,
    content: LazyListScope.() -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        if (title != null) {
            Text(
                text = title,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                style = COUITheme.textStyles.bodyM,
                color = COUITheme.colorScheme.labelPrimary,
            )
        }
        LazyRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
internal fun SelectableTile(
    selected: Boolean,
    onClick: () -> Unit,
    label: String? = null,
    width: Dp = 80.dp,
    containerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = COUITheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier.width(width).clip(shape)
            .background(if (selected) colors.primary.copy(alpha = .12f) else colors.press)
            .border(1.dp, if (selected) colors.primary.copy(alpha = .65f) else Color.Transparent, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().height(52.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(containerColor ?: Color.Transparent),
            contentAlignment = Alignment.Center,
        ) { content() }
        if (label != null) {
            Text(
                text = label,
                style = COUITheme.textStyles.caption,
                color = if (selected) colors.primary else colors.labelPrimary,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SettingsGroup(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) = SettingsSection(title, content)

@Composable
internal fun SettingsChoicePanel(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = COUITheme.colorScheme
    val panelColor = settingsChoicePanelColor(colors.cardBackground, MaterialTheme.colorScheme.surface)
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(panelColor)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(
                text = title,
                style = COUITheme.textStyles.headlineS,
                color = colors.labelPrimary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
            Column(
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()).selectableGroup(),
                content = content,
            )
            Text(
                text = stringResource(android.R.string.cancel),
                color = colors.primary,
                style = COUITheme.textStyles.buttonM,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp)).background(colors.press)
                    .clickable(role = Role.Button, onClick = onDismiss).padding(vertical = 13.dp),
            )
        }
    }
}

// COUI's card tint blends with a page inside settings. The same tint on a
// separate dialog window needs its own opaque theme surface beneath it.
internal fun settingsChoicePanelColor(cardTint: Color, themeSurface: Color): Color =
    cardTint.compositeOver(themeSurface.copy(alpha = 1f))

@Composable
internal fun SettingsChoiceRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    description: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = COUITheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = COUITheme.textStyles.bodyM, color = colors.labelPrimary)
            if (description != null) {
                Text(description, style = COUITheme.textStyles.caption, color = colors.labelSecondary)
            }
        }
        if (selected) {
            androidx.compose.foundation.Canvas(Modifier.size(20.dp)) {
                val w = size.width
                val h = size.height
                val start = androidx.compose.ui.geometry.Offset(w * .20f, h * .54f)
                val middle = androidx.compose.ui.geometry.Offset(w * .42f, h * .75f)
                val end = androidx.compose.ui.geometry.Offset(w * .82f, h * .30f)
                val stroke = 2.dp.toPx()
                drawLine(colors.primary, start, middle, stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(colors.primary, middle, end, stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        } else {
            Box(Modifier.size(20.dp))
        }
    }
}
