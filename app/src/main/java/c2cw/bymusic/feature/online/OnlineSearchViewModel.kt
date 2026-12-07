package c2cw.bymusic.feature.online

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import c2cw.bymusic.core.data.plugin.MusicFreeChart
import c2cw.bymusic.core.data.plugin.MusicFreeChartGroup
import c2cw.bymusic.core.data.plugin.MusicFreeSheetItem
import c2cw.bymusic.core.data.plugin.MusicFreeSheetTag
import c2cw.bymusic.core.data.plugin.MusicFreeSheetTagGroup
import c2cw.bymusic.core.data.plugin.PluginManager
import c2cw.bymusic.core.data.plugin.PluginMusicService
import c2cw.bymusic.core.data.search.OnlineSearchHistoryStore
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.util.musicSearchSpacingAlternative
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A plugin that can be searched (it exports `search` and allows music search). */
data class SearchablePlugin(val id: String, val name: String)

data class OnlineChartsState(
    val pluginId: String? = null,
    val groups: List<MusicFreeChartGroup> = emptyList(),
    val chart: MusicFreeChart? = null,
    val tracks: List<CuteTrack> = emptyList(),
    val page: Int = 0,
    val isEnd: Boolean = true,
    val loading: Boolean = false,
    val failed: Boolean = false
)

data class OnlineSheetDetailState(
    val title: String = "",
    val sheet: MusicFreeSheetItem? = null,
    val tracks: List<CuteTrack> = emptyList(),
    val page: Int = 0,
    val isEnd: Boolean = true,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

data class OnlineDiscoverState(
    val pluginId: String? = null,
    val pinned: List<MusicFreeSheetItem> = emptyList(),
    val tagGroups: List<MusicFreeSheetTagGroup> = emptyList(),
    val selectedTagId: String? = null,
    val sheets: List<MusicFreeSheetItem> = emptyList(),
    val page: Int = 0,
    val isEnd: Boolean = true,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val detail: OnlineSheetDetailState? = null,
)

data class OnlineSearchUiState(
    /** Empty means: show the "import a plugin first" state, no search entry at all. */
    val plugins: List<SearchablePlugin> = emptyList(),
    val chartPlugins: List<SearchablePlugin> = emptyList(),
    val discoverPlugins: List<SearchablePlugin> = emptyList(),
    val charts: OnlineChartsState = OnlineChartsState(),
    val discover: OnlineDiscoverState = OnlineDiscoverState(),
    val isLoadingPlugins: Boolean = true,
    /** Imported plugins, including disabled or recognition-only plugins. */
    val hasAnyPlugin: Boolean = false,
    val selectedId: String? = null,
    val query: String = "",
    val results: List<CuteTrack> = emptyList(),
    val page: Int = 0,
    val isEnd: Boolean = true,
    val isLoading: Boolean = false,
    val error: String? = null,
    val submittedQuery: String? = null,
    internal val pluginQuery: String? = null,
    val searchHistory: List<String> = emptyList(),
) {
    val selected: SearchablePlugin?
        get() = plugins.firstOrNull { it.id == selectedId } ?: plugins.firstOrNull()
    val selectedDiscover: SearchablePlugin?
        get() = discoverPlugins.firstOrNull { it.id == discover.pluginId } ?: discoverPlugins.firstOrNull()
}

class OnlineSearchViewModel(
    private val manager: PluginManager,
    private val service: PluginMusicService,
    private val history: OnlineSearchHistoryStore,
) : ViewModel() {

    private val ui = MutableStateFlow(OnlineSearchUiState())
    private var job: Job? = null
    private var chartJob: Job? = null
    private var discoverJob: Job? = null
    private var sheetJob: Job? = null

    val state: StateFlow<OnlineSearchUiState> = combine(ui, manager.plugins, history.terms) { s, entries, recent ->
        val enabled = entries.filter { it.plugin.enabled }
        val searchable = enabled
            .filter { it.manifest.canSearchMusic }
            .map { SearchablePlugin(it.id, it.displayName) }
        val visible = if (s.selectedId != null && searchable.none { it.id == s.selectedId }) {
            s.clearSearch().copy(selectedId = null)
        } else {
            s
        }
        val chartPlugins = enabled.filter { it.manifest.has("getTopLists") }
            .map { SearchablePlugin(it.id, it.displayName) }
        val discoverPlugins = enabled.filter {
            it.manifest.has("getRecommendSheetTags") &&
                it.manifest.has("getRecommendSheetsByTag") &&
                it.manifest.has("getMusicSheetInfo")
        }.map { SearchablePlugin(it.id, it.displayName) }
        visible.copy(
            plugins = searchable,
            chartPlugins = chartPlugins,
            discoverPlugins = discoverPlugins,
            charts = s.charts.takeIf { charts -> chartPlugins.any { it.id == charts.pluginId } }
                ?: OnlineChartsState(),
            discover = s.discover.takeIf { discover -> discoverPlugins.any { it.id == discover.pluginId } }
                ?: OnlineDiscoverState(),
            hasAnyPlugin = entries.isNotEmpty(),
            searchHistory = recent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnlineSearchUiState())

    init {
        viewModelScope.launch {
            manager.ensureLoaded()
            ui.update { it.copy(isLoadingPlugins = false) }
            manager.plugins.collect { entries ->
                val chartId = ui.value.charts.pluginId
                if (chartId != null && entries.none { it.id == chartId && it.plugin.enabled && it.manifest.has("getTopLists") }) {
                    chartJob?.cancel()
                    ui.update { it.copy(charts = OnlineChartsState()) }
                }
                val discoverId = ui.value.discover.pluginId
                if (discoverId != null && entries.none {
                        it.id == discoverId && it.plugin.enabled &&
                            it.manifest.has("getRecommendSheetTags") &&
                            it.manifest.has("getRecommendSheetsByTag") &&
                            it.manifest.has("getMusicSheetInfo")
                    }
                ) {
                    discoverJob?.cancel()
                    sheetJob?.cancel()
                    ui.update { it.copy(discover = OnlineDiscoverState()) }
                }
                val id = ui.value.selectedId
                if (id != null && id != currentPluginId()) {
                    job?.cancel()
                    ui.update { state -> state.clearSearch().copy(selectedId = null) }
                }
            }
        }
    }

    fun showCharts(id: String) {
        if (ui.value.charts.pluginId == id) return
        loadChartGroups(id)
    }

    private fun loadChartGroups(id: String) {
        val current = OnlineChartsState(pluginId = id)
        loadCharts(current) {
            current.copy(groups = service.topLists(id))
        }
    }

    fun openChart(chart: MusicFreeChart) {
        val current = ui.value.charts
        loadChartTracks(current.copy(chart = chart, tracks = emptyList(), page = 0, isEnd = true))
    }

    fun closeChart() {
        chartJob?.cancel()
        ui.update { it.copy(charts = it.charts.copy(chart = null, tracks = emptyList(), loading = false, failed = false)) }
    }

    fun loadMoreChartTracks() {
        val current = ui.value.charts
        if (!current.loading && !current.isEnd) loadChartTracks(current)
    }

    fun retryCharts() {
        val current = ui.value.charts
        val id = current.pluginId ?: return
        if (current.chart == null) loadChartGroups(id) else loadChartTracks(current)
    }

    private fun loadChartTracks(current: OnlineChartsState) {
        val id = current.pluginId ?: return
        val chart = current.chart ?: return
        loadCharts(current) {
            val page = current.page + 1
            val result = service.topListDetail(
                id, chart.item, page = page, retainedTrackIds = current.tracks.mapTo(hashSetOf()) { it.mediaId },
            )
            val tracks = (current.tracks + result.tracks).distinctBy { it.mediaId }
            current.copy(tracks = tracks, page = page, isEnd = result.isEnd)
        }
    }

    private fun loadCharts(
        current: OnlineChartsState,
        fetch: suspend () -> OnlineChartsState
    ) {
        chartJob?.cancel()
        ui.update { it.copy(charts = current.copy(loading = true, failed = false)) }
        chartJob = viewModelScope.launch {
            try {
                val result = fetch()
                ensureActive()
                ui.update { it.copy(charts = result.copy(loading = false, failed = false)) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                ui.update { it.copy(charts = current.copy(loading = false, failed = true)) }
            }
        }
    }

    fun showDiscover(id: String) {
        if (ui.value.discover.pluginId == id) return
        sheetJob?.cancel()
        loadDiscoverTags(OnlineDiscoverState(pluginId = id))
    }

    private fun loadDiscoverTags(current: OnlineDiscoverState) {
        val id = current.pluginId ?: return
        discoverJob?.cancel()
        ui.update {
            it.copy(
                discover = current.copy(
                    pinned = emptyList(),
                    tagGroups = emptyList(),
                    selectedTagId = null,
                    sheets = emptyList(),
                    page = 0,
                    isEnd = true,
                    loading = true,
                    failed = false,
                    detail = null,
                )
            )
        }
        discoverJob = viewModelScope.launch {
            try {
                val result = service.recommendSheetTags(id)
                ensureActive()
                val firstTag = result.groups.asSequence().flatMap { it.tags.asSequence() }.firstOrNull()
                if (firstTag == null) {
                    ui.update {
                        it.copy(
                            discover = it.discover.copy(
                                pinned = result.pinned,
                                tagGroups = result.groups,
                                loading = false,
                            )
                        )
                    }
                    return@launch
                }
                val sheets = service.recommendSheetsByTag(id, firstTag, page = 1)
                ensureActive()
                ui.update {
                    it.copy(
                        discover = it.discover.copy(
                            pinned = result.pinned,
                            tagGroups = result.groups,
                            selectedTagId = firstTag.id,
                            sheets = sheets.sheets,
                            page = 1,
                            isEnd = sheets.isEnd,
                            loading = false,
                            failed = false,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                ui.update { it.copy(discover = it.discover.copy(loading = false, failed = true)) }
            }
        }
    }

    fun selectDiscoverTag(id: String) {
        val current = ui.value.discover
        if (current.selectedTagId == id && current.sheets.isNotEmpty()) return
        val tag = current.tag(id) ?: return
        loadDiscoverSheets(current, tag)
    }

    private fun loadDiscoverSheets(current: OnlineDiscoverState, tag: MusicFreeSheetTag) {
        val pluginId = current.pluginId ?: return
        discoverJob?.cancel()
        ui.update {
            it.copy(
                discover = current.copy(
                    selectedTagId = tag.id,
                    sheets = emptyList(),
                    page = 0,
                    isEnd = true,
                    loading = true,
                    failed = false,
                )
            )
        }
        discoverJob = viewModelScope.launch {
            try {
                val result = service.recommendSheetsByTag(pluginId, tag, page = 1)
                ensureActive()
                ui.update {
                    it.copy(
                        discover = it.discover.copy(
                            sheets = result.sheets,
                            page = 1,
                            isEnd = result.isEnd,
                            loading = false,
                            failed = false,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                ui.update { it.copy(discover = it.discover.copy(loading = false, failed = true)) }
            }
        }
    }

    fun retryDiscover() {
        val current = ui.value.discover
        if (current.pinned.isEmpty() && current.tagGroups.isEmpty()) {
            loadDiscoverTags(current)
            return
        }
        val tag = current.tag(current.selectedTagId) ?: run {
            loadDiscoverTags(current)
            return
        }
        loadDiscoverSheets(current, tag)
    }

    fun loadMoreDiscover() {
        val current = ui.value.discover
        if (current.loading || current.isEnd || current.page == 0) return
        val pluginId = current.pluginId ?: return
        val tag = current.tag(current.selectedTagId) ?: return
        val page = current.page + 1
        discoverJob?.cancel()
        ui.update { it.copy(discover = it.discover.copy(loading = true, failed = false)) }
        discoverJob = viewModelScope.launch {
            try {
                val result = service.recommendSheetsByTag(pluginId, tag, page)
                ensureActive()
                ui.update { s ->
                    val merged = (s.discover.sheets + result.sheets).distinctBy { it.item["id"].toString() }
                    s.copy(
                        discover = s.discover.copy(
                            sheets = merged,
                            page = page,
                            isEnd = result.isEnd || merged.size == s.discover.sheets.size,
                            loading = false,
                            failed = false,
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                ui.update { it.copy(discover = it.discover.copy(loading = false, failed = true)) }
            }
        }
    }

    fun openDiscoverSheet(sheet: MusicFreeSheetItem) {
        val pluginId = ui.value.discover.pluginId ?: return
        val detail = OnlineSheetDetailState(title = sheet.title, sheet = sheet)
        loadSheet(pluginId, detail)
    }

    fun closeDiscoverSheet() {
        sheetJob?.cancel()
        ui.update { it.copy(discover = it.discover.copy(detail = null)) }
    }

    fun retryDiscoverSheet() {
        val pluginId = ui.value.discover.pluginId ?: return
        val detail = ui.value.discover.detail ?: return
        loadSheet(pluginId, detail)
    }

    fun loadMoreDiscoverSheet() {
        val pluginId = ui.value.discover.pluginId ?: return
        val detail = ui.value.discover.detail ?: return
        if (detail.loading || detail.isEnd || detail.page == 0) return
        loadSheet(pluginId, detail)
    }

    private fun loadSheet(pluginId: String, current: OnlineSheetDetailState) {
        val sheet = current.sheet ?: return
        sheetJob?.cancel()
        val page = current.page + 1
        ui.update {
            it.copy(discover = it.discover.copy(detail = current.copy(loading = true, failed = false)))
        }
        sheetJob = viewModelScope.launch {
            try {
                val result = service.sheetInfo(
                    pluginId, sheet, page, retainedTrackIds = current.tracks.mapTo(hashSetOf()) { it.mediaId },
                )
                ensureActive()
                ui.update { s ->
                    val merged = (current.tracks + result.tracks).distinctBy { it.mediaId }
                    s.copy(
                        discover = s.discover.copy(
                            detail = s.discover.detail?.copy(
                                tracks = merged,
                                page = page,
                                isEnd = result.isEnd,
                                loading = false,
                                failed = false,
                            )
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                ui.update {
                    it.copy(
                        discover = it.discover.copy(
                            detail = it.discover.detail?.copy(loading = false, failed = true)
                        )
                    )
                }
            }
        }
    }

    private fun OnlineDiscoverState.tag(id: String?): MusicFreeSheetTag? =
        tagGroups.asSequence().flatMap { it.tags.asSequence() }.firstOrNull { it.id == id }

    fun setQuery(query: String) {
        if (query.isBlank()) job?.cancel()
        ui.update { state ->
            if (query.isBlank()) state.clearSearch().copy(query = query) else state.copy(query = query)
        }
    }

    fun select(id: String) {
        if (currentPluginId() == id) return
        job?.cancel()
        ui.update { it.clearSearch().copy(selectedId = id) }
        submit(ui.value.query, record = false)
    }

    fun search(term: String) = submit(term, record = true)

    fun removeSearchHistory(term: String) = history.remove(term)
    fun clearSearchHistory() = history.clear()

    private fun submit(term: String, record: Boolean) {
        val pluginId = currentPluginId() ?: return
        val s = ui.value
        val query = term.trim()
        if (query.isEmpty() || (s.isLoading && s.selectedId == pluginId && s.submittedQuery == query)) return
        ui.update { it.copy(query = term) }
        if (record) history.record(query)
        load(pluginId, query, page = 1, append = false)
    }

    fun loadMore() {
        val s = ui.value
        val query = s.submittedQuery ?: return
        val pluginId = currentPluginId() ?: return
        if (s.selectedId != pluginId || s.isLoading || s.isEnd || s.page == 0) return
        load(pluginId, query, page = s.page + 1, append = true)
    }

    fun retry() {
        val s = ui.value
        val query = s.submittedQuery ?: return
        val pluginId = currentPluginId() ?: return
        if (s.selectedId != pluginId || s.error == null || s.isLoading) return
        load(pluginId, query, page = s.page + 1, append = s.page > 0)
    }

    private fun OnlineSearchUiState.clearSearch() = copy(
        submittedQuery = null, pluginQuery = null, results = emptyList(), page = 0, isEnd = true, isLoading = false, error = null
    )

    /** Reads [ui] directly so a just-made selection is seen before [state] recombines. */
    private fun currentPluginId(): String? {
        val ids = manager.plugins.value
            .filter { it.plugin.enabled && it.manifest.canSearchMusic }
            .map { it.id }
        return ui.value.selectedId?.takeIf { it in ids } ?: ids.firstOrNull()
    }

    private fun load(pluginId: String, query: String, page: Int, append: Boolean) {
        job?.cancel()
        val retainedTrackIds = if (append) ui.value.results.mapTo(hashSetOf()) { it.mediaId } else emptySet()
        val actualQuery = if (append) ui.value.pluginQuery ?: query else query
        ui.update { state ->
            val next = if (append) state else state.clearSearch()
            next.copy(isLoading = true, error = null, selectedId = pluginId, submittedQuery = query)
        }
        job = viewModelScope.launch {
            try {
                var resolvedQuery = actualQuery
                var result = service.searchMusic(pluginId, actualQuery, page, retainedTrackIds)
                val alternative = query.musicSearchSpacingAlternative()
                if (!append && page == 1 && result.tracks.isEmpty() && alternative != null) {
                    ensureActive()
                    val alternativeResult = service.searchMusic(pluginId, alternative, page, retainedTrackIds)
                    if (alternativeResult.tracks.isNotEmpty()) {
                        result = alternativeResult
                        resolvedQuery = alternative
                    }
                }
                ensureActive()
                ui.update { s ->
                    val merged = (if (append) s.results + result.tracks else result.tracks).distinctBy { it.mediaId }
                    s.copy(
                        results = merged,
                        page = page,
                        pluginQuery = resolvedQuery,
                        isEnd = result.isEnd,
                        isLoading = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ensureActive()
                ui.update { it.copy(isLoading = false, error = e.message?.takeIf { it.isNotBlank() } ?: "搜索失败") }
            }
        }
    }
}
