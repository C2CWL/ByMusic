package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import c2cw.bymusic.core.domain.player.PlaybackOrder
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.domain.player.SetPlaybackOrder

/** Tap cycles. A hold opens the same palette for either a continuous slide or later direct taps. */
@Composable
internal fun PlaybackOrderControl(
    order: PlaybackOrder,
    onAction: (PlayerActions) -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconSize: Int = 22,
) {
    var paletteOpen by remember { mutableStateOf(false) }
    var holding by remember { mutableStateOf(false) }
    var hovered by remember { mutableStateOf<PlaybackOrder?>(null) }
    val anchor = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val rows = remember { mutableMapOf<PlaybackOrder, LayoutCoordinates>() }
    val latestAction by rememberUpdatedState(onAction)
    val feedback = LocalHapticFeedback.current

    fun close() {
        paletteOpen = false
        holding = false
        hovered = null
        rows.clear()
    }

    fun choose(mode: PlaybackOrder) {
        close()
        latestAction(SetPlaybackOrder(mode))
    }

    Box(
        modifier = modifier.onGloballyPositioned { anchor[0] = it }
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick { latestAction(PlayerActions.CyclePlaybackOrder); true }
                onLongClick {
                    if (!paletteOpen) paletteOpen = true
                    true
                }
            }
            .onKeyEvent { event ->
                if (event.key != Key.Enter && event.key != Key.Spacebar) false
                else {
                    if (event.type == KeyEventType.KeyUp) latestAction(PlayerActions.CyclePlaybackOrder)
                    true
                }
            }
            .focusable()
            .pointerInput(feedback) {
                awaitEachGesture {
                    val first = awaitFirstDown(pass = PointerEventPass.Main)
                    if (paletteOpen) return@awaitEachGesture
                    first.consume()
                    var tap = false
                    val shortGesture = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val finger = event.changes.firstOrNull { it.id == first.id } ?: break
                            if (finger.isConsumed || event.changes.any { it.id != first.id && it.pressed }) break
                            val delta = (finger.position - first.position).getDistance()
                            if (delta > viewConfiguration.touchSlop) break
                            if (!finger.pressed) {
                                tap = true
                                finger.consume()
                                break
                            }
                        }
                        true
                    }
                    if (shortGesture != null) {
                        if (tap) latestAction(PlayerActions.CyclePlaybackOrder)
                        return@awaitEachGesture
                    }

                    holding = true
                    paletteOpen = true
                    feedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    var leftAnchor = false
                    var finished = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val finger = event.changes.firstOrNull { it.id == first.id } ?: break
                            if (finger.isConsumed || event.changes.any { it.id != first.id && it.pressed }) break
                            finger.consume()
                            val coordinates = anchor[0]?.takeIf { it.isAttached } ?: break
                            val local = finger.position
                            val inAnchor = local.x >= 0f && local.y >= 0f &&
                                local.x < coordinates.size.width && local.y < coordinates.size.height
                            if (!inAnchor) leftAnchor = true
                            val screen = coordinates.localToScreen(local)
                            hovered = rows.entries.firstOrNull { (_, row) ->
                                row.isAttached && row.screenBounds()?.contains(screen) == true
                            }?.key
                            if (!finger.pressed) {
                                val release = playbackOrderRelease(leftAnchor, hovered)
                                if (release.mode != null) choose(release.mode)
                                else if (!release.keepOpen) close()
                                // A stationary hold leaves the palette open for a tap.
                                finished = true
                                break
                            }
                        }
                    } finally {
                        if (!finished) close()
                        holding = false
                        hovered = null
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(order.iconRes), stringResource(order.labelRes), Modifier.size(iconSize.dp), tint = tint)
        if (paletteOpen) {
            Popup(
                popupPositionProvider = AboveOrderAnchor,
                onDismissRequest = ::close,
                properties = PopupProperties(focusable = !holding, dismissOnClickOutside = !holding),
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 3.dp,
                    shadowElevation = 10.dp,
                ) {
                    Column(
                        Modifier.width(186.dp).heightIn(max = 224.dp)
                            .verticalScroll(rememberScrollState()).padding(5.dp),
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        PlaybackOrder.entries.forEach { mode ->
                            val active = order == mode
                            val over = hovered == mode
                            val colors = MaterialTheme.colorScheme
                            Row(
                                Modifier.width(176.dp).heightIn(min = 48.dp)
                                    .onGloballyPositioned { rows[mode] = it }
                                    .background(
                                        if (over) colors.secondaryContainer
                                        else if (active) colors.primaryContainer.copy(alpha = .70f)
                                        else Color.Transparent,
                                        RoundedCornerShape(15.dp),
                                    )
                                    .clickable(role = Role.Button) { choose(mode) }
                                    .semantics { selected = active }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(painterResource(mode.iconRes), null, Modifier.size(20.dp), tint = colors.primary)
                                Text(stringResource(mode.labelRes), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LayoutCoordinates.screenBounds(): Rect? {
    val top = localToScreen(Offset.Zero)
    val bottom = localToScreen(Offset(size.width.toFloat(), size.height.toFloat()))
    return if (top.isSpecified && bottom.isSpecified) Rect(top, bottom) else null
}

private object AboveOrderAnchor : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset = IntOffset(
        (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
        (anchorBounds.top - popupContentSize.height)
            .coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
    )
}

internal data class PlaybackOrderRelease(val mode: PlaybackOrder?, val keepOpen: Boolean)

internal fun playbackOrderRelease(
    leftAnchor: Boolean,
    hovered: PlaybackOrder?,
): PlaybackOrderRelease = if (!leftAnchor) PlaybackOrderRelease(null, keepOpen = true)
    else PlaybackOrderRelease(hovered, keepOpen = false)
