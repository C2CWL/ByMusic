package c2cw.bymusic.feature.online

import c2cw.bymusic.feature.library.presentation.main.drawer.LocalLibraryDrawerPlacement
import android.content.Context
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import io.github.suqi8.coui.kmp.basic.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.material3.ExperimentalMaterial3Api
import io.github.suqi8.coui.kmp.basic.Button
import androidx.compose.material3.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import androidx.work.await
import c2cw.bymusic.core.designsystem.components.ListArtwork
import c2cw.bymusic.feature.playing.presentation.expand.LocalPlayerSheet
import c2cw.bymusic.core.data.plugin.MusicFreeChart
import c2cw.bymusic.core.data.plugin.MusicFreeSheetItem
import c2cw.bymusic.R
import com.sosauce.chocola.core.data.download.OnlineDownloadWorker
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.online.OnlineFavorites
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.domain.online.QualityRequest
import c2cw.bymusic.core.domain.online.QualityTier
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.presentation.components.MiniPlayerBarHost
import c2cw.bymusic.core.presentation.components.qualityLabelRes
import c2cw.bymusic.core.presentation.preferences.rememberOnlineFavorites
import c2cw.bymusic.core.presentation.preferences.rememberOnlineQuality
import c2cw.bymusic.feature.kugou.data.KUGOU_SOURCE
import c2cw.bymusic.feature.kugou.data.KugouShelf
import c2cw.bymusic.feature.kugou.presentation.KugouDiscoveryViewModel
import c2cw.bymusic.feature.kugou.presentation.KugouSectionStatus
import c2cw.bymusic.feature.kugou.presentation.discoveryShelves
import c2cw.bymusic.feature.kugou.presentation.kugouShelf
import org.koin.androidx.compose.koinViewModel
import android.content.ActivityNotFoundException
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.platform.LocalUriHandler
import c2cw.bymusic.feature.netease.NETEASE_SOURCE
import c2cw.bymusic.feature.netease.NeteaseContent
import c2cw.bymusic.feature.netease.NeteaseViewModel
import c2cw.bymusic.feature.netease.neteaseSongLink
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginInfo
import c2cw.bymusic.feature.recognition.presentation.RecognitionEntrySection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class OnlineTab { DISCOVER, CHARTS, RADIO, SEARCH }
private enum class CatalogSource { KUGOU, NETEASE, PLUGINS }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun SharedTransitionScope.OnlineMusicScreen(
    state: OnlineSearchUiState,
    onNavigateBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onDeleteHistoryTerm: (String) -> Unit,
    onClearHistory: () -> Unit,
    onRetry: () -> Unit,
    onSelectPlugin: (String) -> Unit,
    onLoadMore: () -> Unit,
    chartsAllowed: Boolean,
    onSelectChartPlugin: (String) -> Unit,
    onOpenChart: (MusicFreeChart) -> Unit,
    onCloseChart: () -> Unit,
    onRetryCharts: () -> Unit,
    onLoadMoreChartTracks: () -> Unit,
    discoverAllowed: Boolean,
    onSelectDiscoverPlugin: (String) -> Unit,
    onSelectDiscoverTag: (String) -> Unit,
    onOpenDiscoverSheet: (MusicFreeSheetItem) -> Unit,
    onCloseDiscoverSheet: () -> Unit,
    onRetryDiscover: () -> Unit,
    onLoadMoreDiscover: () -> Unit,
    onRetryDiscoverSheet: () -> Unit,
    onLoadMoreDiscoverSheet: () -> Unit,
    onPlay: (track: CuteTrack, queue: List<CuteTrack>) -> Unit,
    musicState: MusicState,
    onManagePlugins: () -> Unit,
    onKugouAccount: () -> Unit,
    recognitionPlugins: List<RecognitionPluginInfo> = emptyList(),
    onStartRecognition: () -> Unit = {},
    onOpenRecognitionHistory: () -> Unit = {},
    onOpenDrawer: (() -> Unit)? = null,
) {
    val focus = LocalFocusManager.current
    var selectedTab by rememberSaveable { mutableStateOf(OnlineTab.DISCOVER) }
    var catalog by rememberSaveable { mutableStateOf(CatalogSource.KUGOU) }
    var kugouQuery by rememberSaveable { mutableStateOf("") }
    val useKugou = catalog == CatalogSource.KUGOU
    val useNetease = catalog == CatalogSource.NETEASE
    val netease: NeteaseViewModel = koinViewModel()
    val neteaseDiscover by netease.discover.collectAsStateWithLifecycle()
    val neteaseCharts by netease.charts.collectAsStateWithLifecycle()
    val neteaseDetailState by netease.detail.collectAsStateWithLifecycle()
    val neteaseMatches by netease.search.collectAsStateWithLifecycle()
    val neteaseDetail = neteaseDetailState.takeIf { useNetease }
    var neteaseQuery by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(discoverAllowed, useNetease, selectedTab) {
        if (discoverAllowed && useNetease && (selectedTab == OnlineTab.DISCOVER || selectedTab == OnlineTab.CHARTS)) {
            netease.load(charts = selectedTab == OnlineTab.CHARTS)
        }
    }
    val kugou: KugouDiscoveryViewModel = koinViewModel()
    val sections by kugou.sections.collectAsStateWithLifecycle()
    val detail by kugou.detail.collectAsStateWithLifecycle()
    val hits by kugou.search.collectAsStateWithLifecycle()
    val kugouSession by kugou.sessionState.collectAsStateWithLifecycle()
    val account = kugouSession.user
    val kugouDetail = detail.takeIf { useKugou }
    var accountReady by remember { mutableStateOf(false) }
    LaunchedEffect(discoverAllowed, useKugou) {
        if (discoverAllowed && useKugou) accountReady = kugou.prepare()
    }
    LaunchedEffect(discoverAllowed, useKugou, selectedTab, kugouSession, accountReady) {
        if (!discoverAllowed || !useKugou) return@LaunchedEffect
        when (selectedTab) {
            OnlineTab.DISCOVER -> discoveryShelves.forEach { if (!it.needsLogin || (accountReady && account != null)) kugou.load(it) }
            OnlineTab.CHARTS -> kugou.load(KugouShelf.CHARTS)
            OnlineTab.RADIO -> kugou.load(KugouShelf.RADIO)
            OnlineTab.SEARCH -> Unit
        }
    }
    val chartPlugin = state.chartPlugins.firstOrNull { it.id == state.charts.pluginId }
        ?: state.chartPlugins.firstOrNull()
    val discoverPlugin = state.discoverPlugins.firstOrNull { it.id == state.discover.pluginId }
        ?: state.discoverPlugins.firstOrNull()
    val showCharts = catalog == CatalogSource.PLUGINS && selectedTab == OnlineTab.CHARTS && chartPlugin != null
    val showDiscover = catalog == CatalogSource.PLUGINS && selectedTab == OnlineTab.DISCOVER && discoverPlugin != null
    val chart = state.charts.chart.takeIf { showCharts }
    val discoverSheet = state.discover.detail?.takeIf { showDiscover }
    val playerOwnsBack = LocalPlayerSheet.current?.ownsBack == true
    BackHandler(enabled = (chart != null || discoverSheet != null || kugouDetail != null || neteaseDetail != null) && !playerOwnsBack) {
        if (neteaseDetail != null) netease.close() else if (kugouDetail != null) kugou.close() else if (chart != null) onCloseChart() else onCloseDiscoverSheet()
    }
    LaunchedEffect(showCharts, chartsAllowed, chartPlugin?.id) {
        if (showCharts && chartsAllowed && chartPlugin != null) onSelectChartPlugin(chartPlugin.id)
    }
    LaunchedEffect(showDiscover, discoverAllowed, discoverPlugin?.id) {
        if (showDiscover && discoverAllowed && discoverPlugin != null) onSelectDiscoverPlugin(discoverPlugin.id)
    }
    val searchList = rememberLazyListState()
    val chartsList = rememberLazyListState()
    val discoverList = rememberLazyListState()
    val chartDetailList = key(chart) { rememberLazyListState() }
    val discoverDetailList = key(discoverSheet?.sheet?.item?.get("id")?.toString()) { rememberLazyListState() }
    val kugouList = key(selectedTab, kugouDetail?.item?.id) { rememberLazyListState() }
    val neteaseList = key(selectedTab, neteaseDetail?.playlist?.id) { rememberLazyListState() }
    val listState = when {
        useNetease -> neteaseList
        useKugou -> kugouList
        chart != null -> chartDetailList
        discoverSheet != null -> discoverDetailList
        showCharts -> chartsList
        showDiscover -> discoverList
        else -> searchList
    }
    val activeId = musicState.track.mediaId
    val selected = state.selected
    val submittedQuery = state.submittedQuery
    fun canSubmit(term: String): Boolean = selected != null && term.isNotBlank() &&
        !(state.isLoading && term.trim() == submittedQuery)
    val submit: (String) -> Unit = { term ->
        if (canSubmit(term)) {
            focus.clearFocus()
            onSearch(term)
        }
    }
    val layoutDirection = LocalLayoutDirection.current
    val drawer = LocalLibraryDrawerPlacement.current
    val editorial = editorialColors()
    CompositionLocalProvider(LocalEditorialColors provides editorial) {
        Scaffold(
            containerColor = editorial.background,
            topBar = {
                val atRoot = chart == null && discoverSheet == null && kugouDetail == null && neteaseDetail == null
                val openDrawer = onOpenDrawer
                Column(drawer.pushed.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        EditorialIconAction(
                            if (atRoot && openDrawer != null) R.drawable.menu else R.drawable.back,
                            stringResource(if (atRoot && openDrawer != null) R.string.navigation else R.string.online_back),
                            when {
                                neteaseDetail != null -> netease::close
                                kugouDetail != null -> kugou::close
                                chart != null -> onCloseChart
                                discoverSheet != null -> onCloseDiscoverSheet
                                openDrawer != null -> openDrawer
                                else -> onNavigateBack
                            },
                        )
                        if (atRoot) {
                            val searchLabel = stringResource(when (catalog) {
                                CatalogSource.KUGOU -> R.string.kugou_search_hint
                                CatalogSource.NETEASE -> R.string.netease_search_hint
                                CatalogSource.PLUGINS -> R.string.online_search
                            })
                            if (selectedTab == OnlineTab.SEARCH && catalog != CatalogSource.PLUGINS) {
                                val query = if (useKugou) kugouQuery else neteaseQuery
                                val runSearch = {
                                    focus.clearFocus()
                                    if (useKugou) kugou.search(query) else netease.search(query)
                                }
                                BasicTextField(query, { if (useKugou) kugouQuery = it.take(100) else neteaseQuery = it.take(100) },
                                    modifier = Modifier.weight(1f)
                                        .semantics { contentDescription = searchLabel }, singleLine = true,
                                    textStyle = TextStyle(color = editorial.ink, fontSize = 14.sp),
                                    cursorBrush = SolidColor(editorial.accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        if (query.isNotBlank() && discoverAllowed) runSearch()
                                    }),
                                    decorationBox = { input ->
                                        Row(Modifier.heightIn(min = 46.dp).clip(RoundedCornerShape(9.dp))
                                            .background(editorial.panel).padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.weight(1f)) {
                                                if (query.isEmpty()) EditorialText(searchLabel, 13, color = editorial.muted, maxLines = 1)
                                                input()
                                            }
                                            EditorialIconAction(R.drawable.search, stringResource(R.string.online_search)) {
                                                if (query.isNotBlank() && discoverAllowed) runSearch()
                                            }
                                        }
                                    })
                            } else {
                                Row(Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(9.dp))
                                    .background(editorial.panel).clickable(role = Role.Button) { selectedTab = OnlineTab.SEARCH }
                                    .padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    EditorialIcon(R.drawable.search, null, Modifier.size(16.dp), editorial.muted)
                                    EditorialText(searchLabel, 13, color = editorial.muted, maxLines = 1)
                                }
                            }
                            if (recognitionPlugins.isNotEmpty()) EditorialIconAction(R.drawable.mic,
                                stringResource(R.string.recognition_title), onStartRecognition)
                        } else {
                            val title = neteaseDetail?.playlist?.name ?: kugouDetail?.item?.title ?: chart?.title ?: discoverSheet?.title.orEmpty()
                            EditorialText(title, 19, Modifier.weight(1f).semantics { heading() }, weight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                    if (atRoot) {
                        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            for (source in CatalogSource.entries) {
                                val title = stringResource(when (source) {
                                    CatalogSource.KUGOU -> R.string.kugou_brand
                                    CatalogSource.NETEASE -> R.string.netease_brand
                                    CatalogSource.PLUGINS -> R.string.kugou_plugin_sources
                                })
                                val active = catalog == source
                                Box(Modifier.heightIn(min = 46.dp).selectable(active, role = Role.Tab, onClick = {
                                    focus.clearFocus()
                                    catalog = source
                                    if (source != CatalogSource.KUGOU && selectedTab == OnlineTab.RADIO) selectedTab = OnlineTab.DISCOVER
                                }), contentAlignment = Alignment.Center) {
                                    EditorialText(title, 12, color = if (active) editorial.accent else editorial.muted,
                                        weight = if (active) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                            if (catalog == CatalogSource.PLUGINS) EditorialIconAction(R.drawable.extension,
                                stringResource(R.string.online_manage_plugins), onManagePlugins)
                        }
                        OnlineTabSelector(selectedTab, hasRadio = useKugou) { tab ->
                            if (tab != OnlineTab.SEARCH) focus.clearFocus()
                            selectedTab = tab
                        }
                    }
                }
            },
            bottomBar = {
                Box(drawer.pinnedFooter) { MiniPlayerBarHost(musicState = musicState) }
            }
        ) { padding ->
            // Bottom inset goes into contentPadding so results scroll under the glass bar.
            LazyColumn(
                state = listState,
                modifier = drawer.pushed
                    .fillMaxSize()
                    .padding(
                        top = padding.calculateTopPadding(),
                        start = padding.calculateStartPadding(layoutDirection),
                        end = padding.calculateEndPadding(layoutDirection)
                    ),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = padding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.Top
            ) {
                if (useKugou) {
                    if (!discoverAllowed) return@LazyColumn
                    when {
                        kugouDetail != null -> {
                            val tracks = kugouDetail.section.content?.songs.orEmpty()
                            if (tracks.isEmpty()) item {
                                KugouSectionStatus(kugouDetail.section) { kugou.open(kugouDetail.kind, kugouDetail.item) }
                            } else items(tracks, key = { it.mediaId }) { song ->
                                TrackRow(song, song.mediaId == activeId) { onPlay(song, tracks) }
                            }
                        }
                        selectedTab == OnlineTab.SEARCH -> {
                            if (hits == null) item {
                                EditorialText(stringResource(R.string.online_search_start_body), 13,
                                    Modifier.padding(top = 16.dp), color = editorial.muted)
                            }
                            hits?.let { result ->
                                val tracks = result.section.content?.songs.orEmpty()
                                if (tracks.isEmpty()) item { KugouSectionStatus(result.section) { kugou.search(result.term) } }
                                else items(tracks, key = { it.mediaId }) { song ->
                                    TrackRow(song, song.mediaId == activeId) { onPlay(song, tracks) }
                                }
                            }
                        }
                        else -> {
                            val shelves = when (selectedTab) {
                                OnlineTab.CHARTS -> listOf(KugouShelf.CHARTS)
                                OnlineTab.RADIO -> listOf(KugouShelf.RADIO)
                                else -> discoveryShelves
                            }
                            shelves.filter { !it.needsLogin || account != null || it == KugouShelf.DAILY }.forEach { shelf ->
                                kugouShelf(shelf, sections[shelf], account != null, onKugouAccount,
                                    { kugou.load(shelf, refresh = true) }, { kugou.open(shelf, it) }, onPlay)
                            }
                        }
                    }
                } else if (useNetease) {
                    if (!discoverAllowed) return@LazyColumn
                    when {
                        neteaseDetail != null -> neteaseTracksSection(neteaseDetail.content, activeId,
                            { netease.open(neteaseDetail.playlist) }, onPlay)
                        selectedTab == OnlineTab.SEARCH -> {
                            if (neteaseMatches == null) item {
                                EditorialText(stringResource(R.string.online_search_start_body), 13,
                                    Modifier.padding(top = 16.dp), color = editorial.muted)
                            }
                            neteaseMatches?.let { result ->
                                neteaseTracksSection(result.content, activeId, { netease.search(result.query) }, onPlay)
                            }
                        }
                        else -> {
                            val charts = selectedTab == OnlineTab.CHARTS
                            val content = if (charts) neteaseCharts else neteaseDiscover
                            val playlists = content?.items.orEmpty()
                            if (playlists.isEmpty()) item {
                                NeteaseStatus(content) { netease.load(charts, refresh = true) }
                            }
                            else items(playlists, key = { it.id }) { playlist ->
                                Row(Modifier.fillMaxWidth().clickable { netease.open(playlist) }.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ListArtwork(playlist.cover, null, Modifier.size(52.dp), 52.dp)
                                    EditorialText(playlist.name, 15, weight = FontWeight.SemiBold, maxLines = 2)
                                }
                            }
                        }
                    }
                } else when (selectedTab) {
                    OnlineTab.RADIO -> Unit
                    OnlineTab.CHARTS -> {
                        if (chartPlugin != null) {
                            if (chartsAllowed) {
                                chartItems(
                                    state, chartPlugin, activeId, onSelectChartPlugin,
                                    onOpenChart, onPlay, onRetryCharts, onLoadMoreChartTracks
                                )
                            }
                            if (chart != null) return@LazyColumn
                        } else {
                            item(contentType = "notice") {
                                OnlineNotice(
                                    stringResource(R.string.online_no_charts_source),
                                    stringResource(R.string.online_no_charts_source_body),
                                )
                            }
                        }
                    }
                    OnlineTab.DISCOVER -> {
                        if (discoverPlugin != null) {
                            if (discoverAllowed) {
                                discoverItems(
                                    state = state,
                                    plugin = discoverPlugin,
                                    activeId = activeId,
                                    onSelectPlugin = onSelectDiscoverPlugin,
                                    onSelectTag = onSelectDiscoverTag,
                                    onOpenSheet = onOpenDiscoverSheet,
                                    onPlay = onPlay,
                                    onRetry = onRetryDiscover,
                                    onLoadMore = onLoadMoreDiscover,
                                    onRetrySheet = onRetryDiscoverSheet,
                                    onLoadMoreSheet = onLoadMoreDiscoverSheet,
                                )
                            }
                            if (discoverSheet != null) return@LazyColumn
                        } else {
                            item(contentType = "notice") {
                                OnlineNotice(
                                    stringResource(R.string.online_no_discover_source),
                                    stringResource(R.string.online_no_discover_source_body),
                                )
                            }
                        }
                    }
                    OnlineTab.SEARCH -> {
                        when {
                            state.isLoadingPlugins -> item(contentType = "progress") { SearchProgress() }
                            selected == null -> item(contentType = "notice") {
                                OnlineNotice(
                                    title = stringResource(
                                        if (state.hasAnyPlugin) R.string.online_no_search_source else R.string.online_no_plugin_title
                                    ),
                                    body = stringResource(
                                        if (state.hasAnyPlugin) R.string.online_no_search_source_body else R.string.online_setup_body
                                    )
                                ) {
                                    Button(onClick = onManagePlugins) {
                                        Text(
                                            stringResource(
                                                if (state.hasAnyPlugin) R.string.online_manage_plugins else R.string.online_go_import
                                            )
                                        )
                                    }
                                }
                            }
                            else -> {
                                item(contentType = "search") {
                                    SearchPanel(
                                        query = state.query,
                                        selected = selected,
                                        plugins = state.plugins,
                                        onQueryChange = onQueryChange,
                                        onSelectPlugin = { id ->
                                            focus.clearFocus()
                                            onSelectPlugin(id)
                                        },
                                        canSearch = canSubmit(state.query),
                                        onSearch = { submit(state.query) },
                                    )
                                }
                                if (state.searchHistory.isNotEmpty()) {
                                    item(contentType = "searchHistory") {
                                        OnlineSearchHistory(
                                            terms = state.searchHistory,
                                            onSearch = submit,
                                            onRemove = onDeleteHistoryTerm,
                                            onClear = onClearHistory,
                                        )
                                    }
                                }
                                if (submittedQuery != null) {
                                    item(contentType = "heading") {
                                        Text(
                                            stringResource(R.string.online_results_for, submittedQuery),
                                            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    items(state.results, key = { it.mediaId }, contentType = { "track" }) { track ->
                                        TrackRow(
                                            track = track,
                                            active = track.mediaId == activeId,
                                            onClick = {
                                                focus.clearFocus()
                                                onPlay(track, state.results)
                                            }
                                        )
                                    }
                                    when {
                                        state.isLoading -> item(contentType = "progress") { SearchProgress() }
                                        state.error != null -> item(contentType = "notice") {
                                            Box(Modifier.padding(top = if (state.results.isEmpty()) 0.dp else 8.dp)) {
                                                OnlineNotice(stringResource(R.string.online_search_failed), state.error) {
                                                    Button(onClick = onRetry) {
                                                        Text(stringResource(R.string.online_retry))
                                                    }
                                                }
                                            }
                                        }
                                        state.results.isEmpty() && state.isEnd -> item(contentType = "notice") {
                                            OnlineNotice(stringResource(R.string.online_no_results), stringResource(R.string.online_no_results_body))
                                        }
                                        !state.isEnd -> item(contentType = "loadMore") {
                                            Button(onClick = onLoadMore, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                                Text(stringResource(R.string.online_load_more))
                                            }
                                        }
                                    }
                                } else if (state.searchHistory.isEmpty()) {
                                    item(contentType = "notice") {
                                        OnlineNotice(
                                            title = stringResource(R.string.online_search_start_title),
                                            body = stringResource(R.string.online_search_start_body),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (catalog == CatalogSource.PLUGINS) item(contentType = "recognition") {
                    RecognitionEntrySection(
                        plugins = recognitionPlugins,
                        onStart = onStartRecognition,
                        onOpenHistory = onOpenRecognitionHistory,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }
                item(contentType = "footer") {
                    EditorialText(
                        stringResource(
                            if (useKugou) R.string.kugou_footer
                            else if (useNetease) R.string.netease_footer
                            else if (selected == null && selectedTab == OnlineTab.SEARCH) R.string.plugins_statement
                            else R.string.online_footer
                        ),
                        12,
                        color = editorial.muted,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 16.dp)
                    )
                }
            }
        }
    }
}

private fun LazyListScope.discoverItems(
    state: OnlineSearchUiState,
    plugin: SearchablePlugin,
    activeId: String,
    onSelectPlugin: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onOpenSheet: (MusicFreeSheetItem) -> Unit,
    onPlay: (CuteTrack, List<CuteTrack>) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onRetrySheet: () -> Unit,
    onLoadMoreSheet: () -> Unit,
) {
    val discover = state.discover
    val detail = discover.detail
    if (detail != null) {
        itemsIndexed(
            detail.tracks,
            key = { _, track -> track.mediaId },
            contentType = { _, _ -> "discoverTrack" }
        ) { index, track ->
            TrackRow(
                track = track,
                active = track.mediaId == activeId,
                rank = index + 1,
                onClick = { onPlay(track, detail.tracks) },
            )
        }
        when {
            detail.loading -> item(contentType = "progress") { SearchProgress() }
            detail.failed -> item(contentType = "notice") {
                OnlineNotice(stringResource(R.string.online_sheet_failed), stringResource(R.string.online_sheet_failed_body)) {
                    Button(onClick = onRetrySheet) { Text(stringResource(R.string.online_retry)) }
                }
            }
            detail.tracks.isEmpty() && detail.isEnd -> item(contentType = "notice") {
                OnlineNotice(stringResource(R.string.online_sheet_empty), stringResource(R.string.online_no_results_body))
            }
            !detail.isEnd -> item(contentType = "loadMore") {
                Button(onClick = onLoadMoreSheet, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.online_load_more))
                }
            }
        }
        return
    }

    item(contentType = "source") {
        SourcePicker(state.discoverPlugins, plugin, R.string.online_discover_source, onSelectPlugin)
    }
    if (discover.pinned.isNotEmpty()) {
        item(key = "daily-header", contentType = "heading") {
            Text(
                stringResource(R.string.online_daily_recommendations),
                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        item(key = "daily-list", contentType = "discoverCards") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(discover.pinned, key = { it.item["id"].toString() }) { sheet ->
                    DiscoveryCard(sheet, Modifier.width(220.dp)) { onOpenSheet(sheet) }
                }
            }
        }
    }
    if (discover.tagGroups.isNotEmpty()) {
        item(key = "explore-header", contentType = "heading") {
            Text(
                stringResource(R.string.online_explore),
                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        discover.tagGroups.forEachIndexed { groupIndex, group ->
            if (group.title != null) {
                item(key = "tag-group-$groupIndex", contentType = "heading") {
                    Text(
                        group.title,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 6.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            item(key = "tag-row-$groupIndex", contentType = "tags") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(group.tags, key = { "tag-$groupIndex-${it.id}" }) { tag ->
                        FilterChip(
                            selected = tag.id == discover.selectedTagId,
                            onClick = { onSelectTag(tag.id) },
                            label = { Text(tag.title) },
                        )
                    }
                }
            }
        }
    }
    item(key = "sheets-header", contentType = "heading") {
        Text(
            stringResource(R.string.online_recommended_sheets),
            modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 8.dp).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
    items(discover.sheets, key = { it.item["id"].toString() }, contentType = { "discoverSheet" }) { sheet ->
        DiscoveryCard(sheet, Modifier.fillMaxWidth()) { onOpenSheet(sheet) }
    }
    when {
        discover.loading -> item(contentType = "progress") { SearchProgress() }
        discover.failed -> item(contentType = "notice") {
            OnlineNotice(stringResource(R.string.online_discover_failed), stringResource(R.string.online_discover_failed_body)) {
                Button(onClick = onRetry) { Text(stringResource(R.string.online_retry)) }
            }
        }
        discover.sheets.isEmpty() && discover.tagGroups.isEmpty() && discover.pinned.isEmpty() ->
            item(contentType = "notice") {
                OnlineNotice(stringResource(R.string.online_discover_empty), stringResource(R.string.online_discover_empty_body))
            }
        discover.sheets.isEmpty() && discover.isEnd && discover.tagGroups.isNotEmpty() ->
            item(contentType = "notice") {
                OnlineNotice(stringResource(R.string.online_no_results), stringResource(R.string.online_no_results_body))
            }
        !discover.isEnd -> item(contentType = "loadMore") {
            Button(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.online_load_more))
            }
        }
    }
}

@Composable
private fun DiscoveryCard(
    sheet: MusicFreeSheetItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
    ) {
        Row(
            Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.music_note), null, tint = colors.onSurfaceVariant)
                if (sheet.artwork != null) {
                    ListArtwork(sheet.artwork, null, Modifier.size(48.dp), 48.dp)
                }
            }
            Text(
                sheet.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyListScope.chartItems(
    state: OnlineSearchUiState,
    plugin: SearchablePlugin,
    activeId: String,
    onSelectPlugin: (String) -> Unit,
    onOpenChart: (MusicFreeChart) -> Unit,
    onPlay: (CuteTrack, List<CuteTrack>) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit
) {
    val charts = state.charts
    if (charts.chart == null) {
        item(contentType = "source") {
            SourcePicker(state.chartPlugins, plugin, R.string.online_chart_source, onSelectPlugin)
        }
        charts.groups.forEachIndexed { groupIndex, group ->
            if (group.title != null) {
                item(key = "chart-header-$groupIndex", contentType = "heading") {
                    Text(
                        group.title,
                        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
            itemsIndexed(
                group.charts,
                key = { index, _ -> "chart-$groupIndex-$index" },
                contentType = { _, _ -> "chart" }
            ) { _, chart ->
                ChartCard(chart, onClick = { onOpenChart(chart) })
            }
        }
    } else {
        itemsIndexed(charts.tracks, key = { _, track -> track.mediaId }, contentType = { _, _ -> "rankedTrack" }) { index, track ->
            TrackRow(track, active = track.mediaId == activeId, rank = index + 1) {
                onPlay(track, charts.tracks)
            }
        }
    }

    when {
        charts.loading || charts.pluginId != plugin.id -> item(contentType = "progress") { SearchProgress() }
        charts.failed -> item(contentType = "notice") {
            OnlineNotice(
                stringResource(R.string.online_charts_failed),
                stringResource(R.string.online_charts_failed_body)
            ) {
                Button(onClick = onRetry) { Text(stringResource(R.string.online_retry)) }
            }
        }
        (if (charts.chart == null) charts.groups.isEmpty() else charts.tracks.isEmpty()) ->
            item(contentType = "notice") {
                Text(
                    stringResource(if (charts.chart == null) R.string.online_no_charts else R.string.online_no_results),
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
        charts.chart != null && !charts.isEnd -> item(contentType = "loadMore") {
            Button(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.online_load_more))
            }
        }
    }
}

@Composable
private fun OnlineTabSelector(selectedTab: OnlineTab, hasRadio: Boolean, onSelect: (OnlineTab) -> Unit) {
    val colors = LocalEditorialColors.current
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        for (tab in OnlineTab.entries.filter { hasRadio || it != OnlineTab.RADIO }) {
            val label = when (tab) {
                OnlineTab.SEARCH -> R.string.online_search
                OnlineTab.DISCOVER -> R.string.online_discover
                OnlineTab.CHARTS -> R.string.online_charts
                OnlineTab.RADIO -> R.string.kugou_radio
            }
            val active = selectedTab == tab
            Box(Modifier.heightIn(min = 48.dp).selectable(active, role = Role.Tab, onClick = { onSelect(tab) }),
                contentAlignment = Alignment.Center) {
                EditorialText(stringResource(label), 15, Modifier.padding(bottom = 2.dp),
                    color = if (active) colors.accent else colors.ink, weight = if (active) FontWeight.Bold else FontWeight.Medium)
                if (active) Box(Modifier.align(Alignment.BottomStart).width(20.dp).height(3.dp)
                    .background(colors.accent, RoundedCornerShape(2.dp)))
            }
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
}

@Composable
private fun SourcePicker(
    plugins: List<SearchablePlugin>,
    selected: SearchablePlugin,
    @androidx.annotation.StringRes labelRes: Int,
    onSelect: (String) -> Unit,
    compact: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(labelRes, selected.name)
    val canSelect = plugins.size > 1
    if (compact) {
        val colors = MaterialTheme.colorScheme
        val shape = RoundedCornerShape(50)
        Box {
            Row(
                modifier = Modifier
                    .clip(shape)
                    .background(colors.surfaceContainer)
                    .then(if (canSelect) Modifier.clickable(role = Role.Button, onClick = { expanded = true }) else Modifier)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    label,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (canSelect) Icon(painterResource(R.drawable.arrow_down), null, Modifier.size(16.dp))
            }
            SourceMenu(plugins, selected, expanded, onDismiss = { expanded = false }, onSelect = onSelect)
        }
    } else if (!canSelect) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    } else {
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(label, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Icon(painterResource(R.drawable.arrow_down), null, Modifier.padding(start = 4.dp).size(16.dp))
            }
            SourceMenu(plugins, selected, expanded, onDismiss = { expanded = false }, onSelect = onSelect)
        }
    }
}

@Composable
private fun SourceMenu(
    plugins: List<SearchablePlugin>,
    selected: SearchablePlugin,
    expanded: Boolean,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        plugins.forEach { plugin ->
            DropdownMenuItem(
                text = { Text(plugin.name) },
                trailingIcon = if (plugin.id == selected.id) {
                    { Icon(painterResource(R.drawable.check_circle), null, tint = MaterialTheme.colorScheme.primary) }
                } else null,
                modifier = Modifier.semantics { this.selected = plugin.id == selected.id },
                onClick = {
                    onDismiss()
                    onSelect(plugin.id)
                },
            )
        }
    }
}

@Composable
private fun ChartCard(chart: MusicFreeChart, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.padding(vertical = 3.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .background(colors.surface).clickable(onClick = onClick).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(9.dp)).background(colors.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(R.drawable.music_note), null, tint = colors.onSurfaceVariant)
            if (chart.artwork != null) ListArtwork(chart.artwork, null, Modifier.size(56.dp), 56.dp)
        }
        Text(chart.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SearchPanel(
    query: String,
    selected: SearchablePlugin,
    plugins: List<SearchablePlugin>,
    onQueryChange: (String) -> Unit,
    onSelectPlugin: (String) -> Unit,
    canSearch: Boolean,
    onSearch: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val searchLabel = stringResource(R.string.online_search_placeholder)
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
        color = colors.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth().semantics {
                    contentDescription = searchLabel
                },
                decorationBox = { inner ->
                    Row(
                        Modifier.clip(RoundedCornerShape(16.dp)).background(colors.surfaceContainer).heightIn(min = 52.dp)
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(painterResource(R.drawable.search), null, tint = colors.onSurfaceVariant)
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text(
                                    stringResource(R.string.online_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            inner()
                        }
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(painterResource(R.drawable.close), stringResource(R.string.online_clear_query))
                            }
                        } else {
                            Spacer(Modifier.width(8.dp))
                        }
                    }
                }
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    SourcePicker(plugins, selected, R.string.online_search_source, onSelectPlugin, compact = true)
                }
                TextButton(
                    onClick = onSearch,
                    enabled = canSearch,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(painterResource(R.drawable.search), null, Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.online_search))
                }
            }
        }
    }
}

@Composable
private fun OnlineSearchHistory(
    terms: List<String>,
    onSearch: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val pill = RoundedCornerShape(50)
    Column(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.online_history_title),
                modifier = Modifier.weight(1f).padding(start = 4.dp).semantics { heading() },
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
            )
            TextButton(onClick = onClear) { Text(stringResource(R.string.online_history_clear)) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(terms, key = { it }) { term ->
                Row(
                    Modifier.clip(pill).background(colors.surfaceContainer),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .clickable(role = Role.Button, onClick = { onSearch(term) })
                            .heightIn(min = 48.dp)
                            .padding(start = 14.dp, end = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            term,
                            modifier = Modifier.widthIn(max = 182.dp),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { onRemove(term) }) {
                        Icon(
                            painterResource(R.drawable.close),
                            stringResource(R.string.online_history_remove, term),
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineNotice(title: String, body: String, action: @Composable () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
        color = colors.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
    ) {
        Row(
            Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier.size(36.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.music_note), null, Modifier.size(20.dp), tint = colors.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                action()
            }
        }
    }
}

@Composable
private fun SearchProgress() {
    Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun TrackRow(
    track: CuteTrack,
    active: Boolean,
    rank: Int? = null,
    onClick: () -> Unit
) {
    val colors = LocalEditorialColors.current
    val rowShape = RoundedCornerShape(8.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .then(if (active) Modifier.background(colors.accent.copy(alpha = .09f)) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(rowShape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (rank != null) {
                EditorialText(
                    rank.toString(), 12,
                    modifier = Modifier.width(30.dp),
                    color = if (active) colors.accent else colors.muted
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.panel),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.music_note), null, tint = colors.muted)
                if (track.artUri != null) {
                    ListArtwork(track.artUri, null, Modifier.size(48.dp), 48.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                EditorialText(
                    track.title, 14,
                    weight = FontWeight.SemiBold,
                    color = if (active) colors.accent else colors.ink,
                    maxLines = 1
                )
                val sub = remember(track.artist, track.album) {
                    listOf(track.artist, track.album).filter { it.isNotBlank() }.joinToString(" · ")
                }
                if (sub.isNotEmpty()) {
                    EditorialText(sub, 12, color = colors.muted, maxLines = 1)
                }
                val storedQuality by rememberOnlineQuality()
                val qualityLabel = stringResource(OnlineQualityPreference.fromKey(storedQuality).qualityLabelRes())
                EditorialText(stringResource(R.string.online_quality_label, qualityLabel), 11, color = colors.muted, maxLines = 1)
            }
            if (track.durationMillis > 0) {
                Spacer(Modifier.width(8.dp))
                val duration = remember(track.durationMillis) {
                    val total = track.durationMillis / 1000
                    "%d:%02d".format(total / 60, total % 60)
                }
                EditorialText(
                    duration, 12,
                    color = colors.muted
                )
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val id = remember(track.mediaId) { OnlineMediaId.parse(track.mediaId) }
            if (id != null && id.pluginId != NETEASE_SOURCE) TrackDownloadButton(track, id)
        }
        val context = LocalContext.current
        val favoriteValues = rememberOnlineFavorites()
        val isOnlineFavorite = remember(favoriteValues.value, track.mediaId) {
            OnlineFavorites.contains(favoriteValues.value, track.mediaId)
        }
        IconButton(
            onClick = {
                favoriteValues.value = OnlineFavorites.toggle(favoriteValues.value, track)
                Toast.makeText(
                    context,
                    if (isOnlineFavorite) R.string.online_favorite_removed else R.string.online_favorite_added,
                    Toast.LENGTH_SHORT
                ).show()
            }
        ) {
            Icon(
                painter = painterResource(if (isOnlineFavorite) R.drawable.favorite_filled else R.drawable.favorite),
                contentDescription = stringResource(if (isOnlineFavorite) R.string.online_favorite_remove else R.string.online_favorite_add),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun LazyListScope.neteaseTracksSection(
    content: NeteaseContent<CuteTrack>, activeId: String?, onRetry: () -> Unit,
    onPlay: (CuteTrack, List<CuteTrack>) -> Unit,
) {
    val tracks = content.items.orEmpty()
    if (tracks.isEmpty()) item { NeteaseStatus(content, onRetry) }
    else items(tracks, key = { it.mediaId }) { track ->
        val id = remember(track.mediaId) { OnlineMediaId.parse(track.mediaId) }
        val link = id?.let(::neteaseSongLink)
        val uriHandler = LocalUriHandler.current
        val context = LocalContext.current
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TrackRow(track, track.mediaId == activeId) { onPlay(track, tracks) } }
            if (link != null) EditorialAction(stringResource(R.string.netease_open_official), onClick = {
                try {
                    uriHandler.openUri(link)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.netease_no_browser, Toast.LENGTH_SHORT).show()
                } catch (_: IllegalArgumentException) {
                    Toast.makeText(context, R.string.netease_no_browser, Toast.LENGTH_SHORT).show()
                }
            })
        }
    }
}

@Composable
private fun NeteaseStatus(content: NeteaseContent<*>?, onRetry: () -> Unit) {
    val error = content?.error
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            error != null -> {
                EditorialText(stringResource(error), 13)
                EditorialAction(stringResource(R.string.online_retry), onClick = onRetry)
            }
            content?.items == null -> EditorialText(stringResource(R.string.online_editorial_loading), 13)
            else -> EditorialText(stringResource(R.string.netease_empty), 13)
        }
    }
}

private fun QualityTier?.downloadQualityLabelRes(): Int = when (this) {
    null -> R.string.online_download_quality_auto
    QualityTier.LOSSY_LOW -> R.string.online_download_quality_low
    QualityTier.LOSSY_128 -> R.string.online_download_quality_128
    QualityTier.LOSSY_192 -> R.string.online_download_quality_192
    QualityTier.LOSSY_320 -> R.string.online_download_quality_320
    QualityTier.LOSSLESS -> R.string.quality_lossless
    QualityTier.HIRES -> R.string.quality_hi_res
    QualityTier.SPATIAL -> R.string.online_download_quality_spatial
}

@Composable
private fun TrackDownloadButton(track: CuteTrack, id: OnlineMediaId) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val workFlow = remember(context, id) { OnlineDownloadWorker.observe(context, id) }
    val work by workFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    var enqueuing by remember(id) { mutableStateOf(false) }
    val active = enqueuing || work.any { !it.state.isFinished }
    // WorkManager keeps SUCCEEDED after the file is deleted. Only treat it as saved
    // when the URI written by the worker can still be opened.
    val savedUris = remember(work) {
        work.filter { it.state == WorkInfo.State.SUCCEEDED }
            .mapNotNull { it.outputData.getString(OnlineDownloadWorker.KEY_SAVED_URI) }
    }
    var saved by remember(context, id, savedUris) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(context, id, savedUris) {
        if (savedUris.isNotEmpty()) {
            saved = withContext(Dispatchers.IO) {
                savedUris.any { savedUriStillExists(context, it) }
            }
        }
    }
    val isSaved = saved == true
    val checkingSaved = saved == null && savedUris.isNotEmpty()
    val failed = work.any { it.state == WorkInfo.State.FAILED }

    var selectedTier by remember(id) { mutableStateOf<QualityTier?>(null) }
    var qualityMenuExpanded by remember(id) { mutableStateOf(false) }
    val label = when {
        active -> R.string.online_download_active
        isSaved -> R.string.online_download_saved
        failed -> R.string.online_download_retry
        else -> R.string.online_download_action
    }
    if (failed && !active && !isSaved && !checkingSaved) {
        val error = work.firstOrNull { it.state == WorkInfo.State.FAILED }
            ?.outputData?.getString(OnlineDownloadWorker.KEY_ERROR)
        Text(
            text = stringResource(when (error) {
                "no_verified_audio" -> R.string.online_download_no_audio
                "timed_out" -> R.string.online_download_timeout
                else -> R.string.online_download_failed
            }),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(
            onClick = { qualityMenuExpanded = true },
            enabled = !active && !isSaved && !checkingSaved
        ) {
            Text(
                stringResource(
                    R.string.online_download_quality_value,
                    stringResource(selectedTier.downloadQualityLabelRes())
                ),
                style = MaterialTheme.typography.labelMedium
            )
        }
        DropdownMenu(
            expanded = qualityMenuExpanded,
            onDismissRequest = { qualityMenuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.online_download_quality_auto)) },
                onClick = { selectedTier = null; qualityMenuExpanded = false }
            )
            QualityTier.entries.filter { it != QualityTier.SPATIAL }.forEach { tier ->
                DropdownMenuItem(
                    text = { Text(stringResource(tier.downloadQualityLabelRes())) },
                    onClick = { selectedTier = tier; qualityMenuExpanded = false }
                )
            }
        }
        IconButton(
            enabled = !active && !isSaved && !checkingSaved,
            onClick = {
                enqueuing = true
                scope.launch {
                    try {
                        val request = selectedTier?.let { QualityRequest.preferred(it) }
                            ?: QualityRequest.autoFromTop()
                        OnlineDownloadWorker.enqueue(
                            context, id, track.title, track.durationMillis.takeIf { it > 0 },
                            request,
                            artist = track.artist,
                            album = track.album,
                            artUri = track.artUri
                        ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        Toast.makeText(context, R.string.online_download_enqueue_failed, Toast.LENGTH_SHORT).show()
                    } finally {
                        enqueuing = false
                    }
                }
            }
        ) {
            if (active) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp).semantics { contentDescription = context.getString(label) },
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    painter = painterResource(if (isSaved) R.drawable.check_circle else R.drawable.down),
                    contentDescription = stringResource(label),
                    tint = if (failed && !isSaved) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun savedUriStillExists(context: Context, raw: String): Boolean {
    val uri = runCatching { Uri.parse(raw) }.getOrNull()?.takeUnless { it == Uri.EMPTY } ?: return false
    return runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { true } == true
    }.getOrDefault(false)
}
