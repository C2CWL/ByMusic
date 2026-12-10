package com.sosauce.chocola.app

import android.os.Bundle
import c2cw.bymusic.feature.kugou.data.KugouAccount
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import c2cw.bymusic.app.navigation.Nav
import c2cw.bymusic.core.data.library.FoldersClassifier
import com.sosauce.chocola.core.data.local.PlaylistCleanup
import c2cw.bymusic.core.designsystem.components.SelectOverlayHost
import c2cw.bymusic.core.designsystem.components.rememberSelectOverlayState
import c2cw.bymusic.core.designsystem.theme.ChocolaTheme
import c2cw.bymusic.core.presentation.player.MusicViewModel
import c2cw.bymusic.core.presentation.util.hasMusicPermission
import c2cw.bymusic.feature.setup.presentation.SetupScreen
import c2cw.bymusic.feature.splash.BrandSplashHandoff
import c2cw.bymusic.feature.splash.SplashIconBounds
import c2cw.bymusic.feature.splash.presentation.BrandSplashHost
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.compose.koinViewModel

class MainActivity : ComponentActivity() {

    private val kugouAccount by inject<KugouAccount>()
    private val playlistCleanup by inject<PlaylistCleanup>()
    private val foldersClassifier by inject<FoldersClassifier>()

    @Volatile
    private var keepSystemSplash = true

    private val splashHandoff = BrandSplashHandoff()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { keepSystemSplash }
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            // Recreated activity: there is no system splash to wait for.
            splashHandoff.released = true
        }
        enableEdgeToEdge()

        val launchIcon = currentLauncherIcon(this)
        setContent {
            val musicViewModel = koinViewModel<MusicViewModel>()

            ChocolaTheme(
                artImageBitmap = musicViewModel.artworkImageBitmap
            ) {

                var canProceedToApp by remember { mutableStateOf(hasMusicPermission()) }

                BrandSplashHost(
                    hasMusicPermission = canProceedToApp,
                    handoff = splashHandoff,
                    launcherIconRes = launchIcon.image,
                    onLeaveSystemSplash = { keepSystemSplash = false }
                ) { launchDestination ->
                    if (canProceedToApp) {

                        val lifecycleOwner = LocalLifecycleOwner.current

                        // don't run cleanup jobs in setup
                        LaunchedEffect(Unit) {
                            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                                launch { playlistCleanup.startCleanup() }
                                launch { foldersClassifier.start() }
                                launch { kugouAccount.runForeground() }
                                launch {
                                    // recheck has permissions when app comes back to foreground
                                    canProceedToApp = hasMusicPermission()
                                }
                            }
                        }

                        SelectOverlayHost(state = rememberSelectOverlayState()) {
                            Nav(
                                musicViewModel = musicViewModel,
                                launchDestination = launchDestination,
                            )
                        }
                    } else {
                        SetupScreen { canProceedToApp = true }
                    }
                }
            }
        }

        // Remove the black system frame directly to reveal the chosen icon underneath.
        // Registered after setContent, as the compat splash (API < 31) needs the content view.
        splash.setOnExitAnimationListener { provider -> handOffSystemSplash(provider) }
    }

    /**
     * Reuse the system's icon placement when available. Let Compose draw the
     * selected icon before removing the system frame and starting the transition.
     */
    private fun handOffSystemSplash(provider: SplashScreenViewProvider) {
        val iconView = runCatching { provider.iconView }.getOrNull()
        if (iconView != null && iconView.isAttachedToWindow && iconView.width > 0 && iconView.height > 0) {
            val location = IntArray(2)
            iconView.getLocationInWindow(location)
            splashHandoff.iconBounds = SplashIconBounds(
                left = location[0].toFloat(),
                top = location[1].toFloat(),
                width = iconView.width.toFloat(),
                height = iconView.height.toFloat()
            )
        }
        val splashView = provider.view
        splashView.postOnAnimation {
            splashView.postOnAnimation {
                runCatching { provider.remove() }
                splashHandoff.released = true
            }
        }
    }
}