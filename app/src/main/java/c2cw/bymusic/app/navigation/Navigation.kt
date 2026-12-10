@file:OptIn(ExperimentalSharedTransitionApi::class)

package c2cw.bymusic.app.navigation

import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import c2cw.bymusic.core.designsystem.components.LocalGlassBackdrop
import c2cw.bymusic.core.designsystem.components.glassBackdropSource
import c2cw.bymusic.core.designsystem.components.rememberGlassBackdrop
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerSheet
import c2cw.bymusic.feature.playing.presentation.expand.PlayerDockEntry
import c2cw.bymusic.feature.playing.presentation.expand.PlayerSheet
import c2cw.bymusic.feature.playing.presentation.expand.rememberPlayerSheetState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import c2cw.bymusic.R
import com.sosauce.chocola.core.presentation.navigation.LocalScreen
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.domain.player.PlaySource
import c2cw.bymusic.core.presentation.player.MusicViewModel
import com.sosauce.chocola.app.PlaybackService
import com.sosauce.chocola.app.App
import c2cw.bymusic.core.domain.player.LaunchPlayback
import c2cw.bymusic.core.domain.player.LaunchPlaybackAction
import c2cw.bymusic.core.domain.player.launchPlaybackAction
import c2cw.bymusic.feature.bakery.presentation.story.BakeryStoryRoot
import c2cw.bymusic.feature.library.presentation.favorites.FavoritesScreen
import c2cw.bymusic.feature.library.presentation.album.AlbumDetailsScreen
import c2cw.bymusic.feature.library.presentation.album.AlbumDetailsViewModel
import c2cw.bymusic.feature.library.presentation.album.AlbumsScreen
import c2cw.bymusic.feature.library.presentation.album.AlbumsViewModel
import c2cw.bymusic.feature.library.presentation.artist.ArtistDetailsScreen
import c2cw.bymusic.feature.library.presentation.artist.ArtistDetailsViewModel
import c2cw.bymusic.feature.library.presentation.artist.ArtistsScreen
import c2cw.bymusic.feature.library.presentation.artist.ArtistsViewModel
import c2cw.bymusic.feature.library.presentation.main.MainScreen
import c2cw.bymusic.feature.library.presentation.main.MainViewModel
import c2cw.bymusic.feature.online.OnlineDisclaimerDialog
import c2cw.bymusic.feature.online.OnlineMusicScreen
import c2cw.bymusic.feature.online.acceptOnlineDisclaimer
import c2cw.bymusic.feature.online.rememberOnlineDisclaimerAccepted
import c2cw.bymusic.feature.online.OnlineSearchViewModel
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginRegistry
import c2cw.bymusic.feature.recognition.presentation.RecognitionHistoryRoute
import c2cw.bymusic.feature.recognition.presentation.RecognitionRoute
import c2cw.bymusic.feature.recognition.presentation.RecognitionViewModel
import c2cw.bymusic.feature.lyrics.presentation.LyricsEditorScreen
import c2cw.bymusic.feature.lyrics.presentation.LyricsScreen
import c2cw.bymusic.feature.metadata.presentation.MetadataActions
import c2cw.bymusic.feature.metadata.presentation.MetadataEditorScreen
import c2cw.bymusic.feature.metadata.presentation.MetadataEvents
import c2cw.bymusic.feature.metadata.presentation.MetadataViewModel
import c2cw.bymusic.feature.playing.presentation.QueueScreen
import c2cw.bymusic.feature.playlists.presentation.PlaylistDetailsScreen
import c2cw.bymusic.feature.playlists.presentation.PlaylistDetailsViewModel
import c2cw.bymusic.feature.playlists.presentation.PlaylistViewModel
import c2cw.bymusic.feature.playlists.presentation.PlaylistsScreen
import c2cw.bymusic.feature.settings.presentation.ByMusicAboutScreen
import c2cw.bymusic.feature.settings.presentation.SettingsScreen
import com.sosauce.nekobites.helpers.ObserveAsEvents
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@Composable
fun Nav(
    musicViewModel: MusicViewModel,
    launchDestination: String,
) {

    val resources = LocalResources.current
    val context = LocalContext.current
    val backStack = rememberNavBackStack(Screen.toScreen(launchDestination))
    val currentScreen by remember {
        derivedStateOf { backStack.lastOrNull() ?: Screen.Main }
    }
    val musicState by musicViewModel.musicState.collectAsStateWithLifecycle()

    val networkAccess = (context.applicationContext as App).networkAccess
    val network by networkAccess.status.collectAsStateWithLifecycle()
    val controllerConnected by musicViewModel.isControllerConnected.collectAsStateWithLifecycle()
    LaunchedEffect(network.blocked, controllerConnected, musicState.track.mediaId) {
        if (network.blocked && controllerConnected) musicViewModel.pauseOnlinePlayback()
    }
    LaunchedEffect(network.blocked, network.busy, currentScreen) {
        if (!network.busy && network.blocked && (currentScreen == Screen.Online || currentScreen is Screen.Recognition)) {
            if (backStack.size == 1) backStack[0] = Screen.Main else backStack.navigateBack()
        }
    }
    val playerSheet = rememberPlayerSheetState()
    if (launchDestination == LaunchPlayback.PREFERENCE_VALUE) {
        val target by PlaybackService.launchPlayback.collectAsStateWithLifecycle()
        var handled by rememberSaveable { mutableStateOf(false) }
        val atLibraryRoot = currentScreen == Screen.Main && backStack.size == 1
        val connectedTrackId = musicState.track.mediaId.takeIf { musicState.isPlayerReady }
        LaunchedEffect(target, atLibraryRoot, connectedTrackId, handled) {
            if (!handled) {
                when (launchPlaybackAction(target, atLibraryRoot, connectedTrackId)) {
                    LaunchPlaybackAction.Wait -> Unit
                    LaunchPlaybackAction.StayInLibrary -> handled = true
                    LaunchPlaybackAction.OpenPlayer -> {
                        handled = true
                        playerSheet.open()
                    }
                }
            }
        }
    }
    val glassBackdrop = rememberGlassBackdrop()
    // Settings cards are opaque and the dock sits at the bottom. Keep its static glass
    // fallback without recording/replaying the Settings page as a live blur source.
    val liveGlassBackdrop = glassBackdrop.takeUnless { currentScreen is Screen.Settings || currentScreen == Screen.About }

    SharedTransitionLayout {
        CompositionLocalProvider(
            LocalScreen provides currentScreen,
            LocalPlayerSheet provides playerSheet,
            LocalGlassBackdrop provides liveGlassBackdrop
        ) {
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                NavDisplay(
                backStack = backStack,
                onBack = { if (!playerSheet.ownsBack) backStack.navigateBack() },
                modifier = Modifier.background(MaterialTheme.colorScheme.background)
                    .glassBackdropSource(liveGlassBackdrop, baseColor = MaterialTheme.colorScheme.background)
                    .then(
                    if (playerSheet.ownsBack) {
                        Modifier.focusProperties { canFocus = false }.clearAndSetSemantics { hideFromAccessibility() }
                    } else Modifier
                ),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator()
                ),
                transitionSpec = {
                    ContentTransform(
                        targetContentEnter = slideInHorizontally { it } + fadeIn(),
                        initialContentExit = slideOutHorizontally { -it / 4 } + fadeOut()
                    )
                },
                predictivePopTransitionSpec = {
                    ContentTransform(
                        targetContentEnter = slideInHorizontally { -it / 4 } + fadeIn(),
                        initialContentExit = slideOutHorizontally { it } + fadeOut()
                    )
                },
                popTransitionSpec = {
                    ContentTransform(
                        targetContentEnter = slideInHorizontally { -it / 4 } + fadeIn(),
                        initialContentExit = slideOutHorizontally { it } + fadeOut()
                    )
                },
                entryProvider = entryProvider {

                    entry<Screen.Main> { key ->
                        PlayerDockEntry(key) {

                            val viewModel = koinViewModel<MainViewModel>()
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            MainScreen(
                                state = state,
                                musicState = musicState,
                                textFieldState = viewModel.textFieldState,
                                onNavigate = backStack::navigate,
                                onHandlePlayerAction = musicViewModel::handlePlayerActions,
                                onFolderToggle = viewModel::toggleHiddenFolder
                            )
                        }
                    }

                    entry<Screen.Favorites> { key ->
                        PlayerDockEntry(key) {
                        val viewModel = koinViewModel<MainViewModel>()
                        val state by viewModel.state.collectAsStateWithLifecycle()

                        FavoritesScreen(
                            state = state,
                            musicState = musicState,
                            onNavigate = backStack::navigate,
                            onNavigateBack = { backStack.navigateBack() },
                            onHandlePlayerAction = musicViewModel::handlePlayerActions
                        )
                        }
                    }

                    entry<Screen.Online> { key ->
                        PlayerDockEntry(key) {
                            if (network.blocked) return@PlayerDockEntry
                            // Mockup 06: shown once, before anything online can happen.
                            val disclaimerAccepted = rememberOnlineDisclaimerAccepted()
                            val disclaimerScope = rememberCoroutineScope()
                            val disclaimerContext = LocalContext.current
                            val recognitionRegistry = koinInject<RecognitionPluginRegistry>()
                            val recognitionPlugins by recognitionRegistry.plugins.collectAsStateWithLifecycle()
                            val onlineViewModel = koinViewModel<OnlineSearchViewModel>()
                            val onlineState by onlineViewModel.state.collectAsStateWithLifecycle()
                            OnlineMusicScreen(
                                state = onlineState,
                                onNavigateBack = backStack::navigateBack,
                                onQueryChange = onlineViewModel::setQuery,
                                onSearch = onlineViewModel::search,
                                onDeleteHistoryTerm = onlineViewModel::removeSearchHistory,
                                onClearHistory = onlineViewModel::clearSearchHistory,
                                onRetry = onlineViewModel::retry,
                                onSelectPlugin = onlineViewModel::select,
                                onLoadMore = onlineViewModel::loadMore,
                                chartsAllowed = disclaimerAccepted == true,
                                onSelectChartPlugin = onlineViewModel::showCharts,
                                onOpenChart = onlineViewModel::openChart,
                                onCloseChart = onlineViewModel::closeChart,
                                onRetryCharts = onlineViewModel::retryCharts,
                                onLoadMoreChartTracks = onlineViewModel::loadMoreChartTracks,
                                discoverAllowed = disclaimerAccepted == true,
                                onSelectDiscoverPlugin = onlineViewModel::showDiscover,
                                onSelectDiscoverTag = onlineViewModel::selectDiscoverTag,
                                onOpenDiscoverSheet = onlineViewModel::openDiscoverSheet,
                                onCloseDiscoverSheet = onlineViewModel::closeDiscoverSheet,
                                onRetryDiscover = onlineViewModel::retryDiscover,
                                onLoadMoreDiscover = onlineViewModel::loadMoreDiscover,
                                onRetryDiscoverSheet = onlineViewModel::retryDiscoverSheet,
                                onLoadMoreDiscoverSheet = onlineViewModel::loadMoreDiscoverSheet,
                                onPlay = { track, queue ->
                                    musicViewModel.handlePlayerActions(
                                        PlayerActions.PlayFromSource(
                                            mediaId = track.mediaId,
                                            source = PlaySource.ExplicitTracks(queue)
                                        )
                                    )
                                },
                                onKugouAccount = { backStack.navigate(Screen.Settings(com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen.Kugou)) },
                                onManagePlugins = {
                                    backStack.navigate(
                                        Screen.Settings(
                                            initialScreen = com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen.Plugins
                                        )
                                    )
                                },
                                musicState = musicState,
                                recognitionPlugins = recognitionPlugins.map { it.info },
                                onStartRecognition = {
                                    backStack.navigate(Screen.Recognition(autoStart = false))
                                },
                                onOpenRecognitionHistory = {
                                    backStack.navigate(Screen.RecognitionHistory)
                                }
                            )
                            if (disclaimerAccepted == false) {
                                OnlineDisclaimerDialog(
                                    onAccept = { disclaimerScope.launch { disclaimerContext.acceptOnlineDisclaimer() } },
                                    onDecline = backStack::navigateBack
                                )
                            }
                        }
                    }

                    entry<Screen.Recognition> { key ->
                        PlayerDockEntry(key) {
                        if (network.blocked) return@PlayerDockEntry
                        RecognitionRoute(
                            viewModel = koinViewModel<RecognitionViewModel>(),
                            autoStart = key.autoStart,
                            onNavigateBack = backStack::navigateBack,
                            onOpenHistory = { backStack.navigate(Screen.RecognitionHistory) },
                            onPlayKugou = { track ->
                                musicViewModel.handlePlayerActions(PlayerActions.PlayFromSource(
                                    mediaId = track.mediaId, source = PlaySource.ExplicitTracks(listOf(track))))
                            }
                        )
                        }
                    }

                    entry<Screen.RecognitionHistory> { key ->
                        PlayerDockEntry(key) {
                        RecognitionHistoryRoute(
                            viewModel = koinViewModel<RecognitionViewModel>(),
                            onNavigateBack = backStack::navigateBack
                        )
                        }
                    }

                    entry<Screen.Albums> { key ->
                        PlayerDockEntry(key) {

                            val viewModel = koinViewModel<AlbumsViewModel>()
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            AlbumsScreen(
                                state = state,
                                musicState = musicState,
                                textFieldState = viewModel.textFieldState,
                                onHandlePlayerActions = musicViewModel::handlePlayerActions,
                                onNavigate = backStack::navigate
                            )
                        }
                    }

                    entry<Screen.Settings> { key ->
                        PlayerDockEntry(key) {
                        SettingsScreen(
                            initialScreen = key.initialScreen,
                            onNavigateUp = backStack::navigateBack,
                            musicState = musicState,
                            onNavigate = backStack::navigate,
                            onHandlePlayerActions = musicViewModel::handlePlayerActions
                        )
                        }
                    }

                    entry<Screen.About> {
                        ByMusicAboutScreen(onBack = backStack::navigateBack)
                    }

                    entry<Screen.BakeryStory> { key ->
                        PlayerDockEntry(key) {
                        BakeryStoryRoot(
                            period = key.period,
                            onClose = backStack::navigateBack
                        )
                        }
                    }

                    entry<Screen.AlbumsDetails> { key ->
                        PlayerDockEntry(key) {

                            val viewModel = koinViewModel<AlbumDetailsViewModel>(
                                parameters = { parametersOf(key.name) }
                            )
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            AlbumDetailsScreen(
                                state = state,
                                textFieldState = viewModel.textFieldState,
                                onNavigateUp = backStack::navigateBack,
                                musicState = musicState,
                                onNavigate = backStack::navigate,
                                onHandlePlayerActions = musicViewModel::handlePlayerActions
                            )
                        }
                    }

                    entry<Screen.Artists> { key ->
                        PlayerDockEntry(key) {

                            val viewModel = koinViewModel<ArtistsViewModel>()
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            ArtistsScreen(
                                state = state,
                                musicState = musicState,
                                textFieldState = viewModel.textFieldState,
                                onNavigate = backStack::navigate,
                                onHandlePlayerActions = musicViewModel::handlePlayerActions,
                            )
                        }
                    }

                    entry<Screen.ArtistsDetails> { key ->
                        PlayerDockEntry(key) {

                            val viewModel = koinViewModel<ArtistDetailsViewModel>(
                                parameters = { parametersOf(key.name) }
                            )
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            ArtistDetailsScreen(
                                state = state,
                                textFieldState = viewModel.textFieldState,
                                onNavigate = backStack::navigate,
                                onNavigateBack = backStack::navigateBack,
                                onHandlePlayerAction = musicViewModel::handlePlayerActions,
                                musicState = musicState
                            )
                        }
                    }

                    entry<Screen.MetadataEditor> { key ->
                        PlayerDockEntry(key) {

                        val metadataViewModel = koinViewModel<MetadataViewModel>(
                            parameters = { parametersOf(key.trackPath) }
                        )
                        val state by metadataViewModel.metadataState.collectAsStateWithLifecycle()
                        val legacyPermissionLauncher = rememberLauncherForActivityResult(
                            ActivityResultContracts.StartIntentSenderForResult()
                        ) { result ->
                            if (result.resultCode == Activity.RESULT_OK) {
                                metadataViewModel.onHandleMetadataActions(MetadataActions.SaveChanges)
                            } else {
                                Toast.makeText(
                                    context,
                                    resources.getString(R.string.allow_perform_changes),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }

                        ObserveAsEvents(metadataViewModel.events) {
                            when (it) {
                                is MetadataEvents.SaveSuccessful -> backStack.navigateBack()
                                is MetadataEvents.SaveUnsuccessful -> {
                                    val errorMessage =
                                        it.error ?: resources.getString(R.string.unknown_error)

                                    Toast.makeText(
                                        context,
                                        errorMessage,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }

                        ObserveAsEvents(metadataViewModel.legacyAskPermission) {
                            it?.let {
                                val request = IntentSenderRequest.Builder(it.intentSender).build()
                                legacyPermissionLauncher.launch(request)
                            }
                        }


                        MetadataEditorScreen(
                            state = state,
                            trackUri = key.trackUri.toUri(),
                            trackPath = key.trackPath,
                            onNavigateUp = backStack::navigateBack,
                            onNavigate = backStack::navigate,
                            onHandleMetadataActions = metadataViewModel::onHandleMetadataActions
                        )
                        }
                    }

                    entry<Screen.Playlists> { key ->
                        PlayerDockEntry(key) {

                            val playlistViewModel = koinViewModel<PlaylistViewModel>()
                            val state by playlistViewModel.state.collectAsStateWithLifecycle()

                            PlaylistsScreen(
                                state = state,
                                textFieldState = playlistViewModel.textFieldState,
                                onHandlePlaylistAction = playlistViewModel::handlePlaylistActions,
                                musicState = musicState,
                                onNavigate = backStack::navigate,
                                onHandlePlayerAction = musicViewModel::handlePlayerActions
                            )
                        }
                    }

                    entry<Screen.PlaylistDetails> { key ->
                        PlayerDockEntry(key) {
                            val viewModel = koinViewModel<PlaylistDetailsViewModel>(
                                parameters = { parametersOf(key.id) }
                            )
                            val state by viewModel.state.collectAsStateWithLifecycle()

                            PlaylistDetailsScreen(
                                state = state,
                                musicState = musicState,
                                onNavigate = backStack::navigate,
                                onNavigateBack = backStack::navigateBack,
                                textFieldState = viewModel.textFieldState,
                                onHandlePlayerAction = musicViewModel::handlePlayerActions,
                                onHandlePlaylistAction = viewModel::handlePlaylistActions
                            )
                        }
                    }

                    entry<Screen.Queue> { key ->
                        PlayerDockEntry(key) {
                        QueueScreen(
                            musicState = musicState,
                            onNavigateBack = backStack::navigateBack,
                            onHandlePlayerAction = musicViewModel::handlePlayerActions
                        )
                        }
                    }

                    entry<Screen.Lyrics> {
                        LyricsScreen(
                            onNavigateBack = backStack::navigateBack,
                            onNavigate = backStack::navigate,
                            musicState = musicState,
                            onHandlePlayerActions = musicViewModel::handlePlayerActions
                        )
                    }

                    entry<Screen.LyricsEditor> { key ->
                        LyricsEditorScreen(
                            trackPath = key.trackPath,
                            onNavigateBack = backStack::navigateBack
                        )
                    }

//                    entry<Screen.Transformer> { key ->
//                        val viewModel = koinViewModel<TransformerViewModel>(
//                            parameters = { parametersOf(key.trackUri) }
//                        )
//                    }
                }
                )
                playerSheet.HandleBack(enabled = musicState.isPlayerReady)
                PlayerSheet(
                    state = playerSheet,
                    route = currentScreen,
                    musicState = musicState,
                    onHandlePlayerActions = musicViewModel::handlePlayerActions,
                    onNavigate = backStack::navigate
                )
            }
        }
    }
}


