@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.playing.presentation.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.skydoves.cloudy.cloudy
import c2cw.bymusic.R
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackCoverRotation
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.presentation.preferences.rememberArtworkShape
import c2cw.bymusic.core.presentation.preferences.rememberNowPlayingShapeMorph
import c2cw.bymusic.feature.playing.presentation.VinylLayout
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Cover swap while skipping (design value: 120ms). */
internal const val TURNTABLE_COVER_SWAP_MS = 120

private const val PORTRAIT_REVOLUTION_MS = 6000
private const val PORTRAIT_START_RAMP_MS = 150
private const val PORTRAIT_FIRST_REVOLUTION_MS = PORTRAIT_REVOLUTION_MS + PORTRAIT_START_RAMP_MS / 2

private val portraitStartEasing = Easing { fraction ->
    val time = fraction * PORTRAIT_FIRST_REVOLUTION_MS
    val ramp = PORTRAIT_START_RAMP_MS.toFloat()
    // Integrate a linear speed ramp, then continue at the full 60 degrees per second.
    val distance = if (time < ramp) time * time / (2f * ramp) else time - ramp / 2f
    distance / PORTRAIT_REVOLUTION_MS
}

@Composable
internal fun TurntableDisc(
    musicState: MusicState,
    blur: Int,
    drawLabel: Boolean = true,
    recordAlpha: () -> Float = { 1f },
    armAlpha: () -> Float = { 1f },
    armOffset: () -> Float = { 0f },
    rotationDegrees: ((Float) -> Float)? = null,
    portrait: Boolean = false,
    coverShape: Shape? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val metal = MaterialTheme.colorScheme.secondary
    val reflected = LocalPortraitVinylAccent.current
    // The sheet and its lyrics layer share the record angle.
    val shared = LocalTurntableShared.current ?: remember { TurntableSharedState() }
    val rotation = shared.rotation
    val rotateCover by rememberPlaybackCoverRotation()
    val armAngle = remember {
        Animatable(TurntableMotion.playPauseArmTarget(musicState.isPlaying))
    }
    var seenMediaId by remember { mutableStateOf(musicState.track.mediaId) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val motionPaused = LocalTurntableMotionPaused.current
    // Respect the system animation setting.
    val animationsDisabled = c2cw.bymusic.feature.playing.presentation.expand.systemAnimationsDisabled()
    LaunchedEffect(musicState.isPlaying, lifecycle, motionPaused, animationsDisabled, portrait, rotateCover) {
        if (!rotateCover) {
            rotation.snapTo(0f)
            return@LaunchedEffect
        }
        // Stop producing frames when the host lifecycle leaves the foreground.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            if (musicState.isPlaying && !motionPaused && !animationsDisabled) {
                if (portrait) {
                    val start = rotation.value % 360f
                    rotation.snapTo(start)
                    rotation.animateTo(start + 360f, tween(PORTRAIT_FIRST_REVOLUTION_MS, easing = portraitStartEasing))
                }
                while (true) {
                    val start = rotation.value % 360f
                    rotation.snapTo(start)
                    val duration = if (portrait) PORTRAIT_REVOLUTION_MS else 20000
                    rotation.animateTo(start + 360f, tween(duration, easing = LinearEasing))
                }
            }
        }
    }
    LaunchedEffect(shared, portrait, lifecycle, motionPaused, animationsDisabled, musicState.isPlaying) {
        if (!portrait || motionPaused || animationsDisabled || !musicState.isPlaying) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var previous = withFrameNanos { it }
            while (true) {
                withFrameNanos { frame ->
                    // This broad reflection needs only a fraction of the display refresh rate.
                    val delta = frame - previous
                    if (delta >= 48_000_000L) {
                        shared.glintSeconds.floatValue += delta / 1_000_000_000f
                        previous = frame
                    }
                }
            }
        }
    }
    // Tonearm: one Animatable chasing one target picked by [NeedleDirector].
    // A skip lifts it at once; it lands only after skipping settles, and the
    // short "buffering" not-playing blip of a track change is ignored.
    val playIntent = musicState.playWhenReady || musicState.isPlaying
    val needle = remember { NeedleDirector(musicState.isPlaying, playIntent) }
    val needleWake = remember { Channel<Unit>(Channel.CONFLATED) }
    val mediaId = musicState.track.mediaId
    LaunchedEffect(mediaId) {
        if (seenMediaId != mediaId) {
            seenMediaId = mediaId
            needle.onTrackChanged(SystemClock.uptimeMillis())
            needleWake.trySend(Unit)
        }
    }
    LaunchedEffect(musicState.isPlaying, playIntent) {
        needle.onPlayback(musicState.isPlaying, playIntent, SystemClock.uptimeMillis())
        needleWake.trySend(Unit)
    }
    LaunchedEffect(needle) {
        var armJob: Job? = null
        while (true) {
            val now = SystemClock.uptimeMillis()
            val move = needle.step(now)
            if (move != null) {
                val target = needle.currentTarget
                armJob?.cancel()
                armJob = launch { armAngle.animateTo(target, tween(move.durationMs)) }
            }
            val deadline = needle.nextDeadlineMs()
            if (deadline == null) {
                needleWake.receive()
            } else {
                withTimeoutOrNull((deadline - now).coerceAtLeast(1L)) { needleWake.receive() }
            }
        }
    }

    // The page recomposes on every position tick; remembering the drawing
    // modifiers keeps their caches (brushes, strokes) until size/color change.
    val discFraction = if (portrait) VinylLayout.PORTRAIT_DISC_FRACTION else TURNTABLE_DISC_FRACTION
    val labelFraction = if (portrait) VinylLayout.PORTRAIT_COVER_FRACTION else TURNTABLE_LABEL_FRACTION
    // The imported shape only changes the picture printed in the center.
    // Never change the shape of the actual record or its grooves.
    val labelShape = coverShape ?: run {
        val artworkShape by rememberArtworkShape()
        val shapeMorph by rememberNowPlayingShapeMorph()
        val selection = if (portrait) portraitVinylCoverSelection(artworkShape) else artworkShape
        rememberPlaybackArtworkShape(selection, shapeMorph, musicState.isPlaying, animationsDisabled, portraitVinyl = portrait)
    }
    val legacyTexture = remember(accent, portrait) {
        if (portrait) Modifier else Modifier.legacyVinyl(accent)
    }
    val haloLayer = remember(surface, accent) { Modifier.turntableHalo(surface, accent) }
    val sheenLayer = remember(surface, accent) {
        Modifier.turntableSheen(surface, accent, portrait = true)
    }
    val currentArmOffset by rememberUpdatedState(armOffset)
    val armLayer = remember(reflected, armAngle) {
        Modifier.portraitTonearm(reflected) { armAngle.value + currentArmOffset() }
    }
    val record: @Composable (String?) -> Unit = { artUri ->
        val tint = if (portrait) rememberPortraitRecordTint(artUri) else reflected
        val vinylLayer = remember(tint, portrait) {
            if (portrait) Modifier.pressedVinyl(tint).pressedVinylGrain(tint) else Modifier
        }
        val glintLayer = remember(portrait, tint, shared, animationsDisabled) {
            if (portrait && !animationsDisabled) {
                Modifier.pressedVinylGlints(tint) { shared.glintSeconds.floatValue }
            } else {
                Modifier
            }
        }
        val discRotation = Modifier.graphicsLayer {
            rotationZ = if (rotateCover) rotationDegrees?.invoke(rotation.value) ?: rotation.value else 0f
        }
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = recordAlpha()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }) {
            if (!portrait) Box(Modifier.fillMaxSize().then(haloLayer))
            Box(
                modifier =
                    Modifier
                        .fillMaxSize(discFraction)
                        .align(Alignment.CenterStart)
                        .then(vinylLayer)
                        .then(if (portrait) Modifier else discRotation)
                        .then(legacyTexture),
                contentAlignment = Alignment.Center,
            ) {
                if (portrait) Box(Modifier.matchParentSize().graphicsLayer().then(glintLayer))
                if (drawLabel) Box(
                    modifier = Modifier.fillMaxSize(labelFraction)
                        .then(if (portrait) discRotation else Modifier)
                        .clip(labelShape)
                        .background(if (portrait) portraitLabelColor else turntableLabelWhite),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.fillMaxSize(0.35f),
                    )
                    // Covers swap with a short crossfade from the previous cover,
                    // so fast skipping never flashes the empty note icon.
                    var lastCover by remember { mutableStateOf<Painter?>(null) }
                    val context = LocalContext.current
                    val artRequest =
                        remember(context, artUri, portrait) {
                            ImageRequest.Builder(context)
                                .data(artUri)
                                .crossfade(if (portrait) 0 else TURNTABLE_COVER_SWAP_MS)
                                .build()
                        }
                    AsyncImage(
                        model = artRequest,
                        contentDescription = if (portrait) null else stringResource(R.string.artwork),
                        placeholder = lastCover,
                        onSuccess = { lastCover = it.painter },
                        onError = { lastCover = null },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().cloudy(radius = blur, enabled = blur > 0),
                    )
                }
            }
            if (!portrait) {
                // The landscape sheen stays fixed as the record rotates.
                Box(Modifier.fillMaxSize(discFraction).align(Alignment.CenterStart).then(sheenLayer))
            }
        }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (portrait) {
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            val track = musicState.track
            val trackIndex = remember(musicState.loadedMedias, track.mediaId, musicState.mediaIndex) {
                musicState.loadedMedias.indexOfFirst { it.mediaId == track.mediaId }
                    .takeIf { it >= 0 } ?: musicState.mediaIndex
            }
            // Prime the most likely incoming tints before the record begins sliding.
            rememberPortraitRecordTint(musicState.loadedMedias.getOrNull(trackIndex - 1)?.artUri)
            rememberPortraitRecordTint(musicState.loadedMedias.getOrNull(trackIndex + 1)?.artUri)
            AnimatedContent(
                targetState = trackIndex to track,
                contentKey = { it.second.mediaId },
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    if (motionPaused || animationsDisabled) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val direction = if ((targetState.first >= initialState.first) != rtl) 1 else -1
                        (slideInHorizontally(tween(300)) { it * direction } togetherWith
                            slideOutHorizontally(tween(300)) { -it * direction })
                            .using(SizeTransform(clip = false))
                    }
                },
                label = "Vinyl track"
            ) { (_, track) -> record(track.artUri) }
        } else {
            record(musicState.track.artUri)
        }
        val armModifier = Modifier.fillMaxSize().graphicsLayer {
            alpha = armAlpha()
            if (portrait) compositingStrategy = CompositingStrategy.ModulateAlpha
        }
        if (portrait) {
            Box(armModifier.then(armLayer))
        } else {
            Canvas(armModifier) {
                drawTurntableArm(armAngle.value + armOffset(), surface, metal)
            }
        }
    }
}
