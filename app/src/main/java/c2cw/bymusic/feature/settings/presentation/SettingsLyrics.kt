@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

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
import c2cw.bymusic.R
import c2cw.bymusic.core.data.fonts.FontSlot
import c2cw.bymusic.core.designsystem.LyricsAlignment
import c2cw.bymusic.core.presentation.preferences.rememberArtLyrics
import c2cw.bymusic.core.presentation.preferences.rememberLyricsAlignment
import c2cw.bymusic.core.presentation.preferences.rememberLyricsFontSize
import com.sosauce.chocola.feature.settings.presentation.components.SettingsRowDivider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSection
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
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
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(R.string.font_size),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            FilledTonalIconButton(
                onClick = { lyricsFontSize = (lyricsFontSize - 1).coerceIn(20, 30) },
                enabled = lyricsFontSize > 20,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(painterResource(R.drawable.remove), stringResource(R.string.lyrics_font_smaller))
            }
            Text(
                text = lyricsFontSize.toString(),
                modifier = Modifier.widthIn(min = 32.dp),
                style = MaterialTheme.typography.titleLargeEmphasized,
                textAlign = TextAlign.Center,
            )
            FilledTonalIconButton(
                onClick = { lyricsFontSize = (lyricsFontSize + 1).coerceIn(20, 30) },
                enabled = lyricsFontSize < 30,
                shapes = IconButtonDefaults.shapes(),
            ) {
                Icon(painterResource(R.drawable.add), stringResource(R.string.lyrics_font_larger))
            }
        }
        SettingsRowDivider()
        FontFileSettings(FontSlot.Lyrics)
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
