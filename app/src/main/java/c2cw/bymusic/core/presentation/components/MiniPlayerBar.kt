package c2cw.bymusic.core.presentation.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.designsystem.components.PlayPauseButton
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerDockEntry
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerSheet
import c2cw.bymusic.feature.playing.presentation.expand.PlayerDock
import c2cw.bymusic.feature.playing.presentation.expand.SheetRect

internal object MiniPlayerDefaults {
    const val CORNER_DP = 30f
    const val HEIGHT_DP = 60f
    const val ELEVATION_DP = 6f
    const val ART_CORNER_DP = 10f
    const val GLASS_ART_CORNER_DP = 6f
    /** Collapsed glass pill: ~62% of HEIGHT_DP, so the cover keeps clear space on every side. */
    const val GLASS_ART_DP = 37f
    /** Left inset of the collapsed glass cover; matches its top/bottom gap ((60-37)/2 ≈ 11.5dp). */
    const val GLASS_ART_INSET_DP = 11f
    const val COLLAPSED_ART_INSET_DP = 8f
    const val FLOATING_ART_DP = 42f
    const val FLOATING_HEIGHT_DP = 54f
    const val CARD_HEIGHT_DP = 210f
    const val CARD_ART_DP = 76f
    const val CARD_INSET_DP = 14f
}

@Composable
internal fun MiniPlayerFace(
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    glass: Boolean,
    onQueue: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = if (glass) MiniPlayerDefaults.GLASS_ART_INSET_DP.dp else MiniPlayerDefaults.COLLAPSED_ART_INSET_DP.dp, end = if (glass) 6.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(Modifier.size((if (glass) MiniPlayerDefaults.GLASS_ART_DP else MiniPlayerDefaults.FLOATING_ART_DP).dp))

        DockTrackText(musicState, Modifier.weight(1f).padding(start = 10.dp, end = 3.dp))

        if (glass) {
            IconButton(onClick = { onHandlePlayerActions(PlayerActions.PlayOrPause) }) {
                Icon(
                    painter = painterResource(if (musicState.showPauseButton) R.drawable.widget_pause else R.drawable.widget_play),
                    contentDescription = stringResource(if (musicState.showPauseButton) R.string.vinyl_pause else R.string.play),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            IconButton(onClick = onQueue) {
                Icon(
                    painter = painterResource(R.drawable.queue),
                    contentDescription = stringResource(R.string.queue),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            PlayPauseButton(
                showPause = musicState.showPauseButton,
                onHandlePlayerActions = onHandlePlayerActions,
            )
        }
    }
}

@Composable
private fun DockTrackText(musicState: MusicState, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier) {
        Text(
            text = musicState.track.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = musicState.track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun MiniPlayerCard(
    musicState: MusicState,
    onAction: (PlayerActions) -> Unit,
    onQueue: () -> Unit,
    onCollapse: () -> Unit
) {
    val inset = MiniPlayerDefaults.CARD_INSET_DP.dp
    val artSize = MiniPlayerDefaults.CARD_ART_DP.dp
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = inset).padding(top = inset)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(artSize))
            DockTrackText(musicState, Modifier.weight(1f).padding(start = 12.dp))
            IconButton(onClick = onCollapse, modifier = Modifier.align(Alignment.Top)) {
                Icon(painterResource(R.drawable.arrow_down), stringResource(R.string.collapse_player_card))
            }
        }
        CuteSlider(musicState, onAction, compact = true)
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val favorite = musicState.track.isFavorite
            val favoriteId = musicState.track.mediaId.toLongOrNull()
            IconButton(
                onClick = { favoriteId?.let { onAction(PlayerActions.ToggleFavorite(it)) } },
                enabled = favoriteId != null
            ) {
                Icon(
                    painterResource(if (favorite) R.drawable.favorite_filled else R.drawable.favorite),
                    stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                    tint = if (favorite) colors.primary else colors.onSurfaceVariant
                )
            }
            IconButton(onClick = { onAction(PlayerActions.SeekToPreviousMusic) }) {
                Icon(painterResource(R.drawable.skip_previous), stringResource(R.string.previous_song))
            }
            PlayPauseButton(showPause = musicState.showPauseButton, onHandlePlayerActions = onAction)
            IconButton(onClick = { onAction(PlayerActions.SeekToNextMusic) }) {
                Icon(painterResource(R.drawable.skip_next), stringResource(R.string.next_song))
            }
            IconButton(onClick = onQueue) {
                Icon(painterResource(R.drawable.queue), stringResource(R.string.queue))
            }
        }
    }
}

@Composable
internal fun MiniPlayerBarHost(
    musicState: MusicState,
    modifier: Modifier = Modifier
) {
    if (!musicState.isPlayerReady) return
    PlayerDockPlaceholder(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp)
            .navigationBarsPadding(),
        glass = true,
        bottomCornerDp = MiniPlayerDefaults.CORNER_DP
    )
}

@Composable
internal fun PlayerDockPlaceholder(
    modifier: Modifier,
    glass: Boolean,
    bottomCornerDp: Float,
    dragDown: ((Float) -> Unit)? = null,
    stopDragDown: ((Boolean) -> Unit)? = null
) {
    val sheet = LocalPlayerSheet.current
    val entry = LocalPlayerDockEntry.current
    val collapsedHeight = (if (glass) MiniPlayerDefaults.HEIGHT_DP else MiniPlayerDefaults.FLOATING_HEIGHT_DP).dp
    val targetHeight = if (sheet?.isCardExpanded(entry) == true) MiniPlayerDefaults.CARD_HEIGHT_DP.dp else collapsedHeight
    val animatedHeight = animateDpAsState(targetHeight, label = "Player dock height")
    val height = if (sheet?.reduceMotion == true) targetHeight else animatedHeight.value
    val measured = remember(entry) { mutableStateOf<SheetRect?>(null) }
    val register: (SheetRect) -> Unit = { bounds ->
        if (sheet != null && entry != null) {
            sheet.register(entry, PlayerDock(bounds, glass, bottomCornerDp, dragDown, stopDragDown))
        }
    }
    DisposableEffect(sheet, entry) {
        onDispose { if (entry != null) sheet?.unregister(entry) }
    }
    // Refresh style or callbacks even when the location itself did not change.
    SideEffect { measured.value?.let(register) }
    Box(modifier.height(height).onGloballyPositioned { coordinates ->
        val origin = coordinates.localToWindow(Offset.Zero)
        if (origin.x.isFinite() && origin.y.isFinite() &&
            coordinates.size.width > 0 && coordinates.size.height > 0
        ) {
            val bounds = SheetRect(
                origin.x, origin.y,
                origin.x + coordinates.size.width,
                origin.y + coordinates.size.height
            )
            measured.value = bounds
            register(bounds)
        }
    })
}
