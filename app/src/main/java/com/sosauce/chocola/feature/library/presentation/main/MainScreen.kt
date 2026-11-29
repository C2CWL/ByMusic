@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.chocola.feature.library.presentation.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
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
import androidx.compose.material3.ModalNavigationDrawer
import top.yukonga.miuix.kmp.basic.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.sosauce.chocola.core.designsystem.components.LocalGlassBackdrop
import com.sosauce.chocola.core.designsystem.components.glassBackdropSource
import com.sosauce.chocola.core.designsystem.components.FreezeGlassWhileScrolling
import com.sosauce.chocola.core.designsystem.components.rememberGlassBackdrop
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Icon
import com.sosauce.chocola.feature.library.presentation.main.components.LibraryListToolbar
import com.sosauce.chocola.feature.library.presentation.main.components.LibraryDrawerSheet
import com.sosauce.chocola.feature.library.presentation.main.components.LibraryTopBar
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.components.NoResult
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlaySource
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.components.CuteSearchbar
import com.sosauce.chocola.core.presentation.components.CuteSearchbarDefaults
import com.sosauce.chocola.core.presentation.components.TracksSelectedBar
import com.sosauce.chocola.core.presentation.components.trackItems
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberGroupByFolders
import com.sosauce.chocola.core.presentation.util.barsContentTransform
import com.sosauce.chocola.core.presentation.util.selfAlignHorizontally
import com.sosauce.chocola.feature.library.presentation.main.components.FolderHeader
import com.sosauce.chocola.feature.playing.presentation.expand.LocalPlayerSheet
import com.sosauce.chocola.feature.settings.presentation.LibraryActions
import com.sosauce.chocola.feature.settings.presentation.ObserveLibraryScanEvents
import com.sosauce.chocola.feature.settings.presentation.SettingsLibraryViewModel
import com.sosauce.nekobites.components.LoadingBox
import com.sosauce.nekobites.components.NoXFound
import com.sosauce.nekobites.components.Spacer
import com.sosauce.sweetselect.SweetSelectState
import com.sosauce.sweetselect.rememberSweetSelectState
import org.koin.androidx.compose.koinViewModel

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
    val background by com.sosauce.chocola.core.presentation.preferences.rememberLibraryBackground()
    var locateTrackId by remember { mutableStateOf<String?>(null) }

    // Wait for search clearing and folder expansion to reach the displayed state.
    LaunchedEffect(locateTrackId, state, textFieldState.text.toString()) {
        val id = locateTrackId ?: return@LaunchedEffect
        if (state.isLoading || textFieldState.text.isNotEmpty() || state.searchQuery.isNotEmpty()) {
            return@LaunchedEffect
        }
        val favoriteIndex = state.tracks.indexOfFirst { it.mediaId == id }
        if (favoriteIndex >= 0) {
            lazyState.scrollToItem(favoriteIndex)
            locateTrackId = null
        } else {
            var index = 1
            var targetIndex = -1
            if (groupByFolders) {
                for (category in state.categories) {
                    index++
                    val trackIndex = category.tracks.indexOfFirst { it.mediaId == id }
                    if (trackIndex >= 0 && category.isHidden) {
                        onFolderToggle(category.path)
                        return@LaunchedEffect
                    }
                    if (!category.isHidden) {
                        if (trackIndex >= 0) targetIndex = index + trackIndex
                        index += category.tracks.size
                    }
                }
            } else {
                val trackIndex = state.tracks.indexOfFirst { it.mediaId == id }
                if (trackIndex >= 0) targetIndex = index + trackIndex
            }
            if (targetIndex >= 0) {
                lazyState.scrollToItem(targetIndex)
            }
            locateTrackId = null
        }
    }

    var groupByFoldersPreference by rememberGroupByFolders()
    val libraryViewModel = koinViewModel<SettingsLibraryViewModel>()
    ObserveLibraryScanEvents(libraryViewModel.events)

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            LibraryDrawerSheet(
                drawerState = drawerState,
                groupByFolders = groupByFolders,
                onGroupByFoldersChange = { groupByFoldersPreference = it },
                onScan = { libraryViewModel.handleLibraryAction(LibraryActions.ForceRescan) },
                onNavigate = onNavigate,
            )
        }
    ) {
    // Liquid-glass mini player samples this screen's list (bottom bar is not recorded).
    val glassBackdrop = rememberGlassBackdrop()
    FreezeGlassWhileScrolling(glassBackdrop) { lazyState.isScrollInProgress }
    CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            LibraryTopBar(
                handleBack = !fullPlayerVisible,
                textFieldState = textFieldState,
                onOpenDrawer = { drawerScope.launch { drawerState.open() } }
            )
        },
        floatingActionButton = {
            if (musicState.isPlayerReady && !multiSelectState.isInSelectionMode && activeTrackId.isNotEmpty()) {
                SmallFloatingActionButton(onClick = {
                    textFieldState.edit { replace(0, length, "") }
                    locateTrackId = activeTrackId
                }, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Icon(painterResource(R.drawable.locate_track), stringResource(R.string.locate_current_track))
                }
            }
        },
        bottomBar = {
            AnimatedContent(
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
            Modifier
                .fillMaxSize()
                .glassBackdropSource(glassBackdrop, baseColor = MaterialTheme.colorScheme.background)
        ) {
            if (background.startsWith("content://")) {
                coil3.compose.AsyncImage(
                    model = background,
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f)))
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
                )
            }
        }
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
) {
    val groupByFolders = state.groupByFolders
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = lazyState,
        contentPadding = PaddingValues(
            top = paddingValues.calculateTopPadding(),
            bottom = paddingValues.calculateBottomPadding() + 72.dp
        )
    ) {
        item(key = "toolbar", contentType = "toolbar") {
            LibraryListToolbar(
                trackCount = state.tracks.size,
                onShuffle = { onHandlePlayerAction(PlayerActions.PlayFromSource(null, PlaySource.All)) },
                onQueue = { onNavigate(Screen.Queue) }
            )
        }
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
                        onHandlePlayerAction = onHandlePlayerAction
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
                onHandlePlayerAction = onHandlePlayerAction
            )
        }
    }
}
