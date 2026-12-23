package c2cw.bymusic.feature.playing.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.skydoves.cloudy.cloudy
import c2cw.bymusic.R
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
import c2cw.bymusic.core.presentation.preferences.rememberHiddenNowPlayingButtons
import c2cw.bymusic.core.presentation.preferences.rememberIsLandscape
import c2cw.bymusic.core.presentation.preferences.rememberSnapSpeedAndPitch
import c2cw.bymusic.core.presentation.preferences.rememberUseArtAsBackground
import c2cw.bymusic.feature.playing.presentation.components.Artwork
import c2cw.bymusic.feature.playing.presentation.components.LocalArtworkSlot
import c2cw.bymusic.feature.playing.presentation.components.LocalOpenVinylLyrics
import c2cw.bymusic.feature.playing.presentation.components.MoreOptionsButton
import c2cw.bymusic.feature.playing.presentation.components.PortraitVinylColors
import c2cw.bymusic.feature.playing.presentation.components.QuickActionsRow
import c2cw.bymusic.feature.playing.presentation.components.TurntableTheme
import c2cw.bymusic.feature.playing.presentation.components.hasVisibleQuickActions
import c2cw.bymusic.feature.playing.presentation.components.portraitVinylBackdrop
import c2cw.bymusic.feature.playing.presentation.components.rememberPlayerArtworkSeed
import c2cw.bymusic.feature.playing.presentation.components.rememberPortraitVinylAccent
import c2cw.bymusic.feature.playing.presentation.components.currentPlaybackPageStyle
import io.github.suqi8.coui.kmp.basic.Scaffold

@Composable
fun NowPlaying(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit = {},
) {
    NowPlayingLayout(
        modifier = modifier,
        musicState = musicState,
        hiddenButtons = rememberHiddenNowPlayingButtons(),
        onHandlePlayerActions = onHandlePlayerActions,
        onNavigate = onNavigate,
        onShrinkToSearchbar = onShrinkToSearchbar,
    )
}

/**
 * The now playing UI without reading which buttons are hidden, so the settings preview can render
 * the exact same layout from its own state.
 */
@Composable
fun NowPlayingLayout(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit = {},
) {
    val isLandscape = rememberIsLandscape()
    val style = currentPlaybackPageStyle()
    val useTurntable = style == PlaybackPageStyle.VINYL
    val immersive = style == PlaybackPageStyle.IMMERSIVE
    val content: @Composable () -> Unit = {
        if (isLandscape) {
            NowPlayingLandscape(
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
            )
        } else if (style == PlaybackPageStyle.COVER) {
            CoverNowPlaying(
                modifier = modifier,
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                onNavigate = onNavigate,
                onClose = onShrinkToSearchbar,
            )
        } else if (useTurntable) {
            VinylNowPlayingContent(
                modifier = modifier,
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
            )
        } else {
            NowPlayingContent(
                modifier = modifier,
                immersive = immersive,
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
            )
        }

    }
    if (style == PlaybackPageStyle.COVER) {
        MaterialTheme(colorScheme = darkColorScheme(
            background = Color.Black, primary = Color.White, onPrimary = Color.Black,
        )) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                ImmersivePlaybackBackdrop(musicState.track.artUri, content, coverPage = true)
            }
        }
    } else if (immersive) {
        ImmersivePlaybackBackdrop(musicState.track.artUri, content)
    } else if (LocalArtworkSlot.current != null) {
        content()
    } else if (useTurntable && !isLandscape) {
        val seed = rememberPlayerArtworkSeed(musicState.track.artUri)
        val accent by rememberPortraitVinylAccent(seed)
        PortraitVinylColors(accent) {
            Box(Modifier.fillMaxSize().portraitVinylBackdrop(accent)) { content() }
        }
    } else {
        TurntableTheme(enabled = useTurntable, artworkUri = musicState.track.artUri) {
            content()
        }
    }
}

@Composable
private fun NowPlayingContent(
    modifier: Modifier = Modifier,
    immersive: Boolean,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit,
) {
    var snap by rememberSnapSpeedAndPitch()
    var showSpeedCard by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    val useArtBackground by rememberUseArtAsBackground()
    val openPlayerLyrics = LocalOpenVinylLyrics.current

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

    Scaffold(
        modifier = modifier,
        containerColor = if (immersive || LocalArtworkSlot.current != null) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            NowPlayingTopBar(
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onClose = onShrinkToSearchbar,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
                onHandlePlayerActions = onHandlePlayerActions,
                quietChrome = immersive,
            )
        },
        bottomBar = {
            if (!immersive) {
                NowPlayingQuickActionsBar(
                    musicState = musicState,
                    hiddenButtons = hiddenButtons,
                    onShowSpeedCard = { showSpeedCard = true },
                    onHandlePlayerActions = onHandlePlayerActions
                )
            }
        }
    ) { paddingValues ->
        val artwork: @Composable (Modifier) -> Unit = { artModifier ->
            Artwork(
                modifier = artModifier,
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions,
                onOpenLyrics = { openPlayerLyrics?.invoke() ?: onNavigate(Screen.Lyrics) },
            )
        }
        if (immersive) {
            ImmersiveNowPlayingBody(
                paddingValues = paddingValues,
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                onShowSpeed = { showSpeedCard = true },
                onOpenLyrics = { openPlayerLyrics?.invoke() ?: onNavigate(Screen.Lyrics) },
                artwork = artwork
            )
        } else {
            ClassicNowPlayingBody(
                paddingValues = paddingValues,
                musicState = musicState,
                hiddenButtons = hiddenButtons,
                onHandlePlayerActions = onHandlePlayerActions,
                showArtBackground = useArtBackground,
                artwork = artwork
            )
        }
    }
}

/**
 * Body of the Classic portrait page. The sheet supplies the measured artwork slot.
 */
@Composable
internal fun ClassicNowPlayingBody(
    paddingValues: PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    showArtBackground: Boolean,
    artwork: @Composable (Modifier) -> Unit
) {
    if (showArtBackground) {
        AsyncImage(
            model = musicState.track.artUri,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .cloudy(100),
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(
                color = MaterialTheme.colorScheme.background.copy(0.7f),
                blendMode = BlendMode.Darken
            )
        )
    }

    Column(
        modifier = Modifier
            .padding(paddingValues)
            .padding(horizontal = 15.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Lets the artwork shrink to a square that fits the leftover height in short windows
        // (e.g. split-screen), instead of overflowing.
        artwork(Modifier.weight(1f, fill = false))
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
        CuteSlider(
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions
        )
        ActionButtonsRow(
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            hiddenButtons = hiddenButtons
        )
    }
}

/**
 * Top bar of the portrait Classic player.
 */
@Composable
internal fun NowPlayingTopBar(
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onClose: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    modifier: Modifier = Modifier,
    quietChrome: Boolean = false,
) {
    TopAppBar(
        modifier = modifier,
        title = {},
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        ),
        navigationIcon = {
            AnimatedVisibility(
                visible = NowPlayingButton.CLOSE !in hiddenButtons,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                IconButton(
                    onClick = onClose,
                    shapes = IconButtonDefaults.shapes(),
                    colors = if (quietChrome) {
                        IconButtonDefaults.iconButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                    } else {
                        IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
                        )
                    },
                    modifier = Modifier
                        .padding(start = 15.dp)
                        .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))

                ) {
                    Icon(
                        painter = painterResource(R.drawable.arrow_down),
                        contentDescription = stringResource(R.string.close),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        },
        actions = {
            MoreOptionsButton(
                modifier = Modifier.padding(end = 15.dp),
                musicState = musicState,
                onNavigate = onNavigate,
                onShrinkToSearchbar = onShrinkToSearchbar,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons,
                quietChrome = quietChrome,
            )
        }
    )
}

/** Bottom quick actions bar of the portrait page. Shared with the expand transition. */
@Composable
internal fun NowPlayingQuickActionsBar(
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onShowSpeedCard: () -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit
) {
    AnimatedVisibility(
        visible = hasVisibleQuickActions(hiddenButtons),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        BottomAppBar(
            modifier = Modifier,
            containerColor = Color.Transparent
        ) {
            QuickActionsRow(
                musicState = musicState,
                onShowSpeedCard = onShowSpeedCard,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons
            )
        }
    }
}
