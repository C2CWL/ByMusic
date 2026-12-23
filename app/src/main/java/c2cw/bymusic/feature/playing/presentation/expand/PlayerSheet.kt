@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.expand

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalDragOrCancellation
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Precision
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.liquidGlass
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.MiniPlayerCard
import c2cw.bymusic.core.presentation.components.MiniPlayerDefaults
import c2cw.bymusic.core.presentation.components.MiniPlayerFace
import c2cw.bymusic.core.presentation.components.drawMusicPosition
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.preferences.rememberArtworkShape
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackCoverRotation
import c2cw.bymusic.core.presentation.preferences.rememberNowPlayingShapeMorph
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackSwipeMode
import c2cw.bymusic.core.presentation.preferences.rememberIsLandscape
import c2cw.bymusic.core.designsystem.ArtworkShape
import c2cw.bymusic.core.designsystem.PlaybackPageStyle
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackPageStyle
import c2cw.bymusic.feature.lyrics.presentation.LyricsPage
import c2cw.bymusic.feature.playing.presentation.NowPlaying
import c2cw.bymusic.feature.playing.presentation.VinylLayout
import c2cw.bymusic.feature.playing.presentation.components.LocalArtworkSlot
import c2cw.bymusic.feature.playing.presentation.components.LocalOpenVinylLyrics
import c2cw.bymusic.feature.playing.presentation.components.LocalPlaybackPageOverride
import c2cw.bymusic.feature.playing.presentation.components.LocalTurntableMotionPaused
import c2cw.bymusic.feature.playing.presentation.components.LocalTurntableShared
import c2cw.bymusic.feature.playing.presentation.components.PortraitVinylColors
import c2cw.bymusic.feature.playing.presentation.components.TURNTABLE_COLOR_CHANGE_MS
import c2cw.bymusic.feature.playing.presentation.components.TURNTABLE_COVER_SWAP_MS
import c2cw.bymusic.feature.playing.presentation.components.TurntableColors
import c2cw.bymusic.feature.playing.presentation.components.TurntableDisc
import c2cw.bymusic.feature.playing.presentation.components.TurntableSharedState
import c2cw.bymusic.feature.playing.presentation.components.containsCoverPoint
import c2cw.bymusic.feature.playing.presentation.components.playerTurntableThemeState
import c2cw.bymusic.feature.playing.presentation.components.containedCoverRotationScale
import c2cw.bymusic.feature.playing.presentation.components.playbackCoverDecodeSidePx
import c2cw.bymusic.feature.playing.presentation.components.playbackCoverMemoryKey
import c2cw.bymusic.feature.playing.presentation.components.rememberEmbeddedPlaybackCover
import c2cw.bymusic.feature.playing.presentation.components.rememberPlaybackArtworkShape
import c2cw.bymusic.feature.playing.presentation.components.revealPlaybackArtworkShape
import c2cw.bymusic.feature.playing.presentation.components.visiblePlaybackArtworkShape
import c2cw.bymusic.feature.playing.presentation.components.portraitLabelColor
import c2cw.bymusic.feature.playing.presentation.components.portraitLabelIcon
import c2cw.bymusic.feature.playing.presentation.components.portraitVinylBackdrop
import c2cw.bymusic.feature.playing.presentation.components.portraitVinylCoverSelection
import c2cw.bymusic.feature.playing.presentation.components.rememberPlayerArtworkSeed
import c2cw.bymusic.feature.playing.presentation.components.rememberPortraitVinylAccent
import c2cw.bymusic.feature.playing.presentation.components.turntableBackdrop
import c2cw.bymusic.feature.playing.presentation.expand.PlayerExpandMath.DockSwipe
import c2cw.bymusic.feature.playing.presentation.expand.PlayerExpandMath.smoothstep
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
internal fun PlayerSheet(
    state: PlayerSheetState,
    route: Any,
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit
) {
    val entry = state.dockEntry(route)
    val dock = state.dock(entry)
    val (pageStyle) = rememberPlaybackPageStyle()
    val vinyl = pageStyle == PlaybackPageStyle.VINYL
    val immersive = pageStyle == PlaybackPageStyle.IMMERSIVE
    val artworkShape by rememberArtworkShape()
    val morphEnabled by rememberNowPlayingShapeMorph()
    val coverPage = pageStyle == PlaybackPageStyle.COVER
    val shapeMorph = morphEnabled && !coverPage
    val rotateCover by rememberPlaybackCoverRotation()
    val (swipeMode) = rememberPlaybackSwipeMode()
    val landscape = rememberIsLandscape()
    val portraitVinyl = vinyl && !landscape
    val coverSelection = if (portraitVinyl) portraitVinylCoverSelection(artworkShape) else artworkShape
    val selectedMask = if (coverPage) RoundedCornerShape(14.dp) else rememberPlaybackArtworkShape(
        coverSelection, shapeMorph, musicState.isPlaying, systemAnimationsDisabled(), portraitVinyl = portraitVinyl,
    )
    val coverMask = remember(selectedMask, portraitVinyl) {
        visiblePlaybackArtworkShape(selectedMask, if (portraitVinyl) CircleShape else RoundedCornerShape(12.dp))
    }
    val artworkSeed = rememberPlayerArtworkSeed(musicState.track.artUri.takeIf { musicState.isPlayerReady })
    val turntableTheme = if (vinyl && landscape) playerTurntableThemeState(artworkSeed) else null
    val reflected = if (portraitVinyl) rememberPortraitVinylAccent(artworkSeed) else null
    val turntable = remember { TurntableSharedState() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    var root by remember { mutableStateOf<SheetRect?>(null) }
    var fullArtInWindow by remember { mutableStateOf<SheetRect?>(null) }
    var savedRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var waitingToRestore by remember { mutableStateOf(savedRoute != null) }
    var hadReadyPlayer by remember { mutableStateOf(false) }
    val miniFocus = remember { FocusRequester() }
    val fullFocus = remember { FocusRequester() }
    var transferFocus by remember { mutableStateOf(false) }
    val activityWindow = LocalActivity.current?.window
    val routeIdentity = route.toString()

    val window = root
    val viewport = window?.offset(-window.left, -window.top)
    val dockRect = if (dock != null && window != null) dock.bounds.offset(-window.left, -window.top) else null
    val measuredArt = if (window != null) fullArtInWindow?.offset(-window.left, -window.top) else null
    // Preserve an in-bounds layout slot while letting the portrait record bleed off the edge.
    val fullArt = measuredArt?.let {
        if (portraitVinyl) it.offset(VinylLayout.portraitDiscOffset(it.width, rtl), 0f) else it
    }
    val ready = musicState.isPlayerReady && dockRect != null && measuredArt != null && viewport != null &&
        measuredArt.left >= 0f && measuredArt.top >= 0f &&
        measuredArt.right <= viewport.right + 1f && measuredArt.bottom <= viewport.bottom + 1f

    val hostedEntry = entry.takeIf { dock != null && musicState.isPlayerReady }
    KeepPlaybackScreenOn(isFullPlayer = hostedEntry != null && state.settled == 1f)
    LaunchedEffect(ready, hostedEntry, routeIdentity, musicState.isPlayerReady) {
        state.updateHost(hostedEntry, ready)
        if (hadReadyPlayer && !musicState.isPlayerReady) {
            waitingToRestore = false
            savedRoute = null
        }
        hadReadyPlayer = musicState.isPlayerReady
        if (waitingToRestore && savedRoute != routeIdentity) {
            waitingToRestore = false
            savedRoute = null
        }
        if (waitingToRestore && ready) {
            waitingToRestore = false
            state.open()
        }
    }
    // Only give up a pending tap when there is genuinely no player to open.
    // A short !ready window is normal on cold start (measurement still landing)
    // and updateHost() cashes the tap in as soon as ready turns true.
    LaunchedEffect(state.ownsBack, ready, hostedEntry) {
        if (state.ownsBack && hostedEntry == null) {
            delay(500L)
            state.cancelPendingOpen()
        }
    }
    LaunchedEffect(state.settled, ready, routeIdentity) {
        if (!waitingToRestore && ready) {
            when (state.settled) {
                0f -> savedRoute = null
                1f -> savedRoute = routeIdentity
            }
        } else if (!waitingToRestore) {
            savedRoute = null
        }
    }
    LaunchedEffect(viewport?.width, viewport?.height, fullArt, pageStyle, rtl) {
        state.cancelDrag()
    }
    LaunchedEffect(state.ownsBack) {
        if (state.ownsBack) {
            transferFocus = true
            focusManager.clearFocus(force = true)
        }
    }
    LaunchedEffect(state.settled, state.lyricsVisible, ready) {
        if (ready && transferFocus && state.settled == 1f && !state.lyricsVisible) {
            fullFocus.requestFocus()
        }
    }
    val darkBackdrop by remember(state) { derivedStateOf { state.progress >= .75f } }
    val darkSheet = (vinyl || immersive || coverPage) && darkBackdrop && hostedEntry != null
    DisposableEffect(activityWindow, darkSheet) {
        val controller = activityWindow?.let { WindowCompat.getInsetsController(it, it.decorView) }
        val status = controller?.isAppearanceLightStatusBars
        val navigation = controller?.isAppearanceLightNavigationBars
        if (darkSheet) {
            controller?.isAppearanceLightStatusBars = false
            controller?.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (darkSheet && controller != null && status != null && navigation != null) {
                controller.isAppearanceLightStatusBars = status
                controller.isAppearanceLightNavigationBars = navigation
            }
        }
    }

    // Keep root measurement alive on routes that have no dock.
    Box(Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
        val origin = coordinates.localToWindow(Offset.Zero)
        root = SheetRect(origin.x, origin.y, origin.x + coordinates.size.width, origin.y + coordinates.size.height)
    }, contentAlignment = AbsoluteAlignment.TopLeft) {
        if (!musicState.isPlayerReady || dock == null || dockRect == null || viewport == null) return@Box

        val glass = dock.glass
        val colors = MaterialTheme.colorScheme
        val tintBase = colors.surfaceContainerLow
        val artTint = animateColorAsState(
            targetValue = lerp(tintBase, artworkSeed ?: tintBase, if (tintBase.luminance() > .5f) .20f else .11f),
            animationSpec = tween(TURNTABLE_COLOR_CHANGE_MS),
            label = "Player artwork tint"
        )
        val pixelsPerDp = density.density
        val collapsedHeight = (if (glass) MiniPlayerDefaults.HEIGHT_DP else MiniPlayerDefaults.FLOATING_HEIGHT_DP).dp
        val cardHeight = MiniPlayerDefaults.CARD_HEIGHT_DP.dp
        val collapsedHeightPx = with(density) { collapsedHeight.roundToPx() }
        val cardHeightPx = with(density) { cardHeight.roundToPx() }
        val cardFraction = PlayerExpandMath.dockCardFraction(
            dockRect.height, collapsedHeightPx.toFloat(), cardHeightPx.toFloat()
        )
        val startArtSize = with(density) {
            (if (glass) MiniPlayerDefaults.GLASS_ART_DP else MiniPlayerDefaults.FLOATING_ART_DP).dp.roundToPx().toFloat()
        }
        val cardArtSize = with(density) { MiniPlayerDefaults.CARD_ART_DP.dp.roundToPx().toFloat() }
        val cardInset = with(density) { MiniPlayerDefaults.CARD_INSET_DP.dp.roundToPx().toFloat() }
        val artSize = PlayerExpandMath.lerp(startArtSize, cardArtSize, cardFraction)
        val collapsedInset = with(density) {
            (if (glass) MiniPlayerDefaults.GLASS_ART_INSET_DP else MiniPlayerDefaults.COLLAPSED_ART_INSET_DP).dp.roundToPx().toFloat()
        }
        val inset = PlayerExpandMath.lerp(collapsedInset, cardInset, cardFraction)
        val startArtLeft = if (rtl) dockRect.width - inset - artSize else inset
        val startArtTop = PlayerExpandMath.lerp(
            ((collapsedHeightPx - startArtSize) / 2f).roundToInt().toFloat(),
            cardInset,
            cardFraction
        )
        val miniArt = remember(startArtLeft, startArtTop, artSize) {
            SheetRect(startArtLeft, startArtTop, startArtLeft + artSize, startArtTop + artSize)
        }
        val label = remember(fullArt, miniArt, dockRect, vinyl, rtl, portraitVinyl) {
            when {
                fullArt == null -> miniArt.offset(dockRect.left, dockRect.top)
                vinyl -> VinylExpandMath.labelSlot(fullArt, rtl, portraitVinyl)
                else -> fullArt
            }
        }
        val surface by remember(dockRect, viewport, state) {
            derivedStateOf { PlayerExpandMath.containerRect(state.progress, dockRect, viewport) }
        }
        val cover by remember(dockRect, viewport, miniArt, label, pixelsPerDp, state) {
            derivedStateOf {
                val g = state.progress
                PlayerExpandMath.coverRect(g, miniArt, label, surface, PlayerExpandMath.settleOffsetDp(g) * pixelsPerDp)
            }
        }
        val record by remember(dockRect, viewport, miniArt, label, pixelsPerDp, rtl, portraitVinyl, state) {
            derivedStateOf { VinylExpandMath.artAroundLabel(cover, rtl, portraitVinyl) }
        }
        val topCorner = if (glass) MiniPlayerDefaults.CORNER_DP else 24f
        val scrim = colors.scrim
        val miniInteractive = state.settled == 0f && !state.ownsBack
        val fullInteractive = state.settled == 1f && !state.lyricsVisible
        val lyricsVisible = state.lyricsVisible
        val artSlot: @Composable (Modifier) -> Unit = remember {
            { modifier ->
                Box(modifier.onGloballyPositioned { coordinates ->
                    val origin = coordinates.localToWindow(Offset.Zero)
                    fullArtInWindow = if (coordinates.size.width > 0 && coordinates.size.height > 0 &&
                        origin.x.isFinite() && origin.y.isFinite()
                    ) {
                        SheetRect(origin.x, origin.y, origin.x + coordinates.size.width, origin.y + coordinates.size.height)
                    } else null
                })
            }
        }

        val travel = PlayerExpandMath.travelPx(dockRect.top, viewport.top)
        val dockActionLabel = stringResource(R.string.open_full_player)
        val lyricsActionLabel = stringResource(R.string.lyrics)
        val expandCardLabel = stringResource(R.string.expand_player_card)
        val goTo: (Screen) -> Unit = { state.navigate(it, onNavigate) }
        val cardReady = cardFraction >= .99f
        // Keep the visible bar usable until resizing actually starts. Window
        // coordinates can also differ from the layout height by a fraction of a pixel.
        val barReady = dockRect.height <= collapsedHeightPx + 1f
        val cardInteractive = state.cardExpanded && cardReady
        LaunchedEffect(miniInteractive, barReady, cardInteractive) {
            if (transferFocus && miniInteractive && (barReady || cardInteractive)) {
                miniFocus.requestFocus()
                transferFocus = false
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val g = state.progress
                    shape = SheetOutline(
                        surface,
                        PlayerExpandMath.corner(g, topCorner).dp.toPx(),
                        PlayerExpandMath.corner(g, PlayerExpandMath.lerp(dock.bottomCornerDp, topCorner, cardFraction)).dp.toPx()
                    )
                    shadowElevation = MiniPlayerDefaults.ELEVATION_DP.dp.toPx() *
                        (if (glass) PlayerExpandMath.lerp(.28f, 1f, cardFraction) else cardFraction) *
                        PlayerExpandMath.shadowAlpha(g)
                    ambientShadowColor = scrim.copy(alpha = .12f)
                    spotShadowColor = scrim.copy(alpha = .20f)
                    clip = true
                }
                .sheetDrag(state, entry, travel, fullArt, dock, cardReady)
                .then(if (fullInteractive) {
                    Modifier.playbackHorizontalSwipe(
                        rtl = rtl,
                        targetAt = { down ->
                            swipeMode.target(
                                startsOnCover = if (swipeMode != PlaybackSwipeMode.SPLIT) false else if (vinyl) {
                                    playbackCoverHit(down.x, down.y, record, round = true)
                                } else {
                                    val rect = cover
                                    rect.width > 0f && rect.height > 0f &&
                                        coverMask.createOutline(
                                            Size(rect.width, rect.height),
                                            if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                                            density
                                        ).containsCoverPoint(down - Offset(rect.left, rect.top))
                                },
                            )
                        },
                        onSwipe = { target, forward ->
                            if (target == PlaybackSwipeTarget.TRACK) {
                                onHandlePlayerActions(
                                    if (forward) PlayerActions.SeekToNextMusic
                                    else PlayerActions.SeekToPreviousMusic
                                )
                            } else {
                                state.openLyrics()
                            }
                        }
                    )
                } else Modifier),
            contentAlignment = AbsoluteAlignment.TopLeft
        ) {
            val dockWidth = dockRect.width.roundToInt()
            val tint = PlayerExpandMath.tintAlpha(state.progress)
            // Frosted glass on the collapsed/mini stages: blur the screen behind
            // the dock. As the sheet expands it fades into the solid full-player
            // colour, so the full page stays opaque and cheap to draw.
            if (tint < 1f) {
                val dockShape = RoundedCornerShape(
                    PlayerExpandMath.corner(state.progress, dock.bottomCornerDp).dp
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = 1f - tint }
                        .liquidGlass(dockShape, quietEdges = glass)
                )
            }
            Box(Modifier.fillMaxSize().drawBehind {
                drawRect(artTint.value, alpha = tint)
            })

            val fullPlayer: @Composable () -> Unit = {
                val vinylColors = MaterialTheme.colorScheme
                if (vinyl) {
                    val backdropModifier = if (reflected != null) {
                        Modifier.portraitVinylBackdrop(reflected.value)
                    } else Modifier.background(vinylColors.surface).turntableBackdrop()
                    Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer { alpha = VinylExpandMath.backdropAlpha(state.progress) }
                            .then(backdropModifier)
                    )
                }
                Box(
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            alpha = PlayerExpandMath.chromeAlpha(state.progress) *
                                VinylLyricsMath.pageAlpha(state.lyricsProgress)
                        }
                        // Draw-only translation keeps slot coordinates in the untransformed viewport.
                        .drawWithContent {
                            translate(top = PlayerExpandMath.settleOffsetDp(state.progress).dp.toPx()) {
                                this@drawWithContent.drawContent()
                            }
                        }
                        .sheetSemantics(fullInteractive)
                        .then(if (fullInteractive) Modifier.focusRequester(fullFocus).focusable() else Modifier)
                ) {
                    CompositionLocalProvider(
                        LocalArtworkSlot provides artSlot,
                        LocalPlaybackPageOverride provides pageStyle,
                        LocalOpenVinylLyrics provides state::openLyrics
                    ) {
                        NowPlaying(
                            modifier = Modifier.fillMaxSize(),
                            musicState = musicState,
                            onHandlePlayerActions = onHandlePlayerActions,
                            onNavigate = goTo,
                            onShrinkToSearchbar = state::close
                        )
                    }
                }
                if (vinyl) {
                    val artBase = fullArt?.width?.roundToInt() ?: startArtSize.roundToInt()
                    val recordDegrees: (Float) -> Float = { angle ->
                        VinylExpandMath.normalizeDegrees(angle) * VinylExpandMath.discAlpha(state.progress)
                    }
                    Box(
                        Modifier.fixedSlot(artBase, artBase).graphicsLayer {
                            project(record)
                            alpha = if (lyricsVisible) 0f else 1f
                        }
                            .then(if (fullInteractive) Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = lyricsActionLabel,
                                onClick = state::openLyrics,
                            ) else Modifier),
                    ) {
                        CompositionLocalProvider(
                            LocalTurntableShared provides turntable,
                            LocalTurntableMotionPaused provides !fullInteractive
                        ) {
                            TurntableDisc(
                                musicState = musicState,
                                blur = 0,
                                drawLabel = portraitVinyl,
                                portrait = portraitVinyl,
                                recordAlpha = { VinylExpandMath.discAlpha(state.progress) },
                                armAlpha = { VinylExpandMath.armAlpha(state.progress) },
                                armOffset = { VinylExpandMath.armOffset(state.progress) },
                                rotationDegrees = recordDegrees,
                                coverShape = coverMask
                            )
                        }
                    }
                }
            }
            when {
                reflected != null -> PortraitVinylColors(reflected.value, fullPlayer)
                turntableTheme != null -> TurntableColors(turntableTheme, fullPlayer)
                else -> fullPlayer()
            }

            val showDockFace by remember(state) {
                derivedStateOf { PlayerExpandMath.miniFaceAlpha(state.progress) > 0f }
            }
            if (showDockFace) {
                val barAlpha = 1f - smoothstep(0f, .6f, cardFraction)
                val cardAlpha = smoothstep(.2f, .95f, cardFraction)
                for (cardFace in listOf(false, true)) {
                    val faceAlpha = if (cardFace) cardAlpha else barAlpha
                    if (faceAlpha == 0f) continue
                    val interactive = miniInteractive && (if (cardFace) cardInteractive else barReady)
                    key(cardFace) {
                        Box(
                            Modifier.fixedSlot(dockWidth, if (cardFace) cardHeightPx else collapsedHeightPx)
                                .graphicsLayer {
                                    val fade = PlayerExpandMath.miniFaceAlpha(state.progress)
                                    alpha = fade * faceAlpha
                                    translationX = surface.left
                                    val dockOffset = if (cardFace) {
                                        -8.dp.toPx() * (1f - cardAlpha)
                                    } else {
                                        (dockRect.height - collapsedHeightPx) * .35f
                                    }
                                    translationY = surface.top + dockOffset - 6.dp.toPx() * (1f - fade)
                                }
                                .sheetSemantics(interactive)
                                .then(if (interactive) {
                                    val expandAction = if (!cardFace && !state.cardExpanded) {
                                        Modifier.semantics {
                                            customActions = listOf(
                                                CustomAccessibilityAction(expandCardLabel) {
                                                    state.expandDockCard(true)
                                                    true
                                                }
                                            )
                                        }
                                    } else {
                                        Modifier
                                    }
                                    Modifier.focusRequester(miniFocus)
                                        .clickable(onClickLabel = dockActionLabel, onClick = state::open)
                                        .then(expandAction)
                                } else Modifier)
                                .then(if (cardFace) Modifier else Modifier.drawMusicPosition(
                                    position = { musicState.position.toFloat() },
                                    trackDuration = { musicState.duration },
                                    color = if (glass) colors.onSurfaceVariant.copy(alpha = .34f)
                                        else colors.primary.copy(alpha = .65f),
                                    thickness = if (glass) 1.dp else 2.dp
                                )),
                            contentAlignment = if (cardFace) Alignment.TopCenter else Alignment.Center
                        ) {
                            if (cardFace) {
                                MiniPlayerCard(
                                    musicState = musicState,
                                    onAction = onHandlePlayerActions,
                                    onQueue = { goTo(Screen.Queue) },
                                    onCollapse = { state.expandDockCard(false) }
                                )
                            } else {
                                MiniPlayerFace(
                                    musicState = musicState,
                                    onHandlePlayerActions = onHandlePlayerActions,
                                    glass = glass,
                                    onQueue = { goTo(Screen.Queue) },
                                )
                            }
                        }
                    }
                }
                if (miniInteractive && !barReady && !cardInteractive) {
                    // Both faces can be visible while resizing. Keep their controls out of the gesture.
                    Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures(onTap = {}) })
                }
            }

            SheetArtwork(
                state = state,
                musicState = musicState,
                readCover = { cover },
                baseSide = label.width.roundToInt().coerceAtLeast(startArtSize.roundToInt()),
                miniArtSize = startArtSize,
                miniArtCornerDp = if (glass) MiniPlayerDefaults.GLASS_ART_CORNER_DP else MiniPlayerDefaults.ART_CORNER_DP,
                miniIconDp = if (glass) 22f else 20f,
                vinyl = vinyl,
                portraitVinyl = portraitVinyl,
                immersive = immersive,
                rotateCover = rotateCover,
                coverMask = coverMask,
                shapeMorph = shapeMorph,
                rotation = { turntable.rotation.value },
                lyricsVisible = lyricsVisible,
                interactive = fullInteractive,
                onOpenLyrics = state::openLyrics,
            )
            // Above both sets of controls, below the independent lyrics page.
            if (!miniInteractive && !fullInteractive) {
                Box(Modifier.fillMaxSize().pointerInput(state) {
                    detectTapGestures(onTap = { state.reverse() })
                })
            }

            if (lyricsVisible && vinyl && fullArt != null && window != null) {
                val lyricsPage: @Composable () -> Unit = {
                    Box(
                        Modifier.fillMaxSize().playbackHorizontalSwipe(
                            rtl = rtl,
                            targetAt = { PlaybackSwipeTarget.CLOSE_LYRICS },
                            onSwipe = { _, _ -> state.closeLyrics() },
                        )
                    ) {
                        VinylLyricsLayer(
                            progress = state.lyricsProgress,
                            musicState = musicState,
                            fullArt = Rect(fullArt.left, fullArt.top, fullArt.right, fullArt.bottom),
                            windowOrigin = Offset(window.left, window.top),
                            rtl = rtl,
                            portraitVinyl = portraitVinyl,
                            turntable = turntable,
                            onClose = state::closeLyrics,
                            onNavigate = goTo,
                            onHandlePlayerActions = onHandlePlayerActions
                        )
                    }
                }
                when {
                    reflected != null -> PortraitVinylColors(reflected.value, lyricsPage)
                    turntableTheme != null -> TurntableColors(turntableTheme, lyricsPage)
                }
            } else if (lyricsVisible) {
                val lyricsBackground = MaterialTheme.colorScheme.background
                Box(
                    Modifier.fillMaxSize()
                        .playbackHorizontalSwipe(rtl, targetAt = { PlaybackSwipeTarget.CLOSE_LYRICS }) { _, _ ->
                            state.closeLyrics()
                        }
                        .graphicsLayer {
                            val p = state.lyricsProgress.coerceIn(0f, 1f)
                            alpha = p
                            translationX = size.width * .22f * (1f - p) * (if (rtl) -1f else 1f)
                        }
                        .background(lyricsBackground)
                ) {
                    LyricsPage(
                        onNavigateBack = state::closeLyrics,
                        onNavigate = goTo,
                        musicState = musicState,
                        onHandlePlayerActions = onHandlePlayerActions
                    )
                }
            }
        }
    }
}

private data class SheetOutline(
    val rect: SheetRect,
    val top: Float,
    val bottom: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bounds = Rect(rect.left, rect.top, rect.right, rect.bottom)
        if (top == 0f && bottom == 0f) return Outline.Rectangle(bounds)
        val maxRadius = minOf(rect.width, rect.height) / 2f
        val topRadius = CornerRadius(top.coerceAtMost(maxRadius))
        val bottomRadius = CornerRadius(bottom.coerceAtMost(maxRadius))
        return Outline.Rounded(
            RoundRect(
                left = bounds.left,
                top = bounds.top,
                right = bounds.right,
                bottom = bounds.bottom,
                topLeftCornerRadius = topRadius,
                topRightCornerRadius = topRadius,
                bottomLeftCornerRadius = bottomRadius,
                bottomRightCornerRadius = bottomRadius
            )
        )
    }
}

// A slot changes size on endpoint layout changes. Motion only updates its layer.
private fun Modifier.fixedSlot(width: Int, height: Int) = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints.fixed(width.coerceAtLeast(1), height.coerceAtLeast(1)))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

private fun GraphicsLayerScope.project(rect: SheetRect) {
    transformOrigin = TransformOrigin(0f, 0f)
    translationX = rect.left
    translationY = rect.top
    scaleX = rect.width / size.width.coerceAtLeast(1f)
    scaleY = rect.height / size.height.coerceAtLeast(1f)
}

private fun Modifier.sheetSemantics(enabled: Boolean): Modifier =
    if (enabled) this else focusProperties { canFocus = false }.clearAndSetSemantics { hideFromAccessibility() }

@Composable
private fun Modifier.sheetDrag(
    state: PlayerSheetState,
    entry: PlayerDockEntry?,
    travel: Float,
    fullArt: SheetRect?,
    dock: PlayerDock,
    cardReady: Boolean
): Modifier {
    val currentDock by rememberUpdatedState(dock)
    val currentCardReady by rememberUpdatedState(cardReady)
    return pointerInput(state, entry, travel, fullArt) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
            val atDock = state.settled == 0f && !state.ownsBack
            val canStart = if (atDock) state.canStartDockGesture() else state.canStartGesture()
            if (!canStart) return@awaitEachGesture
            val atFull = state.progress == 1f
            if (atFull && fullArt != null) {
                val margin = 24.dp.toPx()
                val nearArt = down.position.x in (fullArt.left - margin)..(fullArt.right + margin) &&
                    down.position.y <= fullArt.bottom + margin
                if (!nearArt) return@awaitEachGesture
            }

            var start: Float? = null
            var displacement = 0f
            var dockSwipe: DockSwipe? = null
            var dragDock: PlayerDock? = null
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            val change = awaitVerticalTouchSlopOrCancellation(down.id) { event, overSlop ->
                // The sheet's clip scopes hit testing. Children see Main pass first.
                val movement = event.position - down.position
                if (abs(movement.x) > abs(movement.y) || atFull && overSlop < 0f) {
                    return@awaitVerticalTouchSlopOrCancellation
                }
                if (atDock) {
                    dockSwipe = PlayerExpandMath.dockSwipe(
                        up = overSlop < 0f,
                        cardExpanded = state.cardExpanded,
                        canDragToolbar = currentDock.dragDown != null
                    )
                    if (dockSwipe == null || dockSwipe == DockSwipe.OpenFull && !currentCardReady) {
                        return@awaitVerticalTouchSlopOrCancellation
                    }
                    if (dockSwipe == DockSwipe.DragToolbar) dragDock = currentDock
                } else {
                    start = state.beginDrag()
                }
                if (dockSwipe != null || start != null) {
                    displacement = overSlop
                    dragDock?.dragDown?.invoke(displacement)
                    event.consume()
                    tracker.addPosition(event.uptimeMillis, event.position)
                }
            } ?: return@awaitEachGesture
            val dragStart = start
            fun projectedProgress(): Float = PlayerExpandMath.dragProgress(dragStart ?: 0f, displacement, travel)
            if (dragStart != null) state.dragTo(projectedProgress())
            var completed = false
            try {
                var pointer = change.id
                while (true) {
                    val event = awaitVerticalDragOrCancellation(pointer) ?: break
                    if (event.id != pointer) tracker.resetTracking()
                    pointer = event.id
                    tracker.addPosition(event.uptimeMillis, event.position)
                    if (event.changedToUpIgnoreConsumed()) {
                        completed = true
                        break
                    }
                    displacement += event.position.y - event.previousPosition.y
                    dragDock?.dragDown?.invoke(displacement)
                    if (dragStart != null) state.dragTo(projectedProgress())
                    event.consume()
                }
                if (completed) {
                    when (dockSwipe) {
                        DockSwipe.ExpandCard -> if (displacement < 0f) state.expandDockCard(true)
                        DockSwipe.OpenFull -> if (displacement < 0f) state.open()
                        DockSwipe.CollapseCard -> if (displacement > 0f) state.expandDockCard(false)
                        DockSwipe.DragToolbar -> Unit
                        null -> if (dragStart != null) {
                            state.endDrag(projectedProgress(), tracker.calculateVelocity().y, travel, atFull)
                        }
                    }
                }
            } finally {
                dragDock?.stopDragDown?.invoke(completed && displacement > 0f)
                if (dragStart != null) state.cancelDrag()
            }
        }
    }
}

@Composable
private fun Modifier.playbackHorizontalSwipe(
    rtl: Boolean,
    targetAt: (Offset) -> PlaybackSwipeTarget,
    onSwipe: (target: PlaybackSwipeTarget, forward: Boolean) -> Unit,
): Modifier {
    val action by rememberUpdatedState(onSwipe)
    val currentTargetAt by rememberUpdatedState(targetAt)
    return pointerInput(rtl) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // Lock the action at touch-down. Crossing the cover mid-swipe must not switch tracks.
            val target = currentTargetAt(down.position)
            var travel = Offset.Zero
            val threshold = (size.width * .16f).coerceIn(48.dp.toPx(), 84.dp.toPx())
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                travel = change.position - down.position
                if (target.accepts(travel.x, travel.y, viewConfiguration.touchSlop, rtl)) change.consume()
            } ?: return@awaitEachGesture
            val completed = horizontalDrag(drag.id) { change ->
                travel = change.position - down.position
                change.consume()
            }
            if (completed && target.accepts(travel.x, travel.y, threshold, rtl)) {
                action(target, isPlaybackSwipeForward(travel.x, rtl))
            }
        }
    }
}

@Composable
private fun SheetArtwork(
    state: PlayerSheetState,
    musicState: MusicState,
    readCover: () -> SheetRect,
    baseSide: Int,
    miniArtSize: Float,
    miniArtCornerDp: Float,
    miniIconDp: Float,
    vinyl: Boolean,
    portraitVinyl: Boolean,
    immersive: Boolean,
    rotateCover: Boolean,
    coverMask: Shape,
    shapeMorph: Boolean,
    rotation: () -> Float,
    lyricsVisible: Boolean,
    interactive: Boolean,
    onOpenLyrics: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val lyricsLabel = stringResource(R.string.lyrics)
    val context = LocalContext.current
    val track = musicState.track
    val artUri = track.artUri
    // A configuration change can temporarily remove the endpoint geometry.
    // Stay on the full-size cache path while the sheet owns the screen.
    val fullScreen = state.ownsBack || state.settled == 1f
    val decodeSide = playbackCoverDecodeSidePx(baseSide, fullScreen)
    val embedded = rememberEmbeddedPlaybackCover(track, fullCover = decodeSide != null && !vinyl)
    var embeddedFailed by remember(track.mediaId, embedded) { mutableStateOf(false) }
    val original = embedded?.takeUnless { embeddedFailed }
    val request = remember(artUri, context, original, decodeSide) {
        ImageRequest.Builder(context)
            .data(original ?: artUri)
            .apply {
                if (decodeSide != null) {
                    size(decodeSide, decodeSide)
                    precision(Precision.EXACT)
                    if (original == null && artUri != null) {
                        memoryCacheKey(playbackCoverMemoryKey(artUri, decodeSide))
                    }
                }
            }
            .crossfade(TURNTABLE_COVER_SWAP_MS)
            .build()
    }
    // The same visual slot survives track changes, resize and mini/full expansion.
    // Keep the previous successful frame until the next request resolves.
    var lastCover by remember { mutableStateOf<Painter?>(null) }
    var coverOwner by remember { mutableStateOf<String?>(null) }
    var artworkFailed by remember(track.mediaId, request) { mutableStateOf(false) }
    val currentRequest by rememberUpdatedState(request)
    val currentTrackId by rememberUpdatedState(track.mediaId)
    val noArtwork = original == null && artUri.isNullOrBlank()
    val unavailable = artworkFailed || noArtwork
    val currentUnavailable by rememberUpdatedState(unavailable)
    LaunchedEffect(track.mediaId, coverOwner, unavailable) {
        if (coverOwner != null && coverOwner != track.mediaId && unavailable) {
            // Some sources publish the URL a moment after switching tracks.
            delay(350)
            if (currentTrackId == track.mediaId && currentUnavailable && coverOwner != currentTrackId) {
                lastCover = null
                coverOwner = null
            }
        }
    }
    val immersiveSpin = remember(musicState.track.mediaId) { Animatable(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val reduceMotion = systemAnimationsDisabled()
    val spinEnabled = rotateCover && immersive && interactive && state.canStartDockGesture() &&
        !artUri.isNullOrBlank() && !reduceMotion && musicState.isPlaying
    LaunchedEffect(spinEnabled, rotateCover, immersiveSpin, lifecycle) {
        if (!rotateCover) immersiveSpin.snapTo(0f)
        if (!spinEnabled) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val angle = immersiveSpin.value % 360f
                immersiveSpin.snapTo(angle)
                immersiveSpin.animateTo(angle + 360f, tween(16_000, easing = LinearEasing))
            }
        }
    }
    val background = colors.surfaceContainerHigh
    val coverTint = {
        if (portraitVinyl) smoothstep(.6f, .85f, state.progress) else 0f
    }
    Box(
        Modifier.fixedSlot(baseSide, baseSide)
            .graphicsLayer {
                val g = state.progress
                val cover = readCover()
                project(cover)
                transformOrigin = TransformOrigin.Center
                translationX += (cover.width - size.width) / 2f
                translationY += (cover.height - size.height) / 2f
                val radius = PlayerExpandMath.lerp(
                    miniArtCornerDp.dp.toPx(),
                    0f,
                    smoothstep(0f, .9f, g)
                )
                shape = revealPlaybackArtworkShape(
                    start = RoundedCornerShape(radius / scaleX.coerceAtLeast(.001f)),
                    target = coverMask,
                    progress = smoothstep(.4f, if (portraitVinyl) .85f else 1f, g),
                )
                // The frame can morph without turning that shape into a mask on the album.
                clip = vinyl || !fullScreen || g < .45f
                rotationZ = if (vinyl && rotateCover) VinylExpandMath.normalizeDegrees(rotation()) * VinylExpandMath.discAlpha(g) else 0f
                alpha = when {
                    // Keep artwork and controls on the same lyrics return curve.
                    !vinyl -> VinylLyricsMath.pageAlpha(state.lyricsProgress)
                    lyricsVisible -> 0f
                    // Hand the shared cover off to the sliding record at the full-size endpoint.
                    portraitVinyl -> 1f - smoothstep(.85f, 1f, g)
                    else -> 1f
                }
            }
            .background(
                background,
                shape = if (!vinyl && fullScreen) coverMask else androidx.compose.ui.graphics.RectangleShape,
            )
            .then(if (portraitVinyl) Modifier.drawBehind {
                drawRect(portraitLabelColor, alpha = coverTint())
            } else Modifier)
            .sheetSemantics(interactive)
            .then(if (!vinyl && interactive) Modifier.clickable(
                role = Role.Button,
                onClickLabel = lyricsLabel,
                onClick = onOpenLyrics,
            ) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (lastCover == null && unavailable) {
            Icon(
                painterResource(R.drawable.music_note),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(.4f).graphicsLayer {
                    val expectedMiniFraction = miniIconDp.dp.toPx() / miniArtSize
                    scaleX = PlayerExpandMath.lerp(expectedMiniFraction / .4f, 1f, state.progress)
                    scaleY = scaleX
                },
                tint = if (portraitVinyl) {
                    val miniTint = contentColorFor(background).takeOrElse { LocalContentColor.current }
                    lerp(miniTint, portraitLabelIcon, coverTint())
                } else contentColorFor(background)
            )
        }
        AsyncImage(
            model = request,
            contentDescription = stringResource(R.string.artwork),
            placeholder = lastCover,
            onSuccess = {
                if (currentRequest === request && currentTrackId == track.mediaId &&
                    it.result.request.data == request.data
                ) {
                    lastCover = it.painter
                    coverOwner = track.mediaId
                    artworkFailed = false
                }
            },
            onError = {
                if (currentRequest === request && currentTrackId == track.mediaId &&
                    it.result.request.data == request.data
                ) {
                    if (original != null && !artUri.isNullOrBlank()) embeddedFailed = true
                    else artworkFailed = true
                }
            },
            error = lastCover,
            contentScale = if (vinyl) ContentScale.Crop else ContentScale.Fit,
            modifier = Modifier.fillMaxSize().drawWithContent {
                val expanded = smoothstep(.72f, 1f, state.progress)
                val angle = if (immersive && rotateCover && !reduceMotion) {
                    VinylExpandMath.normalizeDegrees(immersiveSpin.value) * expanded
                } else 0f
                val frameInset = if (!vinyl && shapeMorph) PlayerExpandMath.lerp(1f, .94f, expanded) else 1f
                // Keep every edge visible and rotate within the slot instead of adding bleed.
                val contained = containedCoverRotationScale(angle) * frameInset
                if (angle == 0f && contained == 1f) {
                    drawContent()
                } else {
                    scale(contained, contained) {
                        rotate(angle) { this@drawWithContent.drawContent() }
                    }
                }
            }
        )
    }
}
