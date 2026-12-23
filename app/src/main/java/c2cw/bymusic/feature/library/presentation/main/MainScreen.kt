@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.library.presentation.main

import c2cw.bymusic.feature.library.presentation.main.drawer.LocalLibraryDrawerPlacement
import c2cw.bymusic.feature.library.presentation.main.drawer.LibraryDrawerPlacement
import androidx.compose.runtime.CompositionLocalProvider
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import c2cw.bymusic.feature.library.presentation.main.components.LibrarySegments
import c2cw.bymusic.feature.library.presentation.main.components.SongIndexRail
import c2cw.bymusic.feature.library.presentation.main.components.rememberSongIndex
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Scaffold
import c2cw.bymusic.feature.library.presentation.main.drawer.SwipeModalDrawer
import c2cw.bymusic.feature.library.presentation.main.drawer.rememberDrawerCommands
import c2cw.bymusic.feature.library.presentation.main.drawer.rememberSwipeDrawerState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.IconButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import c2cw.bymusic.feature.library.presentation.main.components.LibraryListToolbar
import c2cw.bymusic.feature.library.presentation.main.components.LocalSongQualityBadge
import c2cw.bymusic.feature.library.presentation.main.components.LibraryDrawerSheet
import c2cw.bymusic.feature.library.presentation.main.components.LibraryTopBar
import c2cw.bymusic.feature.library.presentation.main.components.SongsHeaderSurface
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.NoResult
import c2cw.bymusic.core.designsystem.components.glassBackdropSource
import c2cw.bymusic.core.designsystem.components.liquidGlass
import c2cw.bymusic.core.designsystem.components.rememberGlassBackdrop
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlaySource
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.CuteSearchbar
import c2cw.bymusic.core.presentation.components.CuteSearchbarDefaults
import c2cw.bymusic.core.presentation.components.TracksSelectedBar
import c2cw.bymusic.core.presentation.components.trackItems
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberGroupByFolders
import c2cw.bymusic.core.presentation.preferences.rememberLibraryBackground
import c2cw.bymusic.core.presentation.preferences.rememberLibraryBackgroundEnabled
import c2cw.bymusic.core.presentation.preferences.rememberLibraryWallpaperOpacity
import c2cw.bymusic.core.presentation.util.barsContentTransform
import c2cw.bymusic.core.presentation.util.selfAlignHorizontally
import c2cw.bymusic.feature.library.presentation.main.components.FolderHeader
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerSheet
import c2cw.bymusic.feature.settings.presentation.LibraryActions
import c2cw.bymusic.feature.settings.presentation.ObserveLibraryScanEvents
import c2cw.bymusic.feature.settings.presentation.SettingsLibraryViewModel
import com.sosauce.nekobites.components.LoadingBox
import com.sosauce.nekobites.components.NoXFound
import com.sosauce.nekobites.components.Spacer
import com.sosauce.sweetselect.SweetSelectState
import com.sosauce.sweetselect.rememberSweetSelectState
import org.koin.androidx.compose.koinViewModel

import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import com.sosauce.chocola.app.App
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import c2cw.bymusic.feature.library.presentation.album.AlbumsScreen
import c2cw.bymusic.feature.library.presentation.album.AlbumsViewModel
import c2cw.bymusic.feature.library.presentation.artist.ArtistsScreen
import c2cw.bymusic.feature.library.presentation.artist.ArtistsViewModel
import c2cw.bymusic.feature.library.presentation.favorites.FavoritesScreen
import c2cw.bymusic.feature.online.OnlineDisclaimerDialog
import c2cw.bymusic.feature.online.OnlineMusicScreen
import c2cw.bymusic.feature.online.OnlineSearchViewModel
import c2cw.bymusic.feature.online.acceptOnlineDisclaimer
import c2cw.bymusic.feature.online.rememberOnlineDisclaimerAccepted
import c2cw.bymusic.feature.playlists.presentation.PlaylistViewModel
import c2cw.bymusic.feature.playlists.presentation.PlaylistsScreen
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginRegistry
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

// https://medium.com/@gregkorossy/hacking-lazylist-in-android-jetpack-compose-38afacb3df67
@Composable
fun SharedTransitionScope.MainScreen(
    state: MainState,
    musicState: MusicState,
    textFieldState: TextFieldState,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit,
    onFolderToggle: (String) -> Unit
) {

    val lazyState = rememberLazyListState()
    val multiSelectState = rememberSweetSelectState<CuteTrack>()
    val activeTrackId = remember(musicState.track) { musicState.track.mediaId }

    val fullPlayerVisible = LocalPlayerSheet.current?.ownsBack == true
    val groupByFolders = state.groupByFolders
    val savedWallpaper by rememberLibraryBackground()
    val wallpaperEnabled by rememberLibraryBackgroundEnabled()
    val wallpaperOpacity by rememberLibraryWallpaperOpacity()
    val wallpaperAlpha = songsWallpaperAlpha(wallpaperOpacity)
    val wallpaper = activeSongsWallpaper(savedWallpaper, wallpaperEnabled, wallpaperAlpha)
    val songsSurface = songsSurfaceColor(MaterialTheme.colorScheme.background, wallpaper)
    var locateTrackId by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val networkAccess = (context.applicationContext as App).networkAccess
    val network by networkAccess.status.collectAsStateWithLifecycle()
    val online = !network.blocked
    val disclaimerAccepted = rememberOnlineDisclaimerAccepted()
    val modeScope = rememberCoroutineScope()
    var confirmOnline by remember { mutableStateOf(false) }
    if (confirmOnline) OnlineDisclaimerDialog(
        onAccept = {
            confirmOnline = false
            modeScope.launch {
                context.acceptOnlineDisclaimer()
                networkAccess.setBlocked(false)
            }
        },
        onDecline = { confirmOnline = false },
    )
    var offlineSection by rememberSaveable { mutableStateOf(LibrarySection.Tracks) }
    val section = if (online) LibrarySection.Online else offlineSection
    var selectionArmed by remember { mutableStateOf(false) }
    val selecting = selectionArmed || multiSelectState.isInSelectionMode
    LaunchedEffect(online) {
        if (online) {
            selectionArmed = false
            multiSelectState.clearSelected()
        }
    }

    // Wait for search clearing and folder expansion to reach the displayed state.
    LaunchedEffect(locateTrackId, state, textFieldState.text.toString()) {
        val id = locateTrackId ?: return@LaunchedEffect
        if (state.isLoading || textFieldState.text.isNotEmpty() || state.searchQuery.isNotEmpty()) {
            return@LaunchedEffect
        }
        var targetIndex = -1
        if (groupByFolders) {
            var index = 0
            for (category in state.categories) {
                index++ // Folder header.
                val trackIndex = category.tracks.indexOfFirst { it.mediaId == id }
                if (trackIndex >= 0) {
                    if (category.isHidden) {
                        onFolderToggle(category.path)
                        return@LaunchedEffect
                    }
                    targetIndex = index + trackIndex
                    break
                }
                if (!category.isHidden) index += category.tracks.size
            }
        } else {
            targetIndex = state.tracks.indexOfFirst { it.mediaId == id }
        }
        if (targetIndex >= 0) lazyState.scrollToItem(targetIndex)
        locateTrackId = null
    }

    var groupByFoldersPreference by rememberGroupByFolders()
    val libraryViewModel = koinViewModel<SettingsLibraryViewModel>()
    ObserveLibraryScanEvents(libraryViewModel.events)

    // Record the page content, never the header itself, to avoid recursive capture.
    val songsHeaderBackdrop = rememberGlassBackdrop()
    val drawerState = rememberSwipeDrawerState()
    val drawerCommands = rememberDrawerCommands(drawerState)
    val drawerPinnedFooterHeights = remember { mutableStateMapOf<LibrarySection, Int>() }
    BackHandler(
        enabled = section == LibrarySection.Tracks && selecting && !drawerState.backEnabled && !fullPlayerVisible
    ) {
        selectionArmed = false
        multiSelectState.clearSelected()
    }
    BackHandler(enabled = !online && section != LibrarySection.Tracks && !drawerState.backEnabled && !fullPlayerVisible) {
        offlineSection = LibrarySection.Tracks
    }
    SwipeModalDrawer(
        drawerState = drawerState,
        paneName = stringResource(R.string.navigation),
        onDismiss = drawerCommands::close,
        pushContent = true,
        pinnedFooterHeightPx = drawerPinnedFooterHeights[section] ?: 0,
        drawerContent = {
            LibraryDrawerSheet(
                onClose = drawerCommands::close,
                selectedSection = section,
                online = online,
                modeBusy = network.busy,
                modeStorageError = network.storageError,
                onSetOnline = { enabled ->
                    if (enabled && !online && disclaimerAccepted != true) confirmOnline = true
                    else networkAccess.setBlocked(!enabled)
                },
                groupByFolders = groupByFolders,
                onGroupByFoldersChange = { groupByFoldersPreference = it },
                onSelectSection = {
                    if (it != LibrarySection.Tracks) {
                        selectionArmed = false
                        multiSelectState.clearSelected()
                    }
                    offlineSection = it
                },
                onScan = { libraryViewModel.handleLibraryAction(LibraryActions.ForceRescan) },
                onNavigate = onNavigate,
            )
        }
    ) { drawerPushModifier ->
        when (section) {
            LibrarySection.Tracks -> {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            SongsHeaderSurface(
                backdrop = songsHeaderBackdrop,
                background = songsSurface,
                modifier = drawerPushModifier,
            ) {
                LibraryTopBar(
                    handleBack = !fullPlayerVisible && !drawerState.backEnabled,
                    textFieldState = textFieldState,
                    onOpenDrawer = drawerCommands::open,
                )
                LibrarySegments(playlists = false) {
                    selectionArmed = false
                    multiSelectState.clearSelected()
                    offlineSection = LibrarySection.Playlists
                }
                LibraryListToolbar(
                    trackCount = state.tracks.size,
                    onShuffle = { onHandlePlayerAction(PlayerActions.PlayFromSource(null, PlaySource.All)) },
                    onQueue = { onNavigate(Screen.Queue) },
                    selecting = selecting,
                    compact = true,
                    onToggleSelection = {
                        if (selecting) {
                            selectionArmed = false
                            multiSelectState.clearSelected()
                        } else {
                            selectionArmed = true
                        }
                    },
                )
            }
        },
        floatingActionButton = {
            if (musicState.isPlayerReady && !selecting && activeTrackId.isNotEmpty()) {
                IconButton(
                    onClick = {
                        textFieldState.edit { replace(0, length, "") }
                        locateTrackId = activeTrackId
                    },
                    // Same frosted glass as the mini player. It samples the page behind it
                    // (songsHeaderBackdrop), never the whole screen, so it can't capture itself.
                    modifier = drawerPushModifier.size(48.dp)
                        .liquidGlass(CircleShape, backdrop = songsHeaderBackdrop),
                ) {
                    Icon(
                        painterResource(R.drawable.locate_track),
                        stringResource(R.string.locate_current_track),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = .72f),
                    )
                }
            }
        },
        bottomBar = {
            AnimatedContent(
                modifier = Modifier.onSizeChanged { drawerPinnedFooterHeights[LibrarySection.Tracks] = it.height },
                targetState = multiSelectState.isInSelectionMode,
                transitionSpec = { barsContentTransform },
            ) { isInSelectionMode ->
                if (isInSelectionMode) {
                    TracksSelectedBar(
                        modifier = Modifier.selfAlignHorizontally(),
                        tracks = state.tracks,
                        multiSelectState = multiSelectState,
                        onHandlePlayerActions = onHandlePlayerAction
                    )
                } else {
                    CuteSearchbar(
                        modifier = Modifier.selfAlignHorizontally(),
                        libraryStyle = true,
                        musicState = musicState,
                        textFieldState = textFieldState,
                        onHandlePlayerActions = onHandlePlayerAction,
                        onNavigate = onNavigate,
                        sortMenu = {
                            CuteSearchbarDefaults.TrackSortPopupContent()
                        }
                    )
                }
            }
        }
    ) { paddingValues ->

        Box(
            drawerPushModifier
                .fillMaxSize()
                .background(songsSurface)
                .glassBackdropSource(songsHeaderBackdrop, baseColor = songsSurface)
        ) {
            if (wallpaper.isNotEmpty()) {
                coil3.compose.AsyncImage(
                    model = wallpaper,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(wallpaperAlpha)
                )
            }
            LoadingBox(isLoading = state.isLoading) {
                LibraryTrackList(
                    state = state,
                    lazyState = lazyState,
                    paddingValues = paddingValues,
                    textFieldState = textFieldState,
                    activeTrackId = activeTrackId,
                    multiSelectState = multiSelectState,
                    onNavigate = onNavigate,
                    onHandlePlayerAction = onHandlePlayerAction,
                    onFolderToggle = onFolderToggle,
                    selectionArmed = selectionArmed,
                    onArmedSelection = { selectionArmed = false },
                )
            }
        }
    }
            }
            else -> {
                val sectionWithDrawer = section
                val placement = LibraryDrawerPlacement(
                    pushed = drawerPushModifier,
                    pinnedFooter = Modifier.onSizeChanged { drawerPinnedFooterHeights[sectionWithDrawer] = it.height },
                )
                CompositionLocalProvider(LocalLibraryDrawerPlacement provides placement) {
                    LibrarySectionContent(
                        section = sectionWithDrawer,
                        mainState = state,
                        musicState = musicState,
                        onNavigate = onNavigate,
                        onHandlePlayerAction = onHandlePlayerAction,
                        onOpenDrawer = drawerCommands::open,
                        onShowTracks = { offlineSection = LibrarySection.Tracks },
                        onDeclineOnline = { networkAccess.setBlocked(true) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedTransitionScope.LibrarySectionContent(
    section: LibrarySection,
    mainState: MainState,
    musicState: MusicState,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit,
    onOpenDrawer: () -> Unit,
    onShowTracks: () -> Unit,
    onDeclineOnline: () -> Unit,
) {
    when (section) {
        LibrarySection.Tracks -> Unit
        LibrarySection.Albums -> {
            val viewModel = koinViewModel<AlbumsViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            AlbumsScreen(
                state = state,
                musicState = musicState,
                textFieldState = viewModel.textFieldState,
                onNavigate = onNavigate,
                onHandlePlayerActions = onHandlePlayerAction,
                onOpenDrawer = onOpenDrawer,
            )
        }
        LibrarySection.Artists -> {
            val viewModel = koinViewModel<ArtistsViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            ArtistsScreen(
                state = state,
                musicState = musicState,
                textFieldState = viewModel.textFieldState,
                onNavigate = onNavigate,
                onHandlePlayerActions = onHandlePlayerAction,
                onOpenDrawer = onOpenDrawer,
            )
        }
        LibrarySection.Playlists -> {
            val viewModel = koinViewModel<PlaylistViewModel>()
            val state by viewModel.state.collectAsStateWithLifecycle()
            PlaylistsScreen(
                onShowTracks = onShowTracks,
                state = state,
                textFieldState = viewModel.textFieldState,
                onHandlePlaylistAction = viewModel::handlePlaylistActions,
                musicState = musicState,
                onNavigate = onNavigate,
                onHandlePlayerAction = onHandlePlayerAction,
                onOpenDrawer = onOpenDrawer,
            )
        }
        LibrarySection.Favorites -> {
            FavoritesScreen(
                state = mainState,
                musicState = musicState,
                onNavigate = onNavigate,
                onNavigateBack = onOpenDrawer,
                onHandlePlayerAction = onHandlePlayerAction,
                onOpenDrawer = onOpenDrawer,
            )
        }
        LibrarySection.Online -> {
            val disclaimerAccepted = rememberOnlineDisclaimerAccepted()
            val disclaimerScope = rememberCoroutineScope()
            val disclaimerContext = LocalContext.current
            val recognitionRegistry = koinInject<RecognitionPluginRegistry>()
            val recognitionPlugins by recognitionRegistry.plugins.collectAsStateWithLifecycle()
            val onlineViewModel = koinViewModel<OnlineSearchViewModel>()
            val onlineState by onlineViewModel.state.collectAsStateWithLifecycle()
            OnlineMusicScreen(
                state = onlineState,
                onNavigateBack = onOpenDrawer,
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
                    onHandlePlayerAction(
                        PlayerActions.PlayFromSource(
                            mediaId = track.mediaId,
                            source = PlaySource.ExplicitTracks(queue)
                        )
                    )
                },
                onKugouAccount = { onNavigate(Screen.Settings(com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen.Kugou)) },
                onManagePlugins = {
                    onNavigate(
                        Screen.Settings(
                            initialScreen = com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen.Plugins
                        )
                    )
                },
                musicState = musicState,
                recognitionPlugins = recognitionPlugins.map { it.info },
                onStartRecognition = { onNavigate(Screen.Recognition(autoStart = false)) },
                onOpenRecognitionHistory = { onNavigate(Screen.RecognitionHistory) },
                onOpenDrawer = onOpenDrawer,
            )
            if (disclaimerAccepted == false) {
                OnlineDisclaimerDialog(
                    onAccept = { disclaimerScope.launch { disclaimerContext.acceptOnlineDisclaimer() } },
                    onDecline = onDeclineOnline,
                )
            }
        }
    }
}

@Composable
private fun LibraryTrackList(
    state: MainState,
    lazyState: LazyListState,
    paddingValues: PaddingValues,
    textFieldState: TextFieldState,
    activeTrackId: String,
    multiSelectState: SweetSelectState<CuteTrack>,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit,
    onFolderToggle: (String) -> Unit,
    selectionArmed: Boolean,
    onArmedSelection: () -> Unit,
) {
    val groupByFolders = state.groupByFolders
    val index = rememberSongIndex(state.tracks, groupByFolders)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(end = if (index.isEmpty()) 0.dp else 24.dp),
            state = lazyState,
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 72.dp
            )
        ) {
            if (state.tracks.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    if (textFieldState.text.isEmpty()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            NoXFound(
                                headlineText = R.string.no_music_title,
                                bodyText = R.string.no_music_desc,
                                icon = R.drawable.music_note
                            )
                            Spacer(15.dp)
                            Text(
                                text = stringResource(R.string.no_music_tip),
                                style = MaterialTheme.typography.bodySmallEmphasized.copy(
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    } else {
                        NoResult()
                    }
                }
            }
            if (groupByFolders) {
                state.categories.fastForEach { category ->
                    item(key = category.path, contentType = "folder") {
                        FolderHeader(
                            category = category,
                            isHidden = category.isHidden,
                            onToggleVisibility = { onFolderToggle(category.path) },
                            onHandlePlayerAction = onHandlePlayerAction
                        )
                    }
                    if (!category.isHidden) {
                        trackItems(
                            tracks = category.tracks,
                            multiSelectState = multiSelectState,
                            activeTrackId = activeTrackId,
                            source = PlaySource.ExplicitTracks(category.tracks),
                            onNavigate = onNavigate,
                            onHandlePlayerAction = onHandlePlayerAction,
                            selectionArmed = selectionArmed,
                            onArmedSelection = onArmedSelection,
                            songsBadge = { LocalSongQualityBadge(it) },
                        )
                    }
                }
            } else {
                trackItems(
                    tracks = state.tracks,
                    multiSelectState = multiSelectState,
                    activeTrackId = activeTrackId,
                    source = PlaySource.All,
                    onNavigate = onNavigate,
                    onHandlePlayerAction = onHandlePlayerAction,
                    selectionArmed = selectionArmed,
                    onArmedSelection = onArmedSelection,
                    songsBadge = { LocalSongQualityBadge(it) },
                )
            }
        }
        if (index.isNotEmpty()) {
            SongIndexRail(
                index = index,
                modifier = Modifier.align(Alignment.CenterEnd).padding(
                    top = paddingValues.calculateTopPadding(),
                    bottom = paddingValues.calculateBottomPadding() + 64.dp,
                ),
                onJump = { lazyState.requestScrollToItem(it) },
            )
        }
    }
}
