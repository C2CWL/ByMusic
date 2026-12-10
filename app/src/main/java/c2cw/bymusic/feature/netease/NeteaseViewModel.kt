package c2cw.bymusic.feature.netease

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class NeteaseContent<T>(val items: List<T>? = null, val error: Int? = null)
internal data class NeteaseDetail(val playlist: NeteasePlaylist, val content: NeteaseContent<CuteTrack> = NeteaseContent())
internal data class NeteaseSearch(val query: String, val content: NeteaseContent<CuteTrack> = NeteaseContent())

internal class NeteaseViewModel(private val catalog: NeteaseCatalog) : ViewModel() {
    private val _discover = MutableStateFlow<NeteaseContent<NeteasePlaylist>?>(null)
    val discover = _discover.asStateFlow()
    private val _charts = MutableStateFlow<NeteaseContent<NeteasePlaylist>?>(null)
    val charts = _charts.asStateFlow()
    private val _detail = MutableStateFlow<NeteaseDetail?>(null)
    val detail = _detail.asStateFlow()
    private val _search = MutableStateFlow<NeteaseSearch?>(null)
    val search = _search.asStateFlow()
    private var detailJob: Job? = null
    private var searchJob: Job? = null

    fun load(charts: Boolean, refresh: Boolean = false) {
        val target = if (charts) _charts else _discover
        if (target.value != null && !refresh) return
        target.value = NeteaseContent()
        viewModelScope.launch { target.value = fetch { catalog.playlists(charts) } }
    }

    fun open(playlist: NeteasePlaylist) {
        detailJob?.cancel()
        _detail.value = NeteaseDetail(playlist)
        detailJob = viewModelScope.launch { _detail.value = NeteaseDetail(playlist, fetch { catalog.tracks(playlist) }) }
    }

    fun close() {
        detailJob?.cancel()
        _detail.value = null
    }

    fun search(term: String) {
        val query = term.trim().take(100)
        if (query.isEmpty()) return
        searchJob?.cancel()
        _search.value = NeteaseSearch(query)
        searchJob = viewModelScope.launch { _search.value = NeteaseSearch(query, fetch { catalog.search(query) }) }
    }

    private suspend fun <T> fetch(block: suspend () -> List<T>): NeteaseContent<T> = try {
        NeteaseContent(items = block())
    } catch (e: NeteaseError) {
        NeteaseContent(error = e.resource)
    } catch (_: IllegalArgumentException) {
        NeteaseContent(error = R.string.netease_response_error)
    }
}
