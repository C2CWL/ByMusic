@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import io.github.suqi8.coui.kmp.basic.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.RetainedEffect
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.NavigationBackHandler
import c2cw.bymusic.R
import c2cw.bymusic.app.navigation.navigate
import c2cw.bymusic.app.navigation.navigateBack
import c2cw.bymusic.core.presentation.components.MiniPlayerBarHost
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.util.selfAlignHorizontally
import c2cw.bymusic.feature.bakery.presentation.BakeryRoot
import c2cw.bymusic.feature.playing.presentation.aod.AlwaysOnDisplay
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerSheet
import c2cw.bymusic.feature.plugins.presentation.PluginsRoute
import c2cw.bymusic.feature.plugins.presentation.PluginsViewModel
import com.sosauce.chocola.feature.settings.presentation.components.SettingsScreen
import c2cw.bymusic.feature.settings.presentation.nowplayingbuttons.NowPlayingButtonsRoot
import com.sosauce.nekobites.animations.AnimatedFab
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSubpage
import com.sosauce.nekobites.components.settings.ScrollPage
import com.sosauce.nekobites.helpers.ObserveAsEvents
import kotlinx.coroutines.flow.Flow
import org.koin.androidx.compose.koinViewModel

@Composable
fun SettingsScreen(
    initialScreen: SettingsScreen?,
    onNavigateUp: () -> Unit,
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val backstack = rememberNavBackStack(initialScreen ?: SettingsScreen.Settings)
    var showBackButton by retain { mutableStateOf(true) }

    val playerSheet = LocalPlayerSheet.current
    val goBack: () -> Unit = goBack@{
        // Ownership can change between registering a Back handler and receiving its callback.
        if (playerSheet?.ownsBack == true) return@goBack
        if (backstack.size == 1) onNavigateUp() else backstack.navigateBack()
    }


    Scaffold(
        bottomBar = {
            Box {
                MiniPlayerBarHost(musicState = musicState, modifier = Modifier.align(Alignment.BottomCenter))
                AnimatedVisibility(
                    visible = showBackButton,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it }
                ) {
                    AnimatedFab(
                        onClick = goBack,
                        modifier = Modifier
                            .padding(start = 15.dp)
                            .navigationBarsPadding()
                            .selfAlignHorizontally(Alignment.Start),
                        icon = R.drawable.back,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }
        }
    ) { paddingValues ->
        val entries = rememberDecoratedNavEntries(
            backStack = backstack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<SettingsScreen.Settings> {
                    SettingsHome(
                        backstack = backstack,
                        contentPadding = paddingValues
                    )
                }

                entry<SettingsScreen.LookAndFeel> {
                    SettingsSubpage(stringResource(R.string.appearance), paddingValues) {
                        SettingsLookAndFeel(
                            onNavigateToNowPlayingButtons = {
                                backstack.navigate(SettingsScreen.NowPlayingButtons)
                            }
                        )
                    }
                }

                entry<SettingsScreen.Navigation> {
                    SettingsSubpage(stringResource(R.string.navigation), paddingValues) {
                        SettingsNavigation()
                    }
                }

                entry<SettingsScreen.NowPlaying> {
                    SettingsSubpage(stringResource(R.string.now_playing), paddingValues) {
                        SettingsNowPlaying()
                    }
                }

                entry<SettingsScreen.NowPlayingButtons> {
                    NowPlayingButtonsRoot(contentPadding = paddingValues)
                }

                entry<SettingsScreen.Lyrics> {
                    SettingsSubpage(stringResource(R.string.lyrics), paddingValues) {
                        SettingsLyrics()
                    }
                }

                entry<SettingsScreen.Playback> {
                    val viewModel = koinViewModel<PlaybackSettingsViewModel>()
                    val state by viewModel.state.collectAsStateWithLifecycle()

                    SettingsSubpage(stringResource(R.string.playback_controls), paddingValues) {
                        SettingsPlayback(
                            state = state,
                            onHandlePlaybackSettingsActions = viewModel::handlePlaybackSettingsActions
                        )
                    }
                }

                entry<SettingsScreen.AlwaysOnDisplay> {
                    var showAod by retain { mutableStateOf(false) }

                    RetainedEffect(showAod) {
                        showBackButton = !showAod
                        onRetire { showBackButton = true }
                    }

                    if (showAod) {
                        AlwaysOnDisplay(
                            title = musicState.track.title,
                            artist = musicState.track.artist,
                            showPause = musicState.showPauseButton,
                            onHandlePlayerActions = onHandlePlayerActions,
                            onExitAod = { showAod = false }
                        )
                    } else {
                        ScrollPage(paddingValues) {
                            AodSettings(onToggleAod = { toggle -> showAod = toggle })
                        }
                    }
                }

                entry<SettingsScreen.Backup> {
                    val viewModel = koinViewModel<BackupViewModel>()
                    val state by viewModel.state.collectAsStateWithLifecycle()

                    ObserveAsEvents(viewModel.events) { event ->
                        val text = when (event) {
                            is BackupEvents.Success -> resources.getString(R.string.success)
                            is BackupEvents.Error -> event.message
                                ?: resources.getString(R.string.generic_error)
                        }
                        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                    }

                    if (state.isImporting) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.importing_in_progress),
                                    style = MaterialTheme.typography.bodyLargeEmphasized
                                )
                                LinearProgressIndicator(modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    } else {
                        SettingsSubpage(stringResource(R.string.backup_and_restore), paddingValues) {
                            SettingsBackup(onBackupAction = viewModel::onAction)
                        }
                    }
                }

                entry<SettingsScreen.Bakery> {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(paddingValues)
                    ) {
                        BakeryRoot(
                            onNavigateUp = goBack,
                            onNavigate = onNavigate
                        )
                    }
                }

                entry<SettingsScreen.Library> {
                    val viewModel = koinViewModel<SettingsLibraryViewModel>()
                    val state by viewModel.state.collectAsStateWithLifecycle()

                    ObserveLibraryScanEvents(viewModel.events)

                    SettingsLibrary(
                        state = state,
                        onHandlePlayerActions = onHandlePlayerActions,
                        onHandleLibraryActions = viewModel::handleLibraryAction,
                        contentPaddingValues = paddingValues
                    )
                }

                entry<SettingsScreen.Diagnostics> {
                    SettingsSubpage(stringResource(R.string.diag_logs), paddingValues) {
                        SettingsDiagnostics()
                    }
                }

                entry<SettingsScreen.Plugins> {
                    PluginsRoute(
                        viewModel = koinViewModel<PluginsViewModel>(),
                        contentPadding = paddingValues
                    )
                }
            }
        )
        // Render the same stateful back stack throughout the player transition. Only its
        // predictive Back registration is paused while the overlay owns that gesture.
        val sceneState = rememberSceneState(
            entries = entries,
            sceneStrategies = listOf(SinglePaneSceneStrategy()),
            onBack = goBack,
        )
        val eventState = rememberNavigationEventState(sceneState)
        NavigationBackHandler(
            state = eventState,
            isBackEnabled = playerSheet?.ownsBack != true &&
                sceneState.currentScene.previousEntries.isNotEmpty(),
            onBackCompleted = goBack,
        )
        NavDisplay(
            sceneState = sceneState,
            navigationEventState = eventState,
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
        )
    }
}

@Composable
internal fun ObserveLibraryScanEvents(events: Flow<LibraryEvents>) {
    val context = LocalContext.current
    ObserveAsEvents(events) { event ->
        val message = when (event) {
            LibraryEvents.RescanSuccessful -> context.getString(R.string.success)
            is LibraryEvents.RescanError -> event.errorMessage
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
