@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.components.AnimatedButtonGroup
import c2cw.bymusic.core.designsystem.components.animatedGroupItemShape
import c2cw.bymusic.core.designsystem.components.collapseHorizontally
import c2cw.bymusic.core.designsystem.components.rememberAnimatedGroupItems
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.domain.util.copyMutate
import c2cw.bymusic.core.presentation.components.MoreOptions
import c2cw.bymusic.core.presentation.components.PlaylistPicker
import c2cw.bymusic.core.presentation.components.dialogs.DeletionDialog
import c2cw.bymusic.core.presentation.components.dialogs.tracksDetails.TracksDetailsDialog
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberHiddenTracks
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackPageStyle
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import com.sosauce.nekobites.animations.AnimatedDrawable
import com.sosauce.nekobites.animations.AnimatedDrawableFile
import com.sosauce.nekobites.helpers.rememberInteractionSource

@Composable
fun MoreOptionsButton(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit = {},
    onHandlePlayerActions: (PlayerActions) -> Unit,
    hiddenButtons: Set<NowPlayingButton> = emptySet(),
    quietChrome: Boolean = false,
) {

    var showDetailsDialog by remember { mutableStateOf(false) }
    var showMoreDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showDeletionDialog by remember { mutableStateOf(false) }
    val interactionSources = List(3) { rememberInteractionSource() }
    val openPlayerLyrics = LocalOpenVinylLyrics.current

    if (showDetailsDialog) {
        TracksDetailsDialog(
            track = musicState.track,
            onDismissRequest = { showDetailsDialog = false }
        )
    }

    if (showPlaylistDialog) {
        PlaylistPicker(
            mediaId = listOf(musicState.track.mediaId),
            onDismissRequest = { showPlaylistDialog = false }
        )
    }

    if (showDeletionDialog) {
        DeletionDialog(
            tracks = listOf(musicState.track),
            onDismissRequest = { showDeletionDialog = false }
        )
    }

    NowPlayingTrackDropdownMenu(
        track = musicState.track,
        isExpanded = showMoreDialog,
        onDismissRequest = { showMoreDialog = false },
        onNavigate = onNavigate,
        onHandlePlayerActions = onHandlePlayerActions
    )

    val items = rememberAnimatedGroupItems(keys = moreOptionsGroup, hidden = hiddenButtons)
    // Hoisted out of the group so they survive items being added/removed around them
    val shapes = items.associate { it.key to animatedGroupItemShape(it.position) }

    AnimatedButtonGroup(
        items = items,
        spacing = 1.dp,
        modifier = modifier
    ) { item ->
        val index = moreOptionsGroup.indexOf(item.key)
        val shape = shapes.getValue(item.key)
        val buttonModifier = Modifier
            .collapseHorizontally(item)
            .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            .animateWidth(interactionSources[index])
        val colors = if (quietChrome) {
            IconButtonDefaults.iconButtonColors(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        } else {
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainer),
            )
        }

        when (item.key) {
            NowPlayingButton.LYRICS -> IconButton(
                onClick = { openPlayerLyrics?.invoke() ?: onNavigate(Screen.Lyrics) },
                shape = shape,
                colors = colors,
                interactionSource = interactionSources[index],
                modifier = buttonModifier
            ) {
                Icon(
                    painter = painterResource(R.drawable.lyrics_filled),
                    contentDescription = stringResource(R.string.lyrics)
                )
            }

            NowPlayingButton.QUEUE -> IconButton(
                onClick = {
                    onShrinkToSearchbar()
                    onNavigate(Screen.Queue)
                },
                shape = shape,
                colors = colors,
                interactionSource = interactionSources[index],
                modifier = buttonModifier
            ) {
                Icon(
                    painter = painterResource(R.drawable.queue),
                    contentDescription = stringResource(R.string.queue)
                )
            }

            else -> {
                val moreLabel = stringResource(R.string.more_options)
                IconButton(
                    onClick = { showMoreDialog = !showMoreDialog },
                    shape = shape,
                    colors = colors,
                    interactionSource = interactionSources[index],
                    modifier = buttonModifier.semantics { contentDescription = moreLabel },
                ) {
                    AnimatedDrawable(
                        drawable = AnimatedDrawableFile.MORE_HOR,
                        atEnd = showMoreDialog
                    )
                }
            }
        }
    }
}

private val moreOptionsGroup = listOf(
    NowPlayingButton.LYRICS,
    NowPlayingButton.QUEUE,
    NowPlayingButton.MORE_OPTIONS
)

@Composable
internal fun NowPlayingTrackDropdownMenu(
    track: CuteTrack,
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit
) {

    val context = LocalContext.current
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showDeletionDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var hiddenTracks by rememberHiddenTracks()
    val (pageStyle, setPageStyle) = rememberPlaybackPageStyle()
    var showPagePicker by remember { mutableStateOf(false) }
    if (showPagePicker) PlaybackPagePicker(pageStyle, setPageStyle) { showPagePicker = false }
    val copyTrackInfo = rememberTrackInfoCopyAction(track)
    val trackOptions = listOf(
        MoreOptions(
            text = { stringResource(R.string.track_copy_info) },
            onClick = { copyTrackInfo?.invoke() },
            icon = R.drawable.track_copy,
            enabled = copyTrackInfo != null,
        ),
        MoreOptions(
            text = { stringResource(R.string.playback_page_style) },
            onClick = { showPagePicker = true },
            icon = R.drawable.shapes
        ),
        MoreOptions(
            text = { stringResource(R.string.edit) },
            onClick = { onNavigate(Screen.MetadataEditor(track.path, track.uri.toString())) },
            icon = R.drawable.edit_rounded,
            enabled = !track.isSaf
        ),
        MoreOptions(
            text = { stringResource(R.string.hide_from_tracklist) },
            onClick = { hiddenTracks = hiddenTracks.copyMutate { add(track.mediaId) } },
            icon = R.drawable.hide
        ),
        MoreOptions(
            text = { stringResource(R.string.go_to, track.album) },
            onClick = {
                onNavigate(
                    Screen.AlbumsDetails(track.album)
                )
            },
            icon = androidx.media3.session.R.drawable.media3_icon_album
        ),
        MoreOptions(
            text = { stringResource(R.string.go_to, track.artist) },
            onClick = {
                onNavigate(
                    Screen.ArtistsDetails(track.artist)
                )
            },
            icon = R.drawable.artist_rounded
        ),
        MoreOptions(
            text = { stringResource(R.string.add_to_playlist) },
            onClick = { showPlaylistDialog = true },
            icon = R.drawable.playlist_add
        ),
        MoreOptions(
            text = { stringResource(R.string.open_eq) },
            onClick = {
                onNavigate(
                    Screen.Settings(
                        initialScreen = SettingsScreen.Playback
                    )
                )
            },
            icon = R.drawable.eq
        )
    )


    if (showDetailsDialog) {
        TracksDetailsDialog(
            track = track,
            onDismissRequest = { showDetailsDialog = false }
        )
    }

    if (showPlaylistDialog) {
        PlaylistPicker(
            mediaId = listOf(track.mediaId),
            onDismissRequest = { showPlaylistDialog = false }
        )
    }

    if (showDeletionDialog) {
        DeletionDialog(
            tracks = listOf(track),
            onDismissRequest = { showDeletionDialog = false }
        )
    }


    DropdownMenuPopup(
        expanded = isExpanded,
        onDismissRequest = onDismissRequest
    ) {
        DropdownMenuGroup(
            shapes = MenuDefaults.groupShapes()
        ) {
            trackOptions.fastForEachIndexed { index, option ->
                DropdownMenuItem(
                    onClick = {
                        onDismissRequest()
                        option.onClick()
                    },
                    enabled = option.enabled,
                    shape = when (index) {
                        0 -> MenuDefaults.leadingItemShape
                        trackOptions.lastIndex -> MenuDefaults.trailingItemShape
                        else -> MenuDefaults.middleItemShape
                    },
                    text = { Text(option.text()) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(option.icon),
                            contentDescription = null
                        )
                    }
                )
            }
        }
        Spacer(Modifier.height(MenuDefaults.GroupSpacing))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        ) {
            FilledIconButton(
                onClick = { showDetailsDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                shape = IconButtonDefaults.mediumSquareShape,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.info_filled),
                    contentDescription = null,
                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                )
            }
            FilledIconButton(
                onClick = {
                    ShareCompat.IntentBuilder(context)
                        .setType("audio/*")
                        .setStream(track.path.toUri()) // this instead of passing the path allows to see the file name in the share sheet
                        .setChooserTitle("分享歌曲")
                        .startChooser()
                },
                modifier = Modifier
                    .weight(1f)
                    .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                shape = IconButtonDefaults.mediumSquareShape,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.share_filled),
                    contentDescription = null,
                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                )
            }
            FilledIconButton(
                onClick = { showDeletionDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide)),
                shape = IconButtonDefaults.mediumSquareShape,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(
                    painter = painterResource(R.drawable.trash_rounded_filled),
                    contentDescription = null,
                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                )
            }
        }
    }
}
