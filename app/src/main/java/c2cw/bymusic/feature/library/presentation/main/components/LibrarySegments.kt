package c2cw.bymusic.feature.library.presentation.main.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.library.songInitial
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.model.TrackSort
import c2cw.bymusic.core.presentation.preferences.rememberTrackSort
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun LibrarySegments(playlists: Boolean, onSwitch: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onSurface
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
            .background(ink.copy(alpha = .07f), CircleShape)
            .border(1.dp, ink.copy(alpha = .1f), CircleShape).padding(3.dp).selectableGroup(),
    ) {
        for (playlistTab in listOf(false, true)) {
            val selected = playlists == playlistTab
            Box(
                Modifier.weight(1f).clip(CircleShape)
                    .background(ink.copy(alpha = if (selected) .13f else 0f))
                    .selectable(selected, role = Role.Tab, onClick = { if (!selected) onSwitch() })
                    .padding(vertical = 7.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(if (playlistTab) R.string.library_playlist_tab else R.string.library_local_tab),
                    color = ink,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
internal fun rememberSongIndex(tracks: List<CuteTrack>, folders: Boolean): Map<Char, Int> {
    val sort by rememberTrackSort()
    if (folders || sort != TrackSort.TITLE.ordinal || tracks.size < 20) return emptyMap()
    val index by produceState<Map<Char, Int>>(emptyMap(), tracks) {
        value = emptyMap()
        value = withContext(Dispatchers.Default) {
            buildMap<Char, Int> {
                tracks.forEachIndexed { i, track -> putIfAbsent(songInitial(track.title), i) }
            }.takeIf { it.size > 1 }.orEmpty()
        }
    }
    return index
}

@Composable
internal fun SongIndexRail(index: Map<Char, Int>, modifier: Modifier, onJump: (Int) -> Unit) {
    val letters = index.keys.toList()
    BoxWithConstraints(modifier.width(24.dp), contentAlignment = Alignment.Center) {
        val step = minOf(17.dp, maxHeight / letters.size)
        val stride = ceil(12f / step.value.coerceAtLeast(1f)).toInt()
        Column(
            Modifier.fillMaxWidth().height(step * letters.size).pointerInput(index) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    var previous = -1
                    fun jump(y: Float) {
                        val row = (y / size.height * letters.size).toInt().coerceIn(letters.indices)
                        if (row != previous) onJump(index.getValue(letters[row]))
                        previous = row
                    }
                    down.consume()
                    jump(down.position.y)
                    drag(down.id) { change ->
                        change.consume()
                        jump(change.position.y)
                    }
                }
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.filterIndexed { i, _ -> i % stride == 0 }.forEach { letter ->
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = letter.toString(), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .6f),
                        fontSize = 10.sp, lineHeight = 11.sp, maxLines = 1,
                    )
                }
            }
        }
    }
}
