package c2cw.bymusic.feature.playing.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.LocalLyricsFont
import com.sosauce.chocola.core.data.audio.AudioInfo
import com.sosauce.chocola.core.data.audio.AudioInfoReader
import com.sosauce.chocola.core.data.audio.audioCodecLabel
import com.sosauce.chocola.core.data.audio.detectAudioQuality
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.presentation.components.TitleAndArtist
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.player.LyricsPositionClock
import c2cw.bymusic.core.presentation.preferences.rememberCenterTitle
import c2cw.bymusic.feature.lyrics.presentation.LyricsKaraoke
import c2cw.bymusic.feature.playing.presentation.components.Artwork
import c2cw.bymusic.feature.playing.presentation.components.LocalOpenVinylLyrics
import c2cw.bymusic.feature.playing.presentation.components.LocalPortraitVinylAccent
import c2cw.bymusic.feature.playing.presentation.components.portraitPlayButtonColor
import c2cw.bymusic.feature.playing.presentation.expand.systemAnimationsDisabled
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.floor

@Composable
internal fun PortraitVinylBody(
    paddingValues: PaddingValues,
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    onAction: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onClose: () -> Unit,
    onShowSpeedCard: () -> Unit
) {
    val track = musicState.track
    val context = LocalContext.current
    val audioInfo = key(track.mediaId, track.uriText) {
        val info by produceState(AudioInfo()) {
            value = withContext(Dispatchers.IO) { AudioInfoReader.readPlaybackFormat(context, track) }
        }
        info
    }
    val qualityLabel = stringResource(detectAudioQuality(audioInfo).labelRes)
    val bitrateLabel = audioInfo.bitRate.takeIf { it >= 1000 }
        ?.let { stringResource(R.string.bitrate_kbps, it / 1000) }
    val formatLabel = listOfNotNull(qualityLabel, audioCodecLabel(audioInfo), bitrateLabel).joinToString(" · ")
    val openLyrics = LocalOpenVinylLyrics.current ?: { onNavigate(Screen.Lyrics) }
    val lyricsEnabled = NowPlayingButton.LYRICS !in hiddenButtons
    val centerTitle by rememberCenterTitle()
    val colors = MaterialTheme.colorScheme
    val playColor = portraitPlayButtonColor(LocalPortraitVinylAccent.current)
    val sidePadding = Modifier.padding(horizontal = 20.dp)

    val actionBar: @Composable (List<List<NowPlayingButton>>, Modifier) -> Unit = { groups, modifier ->
        VinylControlBar(
            musicState = musicState,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onAction,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onClose,
            onShowSpeedCard = onShowSpeedCard,
            modifier = modifier,
            groups = groups,
            plain = true
        )
    }
    Column(Modifier.fillMaxSize().padding(paddingValues).padding(bottom = 8.dp)) {
        Box(Modifier.fillMaxWidth().height(48.dp).then(sidePadding)) {
            if (NowPlayingButton.CLOSE !in hiddenButtons) {
                VinylIcon(NowPlayingButton.CLOSE, onClose, Modifier.align(Alignment.CenterStart))
            }
            if (lyricsEnabled) {
                Row(
                    Modifier.align(Alignment.Center)
                        .size(48.dp)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = stringResource(R.string.lyrics),
                            onClick = openLyrics
                        ),
                    horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(12.dp, 4.dp).background(colors.onSurface, CircleShape))
                    Box(Modifier.size(4.dp).background(colors.onSurfaceVariant, CircleShape))
                }
            }
            val visibleTop = VinylLayout.PORTRAIT_TOP_ACTIONS.single().count { it !in hiddenButtons }
            if (visibleTop > 0) {
                actionBar(
                    VinylLayout.PORTRAIT_TOP_ACTIONS,
                    Modifier.align(Alignment.CenterEnd).size((48 * visibleTop).dp, 48.dp)
                )
            }
        }

        Box(
            Modifier.fillMaxWidth().weight(8f),
            contentAlignment = Alignment.BottomStart
        ) {
            Artwork(musicState = musicState, onHandlePlayerActions = onAction, onOpenLyrics = openLyrics)
        }

        Column(Modifier.fillMaxWidth().then(sidePadding)) {
            TitleAndArtist(
                title = musicState.track.title,
                artist = musicState.track.artist,
                album = musicState.track.album,
                isFavorite = musicState.track.isFavorite,
                onToggleFavorite = {
                    musicState.track.mediaId.toLongOrNull()
                        ?.let { onAction(PlayerActions.ToggleFavorite(it)) }
                },
                hiddenButtons = hiddenButtons
            )
            if (track.mediaId.isNotBlank()) {
                Text(
                    text = formatLabel,
                    modifier = Modifier
                        .align(if (centerTitle) Alignment.CenterHorizontally else Alignment.Start)
                        .padding(top = 4.dp)
                        .background(colors.surfaceContainerHigh, CircleShape)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            if (lyricsEnabled) {
                VinylLyricPreview(musicState, openLyrics, centerTitle)
            }
        }

        Spacer(Modifier.weight(1.3f))
        Column(Modifier.fillMaxWidth().then(sidePadding)) {
            if (VinylLayout.PORTRAIT_QUICK_ACTIONS.single().any { it !in hiddenButtons }) {
                actionBar(VinylLayout.PORTRAIT_QUICK_ACTIONS, Modifier)
            }
            CuteSlider(musicState, onAction)
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val controlSlot = Modifier.weight(1f)
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.REPEAT !in hiddenButtons) actionBar(VinylLayout.PORTRAIT_REPEAT, Modifier)
                }
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.PREVIOUS !in hiddenButtons) {
                        VinylIcon(NowPlayingButton.PREVIOUS, { onAction(PlayerActions.SeekToPreviousMusic) })
                    }
                }
                FilledIconButton(
                    modifier = Modifier.size(64.dp),
                    onClick = { onAction(PlayerActions.PlayOrPause) },
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = playColor,
                        contentColor = colors.onPrimary
                    )
                ) {
                    val reduceMotion = systemAnimationsDisabled()
                    AnimatedContent(
                        targetState = musicState.showPauseButton,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                            } else {
                                fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                            }
                        },
                        label = "Vinyl play/pause icon"
                    ) { playing ->
                        Icon(
                            painterResource(if (playing) R.drawable.widget_pause else R.drawable.widget_play),
                            stringResource(if (playing) R.string.vinyl_pause else R.string.play),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.NEXT !in hiddenButtons) {
                        VinylIcon(NowPlayingButton.NEXT, { onAction(PlayerActions.SeekToNextMusic) })
                    }
                }
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.QUEUE !in hiddenButtons) actionBar(VinylLayout.PORTRAIT_QUEUE, Modifier)
                }
            }
        }
    }
}

@Composable
private fun VinylIcon(button: NowPlayingButton, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painterResource(button.icon), stringResource(button.label), tint = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun VinylLyricPreview(
    musicState: MusicState,
    onOpenLyrics: () -> Unit,
    centerTitle: Boolean
) {
    val lyrics = musicState.lyrics
    // The player already samples every 50 ms, enough for character-by-character color changes.
    val timestamps = remember(lyrics) { lyrics.map { it.timestamp } }
    val line = lyrics.getOrNull(LyricsPositionClock.currentLineIndex(musicState.position, timestamps))
    val text = line?.lineLyrics?.takeIf { it.isNotBlank() } ?: musicState.track.album
    val ranges = remember(line) { line?.let { LyricsKaraoke.wordCharRanges(it.lineLyrics, it.words) }.orEmpty() }
    val highlightUntil = when {
        line == null || line.lineLyrics.isBlank() -> 0
        !LyricsKaraoke.canFill(ranges) -> text.length
        else -> floor(LyricsKaraoke.filledChars(text.length, line.words, ranges, musicState.position)).toInt()
    }
    val colors = MaterialTheme.colorScheme
    val preview = remember(text, highlightUntil, colors.primary) {
        buildAnnotatedString {
            append(text)
            if (highlightUntil > 0) addStyle(SpanStyle(color = colors.primary), 0, highlightUntil)
        }
    }
    Text(
        text = preview,
        modifier = Modifier.fillMaxWidth()
            .then(if (text.isNotBlank()) Modifier.clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.lyrics),
                onClick = onOpenLyrics
            ) else Modifier)
            .padding(vertical = 10.dp),
        style = MaterialTheme.typography.bodyMedium,
        fontFamily = if (!line?.lineLyrics.isNullOrBlank()) LocalLyricsFont.current else null,
        color = colors.onSurfaceVariant,
        textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
