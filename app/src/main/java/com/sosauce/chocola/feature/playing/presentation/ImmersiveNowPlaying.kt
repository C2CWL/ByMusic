package com.sosauce.chocola.feature.playing.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.skydoves.cloudy.cloudy
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.NowPlayingButton
import com.sosauce.chocola.core.designsystem.components.ActionButtonsRow
import com.sosauce.chocola.core.designsystem.components.CuteSlider
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.components.TitleAndArtist
import com.sosauce.chocola.feature.playing.presentation.components.QuickActionsRow
import com.sosauce.chocola.feature.playing.presentation.components.hasVisibleQuickActions

/** The cover supplies the colors; the lower scrim keeps text legible on bright artwork. */
@Composable
internal fun ImmersivePlaybackBackdrop(artUri: String?, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (!artUri.isNullOrBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().cloudy(90)
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to colors.scrim.copy(alpha = .62f),
                    .49f to colors.scrim.copy(alpha = .64f),
                    1f to colors.scrim.copy(alpha = .88f)
                )
            )
        )
        content()
    }
}

@Composable
internal fun ImmersiveNowPlayingBody(
    paddingValues: PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onShowSpeed: () -> Unit,
    onOpenLyrics: () -> Unit,
    artwork: @Composable (Modifier) -> Unit
) {
    val track = musicState.track
    Column(
        modifier = Modifier.fillMaxSize().padding(paddingValues)
            .padding(start = 24.dp, end = 24.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        artwork(Modifier.weight(1f, fill = false))
        TitleAndArtist(
            title = track.title,
            artist = track.artist,
            album = track.album,
            isFavorite = track.isFavorite,
            onToggleFavorite = {
                track.mediaId.toLongOrNull()?.let { onHandlePlayerActions(PlayerActions.ToggleFavorite(it)) }
            },
            hiddenButtons = hiddenButtons
        )
        if (NowPlayingButton.LYRICS !in hiddenButtons) {
            val line = musicState.lyrics.lastOrNull {
                !it.isAccompaniment && it.timestamp <= musicState.position && it.lineLyrics.isNotBlank()
            }
            if (line != null) {
                Text(
                    text = line.lineLyrics,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.lyrics),
                        onClick = onOpenLyrics
                    ).padding(vertical = 3.dp)
                )
            }
        }
        if (hasVisibleQuickActions(hiddenButtons)) {
            QuickActionsRow(
                musicState = musicState,
                onShowSpeedCard = onShowSpeed,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons
            )
        }
        CuteSlider(musicState = musicState, onHandlePlayerActions = onHandlePlayerActions)
        ActionButtonsRow(
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            hiddenButtons = hiddenButtons
        )
    }
}
