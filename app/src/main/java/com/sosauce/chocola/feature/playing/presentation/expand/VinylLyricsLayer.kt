package com.sosauce.chocola.feature.playing.presentation.expand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.sosauce.chocola.R
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.feature.lyrics.presentation.LyricsLayout
import com.sosauce.chocola.feature.lyrics.presentation.LyricsPage
import com.sosauce.chocola.feature.lyrics.presentation.LyricsPageReveal
import com.sosauce.chocola.feature.playing.presentation.components.LocalPortraitVinylAccent
import com.sosauce.chocola.feature.playing.presentation.components.TurntableMotion
import com.sosauce.chocola.feature.playing.presentation.components.TurntableSharedState
import com.sosauce.chocola.feature.playing.presentation.components.drawTurntableArm
import com.sosauce.chocola.feature.playing.presentation.components.legacyVinyl
import com.sosauce.chocola.feature.playing.presentation.components.portraitLabelColor
import com.sosauce.chocola.feature.playing.presentation.components.portraitTonearm
import com.sosauce.chocola.feature.playing.presentation.components.pressedVinyl
import com.sosauce.chocola.feature.playing.presentation.components.pressedVinylGlints
import com.sosauce.chocola.feature.playing.presentation.components.pressedVinylGrain
import com.sosauce.chocola.feature.playing.presentation.components.rememberPortraitRecordTint
import com.sosauce.chocola.feature.playing.presentation.components.turntableHalo
import com.sosauce.chocola.feature.playing.presentation.components.turntableLabelWhite
import com.sosauce.chocola.feature.playing.presentation.components.turntableSheen
import kotlin.math.roundToInt

/**
 * The lyrics page as a layer of the expand overlay, over the settled turntable
 * page. [progress] 0 = turntable page, 1 = lyrics page. The record flies from
 * its place on the page into the header cover while the lyrics page fades in;
 * going back runs the same curves in reverse. The overlay draws the shared
 * opaque backdrop under the page, so no frame shows the library underneath.
 */
@Composable
internal fun VinylLyricsLayer(
    progress: Float,
    musicState: MusicState,
    fullArt: Rect,
    windowOrigin: Offset,
    rtl: Boolean,
    portraitVinyl: Boolean,
    turntable: TurntableSharedState,
    onClose: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit
) {
    var headerArt by remember { mutableStateOf<Rect?>(null) }
    val p = progress.coerceIn(0f, 1f)
    val reveal = LyricsPageReveal(
        background = VinylLyricsMath.backgroundAlpha(p),
        header = VinylLyricsMath.headerAlpha(p),
        headerArtwork = if (VinylLyricsMath.landed(p)) 1f else 0f,
        lyrics = VinylLyricsMath.lyricsAlpha(p),
        lyricsOffsetDp = VinylLyricsMath.lyricsOffsetDp(p),
        toolbar = VinylLyricsMath.toolbarAlpha(p)
    )

    Box(
        Modifier
            .fillMaxSize()
            // Takes the hit test, so the hidden turntable page below never gets touches.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent()
                }
            }
    ) {
        LyricsPage(
            onNavigateBack = onClose,
            onNavigate = onNavigate,
            musicState = musicState,
            onHandlePlayerActions = onHandlePlayerActions,
            reveal = reveal,
            onHeaderArtworkBounds = { headerArt = Rect(it.left - windowOrigin.x, it.top - windowOrigin.y, it.right - windowOrigin.x, it.bottom - windowOrigin.y) }
        )
        if (!VinylLyricsMath.landed(p)) {
            VinylLyricsFlight(
                progress = p,
                musicState = musicState,
                fullArt = fullArt,
                headerArt = headerArt,
                rtl = rtl,
                portraitVinyl = portraitVinyl,
                turntable = turntable
            )
        }
    }
}

/** The record, drawn with the page's own pieces, on its way into the header. */
@Composable
private fun VinylLyricsFlight(
    progress: Float,
    musicState: MusicState,
    fullArt: Rect,
    headerArt: Rect?,
    rtl: Boolean,
    portraitVinyl: Boolean,
    turntable: TurntableSharedState
) {
    val density = LocalDensity.current
    val accent = MaterialTheme.colorScheme.primary
    val surface = MaterialTheme.colorScheme.surface
    val metal = MaterialTheme.colorScheme.secondary
    val reflected = LocalPortraitVinylAccent.current

    val startLabel = VinylExpandMath.labelRectFor(fullArt, rtl, portraitVinyl)
    val cover = VinylLyricsMath.coverRect(progress, startLabel, headerArt ?: startLabel)
    val disc = VinylLyricsMath.discAround(cover, VinylExpandMath.coverFraction(portraitVinyl))
    val artBox = VinylExpandMath.artBoxForDisc(disc, rtl, portraitVinyl)
    val degrees = VinylLyricsMath.coverDegrees(progress, turntable.rotation.value)
    val cornerPx = VinylLyricsMath.coverCornerPx(
        p = progress,
        sidePx = cover.width,
        endCornerPx = with(density) { LyricsLayout.HeaderArtworkCornerDp.dp.toPx() }
    )
    val haloAlpha = VinylLyricsMath.haloAlpha(progress)
    val discAlpha = VinylLyricsMath.discAlpha(progress)
    val armAlpha = VinylLyricsMath.armAlpha(progress)
    val armDegrees = VinylLyricsMath.armDegrees(
        p = progress,
        startDegrees = TurntableMotion.playPauseArmTarget(musicState.isPlaying),
        restDegrees = TurntableMotion.ARM_REST_DEGREES
    )

    val currentHaloAlpha by rememberUpdatedState(haloAlpha)
    val currentArmDegrees by rememberUpdatedState(armDegrees)
    val tint = if (portraitVinyl) rememberPortraitRecordTint(musicState.track.artUri) else reflected
    val animationsDisabled = portraitVinyl && systemAnimationsDisabled()
    val vinylLayer = remember(tint, portraitVinyl) {
        if (portraitVinyl) Modifier.pressedVinyl(tint) { currentHaloAlpha }.pressedVinylGrain(tint) else Modifier
    }
    val legacyTexture = remember(portraitVinyl, accent) {
        if (portraitVinyl) Modifier else Modifier.legacyVinyl(accent)
    }
    val glintLayer = remember(portraitVinyl, tint, turntable, animationsDisabled) {
        if (portraitVinyl && !animationsDisabled) {
            Modifier.pressedVinylGlints(tint) { turntable.glintSeconds.floatValue }
        } else {
            Modifier
        }
    }
    val armLayer = remember(reflected) { Modifier.portraitTonearm(reflected) { currentArmDegrees } }

    Box(Modifier.fillMaxSize()) {
        if (!portraitVinyl && haloAlpha > 0f) {
            Box(
                Modifier
                    .placeRect(artBox)
                    .graphicsLayer { alpha = haloAlpha }
                    .turntableHalo(surface, accent)
            )
        }
        if (discAlpha > 0f) {
            Box(
                Modifier
                    .placeRect(disc)
                    .graphicsLayer {
                        alpha = discAlpha
                        // Keep the soft glow outside the disc bounds during the fade.
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                    .then(vinylLayer)
                    .then(if (portraitVinyl) Modifier else Modifier.graphicsLayer { rotationZ = degrees })
                    .then(legacyTexture)
            ) {
                if (portraitVinyl) Box(Modifier.matchParentSize().graphicsLayer().then(glintLayer))
            }
        }
        Box(
            modifier = Modifier
                .placeRect(cover)
                .graphicsLayer { rotationZ = degrees }
                .clip(RoundedCornerShape(cornerPx))
                .background(if (portraitVinyl) portraitLabelColor else turntableLabelWhite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.music_note),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.fillMaxSize(0.35f)
            )
            AsyncImage(
                model = musicState.track.artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!portraitVinyl && discAlpha > 0f) {
            // The landscape sheen stays fixed as the record rotates.
            Box(
                Modifier
                    .placeRect(disc)
                    .graphicsLayer { alpha = discAlpha }
                    .turntableSheen(surface, accent, portrait = true)
            )
        }
        if (armAlpha > 0f) {
            val modifier = Modifier.placeRect(artBox).graphicsLayer {
                alpha = armAlpha
                if (portraitVinyl) compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            if (portraitVinyl) {
                Box(modifier.then(armLayer))
            } else {
                Canvas(modifier) { drawTurntableArm(armDegrees, surface, metal) }
            }
        }
    }
}

/** Places a child at [rect] (sheet-local coordinates). */
private fun Modifier.placeRect(rect: Rect): Modifier =
    layout { measurable, constraints ->
        val width = rect.width.coerceAtLeast(1f).roundToInt()
        val height = rect.height.coerceAtLeast(1f).roundToInt()
        val placeable = measurable.measure(Constraints.fixed(width, height))
        layout(constraints.minWidth, constraints.minHeight) {
            placeable.place(rect.left.roundToInt(), rect.top.roundToInt())
        }
    }
