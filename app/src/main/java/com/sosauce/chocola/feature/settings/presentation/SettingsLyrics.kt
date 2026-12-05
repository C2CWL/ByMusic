@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.chocola.feature.settings.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.LyricsAlignment
import com.sosauce.chocola.core.presentation.preferences.rememberArtLyrics
import com.sosauce.chocola.core.presentation.preferences.rememberLyricsAlignment
import com.sosauce.chocola.core.presentation.preferences.rememberLyricsFontSize
import com.sosauce.chocola.feature.settings.presentation.components.SettingsRowDivider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSection
import com.sosauce.nekobites.components.settings.SettingsStepper
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

@Composable
fun ColumnScope.SettingsLyrics() {
    var lyricsAlignment by rememberLyricsAlignment()
    var lyricsFontSize by rememberLyricsFontSize()
    var artLyrics by rememberArtLyrics()

    val alignments = listOf(
        AlignmentOption(LyricsAlignment.START, R.drawable.align_left, R.string.start),
        AlignmentOption(LyricsAlignment.CENTERED, R.drawable.align_center, R.string.center),
        AlignmentOption(LyricsAlignment.END, R.drawable.align_right, R.string.end)
    )

    SettingsSection {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = stringResource(R.string.settings_alignment), style = MaterialTheme.typography.bodyLarge)
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = RoundedCornerShape(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().selectableGroup().padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    alignments.forEach { option ->
                        val selected = lyricsAlignment == option.value
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                            contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.weight(1f).selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { lyricsAlignment = option.value },
                            ),
                        ) {
                            Column(
                                modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(painterResource(option.icon), contentDescription = null, modifier = Modifier.size(20.dp))
                                Text(stringResource(option.label), style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
            }
        }
        SettingsRowDivider()
        SettingsStepper(
            title = stringResource(R.string.font_size),
            value = lyricsFontSize,
            range = 20..30,
            onValueChange = { lyricsFontSize = it }
        )
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.art_lyrics),
            description = stringResource(R.string.art_lyrics_desc),
            checked = artLyrics,
            onCheckedChange = { artLyrics = !artLyrics }
        )
    }
}

private data class AlignmentOption(
    val value: String,
    @param:DrawableRes val icon: Int,
    @param:StringRes val label: Int
)
