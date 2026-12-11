package c2cw.bymusic.feature.library.presentation.favorites

import c2cw.bymusic.feature.library.presentation.main.drawer.LocalLibraryDrawerPlacement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.online.OnlineFavorites
import c2cw.bymusic.core.presentation.preferences.rememberOnlineFavorites
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.presentation.components.MiniPlayerBarHost
import c2cw.bymusic.core.domain.player.PlaySource
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.trackItems
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.feature.library.presentation.main.MainState
import c2cw.bymusic.feature.library.presentation.main.components.LibraryListToolbar
import com.sosauce.sweetselect.rememberSweetSelectState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: MainState,
    musicState: MusicState,
    onNavigate: (Screen) -> Unit,
    onNavigateBack: () -> Unit,
    onHandlePlayerAction: (PlayerActions) -> Unit,
    onOpenDrawer: (() -> Unit)? = null,
) {
    val lazyState = rememberLazyListState()
    val multiSelectState = rememberSweetSelectState<CuteTrack>()
    val onlineFavoriteValues = rememberOnlineFavorites().value
    val onlineTracks = remember(onlineFavoriteValues) { OnlineFavorites.tracks(onlineFavoriteValues) }
    val allFavoriteTracks = state.favoriteTracks + onlineTracks

    val drawer = LocalLibraryDrawerPlacement.current
    Scaffold(
        bottomBar = { Box(drawer.pinnedFooter) { MiniPlayerBarHost(musicState = musicState) } },
        topBar = {
            TopAppBar(
                modifier = drawer.pushed,
                title = { Text(stringResource(R.string.favorite)) },
                navigationIcon = {
                    val openDrawer = onOpenDrawer
                    IconButton(onClick = if (openDrawer != null) openDrawer else onNavigateBack) {
                        Icon(
                            painter = painterResource(if (openDrawer != null) R.drawable.menu else R.drawable.back),
                            contentDescription = null,
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            state = lazyState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 72.dp
            ),
            modifier = drawer.pushed.fillMaxSize()
        ) {
            item(key = "toolbar", contentType = "toolbar") {
                LibraryListToolbar(
                    trackCount = allFavoriteTracks.size,
                    onShuffle = {
                        onHandlePlayerAction(
                            PlayerActions.PlayFromSource(
                                mediaId = null,
                                source = PlaySource.ExplicitTracks(allFavoriteTracks)
                            )
                        )
                    },
                    onQueue = { onNavigate(Screen.Queue) }
                )
            }
            if (state.favoriteTracks.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(stringResource(R.string.no_fav_tracks))
                    }
                }
            } else {
                trackItems(
                    tracks = state.favoriteTracks,
                    multiSelectState = multiSelectState,
                    activeTrackId = "",
                    source = PlaySource.ExplicitTracks(state.favoriteTracks),
                    showAddToQueueButton = true,
                    onNavigate = onNavigate,
                    onHandlePlayerAction = onHandlePlayerAction
                )
            }
            item(key = "online_favorites_header", contentType = "header") {
                Text(
                    text = stringResource(R.string.online_favorites_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            if (onlineTracks.isEmpty()) {
                item(key = "online_favorites_empty", contentType = "empty") {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.online_favorites_empty))
                    }
                }
            } else {
                trackItems(
                    tracks = onlineTracks,
                    multiSelectState = multiSelectState,
                    activeTrackId = "",
                    source = PlaySource.ExplicitTracks(allFavoriteTracks),
                    showAddToQueueButton = true,
                    onNavigate = onNavigate,
                    onHandlePlayerAction = onHandlePlayerAction
                )
            }
        }
    }
}
