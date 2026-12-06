package com.sosauce.chocola.feature.settings.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme

/** Scope the settings surface to settings, leaving player surfaces and insets untouched. */
@Composable
internal fun SettingsSubpage(
    title: String,
    contentPadding: PaddingValues,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = COUITheme.colorScheme
    Column(Modifier.fillMaxSize().padding(contentPadding).background(colors.backgroundWithCard)) {
        Text(
            text = title,
            style = COUITheme.textStyles.headlineM,
            color = colors.labelPrimary,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
        )
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun SettingsSection(
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = COUITheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (title != null) {
            Text(
                text = title,
                color = colors.labelSecondary,
                style = COUITheme.textStyles.caption,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.cardBackground),
            content = content,
        )
    }
}

@Composable
internal fun SettingsRowDivider() {
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .height(1.dp).background(COUITheme.colorScheme.press)
    )
}
