package c2cw.bymusic.feature.playing.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.components.ActionButtonsRow
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.feature.playing.presentation.components.Artwork
import c2cw.bymusic.feature.playing.presentation.components.LocalOpenVinylLyrics
import c2cw.bymusic.feature.playing.presentation.components.MoreOptionsButton
import c2cw.bymusic.feature.playing.presentation.components.PlaybackOrderControl
import com.sosauce.chocola.core.presentation.navigation.Screen

@Composable
internal fun CoverNowPlaying(
    modifier: Modifier,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onClose: () -> Unit,
) {
    val lyrics = LocalOpenVinylLyrics.current
    val openLyrics: () -> Unit = { lyrics?.invoke() ?: onNavigate(Screen.Lyrics) }
    Column(
        modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
            ImmersiveTitle(musicState, coverPage = true)
            if (NowPlayingButton.CLOSE !in hiddenButtons) {
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.arrow_down), stringResource(R.string.close))
                }
            }
        }
        // Measure the artwork against the space left after the controls and title.
        Box(Modifier.weight(1f).fillMaxWidth(.9f), contentAlignment = Alignment.Center) {
            Artwork(
                modifier = Modifier.shadow(20.dp, RoundedCornerShape(14.dp), clip = false),
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions,
                onOpenLyrics = openLyrics,
            )
        }
        CuteSlider(
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            modifier = Modifier.padding(horizontal = 18.dp),
            compact = true,
            timeRowContent = {},
        )
        Box(Modifier.fillMaxWidth(.75f).padding(vertical = 10.dp)) {
            ActionButtonsRow(
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons + setOf(NowPlayingButton.REWIND, NowPlayingButton.FORWARD),
                unfilled = true,
            )
        }
        Row(
            Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (NowPlayingButton.REPEAT !in hiddenButtons) {
                PlaybackOrderControl(musicState.playbackOrder, onHandlePlayerActions, Modifier.size(48.dp))
            }
            if (NowPlayingButton.FAVORITE !in hiddenButtons) {
                val favorite = musicState.track.isFavorite
                val id = musicState.track.mediaId.toLongOrNull()
                IconButton(
                    enabled = id != null,
                    onClick = { if (id != null) onHandlePlayerActions(PlayerActions.ToggleFavorite(id)) },
                ) {
                    Icon(
                        painterResource(if (favorite) R.drawable.favorite_filled else R.drawable.favorite),
                        stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite),
                    )
                }
            }
            if (NowPlayingButton.LYRICS !in hiddenButtons) {
                IconButton(onClick = openLyrics) {
                    Icon(painterResource(R.drawable.lyrics_filled), stringResource(R.string.lyrics))
                }
            }
            if (NowPlayingButton.QUEUE !in hiddenButtons) {
                IconButton(onClick = { onClose(); onNavigate(Screen.Queue) }) {
                    Icon(painterResource(R.drawable.queue), stringResource(R.string.queue))
                }
            }
            if (NowPlayingButton.MORE_OPTIONS !in hiddenButtons) {
                MoreOptionsButton(
                    musicState = musicState,
                    onNavigate = onNavigate,
                    onShrinkToSearchbar = onClose,
                    onHandlePlayerActions = onHandlePlayerActions,
                    hiddenButtons = hiddenButtons + setOf(NowPlayingButton.LYRICS, NowPlayingButton.QUEUE),
                    quietChrome = true,
                )
            }
        }
    }
}
