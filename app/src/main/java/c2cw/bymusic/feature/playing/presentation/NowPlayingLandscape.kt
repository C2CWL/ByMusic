@file:OptIn(
    ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package c2cw.bymusic.feature.playing.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.PlaybackPageStyle
import c2cw.bymusic.core.designsystem.components.ActionButtonsRow
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.PlaylistPicker
import c2cw.bymusic.core.presentation.components.SpeedCard
import c2cw.bymusic.core.presentation.components.TitleAndArtist
import c2cw.bymusic.core.presentation.components.dialogs.tracksDetails.TracksDetailsDialog
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberSnapSpeedAndPitch
import c2cw.bymusic.feature.playing.presentation.components.Artwork
import c2cw.bymusic.feature.playing.presentation.components.LocalArtworkSlot
import c2cw.bymusic.feature.playing.presentation.components.PlayingTopRow
import c2cw.bymusic.feature.playing.presentation.components.QuickActionsRow
import c2cw.bymusic.feature.playing.presentation.components.currentPlaybackPageStyle

@Composable
fun NowPlayingLandscape(
    onHandlePlayerActions: (PlayerActions) -> Unit,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit,
) {
    var showSpeedCard by remember { mutableStateOf(false) }
    var snap by rememberSnapSpeedAndPitch()
    var showPlaylistDialog by remember { mutableStateOf(false) }

    var showDetailsDialog by remember { mutableStateOf(false) }

    val style = currentPlaybackPageStyle()
    val useTurntable = style == PlaybackPageStyle.VINYL
    Scaffold(
        containerColor = if (style != PlaybackPageStyle.CLASSIC || LocalArtworkSlot.current != null) Color.Transparent else MaterialTheme.colorScheme.background
    ) { paddingValues ->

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


        if (showSpeedCard) {
            SpeedCard(
                musicState = musicState,
                onHandlePlayerAction = onHandlePlayerActions,
                onDismissRequest = { showSpeedCard = false },
                shouldSnap = snap,
                onChangeSnap = { snap = !snap }
            )
        }

        NowPlayingLandscapeBody(
            paddingValues = paddingValues,
            musicState = musicState,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onShrinkToSearchbar,
            onShowSpeedCard = { showSpeedCard = true },
            vinylLayout = useTurntable,
            artwork = {
                Artwork(
//                    pagerModifier = Modifier
//                        .fillMaxWidth(0.4f),
                    musicState = musicState,
                    onHandlePlayerActions = onHandlePlayerActions,
                    onOpenLyrics = { onNavigate(Screen.Lyrics) },
                )
            }
        )
    }
}

/**
 * Landscape page body with the artwork slot at the start and controls beside it.
 */
@Composable
internal fun NowPlayingLandscapeBody(
    paddingValues: PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit,
    onShowSpeedCard: () -> Unit,
    vinylLayout: Boolean = false,
    recordAreaModifier: Modifier = Modifier,
    artwork: @Composable () -> Unit
) {
    if (vinylLayout) {
        VinylLandscapeBody(
            paddingValues = paddingValues,
            musicState = musicState,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onShrinkToSearchbar,
            onShowSpeedCard = onShowSpeedCard,
            recordAreaModifier = recordAreaModifier,
            artwork = artwork
        )
        return
    }
    val immersive = currentPlaybackPageStyle() == PlaybackPageStyle.IMMERSIVE
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(paddingValues)
            .padding(horizontal = 15.dp)
            .fillMaxSize()
    ) {
        Column {
            artwork()
        }
        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PlayingTopRow(
                musicState = musicState,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons
            )
            TitleAndArtist(
                title = musicState.track.title,
                artist = musicState.track.artist,
                album = musicState.track.album,
                isFavorite = musicState.track.isFavorite,
                onToggleFavorite = {
                    musicState.track.mediaId.toLongOrNull()
                        ?.let { onHandlePlayerActions(PlayerActions.ToggleFavorite(it)) }
                },
                hiddenButtons = hiddenButtons,
                showOnlineQuality = musicState.track.isOnline,
                onlineTrack = musicState.track.takeIf { it.isOnline }
            )
            Spacer(Modifier.height(24.dp))
            CuteSlider(
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions
            )
            ActionButtonsRow(
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons,
                quietChrome = immersive
            )
            Spacer(modifier = Modifier.weight(1f))
            QuickActionsRow(
                musicState = musicState,
                onShowSpeedCard = onShowSpeedCard,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons,
                quietChrome = immersive
            )
        }

    }
}
