package com.sosauce.chocola.feature.playing.presentation.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.ArtworkShape
import com.sosauce.chocola.core.presentation.preferences.rememberArtworkShape
import com.sosauce.chocola.core.presentation.preferences.rememberNowPlayingShapeMorph
import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import com.sosauce.nekobites.animations.rememberAnimatedShape
import com.sosauce.chocola.feature.playing.presentation.theme.LocalTurntablePalette
import com.sosauce.chocola.feature.playing.presentation.theme.TurntablePalette
import com.sosauce.chocola.feature.playing.presentation.theme.rememberTurntablePalette
import com.sosauce.chocola.feature.playing.presentation.theme.turntableLabelWhite
import com.sosauce.nekobites.shapes.MaterialShapes
import com.sosauce.nekobites.shapes.toRoundedPolygon
import com.sosauce.nekobites.shapes.toShape
import com.sosauce.chocola.feature.player.domain.model.MusicState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * The vinyl record and its tonearm.
 *
 * [slideTracks] is the portrait now-playing layout: the disc sits in the left
 * half of the screen and the tonearm in the right, so the page can slide
 * between tracks. Otherwise the disc fills the box and the tonearm is overlaid.
 */
@Composable
fun TurntableDisc(
    musicState: MusicState,
    modifier: Modifier = Modifier,
    slideTracks: Boolean = false,
    drawLabel: Boolean = true,
    rotationDegrees: ((Float) -> Float)? = null,
    recordAlpha: () -> Float = { 1f },
    armOffset: () -> Float = { 0f },
    palette: TurntablePalette? = null,
) {
    val resolved = palette ?: LocalTurntablePalette.current ?: rememberTurntablePalette(musicState.artUri)
    val accent = resolved.accent
    val surface = resolved.surface
    val metal = resolved.metal
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var rotation by remember { mutableFloatStateOf(0f) }
    var armAngle by remember { mutableFloatStateOf(ARM_REST_ANGLE) }
    var lastPlaying by remember { mutableStateOf(musicState.isPlaying) }
    var lastFrame by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(lifecycle) {
        // App-wide frame clock. The animation is driven by elapsed time, so a
        // backgrounded cycle leaves the foreground.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            lastFrame = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(VINYL_FRAME_DELAY_MS)
                val now = SystemClock.elapsedRealtime()
                val elapsed = (now - lastFrame).coerceAtMost(VINYL_MAX_FRAME_MS)
                lastFrame = now
                if (lastPlaying) rotation = (rotation + elapsed * VINYL_DEGREES_PER_MS) % 360f
                val armTarget = if (lastPlaying) ARM_PLAY_ANGLE else ARM_REST_ANGLE
                val armDelta = armTarget - armAngle
                if (armDelta != 0f) {
                    val step = elapsed * ARM_DEGREES_PER_MS
                    armAngle = if (kotlin.math.abs(armDelta) <= step) armTarget else armAngle + kotlin.math.sign(armDelta) * step
                }
            }
        }
    }
    LaunchedEffect(musicState.isPlaying) {
        lastPlaying = musicState.isPlaying
    }
    val discFraction = if (slideTracks) VinylLayout.PORTRAIT_DISC_FRACTION else 1f
    val labelFraction = if (slideTracks) VinylLayout.PORTRAIT_LABEL_FRACTION else TURNTABLE_LABEL_FRACTION
    // Same cover shape as the plain player. Morphing still starts from a circle,
    // which is the record label's own shape when the track is paused.
    var artworkShape by rememberArtworkShape()
    val shapeMorph by rememberNowPlayingShapeMorph()
    val labelShape: Shape = if (shapeMorph) {
        rememberAnimatedShape(
            condition = musicState.isPlaying,
            shapeA = MaterialShapes.Circle,
            shapeB = ArtworkShape.toRoundedPolygon(artworkShape)
        )
    } else {
        ArtworkShape.toShape(artworkShape)
    }
    val coverModifier = if (slideTracks) {
        Modifier.fillMaxSize(VinylLayout.PORTRAIT_COVER_IN_LABEL).clip(labelShape)
    } else Modifier.fillMaxSize().clip(labelShape)
    val haloLayer = remember(surface, accent) { Modifier.turntableHalo(surface, accent) }
    val vinylLayer = remember(accent, slideTracks) {
        Modifier.portraitVinyl(
            accent = accent,
            haloAlpha = if (slideTracks) ({ 1f }) else ({ 0f }),
        )
    }
    val sheenLayer = remember(surface, accent) {
        Modifier.turntableSheen(surface, accent, portrait = true)
    }
    val currentArmOffset by rememberUpdatedState(armOffset)
    val armLayer = remember(metal, armAngle) {
        Modifier.portraitTonearm(metal) { armAngle.value + currentArmOffset() }
    }
    val record: @Composable (String?) -> Unit = { artUri ->
        Box(Modifier.fillMaxSize().graphicsLayer {
            alpha = recordAlpha()
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }) {
            if (!slideTracks) Box(Modifier.fillMaxSize().then(haloLayer))
            Box(
                modifier =
                    Modifier
                        .fillMaxSize(discFraction)
                        .align(Alignment.CenterStart)
                        .graphicsLayer { rotationZ = rotationDegrees?.invoke(rotation.value) ?: rotation.value }
                        .then(vinylLayer),
                contentAlignment = Alignment.Center,
            ) {
                if (drawLabel) Box(
                    modifier = Modifier.fillMaxSize(labelFraction).clip(labelShape)
                        .background(turntableLabelWhite),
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
                        remember(context, artUri, slideTracks) {
                            ImageRequest.Builder(context)
                                .data(artUri)
                                .crossfade(if (slideTracks) 0 else TURNTABLE_COVER_SWAP_MS)
                                .build()
                        }
                    AsyncImage(
                        model = artRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = coverModifier,
                        onSuccess = { lastCover = it.painter },
                    )
                    lastCover?.let { cover ->
                        AnimatedContent(
                            targetState = cover,
                            transitionSpec = {
                                if (slideTracks) EnterTransition.None togetherWith ExitTransition.None
                                else EnterTransition.None togetherWith androidx.compose.animation.fadeOut()
                            },
                            label = "turntable cover",
                        ) { painter ->
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = coverModifier,
                            )
                        }
                    }
                }
            }
            if (slideTracks) {
                Box(Modifier.fillMaxSize(VinylLayout.PORTRAIT_ARM_FRACTION).align(Alignment.CenterEnd).then(armLayer))
            } else {
                val armModifier = Modifier.fillMaxSize().then(sheenLayer).then(armLayer)
                androidx.compose.foundation.Canvas(armModifier) {
                    drawTurntableArm(armAngle.value + armOffset(), surface, metal)
                }
            }
        }
    }
    if (slideTracks) {
        record(musicState.artUri)
    } else {
        androidx.compose.animation.Crossfade(
            targetState = musicState.artUri,
            animationSpec = androidx.compose.animation.core.tween(TURNTABLE_COVER_SWAP_MS),
            label = "turntable art",
        ) { artUri -> record(artUri) }
    }
}
