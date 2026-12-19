@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.components

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.core.domain.player.PlaybackOrder
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.components.AnimatedButtonGroup
import c2cw.bymusic.core.designsystem.components.animatedGroupItemShape
import c2cw.bymusic.core.designsystem.components.collapseHorizontally
import c2cw.bymusic.core.designsystem.components.rememberAnimatedGroupItems
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import com.sosauce.nekobites.helpers.rememberInteractionSource


@Composable
fun QuickActionsRow(
    musicState: MusicState,
    onShowSpeedCard: () -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    hiddenButtons: Set<NowPlayingButton> = emptySet(),
    quietChrome: Boolean = false,
) {
    var showTimePicker by remember { mutableStateOf(false) }

    if (showTimePicker) {
        CuteTimePicker(
            currentTimerTime = musicState.sleepTimerRemainingDuration,
            waitingForTrackEnd = musicState.sleepTimerWaitingForTrackEnd,
            onDismissRequest = { showTimePicker = false },
            onSetTimer = { hours, minutes, finishCurrentTrack ->
                showTimePicker = false
                onHandlePlayerActions(PlayerActions.SetSleepTimer(hours, minutes, finishCurrentTrack))
            },
            onCancelTimer = { onHandlePlayerActions(PlayerActions.CancelSleepTimer) }
        )
    }


    val order = musicState.playbackOrder
    val orderActive = order != PlaybackOrder.SEQUENTIAL

    if (quietChrome) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (NowPlayingButton.FAVORITE !in hiddenButtons) {
                CompactPlayerAction(
                    icon = if (musicState.track.isFavorite) R.drawable.favorite_filled else R.drawable.favorite,
                    label = if (musicState.track.isFavorite) R.string.remove_favorite else R.string.add_favorite,
                    active = musicState.track.isFavorite,
                    enabled = musicState.track.mediaId.toLongOrNull() != null,
                ) {
                    musicState.track.mediaId.toLongOrNull()?.let { onHandlePlayerActions(PlayerActions.ToggleFavorite(it)) }
                }
            }
            if (NowPlayingButton.REPEAT !in hiddenButtons) {
                PlaybackOrderControl(
                    order = order,
                    onAction = onHandlePlayerActions,
                    modifier = Modifier.size(48.dp).quickActionSurface(orderActive),
                    tint = if (orderActive) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                    iconSize = 24,
                )
            }
            if (NowPlayingButton.SPEED !in hiddenButtons) {
                CompactPlayerAction(
                    R.drawable.speed_filled, R.string.speed,
                    musicState.speed != 1f || musicState.pitch != 1f,
                    onClick = onShowSpeedCard,
                )
            }
            if (NowPlayingButton.SLEEP_TIMER !in hiddenButtons) {
                val active = musicState.sleepTimerRemainingDuration > 0 || musicState.sleepTimerWaitingForTrackEnd
                CompactPlayerAction(
                    if (active) R.drawable.sleep_timer_active_filled else R.drawable.sleep_timer_filled,
                    R.string.sleep_timer, active,
                    detail = musicState.sleepTimerRemainingDuration.takeIf { it > 0 }
                        ?.let { DateUtils.formatElapsedTime(it / 1_000) },
                ) { showTimePicker = true }
            }
        }
        return
    }

    val items = rememberAnimatedGroupItems(keys = quickActionsGroup, hidden = hiddenButtons)
    val interactionSources = List(quickActionsGroup.size) { rememberInteractionSource() }

    val orderColor by animateColorAsState(
        if (orderActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    )
    val isRateChanged = musicState.speed != 1.0f || musicState.pitch != 1.0f
    val rateColor by animateColorAsState(
        if (isRateChanged) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
    )
    val shapes = items.associate { item ->
        item.key to animatedGroupItemShape(
            position = item.position,
            roundAll = when (item.key) {
                NowPlayingButton.REPEAT -> orderActive
                else -> isRateChanged
            }
        )
    }

    Row(
        modifier = Modifier.padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedButtonGroup(
            items = items,
            spacing = 1.dp
        ) { item ->
            val index = quickActionsGroup.indexOf(item.key)
            val buttonModifier = Modifier
                .collapseHorizontally(item)
                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
                .animateWidth(interactionSources[index])

            when (item.key) {
                NowPlayingButton.REPEAT -> PlaybackOrderControl(
                    order = order,
                    onAction = onHandlePlayerActions,
                    tint = contentColorFor(orderColor),
                    modifier = buttonModifier
                        .clip(shapes.getValue(item.key))
                        .background(orderColor),
                )

                else -> IconButton(
                    onClick = onShowSpeedCard,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = rateColor,
                        contentColor = contentColorFor(rateColor)
                    ),
                    interactionSource = interactionSources[index],
                    shape = shapes.getValue(item.key),
                    modifier = buttonModifier
                ) {
                    Icon(
                        painter = painterResource(R.drawable.speed_filled),
                        contentDescription = null
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))
        val activeTimer = musicState.sleepTimerRemainingDuration > 0 || musicState.sleepTimerWaitingForTrackEnd
        val timerColor by animateColorAsState(
            if (activeTimer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer
        )

        AnimatedVisibility(
            visible = NowPlayingButton.SLEEP_TIMER !in hiddenButtons,
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            Button(
                onClick = { showTimePicker = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = timerColor,
                    contentColor = contentColorFor(timerColor)
                ),
                shapes = ButtonDefaults.shapes()
            ) {
                val icon =
                    if (activeTimer) R.drawable.sleep_timer_active_filled else R.drawable.sleep_timer_filled
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null
                )
                AnimatedVisibility(visible = musicState.sleepTimerRemainingDuration > 0) {
                    Text(
                        text = DateUtils.formatElapsedTime(musicState.sleepTimerRemainingDuration / 1000),
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
            }
        }
    }

}

@Composable
private fun CompactPlayerAction(
    icon: Int,
    label: Int,
    active: Boolean,
    enabled: Boolean = true,
    detail: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colors.onSurface.copy(alpha = .38f)
        active -> colors.onPrimary
        else -> colors.onSurface
    }
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.widthIn(min = 48.dp).heightIn(min = 48.dp).quickActionSurface(active && enabled),
        shape = CircleShape,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), stringResource(label), modifier = Modifier.size(24.dp), tint = tint)
            if (detail != null) {
                Text(detail, color = tint, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }
    }
}

/** Use opaque theme roles so the blurred artwork cannot wash out player controls. */
@Composable
private fun Modifier.quickActionSurface(active: Boolean): Modifier {
    val colors = MaterialTheme.colorScheme
    val surface = background(
        color = if (active) colors.primary else colors.surfaceContainerHigh,
        shape = CircleShape,
    )
    return if (active) surface else surface.border(1.dp, colors.outline, CircleShape)
}

private val quickActionsGroup = listOf(
    NowPlayingButton.REPEAT,
    NowPlayingButton.SPEED
)

/** Whether [QuickActionsRow] has anything to show with these hidden buttons. */
fun hasVisibleQuickActions(hiddenButtons: Set<NowPlayingButton>) =
    (quickActionsGroup + NowPlayingButton.FAVORITE + NowPlayingButton.SLEEP_TIMER).any { it !in hiddenButtons }
