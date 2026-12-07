package c2cw.bymusic.core.designsystem.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.domain.player.PlayerActions
import kotlin.math.abs

@Stable
internal class TransportSlide {
    private val targets = mutableMapOf<NowPlayingButton, LayoutCoordinates>()
    private var container: LayoutCoordinates? = null
    private var hovered by mutableStateOf<NowPlayingButton?>(null)

    fun target(key: NowPlayingButton, tint: Color): Modifier = Modifier
        .onGloballyPositioned { targets[key] = it }
        .drawWithContent {
            drawContent()
            if (hovered == key) {
                drawCircle(color = tint.copy(alpha = .20f), radius = size.minDimension * .46f)
            }
        }

    fun capture(
        hidden: Set<NowPlayingButton>,
        perform: (PlayerActions) -> Unit,
    ): Modifier = Modifier
        .onGloballyPositioned { container = it }
        .pointerInput(hidden) {
            fun hit(position: Offset): NowPlayingButton? {
                val container = container?.takeIf { it.isAttached } ?: return null
                val point = container.localToWindow(position)
                return transportHit(point, targets.mapNotNull { (key, coordinates) ->
                    if (key in hidden || !coordinates.isAttached) null
                    else key to coordinates.boundsInWindow()
                })
            }

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (hit(down.position) == null) return@awaitEachGesture
                var sliding = false
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.isConsumed || event.changes.any { it.id != down.id && it.pressed }) break
                        val delta = change.position - down.position
                        if (!sliding && change.pressed) {
                            if (abs(delta.y) > viewConfiguration.touchSlop && abs(delta.y) > abs(delta.x)) break
                            sliding = abs(delta.x) > viewConfiguration.touchSlop && abs(delta.x) >= abs(delta.y)
                        }
                        if (sliding) {
                            change.consume()
                            val selection = hit(change.position)
                            hovered = selection
                            if (!change.pressed) {
                                transportActions[selection]?.let(perform)
                                break
                            }
                        } else if (!change.pressed) {
                            // Leave an ordinary tap to the original accessible button.
                            break
                        }
                    }
                } finally {
                    hovered = null
                }
            }
        }
}

private val transportActions = mapOf<NowPlayingButton?, PlayerActions>(
    NowPlayingButton.PREVIOUS to PlayerActions.SeekToPreviousMusic,
    NowPlayingButton.PLAY_PAUSE to PlayerActions.PlayOrPause,
    NowPlayingButton.NEXT to PlayerActions.SeekToNextMusic,
)

internal fun transportHit(
    point: Offset,
    targets: List<Pair<NowPlayingButton, Rect>>,
): NowPlayingButton? = targets.firstOrNull { (key, rect) ->
    key in transportActions && rect.contains(point)
}?.first

@Composable
internal fun rememberTransportSlide(
    onAction: (PlayerActions) -> Unit,
): Pair<TransportSlide, (PlayerActions) -> Unit> {
    val slide = remember { TransportSlide() }
    val latestAction by rememberUpdatedState(onAction)
    val dispatch = remember { { action: PlayerActions -> latestAction(action) } }
    return slide to dispatch
}
