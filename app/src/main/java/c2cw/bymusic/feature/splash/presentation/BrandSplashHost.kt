package c2cw.bymusic.feature.splash.presentation

import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import c2cw.bymusic.core.data.datastore.UserPreferences
import c2cw.bymusic.core.designsystem.theme.SystemUiController
import c2cw.bymusic.core.designsystem.theme.isEffectiveDark
import c2cw.bymusic.core.designsystem.theme.shouldApplyOledBlack
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.feature.splash.BrandSplashGate
import c2cw.bymusic.feature.splash.BrandSplashHandoff
import c2cw.bymusic.feature.splash.BrandSplashLaunchSettings
import c2cw.bymusic.feature.splash.BrandSplashMotion
import c2cw.bymusic.feature.splash.BrandSplashPace
import c2cw.bymusic.feature.splash.BrandSplashPhase
import c2cw.bymusic.feature.splash.BrandSplashSession
import c2cw.bymusic.feature.splash.BrandSplashStyle
import com.sosauce.chocola.core.presentation.navigation.Screen
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun BrandSplashHost(
    hasMusicPermission: Boolean,
    handoff: BrandSplashHandoff,
    @DrawableRes launcherIconRes: Int,
    onLeaveSystemSplash: () -> Unit,
    content: @Composable (launchDestination: String) -> Unit,
) {
    val context = LocalContext.current
    val animate = BrandSplashMotion.shouldAnimate(rememberAnimatorDurationScale())
    var settings by remember { mutableStateOf<BrandSplashLaunchSettings?>(null) }
    var finished by remember { mutableStateOf(BrandSplashSession.completed) }
    val eligible = BrandSplashGate.decideInitial(
        hasMusicPermission = hasMusicPermission,
        sessionAlreadyCompleted = finished,
        initReady = false,
    ).phase == BrandSplashPhase.Visible
    val active = settings
    val timing = active?.pace?.timing(active.customMs)?.takeIf { animate && eligible }
    val grow = remember { Animatable(0f) }
    val chrome = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }
    var contentEnabled by remember { mutableStateOf(false) }
    var contentLaidOut by remember { mutableStateOf(false) }
    var splashLaidOut by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        // Read appearance and routing together, off the first composition's
        // critical path. Never show the default artwork before a saved Off.
        settings = try {
            withTimeoutOrNull(BrandSplashMotion.HANDOFF_FALLBACK_MS) {
                UserPreferences(context).readBrandSplashLaunchSettings()
            }
        } catch (_: IOException) {
            null
        } ?: BrandSplashLaunchSettings(
            style = BrandSplashStyle.Classic,
            pace = BrandSplashPace.Off,
            customMs = BrandSplashPace.DEFAULT_MS,
            destination = Screen.Main.toString(),
        )
    }

    LaunchedEffect(eligible, active, timing) {
        if (!eligible || active == null) return@LaunchedEffect
        if (timing == null) {
            BrandSplashSession.markCompleted()
            finished = true
            return@LaunchedEffect
        }

        withTimeoutOrNull(BrandSplashMotion.HANDOFF_FALLBACK_MS) {
            snapshotFlow { handoff.released && splashLaidOut }.first { it }
        }
        grow.animateTo(1f, tween(timing.revealMs, easing = FastOutSlowInEasing))
        chrome.animateTo(1f, tween(timing.wordmarkMs, easing = FastOutSlowInEasing))

        // Give the design a fully visible frame before running the heavier
        // first composition below it. Fade only after that content has laid out.
        withFrameNanos { }
        contentEnabled = true
        delay(timing.holdMs.toLong())
        snapshotFlow { contentLaidOut }.first { it }
        withFrameNanos { }
        overlayAlpha.animateTo(0f, tween(timing.exitMs, easing = LinearEasing))
        BrandSplashSession.markCompleted()
        finished = true
    }

    val showOverlay = timing != null
    val composeContent = !hasMusicPermission || (active != null && (!showOverlay || contentEnabled))
    LaunchedEffect(showOverlay, splashLaidOut, contentLaidOut) {
        if (if (showOverlay) splashLaidOut else contentLaidOut) onLeaveSystemSplash()
    }
    RestoreSystemBarsAfterSplash(showOverlay = showOverlay)

    // Keep the same content composition beneath the overlay, and on exit.
    Box(Modifier.fillMaxSize()) {
        if (composeContent) {
            Box(Modifier.fillMaxSize().onGloballyPositioned { contentLaidOut = true }) {
                content(active?.destination ?: Screen.Main.toString())
            }
        }
        if (showOverlay && active != null) {
            BrandSplashScreen(
                modifier = Modifier
                    .onGloballyPositioned { splashLaidOut = true }
                    .graphicsLayer { alpha = overlayAlpha.value }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
                grow = { grow.value },
                chrome = { chrome.value },
                style = active.style,
                ringActive = contentEnabled,
                systemIcon = handoff.iconBounds,
                launcherIconRes = launcherIconRes,
            )
        }
    }
}

@Composable
private fun RestoreSystemBarsAfterSplash(showOverlay: Boolean) {
    val activity = LocalActivity.current
    val theme by rememberAppTheme()
    val oled by rememberOledBlack()
    val systemDark = isSystemInDarkTheme()
    val isDark = isEffectiveDark(theme, systemDark)
    val applyOled = shouldApplyOledBlack(theme, oled, systemDark)
    LaunchedEffect(showOverlay, isDark, applyOled, activity) {
        if (showOverlay) return@LaunchedEffect
        val window = activity?.window ?: return@LaunchedEffect
        SystemUiController.setSystemBarsColors(window, isLight = !isDark)
        window.decorView.setBackgroundColor(
            if (applyOled) android.graphics.Color.BLACK else android.graphics.Color.TRANSPARENT
        )
    }
}
