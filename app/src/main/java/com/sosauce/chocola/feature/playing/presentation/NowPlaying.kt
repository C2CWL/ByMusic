package com.sosauce.chocola.feature.playing.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.presentation.components.MusicStateDetailsDialog
import com.sosauce.chocola.core.presentation.components.SpeedCard
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberHiddenButtons
import com.sosauce.chocola.core.presentation.preferences.rememberUseArtBackground
import com.sosauce.chocola.feature.playing.presentation.components.Artwork
import com.sosauce.chocola.feature.playing.presentation.components.Buttons
import com.sosauce.chocola.feature.playing.presentation.components.MusicView
import com.sosauce.chocola.feature.playing.presentation.components.NowPlayingTopBar
import com.sosauce.chocola.feature.playing.presentation.components.PostView
import com.sosauce.chocola.feature.playing.presentation.components.QuickActionsRow
import com.sosauce.chocola.feature.playing.presentation.components.rememberQuickActions
import com.sosauce.chocola.feature.playing.presentation.theme.LocalArtworkSlot
import com.sosauce.chocola.feature.playing.presentation.theme.LocalTurntableEnabledOverride
import com.sosauce.chocola.feature.playing.presentation.theme.LocalTurntablePalette
import com.sosauce.chocola.feature.playing.presentation.theme.rememberTurntableEnabled
import com.sosauce.chocola.feature.playing.presentation.theme.rememberTurntablePalette
import com.sosauce.chocola.feature.player.domain.model.MusicState
import com.sosauce.chocola.feature.player.domain.model.PlayerAction
import com.sosauce.nekobites.components.dialog.BasicAlertDialog

@Composable
fun NowPlaying(
    musicState: MusicState,
    onHandlePlayerActions: (PlayerAction) -> Unit,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    onShrinkToSearchbar: () -> Unit = {},
) {
    val useTurntable = rememberTurntableEnabled()
    val palette = if (useTurntable) rememberTurntablePalette(musicState.artUri) else null
    CompositionLocalProvider(
        LocalTurntablePalette provides palette,
        LocalTurntableEnabledOverride provides useTurntable,
    ) {
        NowPlayingContent(
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            modifier = modifier,
            onShrinkToSearchbar = onShrinkToSearchbar,
        )
    }
}

@Composable
private fun NowPlayingContent(
    musicState: MusicState,
    onHandlePlayerActions: (PlayerAction) -> Unit,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    onShrinkToSearchbar: () -> Unit = {},
) {
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showSpeedCard by remember { mutableStateOf(false) }
    val hiddenButtons by rememberHiddenButtons()
    val useArtBackground by rememberUseArtBackground()
    val quickActions = rememberQuickActions()
    val useTurntable = rememberTurntableEnabled()

    if (showDetailsDialog) {
        BasicAlertDialog(
            onDismissRequest = { showDetailsDialog = false },
            title = stringResource(R.string.details),
            text = {
                MusicStateDetailsDialog(musicState = musicState)
            },
            confirmButton = {},
            dismissButton = {},
        )
    }
    if (showSpeedCard) {
        BasicAlertDialog(
            title = "",
            text = {
                SpeedCard(
                    musicState = musicState,
                    onDismiss = { showSpeedCard = false },
                    onHandlePlayerActions = onHandlePlayerActions
                )
            },
            confirmButton = {},
            onDismissRequest = { showSpeedCard = false },
            dismissButton = {},
        )
    }

    if (useTurntable) {
        VinylNowPlaying(
            modifier = modifier,
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onShrinkToSearchbar,
        )
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = if (useTurntable || LocalArtworkSlot.current != null) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            NowPlayingTopBar(
                musicState = musicState,
                onNavigate = onNavigate,
                onShowDetailsDialog = { showDetailsDialog = true },
                onShrinkToSearchbar = onShrinkToSearchbar,
            )
        }
    ) { paddingValues ->
        ClassicNowPlayingBody(
            paddingValues = paddingValues,
            musicState = musicState,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onHandlePlayerActions,
            showArtBackground = useArtBackground,
            artwork = { artModifier ->
                Artwork(
                    modifier = artModifier,
                    musicState = musicState,
                    onHandlePlayerActions = onHandlePlayerActions,
                )
            }
        )
    }
}

@Composable
private fun ClassicNowPlayingBody(
    paddingValues: androidx.compose.foundation.layout.PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<String>,
    onHandlePlayerActions: (PlayerAction) -> Unit,
    showArtBackground: Boolean,
    artwork: @Composable (Modifier) -> Unit,
) {
    val quickActions = rememberQuickActions()
    val isLandscape = com.sosauce.chocola.core.presentation.components.isLandscape()
    if (isLandscape) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Box(
                modifier = Modifier
                    .weight(0.5f)
                    .padding(start = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                artwork(Modifier.fillMaxSize())
            }
            PostView(
                musicState = musicState,
                modifier = Modifier
                    .weight(0.5f)
                    .padding(horizontal = 15.dp),
                loadedMedias = emptyList(),
                chargeAlbumSongs = {},
                chargeArtistLists = {},
                onHandlePlayerActions = onHandlePlayerActions,
                showArtBackground = showArtBackground,
                isLandscape = true
            )
        }
    } else {
        MusicView(
            musicState = musicState,
            modifier = Modifier.padding(paddingValues),
            artwork = artwork,
            showArtBackground = showArtBackground,
            quickActions = {
                QuickActionsRow(
                    musicState = musicState,
                    actions = quickActions,
                    onHandlePlayerActions = onHandlePlayerActions
                )
            },
            buttons = {
                Buttons(
                    musicState = musicState,
                    onHandlePlayerActions = onHandlePlayerActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    hiddenButtons = hiddenButtons,
                    onShowSpeedCard = { showSpeedCard = true }
                )
            }
        )
    }
}
