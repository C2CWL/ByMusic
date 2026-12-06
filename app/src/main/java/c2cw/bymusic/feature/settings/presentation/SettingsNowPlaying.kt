@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.ArtworkShape
import c2cw.bymusic.core.designsystem.ThumbStyle
import c2cw.bymusic.core.designsystem.TrackStyle
import c2cw.bymusic.core.presentation.preferences.rememberArtworkShape
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackSwipeMode
import c2cw.bymusic.core.presentation.preferences.rememberCenterTitle
import c2cw.bymusic.core.presentation.preferences.rememberDynamicDuration
import c2cw.bymusic.core.presentation.preferences.rememberNowPlayingShapeMorph
import c2cw.bymusic.core.presentation.preferences.rememberShowAlbumName
import c2cw.bymusic.core.presentation.preferences.rememberThumbStyle
import c2cw.bymusic.core.presentation.preferences.rememberTrackStyle
import c2cw.bymusic.core.presentation.preferences.rememberUseArtAsBackground
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackPageStyle
import c2cw.bymusic.feature.playing.presentation.components.PlaybackPagePicker
import c2cw.bymusic.feature.playing.presentation.components.label
import c2cw.bymusic.feature.playing.presentation.expand.PlaybackSwipeMode
import com.sosauce.nekobites.components.settings.SelectableTile
import com.sosauce.nekobites.components.settings.SettingsGroup
import com.sosauce.nekobites.components.settings.SettingsPicker
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

/** Now playing settings, as two groups (style pickers + behaviour switches). */
@Composable
fun ColumnScope.SettingsNowPlaying() {
    var artworkShape by rememberArtworkShape()
    val (swipeMode, setSwipeMode) = rememberPlaybackSwipeMode()
    var showSwipePicker by remember { mutableStateOf(false) }
    if (showSwipePicker) PlaybackSwipePicker(swipeMode, setSwipeMode) { showSwipePicker = false }
    var showAlbumName by rememberShowAlbumName()
    var centerTitle by rememberCenterTitle()
    var thumbStyle by rememberThumbStyle()
    var trackStyle by rememberTrackStyle()
    var useArtBackground by rememberUseArtAsBackground()
    val (pageStyle, setPageStyle) = rememberPlaybackPageStyle()
    var showPagePicker by remember { mutableStateOf(false) }
    if (showPagePicker) PlaybackPagePicker(pageStyle, setPageStyle) { showPagePicker = false }
    var dynamicDuration by rememberDynamicDuration()
    var shapeMorph by rememberNowPlayingShapeMorph()

    val shapes = listOf(
        ArtworkShape.ROUNDED,
        ArtworkShape.CIRCLE,
        ArtworkShape.COOKIE_4,
        ArtworkShape.COOKIE_9,
        ArtworkShape.COOKIE_12,
        ArtworkShape.CLOVER_8,
        ArtworkShape.SUNNY,
        ArtworkShape.ARROW,
        ArtworkShape.DIAMOND,
        ArtworkShape.BUN,
        ArtworkShape.HEART
    )
    val thumbs = listOf(ThumbStyle.STRAIGHT, ThumbStyle.BALL, ThumbStyle.MORPHING)
    val tracks = listOf(TrackStyle.WAVY, TrackStyle.STRAIGHT, TrackStyle.WAVEFORM)

    SettingsGroup {
        SettingsClickable(
            title = stringResource(R.string.playback_page_style),
            description = stringResource(pageStyle.label),
            icon = R.drawable.shapes,
            onClick = { showPagePicker = true }
        )
        SettingsPicker(title = stringResource(R.string.artwork_shape)) {
            items(shapes) { shape ->
                SelectableTile(
                    selected = artworkShape == shape,
                    onClick = { artworkShape = shape }
                ) {
                    Box(
                        Modifier
                            .size(40.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary,
                                shape = ArtworkShape.toShape(shape)
                            )
                    )
                }
            }
        }
        SettingsPicker(title = stringResource(R.string.slider_thumb)) {
            items(thumbs) { thumb ->
                SelectableTile(
                    selected = thumbStyle == thumb,
                    onClick = { thumbStyle = thumb }
                ) {
                    ThumbStyle.toThumb(thumb, false)
                }
            }
        }
        SettingsPicker(title = stringResource(R.string.slider_track)) {
            items(tracks) { track ->
                SelectableTile(
                    selected = trackStyle == track,
                    onClick = { trackStyle = track },
                    width = 120.dp
                ) {
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        if (track == TrackStyle.WAVEFORM) {
                            Text(stringResource(R.string.slider_track_local_waveform))
                        } else {
                            TrackStyle.toTrack(track, true, rememberSliderState(value = 0.5f))
                        }
                    }
                }
            }
        }
    }

    SettingsGroup {
        SettingsSwitch(
            title = stringResource(R.string.art_as_bg),
            checked = useArtBackground,
            onCheckedChange = { useArtBackground = !useArtBackground }
        )
        SettingsSwitch(
            title = stringResource(R.string.shape_morph),
            description = stringResource(R.string.shape_morph_desc),
            checked = shapeMorph,
            onCheckedChange = { shapeMorph = !shapeMorph }
        )
        SettingsClickable(
            title = stringResource(R.string.playback_swipe_title),
            description = stringResource(swipeMode.label),
            icon = R.drawable.shapes,
            onClick = { showSwipePicker = true }
        )
        SettingsSwitch(
            title = stringResource(R.string.centered_title),
            checked = centerTitle,
            onCheckedChange = { centerTitle = !centerTitle }
        )
        SettingsSwitch(
            title = stringResource(R.string.show_album_name),
            checked = showAlbumName,
            onCheckedChange = { showAlbumName = !showAlbumName }
        )
        SettingsSwitch(
            title = stringResource(R.string.dynamic_duration),
            description = stringResource(R.string.dynamic_duration_desc),
            checked = dynamicDuration,
            onCheckedChange = { dynamicDuration = !dynamicDuration }
        )
    }
}

private val PlaybackSwipeMode.label: Int
    get() = when (this) {
        PlaybackSwipeMode.LYRICS -> R.string.playback_swipe_lyrics
        PlaybackSwipeMode.TRACKS -> R.string.playback_swipe_tracks
        PlaybackSwipeMode.SPLIT -> R.string.playback_swipe_split
    }

@Composable
private fun PlaybackSwipePicker(
    selectedMode: PlaybackSwipeMode,
    onSelect: (PlaybackSwipeMode) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playback_swipe_title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                PlaybackSwipeMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth().selectable(
                            selected = mode == selectedMode,
                            role = Role.RadioButton,
                            onClick = { onSelect(mode); onDismiss() },
                        ).padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = mode == selectedMode, onClick = null)
                        Text(stringResource(mode.label))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}
