@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.MiniPlayerBarHost
import c2cw.bymusic.core.presentation.components.MusicListItem
import c2cw.bymusic.core.presentation.util.selfAlignHorizontally
import com.sosauce.nekobites.animations.AnimatedFab
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun QueueScreen(
    musicState: MusicState,
    onNavigateBack: () -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit
) {

    val hapticFeedback = LocalHapticFeedback.current
    val lazyListState = rememberLazyListState()
    val queueItems = remember(musicState.loadedMedias, musicState.queueIndices) {
        val occurrences = mutableMapOf<String, Int>()
        musicState.loadedMedias.mapIndexed { index, track ->
            val occurrence = occurrences.getOrDefault(track.mediaId, 0)
            occurrences[track.mediaId] = occurrence + 1
            QueueItem(
                id = "$occurrence:${track.mediaId}",
                index = musicState.queueIndices.getOrElse(index) { index },
                track = track
            )
        }
    }

    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val source = queueItems.getOrNull(from.index) ?: return@rememberReorderableLazyListState
        if (source.id != from.key) return@rememberReorderableLazyListState
        onHandlePlayerAction(PlayerActions.ReArrangeQueue(from.index, to.index, source.track.mediaId))
        hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)

    }

    Scaffold(
        bottomBar = {
            Box {
                MiniPlayerBarHost(musicState = musicState, modifier = Modifier.align(Alignment.BottomCenter))
                AnimatedFab(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .padding(start = 15.dp)
                        .navigationBarsPadding()
                        .selfAlignHorizontally(Alignment.Start),
                    icon = R.drawable.back,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            }
        }
    ) { paddingValues ->

        LazyColumn(
            contentPadding = paddingValues,
            state = lazyListState,
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = queueItems,
                key = { it.id }
            ) { item ->
                ReorderableItem(
                    state = reorderableLazyListState,
                    key = item.id
                ) { isDragging ->
                    val scale by animateFloatAsState(
                        targetValue = if (isDragging) 1.01f else 1f
                    )
                    MusicListItem(
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            },
                        track = item.track,
                        onShortClick = {
                            onHandlePlayerAction(
                                PlayerActions.PlayTrack(item.track, item.index)
                            )
                        },
                        isActive = item.index == musicState.queueIndices.getOrNull(musicState.mediaIndex),
                        trailingContent = {
                            if (!musicState.shuffle) {
                                IconButton(
                                    onClick = {
                                        onHandlePlayerAction(PlayerActions.RemoveFromQueue(item.track, item.index))
                                    },
                                    shapes = IconButtonDefaults.shapes()
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = null
                                    )
                                }
                                IconButton(
                                    onClick = {},
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.draggableHandle()
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.drag_handle),
                                        contentDescription = null
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}


private data class QueueItem(
    val id: String,
    val index: Int,
    val track: CuteTrack
)
