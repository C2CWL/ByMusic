@file:OptIn(
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalMaterial3Api::class, ExperimentalCoroutinesApi::class
)

package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.PlaybackPageStyle
import c2cw.bymusic.core.designsystem.ArtworkShape
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.preferences.rememberArtworkShape
import c2cw.bymusic.core.presentation.preferences.rememberPlaybackSwipeMode
import c2cw.bymusic.feature.playing.presentation.expand.PlaybackSwipeMode
import c2cw.bymusic.core.presentation.preferences.rememberIsLandscape
import c2cw.bymusic.core.presentation.preferences.rememberNowPlayingShapeMorph
import c2cw.bymusic.feature.playing.presentation.VinylLayout
import com.sosauce.nekobites.animations.rememberAnimatedShape
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapLatest

@Composable
private fun TurntableArtwork(
    musicState: MusicState,
    portrait: Boolean,
    onOpenLyrics: () -> Unit,
) {
    val recordHidden = LocalTurntableRecordHidden.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val label = stringResource(R.string.lyrics)
    Box(
        modifier = Modifier.fillMaxSize()
            .graphicsLayer {
                alpha = if (recordHidden) 0f else 1f
                if (portrait) translationX = VinylLayout.portraitDiscOffset(size.width, rtl)
            }
            .clickable(
                enabled = !recordHidden,
                role = Role.Button,
                onClickLabel = label,
                onClick = onOpenLyrics,
            ),
        contentAlignment = Alignment.Center,
    ) {
        TurntableDisc(musicState = musicState, blur = 0, portrait = portrait)
    }
}

/** The root sheet supplies artwork while the normal layout measures its slot. */
internal val LocalArtworkSlot = staticCompositionLocalOf<(@Composable (Modifier) -> Unit)?> { null }

@Composable
fun Artwork(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onOpenLyrics: () -> Unit,
) {
    val isLandscape = rememberIsLandscape()
    val slotModifier = if (isLandscape) {
        modifier.fillMaxWidth(0.4f).aspectRatio(1f)
    } else {
        modifier.layout { measurable, constraints ->
            val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.maxWidth
            val side = minOf(constraints.maxWidth, height).coerceAtLeast(0)
            val placeable = measurable.measure(Constraints.fixed(side, side))
            layout(side, side) { placeable.place(0, 0) }
        }
    }
    val slot = LocalArtworkSlot.current
    if (slot != null) {
        slot(slotModifier)
        return
    }

    val (swipeMode) = rememberPlaybackSwipeMode()
    val style = currentPlaybackPageStyle()
    val coverPage = style == PlaybackPageStyle.COVER
    val useCarousel = swipeMode == PlaybackSwipeMode.TRACKS && !coverPage
    var artworkShape by rememberArtworkShape()
    val shapeMorph by rememberNowPlayingShapeMorph()
    val useTurntable = style == PlaybackPageStyle.VINYL
    val immersive = style == PlaybackPageStyle.IMMERSIVE

    val label = stringResource(R.string.lyrics)
    val scale by animateFloatAsState(
        targetValue = if (coverPage || useTurntable || musicState.isPlaying) 1f else 0.9f
    )
    val animatedShape = if (coverPage) androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    else if (immersive) androidx.compose.foundation.shape.CircleShape else if (shapeMorph) {
        rememberAnimatedShape(
            condition = musicState.isPlaying,
            shapeA = MaterialShapes.Circle,
            shapeB = ArtworkShape.toRoundedPolygon(artworkShape)
        )
    } else ArtworkShape.toShape(artworkShape)

    Box(
        modifier = slotModifier
            .then(if (!useTurntable) Modifier.clickable(
                role = Role.Button,
                onClickLabel = label,
                onClick = onOpenLyrics,
            ) else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        if (useTurntable) {
            TurntableArtwork(
                musicState = musicState,
                portrait = !isLandscape,
                onOpenLyrics = onOpenLyrics,
            )
        } else if (useCarousel && !immersive) {

            val carouselState = rememberCarouselState(
                initialItem = musicState.mediaIndex
            ) { musicState.loadedMedias.size }

            val currentTrack by rememberUpdatedState(musicState.track)
            val loadedMedias by rememberUpdatedState(musicState.loadedMedias)

            LaunchedEffect(musicState.loadedMedias, musicState.track.mediaId) {
                val target =
                    musicState.loadedMedias.indexOfFirst { it.mediaId == musicState.track.mediaId }
                if (target != -1 && carouselState.currentItem != target) {
                    carouselState.animateScrollToItem(target)
                }
            }

            LaunchedEffect(carouselState) {
                snapshotFlow { carouselState.isScrollInProgress }
                    .filter { !it }
                    .mapLatest { carouselState.currentItem }
                    .distinctUntilChanged()
                    .collectLatest { settled ->
                        val track = loadedMedias.getOrNull(settled) ?: return@collectLatest
                        if (track.mediaId != currentTrack.mediaId) {
                            onHandlePlayerActions(PlayerActions.PlayTrack(track))
                        }
                    }
            }

            HorizontalCenteredHeroCarousel(
                state = carouselState,
                itemSpacing = 5.dp,
            ) { page ->
                Box(
                    modifier = Modifier
                        .maskClip(MaterialTheme.shapes.extraLarge)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize(0.4f),
                        tint = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)

                    )
                    AsyncImage(
                        model = musicState.loadedMedias[page].artUri,
                        contentDescription = stringResource(R.string.artwork),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                    )
                }

            }

        } else {

            Box(
                modifier = Modifier
                    .clip(animatedShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.music_note),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize(0.4f),
                    tint = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)

                )
                AsyncImage(
                    model = musicState.track.artUri,
                    contentDescription = stringResource(R.string.artwork),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                )
            }
        }

    }

}
