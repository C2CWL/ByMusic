@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackCoverRotation
import c2cw.bymusic.core.designsystem.PlaybackPageStyle
import c2cw.bymusic.feature.playing.presentation.components.label
import c2cw.bymusic.feature.playing.presentation.expand.PlaybackSwipeMode
import com.sosauce.chocola.feature.settings.presentation.components.SelectableTile
import com.sosauce.chocola.feature.settings.presentation.components.SettingsGroup
import com.sosauce.chocola.feature.settings.presentation.components.SettingsPicker
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsChoicePanel
import com.sosauce.chocola.feature.settings.presentation.components.SettingsChoiceRow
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
    if (showPagePicker) SettingsChoicePanel(
        title = stringResource(R.string.playback_page_style),
        onDismiss = { showPagePicker = false },
    ) {
        PlaybackPageStyle.entries.forEach { style ->
            val description = when (style) {
                PlaybackPageStyle.CLASSIC -> R.string.playback_page_classic_desc
                PlaybackPageStyle.VINYL -> R.string.playback_page_vinyl_desc
                PlaybackPageStyle.IMMERSIVE -> R.string.playback_page_immersive_desc
                PlaybackPageStyle.COVER -> R.string.playback_page_cover_desc
            }
            SettingsChoiceRow(
                title = stringResource(style.label),
                description = stringResource(description),
                selected = pageStyle == style,
                onClick = { setPageStyle(style); showPagePicker = false },
            )
        }
    }
    var dynamicDuration by rememberDynamicDuration()
    var shapeMorph by rememberNowPlayingShapeMorph()
    var rotateCover by rememberPlaybackCoverRotation()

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
    val tracks = listOf(TrackStyle.WAVY, TrackStyle.STRAIGHT)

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
                    selected = TrackStyle.fromStored(trackStyle) == track,
                    onClick = { trackStyle = track },
                    width = 120.dp
                ) {
                    Box(Modifier.padding(horizontal = 12.dp)) {
                        TrackStyle.toTrack(track, true, rememberSliderState(value = 0.5f))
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
        SettingsSwitch(
            title = stringResource(R.string.playback_cover_rotation),
            description = stringResource(R.string.playback_cover_rotation_desc),
            checked = rotateCover,
            onCheckedChange = { rotateCover = it },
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
    SettingsChoicePanel(stringResource(R.string.playback_swipe_title), onDismiss) {
        PlaybackSwipeMode.entries.forEach { mode ->
            SettingsChoiceRow(
                title = stringResource(mode.label),
                selected = mode == selectedMode,
                onClick = { onSelect(mode); onDismiss() },
            )
        }
    }
}
