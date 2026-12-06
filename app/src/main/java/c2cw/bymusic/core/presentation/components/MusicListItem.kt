@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.core.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.LocalImportedAppFont
import c2cw.bymusic.core.designsystem.components.CuteListItem
import c2cw.bymusic.core.designsystem.components.ListArtwork
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.domain.util.copyMutate
import c2cw.bymusic.core.presentation.components.dialogs.DeletionDialog
import c2cw.bymusic.core.presentation.components.dialogs.tracksDetails.TracksDetailsDialog
import com.sosauce.chocola.core.presentation.navigation.LocalScreen
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberHiddenTracks
import com.sosauce.nekobites.components.AnimatedSelectedIcon

@Composable
fun MusicListItem(
    modifier: Modifier = Modifier,
    track: CuteTrack,
    shape: Shape = RoundedCornerShape(8.dp),
    backgroundColor: Color = Color.Transparent,
    onShortClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    isSelected: Boolean = false,
    isActive: Boolean,
    subtitleBadge: (@Composable () -> Unit)? = null,
    trailingContent: @Composable () -> Unit
) {


    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.95f else 1f
    )

    val songsRow = subtitleBadge != null
    val subtitle = remember(track.artist, track.album, songsRow) {
        listOf(track.artist, track.album).filter {
            it.isNotBlank() && !(songsRow && it.trim().equals("<unknown>", ignoreCase = true))
        }.joinToString(if (songsRow) " - " else " · ")
    }

    val colors = MaterialTheme.colorScheme
    val coverSize = if (songsRow) 48.dp else 50.dp
    CuteListItem(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        verticalPadding = 3.dp,
        horizontalPadding = 10.dp,
        textInset = if (songsRow) 8.dp else 12.dp,
        pinTrailingActions = songsRow,
        onClick = onShortClick,
        shape = shape,
        onLongClick = onLongClick,
        backgroundColor = backgroundColor,
        leadingContent = {
            AnimatedSelectedIcon(
                isSelected = isSelected
            ) {
                Box(
                    modifier = Modifier
                        .size(coverSize)
                        .clip(RoundedCornerShape(if (songsRow) 5.dp else 9.dp))
                        .background(if (songsRow) colors.onSurface.copy(alpha = .08f) else colors.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = if (songsRow) colors.onSurface.copy(alpha = .42f) else LocalContentColor.current,
                    )
                    if (track.artUri != null) {
                        ListArtwork(track.artUri, stringResource(R.string.artwork), Modifier.size(coverSize), coverSize)
                    }
                }
            }
        },
        trailingContent = trailingContent
    ) {
        Text(
            text = track.title,
            // Keep the whole name in Songs; only the row grows, not the action columns.
            maxLines = if (songsRow) Int.MAX_VALUE else 1,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = LocalImportedAppFont.current ?: FontFamily.Default,
                fontWeight = if (songsRow && isActive) FontWeight.Medium else FontWeight.Normal,
                lineHeight = if (songsRow) 20.sp else MaterialTheme.typography.titleMedium.lineHeight
            ),
            color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            subtitleBadge?.invoke()
            Text(
                text = subtitle,
                maxLines = 1,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = LocalImportedAppFont.current ?: FontFamily.Default,
                    fontWeight = FontWeight.Normal
                ),
                color = if (isActive && !songsRow) MaterialTheme.colorScheme.primary else if (songsRow) colors.onSurface.copy(alpha = .64f) else colors.onSurfaceVariant,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DefaultMusicListItemTrailingContent(
    track: CuteTrack,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    extraOptions: List<MoreOptions> = emptyList(),
    showAddToQueueButton: Boolean = false,
    useCompactPlusIcon: Boolean = false,
) {

    val currentScreen = LocalScreen.current
    var isDropDownExpanded by remember { mutableStateOf(false) }


    if (currentScreen is Screen.AlbumsDetails && track.trackNumber != 0) {
        Badge(
            containerColor = MaterialTheme.colorScheme.tertiary
        ) {
            Text(
                text = track.trackNumber.toString(),
                color = MaterialTheme.colorScheme.onTertiary,
                modifier = Modifier.padding(3.dp)
            )
        }
    }


    if (showAddToQueueButton) {
        IconButton(
            onClick = { onHandlePlayerActions(PlayerActions.AddToQueue(listOf(track))) },
            modifier = if (useCompactPlusIcon) Modifier.size(48.dp) else Modifier,
        ) {
            if (useCompactPlusIcon) {
                val ink = MaterialTheme.colorScheme.onSurface
                Box(
                    Modifier.size(18.dp).background(ink.copy(alpha = .06f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.add), stringResource(R.string.add_queue),
                        modifier = Modifier.size(12.dp), tint = ink.copy(alpha = .65f),
                    )
                }
            } else {
                Icon(painterResource(R.drawable.add_to_queue), stringResource(R.string.add_queue))
            }
        }
    }
    IconButton(
        onClick = { isDropDownExpanded = true },
        modifier = if (useCompactPlusIcon) Modifier.size(48.dp) else Modifier,
        shapes = IconButtonDefaults.shapes()
    ) {
        Icon(
            painterResource(R.drawable.more_vert),
            stringResource(R.string.more_options),
            modifier = if (useCompactPlusIcon) Modifier.size(18.dp) else Modifier,
            tint = if (useCompactPlusIcon) MaterialTheme.colorScheme.onSurface.copy(alpha = .62f)
                else LocalContentColor.current,
        )
    }

    TrackDropdownMenu(
        track = track,
        isExpanded = isDropDownExpanded,
        onDismissRequest = { isDropDownExpanded = false },
        onNavigate = onNavigate,
        onHandlePlayerActions = onHandlePlayerActions,
        extraOptions = extraOptions
    )
}

@Composable
fun TrackDropdownMenu(
    track: CuteTrack,
    isExpanded: Boolean,
    onDismissRequest: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    extraOptions: List<MoreOptions> = emptyList()
) {

    val context = LocalContext.current
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showDeletionDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var hiddenTracks by rememberHiddenTracks()
    val trackOptions = listOf(
        MoreOptions(
            text = { stringResource(R.string.edit) },
            onClick = { onNavigate(Screen.MetadataEditor(track.path, track.uri.toString())) },
            icon = R.drawable.edit_rounded,
            enabled = !track.isSaf
        ),
//        MoreOptions(
//            text = { "Transform" },
//            onClick = {
//                onDismissRequest()
//                onNavigate(Screen.Transformer(track.uri.toString()))
//            },
//            icon = R.drawable.edit_rounded
//        ),
        MoreOptions(
            text = { stringResource(R.string.add_queue) },
            onClick = { onHandlePlayerActions(PlayerActions.AddToQueue(listOf(track))) },
            icon = R.drawable.add_to_queue
        ),
        MoreOptions(
            text = { stringResource(R.string.play_next) },
            onClick = { onHandlePlayerActions(PlayerActions.PlayNext(track)) },
            icon = R.drawable.fast_forward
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
        )
    ) + extraOptions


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
                    painter = painterResource(R.drawable.info_rounded),
                    contentDescription = null,
                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                )
            }
            FilledIconButton(
                onClick = {
                    track.mediaId.toLongOrNull()
                        ?.let { onHandlePlayerActions(PlayerActions.ToggleFavorite(it)) }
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
                    painter = painterResource(R.drawable.favorite),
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
                    painter = painterResource(androidx.media3.session.R.drawable.media3_icon_share),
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
                    painter = painterResource(R.drawable.trash_rounded),
                    contentDescription = null,
                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize)
                )
            }
        }
    }
}


data class MoreOptions(
    val text: @Composable () -> String,
    val onClick: () -> Unit,
    val icon: Int,
    val tint: Color? = null,
    val enabled: Boolean = true
)
