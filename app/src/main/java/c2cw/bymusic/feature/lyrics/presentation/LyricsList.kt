package c2cw.bymusic.feature.lyrics.presentation

import android.app.SearchManager
import android.content.ClipData
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.theme.LocalLyricsFont
import c2cw.bymusic.core.data.lyrics.LyricsSidecar
import c2cw.bymusic.core.domain.model.Lyrics
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.navigation.Screen
import c2cw.bymusic.core.presentation.player.LyricsPositionClock
import c2cw.bymusic.core.presentation.preferences.rememberLyricsAlignment
import c2cw.bymusic.core.presentation.preferences.rememberLyricsFontSize
import c2cw.bymusic.core.presentation.preferences.rememberLyricsShowPhonetic
import c2cw.bymusic.core.presentation.preferences.rememberLyricsShowTranslation
import c2cw.bymusic.core.presentation.util.toLyricsAlignment
import com.sosauce.nekobites.components.NoXFound
import com.sosauce.nekobites.components.Spacer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lyrics list shared by the lyrics page and the lyrics shown over the artwork / vinyl.
 *
 * Playback position comes from [rememberFramePositionMs]: it advances on every frame
 * and is only read in derivedStateOf (current line) and in draw code (word fill),
 * so the 50 ms player samples do not recompose the visible lines.
 */
@Composable
fun LyricsList(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    textShadow: Boolean = false,
    horizontalPadding: Dp = LyricsLayout.HorizontalPaddingDp.dp,
    focusCurrentLine: Boolean = true,
    focusTargetInViewportPx: Int? = null,
    emptyLyrics: @Composable () -> Unit
) {
    val positionMs = rememberFramePositionMs(
        sampleMs = musicState.position,
        isPlaying = musicState.isPlaying,
        speed = musicState.speed
    )
    // Stable wrappers so the content below is skipped when only the position changes.
    val latestActions by rememberUpdatedState(onHandlePlayerActions)
    val latestEmpty by rememberUpdatedState(emptyLyrics)
    val stableActions = remember { { action: PlayerActions -> latestActions(action) } }
    val stableEmpty = remember { @Composable { latestEmpty() } }

    LyricsListContent(
        modifier = modifier,
        lyrics = musicState.lyrics,
        positionMs = positionMs,
        onHandlePlayerActions = stableActions,
        contentPadding = contentPadding,
        textShadow = textShadow,
        horizontalPadding = horizontalPadding,
        focusCurrentLine = focusCurrentLine,
        focusTargetInViewportPx = focusTargetInViewportPx,
        emptyLyrics = stableEmpty
    )
}

@Composable
private fun LyricsListContent(
    modifier: Modifier,
    lyrics: List<Lyrics>,
    positionMs: LongState,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    contentPadding: PaddingValues,
    textShadow: Boolean,
    horizontalPadding: Dp,
    focusCurrentLine: Boolean,
    focusTargetInViewportPx: Int?,
    emptyLyrics: @Composable () -> Unit
) {
    val clipboardManager = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val lyricsAlignment by rememberLyricsAlignment()
    val lyricsFontSize by rememberLyricsFontSize()
    val showTranslation by rememberLyricsShowTranslation()
    val showPhonetic by rememberLyricsShowPhonetic()
    val textAlign = lyricsAlignment.toLyricsAlignment()
    val timestamps = remember(lyrics) { lyrics.map { it.timestamp } }
    val currentLyricIndex by remember(timestamps) {
        derivedStateOf {
            LyricsPositionClock.currentLineIndex(
                positionMs = positionMs.longValue,
                timestampsMs = timestamps
            )
        }
    }
    val lazyListState = rememberLazyListState()
    var suppressAutoScroll by remember { mutableStateOf(false) }
    var programmaticScroll by remember { mutableStateOf(false) }

    var viewportHeightPx by remember { mutableIntStateOf(0) }
    val focusY = LyricsLayout.focusY(viewportHeightPx, focusTargetInViewportPx)
    val extraTopPx = if (focusCurrentLine) focusY else 0
    val extraBottomPx = if (focusCurrentLine) viewportHeightPx - focusY else 0
    val mergedPadding = PaddingValues(
        start = horizontalPadding,
        end = horizontalPadding,
        top = contentPadding.calculateTopPadding() + with(density) { extraTopPx.toDp() },
        bottom = contentPadding.calculateBottomPadding() + with(density) { extraBottomPx.toDp() }
    )
    val estimatedLineHeightPx = with(density) { (lyricsFontSize.sp * 2.2f).roundToPx() }

    // Only read LazyList layout info in the scroll effect, not as Compose inputs.
    LaunchedEffect(
        currentLyricIndex, focusY, viewportHeightPx, suppressAutoScroll, focusCurrentLine,
        lyrics, lyricsFontSize, showTranslation, showPhonetic, contentPadding,
    ) {
        if (currentLyricIndex < 0 || suppressAutoScroll || viewportHeightPx <= 0) return@LaunchedEffect
        programmaticScroll = true
        try {
            if (!focusCurrentLine) {
                lazyListState.animateScrollToItem(currentLyricIndex)
                return@LaunchedEffect
            }
            fun currentLayoutItem() =
                lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == currentLyricIndex }

            // Normal playback already has the next line visible. Move it with its actual
            // height so two-line lyrics and translations stop at exactly the same anchor.
            if (currentLayoutItem() == null) {
                val before = lazyListState.layoutInfo.beforeContentPadding
                lazyListState.animateScrollToItem(
                    currentLyricIndex,
                    LyricsLayout.estimatedScrollOffset(estimatedLineHeightPx, before, focusY),
                )
            }
            currentLayoutItem()?.let { item ->
                val delta = LyricsLayout.centerDelta(item.offset, item.size, lazyListState.layoutInfo.beforeContentPadding, focusY)
                if (abs(delta) >= 1f) lazyListState.animateScrollBy(delta, tween(270))
            }
        } finally {
            programmaticScroll = false
        }
    }

    val userScroll = remember { UserScrollTracker() }

    LaunchedEffect(lazyListState) {
        snapshotFlow { lazyListState.isScrollInProgress }
            .collect { inProgress ->
                if (inProgress && !programmaticScroll) {
                    suppressAutoScroll = true
                    userScroll.active = true
                } else if (!inProgress && userScroll.active) {
                    userScroll.active = false
                    userScroll.lastEndMs = SystemClock.uptimeMillis()
                }
            }
    }

    LaunchedEffect(suppressAutoScroll, userScroll.active) {
        if (suppressAutoScroll && !userScroll.active) {
            delay(LyricsLayout.AutoScrollResumeMs)
            suppressAutoScroll = false
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().onSizeChanged { viewportHeightPx = it.height },
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
        state = lazyListState,
        contentPadding = mergedPadding
    ) {
        if (lyrics.isEmpty()) {
            item(key = "empty-lyrics") { emptyLyrics() }
        } else {
            itemsIndexed(
                items = lyrics,
                key = { _, lyric -> lyric.id }
            ) { index, lyric ->
                LyricLine(
                    lyric = lyric,
                    distance = if (currentLyricIndex < 0) LyricsLineStyle.FarDistance else abs(index - currentLyricIndex),
                    passed = currentLyricIndex >= 0 && index < currentLyricIndex,
                    positionMs = positionMs,
                    fontSizeSp = lyricsFontSize,
                    textAlign = textAlign,
                    onArtwork = textShadow,
                    showTranslation = showTranslation,
                    showPhonetic = showPhonetic,
                    isTapBlocked = {
                        LyricsTapTarget.isTapBlocked(
                            userScrolling = userScroll.active,
                            nowMs = SystemClock.uptimeMillis(),
                            lastUserScrollEndMs = userScroll.lastEndMs
                        )
                    },
                    onSeek = { targetMs ->
                        onHandlePlayerActions(PlayerActions.SeekToAndPlay(targetMs))
                        // Follow the music again right away after a deliberate tap.
                        suppressAutoScroll = false
                    },
                    onCopy = {
                        scope.launch {
                            clipboardManager.setClipEntry(
                                ClipEntry(
                                    ClipData.newPlainText(
                                        "Lyrics",
                                        lyric.lineLyrics
                                    )
                                )
                            )
                        }
                    },
                    modifier = Modifier
                )
            }
        }
    }
}

/**
 * One lyric line. Changes between lines are plain eased fades and a size change
 * without overshoot; nothing bounces, floats or glows.
 */
@Composable
private fun LyricLine(
    lyric: Lyrics,
    distance: Int,
    passed: Boolean,
    positionMs: LongState,
    fontSizeSp: Int,
    textAlign: TextAlign,
    onArtwork: Boolean,
    showTranslation: Boolean,
    showPhonetic: Boolean,
    isTapBlocked: () -> Boolean,
    onSeek: (Long) -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrent = distance == 0
    val transition = tween<Float>(LyricsLineStyle.TransitionMs)
    val alpha by animateFloatAsState(
        targetValue = LyricsLineStyle.alphaFor(distance, passed, onArtwork),
        animationSpec = transition,
        label = "lyricAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (isCurrent) 1f else LyricsLineStyle.inactiveScale(onArtwork),
        animationSpec = transition,
        label = "lyricScale"
    )
    val pivotX = when (textAlign) {
        TextAlign.Center -> 0.5f
        TextAlign.End, TextAlign.Right -> 1f
        else -> 0f
    }
    val contentColor = MaterialTheme.colorScheme.onSurface
    val mainSize = fontSizeSp * LyricsLineStyle.currentSizeFactor(onArtwork)
    val lyricsFont = LocalLyricsFont.current
    val mainStyle = MaterialTheme.typography.titleLargeEmphasized.copy(
        fontFamily = lyricsFont,
        fontSize = mainSize.sp,
        lineHeight = (mainSize * 1.3f).sp,
        textAlign = textAlign
    )
    val shadow = if (onArtwork) Shadow(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        offset = Offset(10f, 5f),
        blurRadius = 10f
    ) else null
    val ranges = remember(lyric) { LyricsKaraoke.wordCharRanges(lyric.lineLyrics, lyric.words) }
    val wordFill = isCurrent && !lyric.isTranslationOnly && lyric.hasWordTiming && LyricsKaraoke.canFill(ranges)
    val extraStyle = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = lyricsFont,
        fontSize = (fontSizeSp * LyricsLineStyle.ExtraSizeFactor).sp,
        lineHeight = (fontSizeSp * LyricsLineStyle.ExtraSizeFactor * 1.35f).sp,
        textAlign = textAlign,
        color = contentColor.copy(
            alpha = if (isCurrent) LyricsLineStyle.CurrentExtraAlpha else LyricsLineStyle.ExtraAlpha
        ),
        shadow = shadow
    )
    val phonetic = lyric.phonetic?.takeIf { showPhonetic }
    val translation = lyric.translation?.takeIf { showTranslation }
    val wordTap = !lyric.isTranslationOnly && lyric.hasWordTiming && LyricsKaraoke.canFill(ranges)
    val geometry = remember { TapGeometry() }
    var pressed by remember { mutableStateOf(false) }
    var pressedChar by remember { mutableIntStateOf(-1) }
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) LyricsLineStyle.PressedLineAlpha else 0f,
        animationSpec = tween(LyricsLineStyle.PressFadeMs),
        label = "lyricPress"
    )
    val highlight = MaterialTheme.colorScheme.onSurface
    val latestSeek by rememberUpdatedState(onSeek)
    val latestCopy by rememberUpdatedState(onCopy)
    val latestBlocked by rememberUpdatedState(isTapBlocked)
    val latestWordTap by rememberUpdatedState(wordTap)
    val seekTarget: (Int?) -> Long = { charIndex -> LyricsTapTarget.seekTargetMs(lyric, ranges, charIndex) }
    val latestTarget by rememberUpdatedState(seekTarget)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            // Quiet press feedback: a faint tint, no scaling or movement.
            .drawBehind { if (pressAlpha > 0f) drawRect(highlight.copy(alpha = pressAlpha)) }
            .onPlaced { geometry.line = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = { offset ->
                        val blocked = latestBlocked()
                        geometry.blocked = blocked
                        if (!blocked) {
                            pressed = true
                            pressedChar = if (latestWordTap) geometry.charAt(offset) ?: -1 else -1
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            pressedChar = -1
                        }
                    },
                    onTap = { offset ->
                        if (!geometry.blocked) {
                            val charIndex = if (latestWordTap) geometry.charAt(offset) else null
                            latestSeek(latestTarget(charIndex))
                        }
                    },
                    onLongPress = { if (!geometry.blocked) latestCopy() }
                )
            }
            .semantics {
                role = Role.Button
                onClick { latestSeek(latestTarget(null)); true }
                onLongClick { latestCopy(); true }
            }
            .padding(vertical = 8.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(pivotX, 0.5f)
            }

    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onPlaced { geometry.text = it }
                .drawBehind {
                    val layout = geometry.layout
                    val index = pressedChar
                    if (layout != null && index in 0 until layout.layoutInput.text.length) {
                        val box = layout.getBoundingBox(index)
                        val pad = LyricsLineStyle.PressedCharPadDp.dp.toPx()
                        drawRoundRect(
                            color = highlight.copy(alpha = LyricsLineStyle.PressedCharAlpha),
                            topLeft = Offset(box.left - pad, box.top),
                            size = Size(box.width + pad * 2f, box.height),
                            cornerRadius = CornerRadius(pad * 2f)
                        )
                    }
                }
        ) {
            Text(
                text = if (lyric.isTranslationOnly) stringResource(R.string.lyrics_labeled_translation, lyric.lineLyrics)
                    else lyric.lineLyrics,
                softWrap = true,
                maxLines = Int.MAX_VALUE,
                overflow = TextOverflow.Clip,
                style = mainStyle.copy(
                    color = if (wordFill) contentColor.copy(alpha = LyricsLineStyle.UnsungAlpha) else contentColor,
                    shadow = shadow
                ),
                onTextLayout = { geometry.layout = it },
                modifier = Modifier.fillMaxWidth().then(
                    if (wordFill) Modifier.drawWithContent {
                        drawContent()
                        val layout = geometry.layout ?: return@drawWithContent
                        val length = lyric.lineLyrics.length
                        if (length == 0) return@drawWithContent
                        val filled = LyricsKaraoke.filledChars(length, lyric.words, ranges, positionMs.longValue)
                        if (filled <= 0f) return@drawWithContent
                        if (filled >= length) {
                            drawText(layout, color = contentColor)
                            return@drawWithContent
                        }
                        val charIndex = filled.toInt().coerceIn(0, length - 1)
                        val fillLine = layout.getLineForOffset(charIndex)
                        val lineTop = layout.getLineTop(fillLine)
                        val lineBottom = layout.getLineBottom(fillLine)
                        if (lineTop > 0f) clipRect(bottom = lineTop) { drawText(layout, color = contentColor) }
                        val box = layout.getBoundingBox(charIndex)
                        val fraction = filled - charIndex
                        if (layout.getBidiRunDirection(charIndex) == ResolvedTextDirection.Rtl) {
                            clipRect(left = box.right - box.width * fraction, top = lineTop, bottom = lineBottom) {
                                drawText(layout, color = contentColor)
                            }
                        } else {
                            clipRect(right = box.left + box.width * fraction, top = lineTop, bottom = lineBottom) {
                                drawText(layout, color = contentColor)
                            }
                        }
                    } else Modifier
                )
            )
        }
        if (phonetic != null) {
            Text(text = stringResource(R.string.lyrics_labeled_phonetic, phonetic), style = extraStyle, modifier = Modifier.fillMaxWidth())
        }
        if (translation != null) {
            Text(text = stringResource(R.string.lyrics_labeled_translation, translation), style = extraStyle, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Tracks manual scrolling for auto-follow and tap handling. */
private class UserScrollTracker {
    var active by mutableStateOf(false)
    var lastEndMs: Long = Long.MIN_VALUE / 2
}

/**
 * Layout of one lyric line, kept outside Compose state so taps can map a touch
 * point to a character without causing recompositions.
 */
private class TapGeometry {
    var line: LayoutCoordinates? = null
    var text: LayoutCoordinates? = null
    var layout: TextLayoutResult? = null
    var blocked: Boolean = false

    /**
     * Character under [tap] (in line coordinates). The vertical position is clamped
     * into the text, so taps on the padding or the translation pick the closest
     * text row; horizontally the closest character center wins, so gaps never miss.
     */
    fun charAt(tap: Offset): Int? {
        val lineCoords = line ?: return null
        val textCoords = text ?: return null
        val result = layout ?: return null
        if (!lineCoords.isAttached || !textCoords.isAttached) return null
        val textLength = result.layoutInput.text.length
        if (textLength == 0) return null
        val local = textCoords.localPositionOf(lineCoords, tap)
        val maxY = (result.size.height - 1).toFloat().coerceAtLeast(0f)
        val row = result.getLineForVerticalPosition(local.y.coerceIn(0f, maxY))
        val start = result.getLineStart(row)
        val end = result.getLineEnd(row, visibleEnd = true).coerceAtMost(textLength)
        if (end <= start) return null
        val centers = (start until end).map { result.getBoundingBox(it).center.x }
        val nearest = LyricsTapTarget.nearestCharIndex(centers, local.x)
        return if (nearest < 0) null else start + nearest
    }
}

@Composable
fun DefaultEmptyLyricsScreen(
    musicState: MusicState,
    onNavigate: (Screen) -> Unit,
    onHandlePlayerActions: (PlayerActions) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current

    val lyricFilePicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->

            if (uri == null) return@rememberLauncherForActivityResult

            if (!LyricsSidecar.isSupportedLyricsName(uri.toString())) {
                Toast.makeText(
                    context,
                    resources.getString(R.string.not_a_lyric_file),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                onHandlePlayerActions(PlayerActions.LoadLyrics(uri))
            }
        }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = LyricsLayout.HorizontalPaddingDp.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        NoXFound(
            headlineText = R.string.no_lyrics_note,
            bodyText = R.string.no_lyrics_desc,
            icon = R.drawable.lyrics_filled
        )
        Spacer(10.dp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            FilledIconButton(
                onClick = {
                    val query =
                        "${musicState.track.title} ${musicState.track.artist} lyrics"
                    val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(SearchManager.QUERY, query)
                    }
                    context.startActivity(intent)
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.search),
                    contentDescription = null
                )
            }
            FilledIconButton(
                onClick = {
                    onNavigate(
                        Screen.MetadataEditor(
                            trackPath = musicState.track.path,
                            trackUri = musicState.track.uri.toString()
                        )
                    )
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.edit_filled),
                    contentDescription = null
                )
            }
            FilledIconButton(
                onClick = { lyricFilePicker.launch(arrayOf("*/*")) },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))
            ) {
                Icon(
                    painter = painterResource(R.drawable.resource_import),
                    contentDescription = null
                )
            }
        }
    }
}
