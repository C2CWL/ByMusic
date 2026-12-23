package c2cw.bymusic.feature.playing.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.skydoves.cloudy.cloudy
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.LocalEffectiveDarkTheme
import c2cw.bymusic.core.designsystem.theme.LocalOledPageTheme
import c2cw.bymusic.core.designsystem.theme.LocalLyricsFont
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.components.ActionButtonsRow
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.designsystem.components.SeekStepIcon
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.preferences.rememberCenterTitle
import c2cw.bymusic.core.presentation.preferences.rememberSeekButtonsDuration
import c2cw.bymusic.core.presentation.preferences.rememberShowAlbumName
import c2cw.bymusic.feature.playing.presentation.components.QuickActionsRow
import c2cw.bymusic.feature.playing.presentation.components.hasVisibleQuickActions
import c2cw.bymusic.feature.playing.presentation.components.rememberTrackInfoCopyAction

internal data class ImmersiveOverlayAlphas(val top: Float, val middle: Float, val bottom: Float)

internal fun immersiveOverlayAlphas(dark: Boolean, oled: Boolean): ImmersiveOverlayAlphas =
    if (dark) ImmersiveOverlayAlphas(.64f, .72f, if (oled) 1f else .94f)
    else ImmersiveOverlayAlphas(.74f, .78f, .95f)

/** Retain artwork while blending into the actual light, dark or OLED background. */
@Composable
internal fun ImmersivePlaybackBackdrop(artUri: String?, content: @Composable () -> Unit, coverPage: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val overlay = if (coverPage) ImmersiveOverlayAlphas(.42f, .66f, .97f)
        else immersiveOverlayAlphas(LocalEffectiveDarkTheme.current, LocalOledPageTheme.current)
    Box(Modifier.fillMaxSize().background(colors.background)) {
        if (!artUri.isNullOrBlank()) {
            AsyncImage(
                model = artUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().cloudy(76),
            )
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to colors.background.copy(alpha = overlay.top),
                    .53f to colors.background.copy(alpha = overlay.middle),
                    1f to colors.background.copy(alpha = overlay.bottom),
                )
            )
        )
        content()
    }
}

@Composable
internal fun ImmersiveNowPlayingBody(
    paddingValues: PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onShowSpeed: () -> Unit,
    onOpenLyrics: () -> Unit,
    artwork: @Composable (Modifier) -> Unit,
) {
    val rewind = NowPlayingButton.REWIND !in hiddenButtons
    val forward = NowPlayingButton.FORWARD !in hiddenButtons
    val seekSeconds by rememberSeekButtonsDuration()
    val seekControls: (@Composable () -> Unit)? = if (rewind || forward) {
        {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rewind) {
                    ImmersiveSeekButton(seconds = seekSeconds, forward = false) {
                        onHandlePlayerActions(PlayerActions.RewindTo(seekSeconds * 1000L))
                    }
                }
                if (forward) {
                    ImmersiveSeekButton(seconds = seekSeconds, forward = true) {
                        onHandlePlayerActions(PlayerActions.SeekTo(seekSeconds * 1000L))
                    }
                }
            }
        }
    } else null
    BoxWithConstraints(
        Modifier.fillMaxSize().padding(paddingValues)
            .padding(start = 26.dp, end = 26.dp, bottom = 12.dp),
    ) {
        val coverSize = minOf(maxWidth * .94f, maxHeight * .51f)
        val topSpace = (maxHeight * .062f).coerceIn(12.dp, 44.dp)
        val sectionSpace = (maxHeight * .026f).coerceIn(8.dp, 21.dp)
        Column(Modifier.fillMaxSize()) {
            // The hero can scroll on short screens or with large fonts; the controls stay anchored.
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sectionSpace),
            ) {
                Spacer(Modifier.height(topSpace))
                artwork(Modifier.size(coverSize).shadow(18.dp, CircleShape, clip = false))
                ImmersiveTitle(musicState)
                if (NowPlayingButton.LYRICS !in hiddenButtons) {
                    ImmersiveLyricPreview(musicState, onOpenLyrics)
                }
                Spacer(Modifier.height(4.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasVisibleQuickActions(hiddenButtons)) {
                    QuickActionsRow(
                        musicState = musicState,
                        onShowSpeedCard = onShowSpeed,
                        onHandlePlayerActions = onHandlePlayerActions,
                        hiddenButtons = hiddenButtons,
                        quietChrome = true,
                    )
                }
                CuteSlider(
                    musicState = musicState,
                    onHandlePlayerActions = onHandlePlayerActions,
                    timesBelow = true,
                    timeRowContent = seekControls,
                )
                ActionButtonsRow(
                    musicState = musicState,
                    onHandlePlayerActions = onHandlePlayerActions,
                    hiddenButtons = hiddenButtons + setOf(NowPlayingButton.REWIND, NowPlayingButton.FORWARD),
                    quietChrome = true,
                )
            }
        }
    }
}

@Composable
private fun ImmersiveSeekButton(seconds: Int, forward: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = colors.onSurface),
    ) {
        Box(
            modifier = Modifier.size(36.dp).background(colors.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            SeekStepIcon(seconds = seconds, forward = forward, tint = colors.onSurface, iconSize = 21.dp)
        }
    }
}

@Composable
internal fun ImmersiveTitle(musicState: MusicState, coverPage: Boolean = false) {
    val showAlbumName by rememberShowAlbumName()
    val centerTitle by rememberCenterTitle()
    val track = musicState.track
    val colors = MaterialTheme.colorScheme
    val align = if (coverPage || centerTitle) TextAlign.Center else TextAlign.Start
    val subtitle = listOf(track.artist, track.album.takeIf { showAlbumName && !coverPage }).filterNotNull()
        .filter(String::isNotBlank).joinToString(" · ")
    val copyTrackInfo = rememberTrackInfoCopyAction(track)
    val titleModifier = if (copyTrackInfo == null) Modifier else Modifier.clickable(
        role = Role.Button,
        onClickLabel = stringResource(R.string.track_copy_info),
        onClick = copyTrackInfo,
    )
    Column(
        Modifier.fillMaxWidth().padding(horizontal = if (coverPage) 48.dp else 0.dp).then(titleModifier),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = track.title,
            style = if (coverPage) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            color = colors.onBackground,
            maxLines = 1,
            textAlign = align,
            modifier = Modifier.fillMaxWidth().basicMarquee(),
        )
        Text(
            text = subtitle,
            style = if (coverPage) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            textAlign = align,
            modifier = Modifier.fillMaxWidth().basicMarquee(),
        )
    }
}

@Composable
private fun ImmersiveLyricPreview(musicState: MusicState, onOpenLyrics: () -> Unit) {
    val position by rememberUpdatedState(musicState.position)
    val lyrics = musicState.lyrics
    val preview by remember(lyrics) {
        derivedStateOf {
            val active = lyrics.lastOrNull {
                !it.isAccompaniment && it.timestamp <= position && it.lineLyrics.isNotBlank()
            }
            active?.lineLyrics ?: lyrics.firstOrNull { !it.isAccompaniment && it.lineLyrics.isNotBlank() }?.lineLyrics
        }
    }
    val lyricsLabel = stringResource(R.string.lyrics)
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClickLabel = lyricsLabel, onClick = onOpenLyrics)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = preview ?: lyricsLabel,
            color = if (preview != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = if (preview != null) LocalLyricsFont.current else null,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
