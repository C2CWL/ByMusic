@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sosauce.chocola.app.navigation

import android.app.Activity
import android.widget.Toast
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import com.sosauce.chocola.core.designsystem.components.LocalGlassBackdrop
import com.sosauce.chocola.core.designsystem.components.glassBackdropSource
import com.sosauce.chocola.core.designsystem.components.rememberGlassBackdrop
import com.sosauce.chocola.feature.playing.presentation.expand.LocalPlayerSheet
import com.sosauce.chocola.feature.playing.presentation.expand.PlayerDockEntry
import com.sosauce.chocola.feature.playing.presentation.expand.PlayerSheet
import com.sosauce.chocola.feature.playing.presentation.expand.rememberPlayerSheetState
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
import com.sosauce.chocola.R
import com.sosauce.chocola.core.presentation.navigation.LocalScreen
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.domain.player.PlaySource
import com.sosauce.chocola.core.presentation.player.MusicViewModel
import com.sosauce.chocola.core.presentation.preferences.rememberStartupDestinationBlocking
import com.sosauce.chocola.app.PlaybackService
import com.sosauce.chocola.core.domain.player.LaunchPlayback
import com.sosauce.chocola.core.domain.player.LaunchPlaybackAction
import com.sosauce.chocola.core.domain.player.launchPlaybackAction
import com.sosauce.chocola.feature.bakery.presentation.story.BakeryStoryRoot
import com.sosauce.chocola.feature.library.presentation.favorites.FavoritesScreen
import com.sosauce.chocola.feature.library.presentation.album.AlbumDetailsScreen
import com.sosauce.chocola.feature.library.presentation.album.AlbumDetailsViewModel
import com.sosauce.chocola.feature.library.presentation.album.AlbumsScreen
import com.sosauce.chocola.feature.library.presentation.album.AlbumsViewModel
import com.sosauce.chocola.feature.library.presentation.artist.ArtistDetailsScreen
import com.sosauce.chocola.feature.library.presentation.artist.ArtistDetailsViewModel
import com.sosauce.chocola.feature.library.presentation.artist.ArtistsScreen
import com.sosauce.chocola.feature.library.presentation.artist.ArtistsViewModel
import com.sosauce.chocola.feature.library.presentation.main.MainScreen
import com.sosauce.chocola.feature.library.presentation.main.MainViewModel
import com.sosauce.chocola.feature.online.OnlineDisclaimerDialog
import com.sosauce.chocola.feature.online.OnlineMusicScreen
import com.sosauce.chocola.feature.online.acceptOnlineDisclaimer
import com.sosauce.chocola.feature.online.rememberOnlineDisclaimerAccepted
import com.sosauce.chocola.feature.online.OnlineSearchViewModel
import com.sosauce.chocola.feature.recognition.domain.RecognitionPluginRegistry
import com.sosauce.chocola.feature.recognition.presentation.RecognitionHistoryRoute
import com.sosauce.chocola.feature.recognition.presentation.RecognitionRoute
import com.sosauce.chocola.feature.recognition.presentation.RecognitionViewModel
import com.sosauce.chocola.feature.lyrics.presentation.LyricsEditorScreen
import com.sosauce.chocola.feature.lyrics.presentation.LyricsScreen
import com.sosauce.chocola.feature.metadata.presentation.MetadataActions
import com.sosauce.chocola.feature.metadata.presentation.MetadataEditorScreen
import com.sosauce.chocola.feature.metadata.presentation.MetadataEvents
import com.sosauce.chocola.feature.metadata.presentation.MetadataViewModel
import com.sosauce.chocola.feature.playing.presentation.QueueScreen
import com.sosauce.chocola.feature.playlists.presentation.PlaylistDetailsScreen
import com.sosauce.chocola.feature.playlists.presentation.PlaylistDetailsViewModel
import com.sosauce.chocola.feature.playlists.presentation.PlaylistViewModel
import com.sosauce.chocola.feature.playlists.presentation.PlaylistsScreen
import com.sosauce.chocola.feature.settings.presentation.SettingsScreen
import com.sosauce.chocola.core.domain.online.OnlineLyricsProvider
import com.sosauce.nekobites.helpers.ObserveAsEvents
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

@Composable
fun Nav(
    musicViewModel: MusicViewModel
) {

    val resources = LocalResources.current
    val context = LocalContext.current
    val launchDestination = rememberStartupDestinationBlocking()
    val backStack = rememberNavBackStack(Screen.toScreen(launchDestination))
    val currentScreen by remember {
        derivedStateOf { backStack.lastOrNull() ?: Screen.Main }
    }
    val musicState by musicViewModel.musicState.collectAsStateWithLifecycle()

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
    val liveGlassBackdrop = glassBackdrop.takeUnless { currentScreen is Screen.Settings }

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
                            // Mockup 06: shown once, before anything online can happen.
                            val disclaimerAccepted = rememberOnlineDisclaimerAccepted()
                            val disclaimerScope = rememberCoroutineScope()
                            val disclaimerContext = LocalContext.current
                            val recognitionRegistry = koinInject<RecognitionPluginRegistry>()
                            val recognitionPlugins by recognitionRegistry.plugins.collectAsStateWithLifecycle()
                            val onlineViewModel = koinViewModel<OnlineSearchViewModel>()
                            val onlineState by onlineViewModel.state.collectAsStateWithLifecycle()
                            val onlineLyrics = koinInject<OnlineLyricsProvider>()
                            OnlineMusicScreen(
                                state = onlineState,
                                onlineLyrics = onlineLyrics,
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
                                    backStack.navigate(Screen.Recognition(autoStart = true))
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
                        RecognitionRoute(
                            viewModel = koinViewModel<RecognitionViewModel>(),
                            autoStart = key.autoStart,
                            onNavigateBack = backStack::navigateBack,
                            onOpenHistory = { backStack.navigate(Screen.RecognitionHistory) }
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


