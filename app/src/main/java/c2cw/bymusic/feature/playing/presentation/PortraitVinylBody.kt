package c2cw.bymusic.feature.playing.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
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
import c2cw.bymusic.core.designsystem.components.rememberTransportSlide
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.player.LyricsPositionClock
import c2cw.bymusic.core.presentation.preferences.rememberCenterTitle
import c2cw.bymusic.core.presentation.preferences.rememberShowAlbumName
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
    val formatLabel = listOfNotNull(audioCodecLabel(audioInfo), bitrateLabel).joinToString(" · ")
    val openLyrics = LocalOpenVinylLyrics.current ?: { onNavigate(Screen.Lyrics) }
    val lyricsEnabled = NowPlayingButton.LYRICS !in hiddenButtons
    val centerTitle by rememberCenterTitle()
    val colors = MaterialTheme.colorScheme
    val playColor = portraitPlayButtonColor(LocalPortraitVinylAccent.current)
    val sidePadding = Modifier.padding(horizontal = 28.dp)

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
                    val inactive = colors.onSurfaceVariant.copy(alpha = .48f)
                    Box(Modifier.size(4.dp).background(inactive, CircleShape))
                    Box(Modifier.size(10.dp, 4.dp).background(colors.onSurface, CircleShape))
                    Box(Modifier.size(4.dp).background(inactive, CircleShape))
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
            VinylTrackDetails(musicState, hiddenButtons, qualityLabel, formatLabel, centerTitle, onAction)
            if (lyricsEnabled) {
                VinylLyricPreview(musicState, openLyrics, centerTitle)
            }
        }

        Spacer(Modifier.weight(1.3f))
        Column(Modifier.fillMaxWidth().then(sidePadding)) {
            if (VinylLayout.PORTRAIT_QUICK_ACTIONS.single().any { it !in hiddenButtons }) {
                actionBar(VinylLayout.PORTRAIT_QUICK_ACTIONS, Modifier)
            }
            CuteSlider(musicState, onAction, compact = true)
            Spacer(Modifier.height(4.dp))
            val (slide, dispatchSlide) = rememberTransportSlide(onAction)
            Row(
                Modifier.fillMaxWidth().then(slide.capture(hiddenButtons, dispatchSlide)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val controlSlot = Modifier.weight(1f)
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.REPEAT !in hiddenButtons) actionBar(VinylLayout.PORTRAIT_REPEAT, Modifier)
                }
                Box(controlSlot, contentAlignment = Alignment.Center) {
                    if (NowPlayingButton.PREVIOUS !in hiddenButtons) {
                        VinylIcon(NowPlayingButton.PREVIOUS, { onAction(PlayerActions.SeekToPreviousMusic) },
                            modifier = slide.target(NowPlayingButton.PREVIOUS, colors.onSurface))
                    }
                }
                FilledIconButton(
                    modifier = Modifier.size(68.dp).then(slide.target(NowPlayingButton.PLAY_PAUSE, colors.onPrimary)),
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
                        VinylIcon(NowPlayingButton.NEXT, { onAction(PlayerActions.SeekToNextMusic) },
                            modifier = slide.target(NowPlayingButton.NEXT, colors.onSurface))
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
private fun VinylTrackDetails(
    musicState: MusicState,
    hiddenButtons: Set<NowPlayingButton>,
    qualityLabel: String,
    formatLabel: String,
    centerTitle: Boolean,
    onAction: (PlayerActions) -> Unit,
) {
    val track = musicState.track
    val showAlbum by rememberShowAlbumName()
    val colors = MaterialTheme.colorScheme
    val showFavorite = NowPlayingButton.FAVORITE !in hiddenButtons
    val textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (showFavorite && centerTitle) Spacer(Modifier.size(48.dp))
        Text(
            track.title,
            modifier = Modifier.weight(1f).basicMarquee(),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = textAlign,
            color = colors.onSurface
        )
        if (showFavorite) {
            val mediaId = track.mediaId.toLongOrNull()
            IconButton(onClick = { mediaId?.let { onAction(PlayerActions.ToggleFavorite(it)) } },
                enabled = mediaId != null, modifier = Modifier.size(48.dp)) {
                Icon(
                    painterResource(if (track.isFavorite) R.drawable.favorite_filled else R.drawable.favorite),
                    stringResource(if (track.isFavorite) R.string.remove_favorite else R.string.add_favorite),
                    tint = if (track.isFavorite) colors.error else colors.onSurfaceVariant,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
    val byline = remember(track.artist, track.album, showAlbum) {
        listOfNotNull(track.artist.takeIf { it.isNotBlank() },
            track.album.takeIf { showAlbum && it.isNotBlank() }).joinToString(" · ")
    }
    val badges: @Composable () -> Unit = {
        if (track.mediaId.isNotBlank()) {
            VinylMetadataBadge(qualityLabel)
            if (formatLabel.isNotBlank()) VinylMetadataBadge(formatLabel)
        }
    }
    if (centerTitle) {
        Text(byline, Modifier.fillMaxWidth().basicMarquee(), maxLines = 1,
            color = colors.onSurfaceVariant, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Row(Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) { badges() }
    } else {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(byline, Modifier.weight(1f).basicMarquee(), maxLines = 1,
                color = colors.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            badges()
        }
    }
}

@Composable
private fun VinylMetadataBadge(label: String) {
    val colors = MaterialTheme.colorScheme
    Text(label,
        Modifier.background(colors.surfaceContainerHigh, RoundedCornerShape(5.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1)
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
    val lyricHighlight = portraitPlayButtonColor(LocalPortraitVinylAccent.current)
    val preview = remember(text, highlightUntil, lyricHighlight) {
        buildAnnotatedString {
            append(text)
            if (highlightUntil > 0) addStyle(SpanStyle(color = lyricHighlight), 0, highlightUntil)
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
        color = colors.onSurfaceVariant.copy(alpha = .64f),
        textAlign = if (centerTitle) TextAlign.Center else TextAlign.Start,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}
