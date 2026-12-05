package com.sosauce.chocola.core.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.core.designsystem.components.SelectOverlayAction
import com.sosauce.chocola.core.designsystem.components.SelectOverlayItem
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.player.PlaySource
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.nekobites.utils.groupedShape
import com.sosauce.sweetselect.SweetSelectState


fun LazyListScope.trackItems(
    tracks: List<CuteTrack>,
    multiSelectState: SweetSelectState<CuteTrack>,
    activeTrackId: String,
    source: PlaySource,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit,
    groupContainTracks: Boolean = false,
    extraOptions: @Composable (CuteTrack) -> List<MoreOptions> = { emptyList() },
    extraSelectActions: @Composable (CuteTrack) -> List<SelectOverlayAction> = { emptyList() },
    showAddToQueueButton: Boolean = false,
    selectionArmed: Boolean = false,
    onArmedSelection: () -> Unit = {},
    songsBadge: (@Composable (CuteTrack) -> Unit)? = null,
) {
    itemsIndexed(
        items = tracks,
        key = { _, track -> track.mediaId },
        contentType = { _, _ -> "track" }
    ) { index, track ->
        val isSelected by multiSelectState.isSelectedAsState(track)
        val selecting = selectionArmed || multiSelectState.isInSelectionMode
        val isActive = track.mediaId == activeTrackId
        val localSongs = songsBadge != null
        val toggleTrack = {
            multiSelectState.toggle(track)
            if (selectionArmed) onArmedSelection()
        }

        SelectOverlayItem(
            modifier = Modifier
                .then(
                    if (groupContainTracks) {
                        Modifier.padding(horizontal = 10.dp)
                    } else Modifier
                ),
            enabled = !selecting,
            actions = trackSelectActions(
                track = track,
                onNavigate = onNavigate,
                onHandlePlayerAction = onHandlePlayerAction,
                extraActions = extraSelectActions(track)
            ),
            onSelect = { multiSelectState.addAll(listOf(track)) }
        ) { showOverlay ->
            val colors = MaterialTheme.colorScheme
            val backgroundColor = when {
                localSongs && isActive -> colors.primary.copy(alpha = 0.09f)
                groupContainTracks -> colors.surfaceContainer
                else -> Color.Transparent
            }
            val subtitleBadge: (@Composable () -> Unit)? =
                if (songsBadge != null) ({ songsBadge(track) }) else null
            val shape = if (groupContainTracks) groupedShape(
                isFirst = index == 0,
                isLast = index == tracks.lastIndex
            ) else RoundedCornerShape(8.dp)

            MusicListItem(
                onShortClick = {
                    if (selecting) {
                        toggleTrack()
                    } else {
                        onHandlePlayerAction(
                            PlayerActions.PlayFromSource(
                                mediaId = track.mediaId,
                                source = source
                            )
                        )
                    }
                },
                onLongClick = {
                    if (selecting) {
                        toggleTrack()
                    } else {
                        showOverlay()
                    }
                },
                backgroundColor = backgroundColor,
                shape = shape,
                track = track,
                isSelected = isSelected,
                isActive = isActive,
                subtitleBadge = subtitleBadge,
                trailingContent = {
                    if (localSongs && selecting) {
                        Checkbox(checked = isSelected, onCheckedChange = null)
                    } else {
                        DefaultMusicListItemTrailingContent(
                            track = track,
                            onNavigate = onNavigate,
                            onHandlePlayerActions = onHandlePlayerAction,
                            extraOptions = extraOptions(track),
                            showAddToQueueButton = showAddToQueueButton,
                            useCompactPlusIcon = localSongs,
                        )
                    }
                }
            )
        }
    }
}
