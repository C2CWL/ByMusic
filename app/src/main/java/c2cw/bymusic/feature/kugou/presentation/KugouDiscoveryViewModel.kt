package c2cw.bymusic.feature.kugou.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.feature.kugou.data.KugouAccount
import c2cw.bymusic.feature.kugou.data.KugouCatalog
import c2cw.bymusic.feature.kugou.data.KugouCollection
import c2cw.bymusic.feature.kugou.data.KugouError
import c2cw.bymusic.feature.kugou.data.KugouNotice
import c2cw.bymusic.feature.kugou.data.KugouShelf
import c2cw.bymusic.feature.kugou.data.KugouShelfContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal data class KugouSection(val content: KugouShelfContent? = null, val error: KugouNotice? = null)
internal data class KugouDetail(val item: KugouCollection, val kind: KugouShelf, val section: KugouSection = KugouSection())
internal data class KugouSearch(val term: String, val section: KugouSection = KugouSection())

internal class KugouDiscoveryViewModel(private val catalog: KugouCatalog, private val account: KugouAccount) : ViewModel() {
    private val _sections = MutableStateFlow<Map<KugouShelf, KugouSection>>(emptyMap())
    val sections = _sections.asStateFlow()
    private val _detail = MutableStateFlow<KugouDetail?>(null)
    val detail = _detail.asStateFlow()
    private val _search = MutableStateFlow<KugouSearch?>(null)
    val search = _search.asStateFlow()
    val sessionState = account.sessionState
    private val jobs = mutableMapOf<KugouShelf, Job>()
    private val slots = Semaphore(3)
    private var detailJob: Job? = null
    private var searchJob: Job? = null
    private var currentGeneration = sessionState.value.generation

    init {
        viewModelScope.launch {
            sessionState.collect { invalidateAccountShelves() }
        }
    }

    private fun invalidateAccountShelves() {
        val generation = sessionState.value.generation
        if (currentGeneration == generation) return
        currentGeneration = generation
        jobs.keys.filter { it.needsLogin }.forEach { jobs.remove(it)?.cancel() }
        _sections.update { map -> map.filterKeys { !it.needsLogin } }
    }

    private suspend fun <T> fetch(action: suspend () -> T, onError: (KugouNotice) -> Unit): T? = try {
        action()
    } catch (e: CancellationException) {
        throw e
    } catch (e: KugouError) {
        onError(KugouNotice(e.resource, e.args))
        null
    } catch (_: Exception) {
        onError(KugouNotice(R.string.kugou_invalid_response))
        null
    }

    suspend fun prepare(): Boolean = fetch({ account.load(); true }, {}) == true

    fun load(category: KugouShelf, refresh: Boolean = false) {
        // The screen and the collector can see a new session in either order.
        invalidateAccountShelves()
        val generation = currentGeneration
        fun isCurrent() = !category.needsLogin || generation == sessionState.value.generation
        if (!refresh && category in _sections.value) return
        jobs.remove(category)?.cancel()
        _sections.update { it + (category to KugouSection()) }
        jobs[category] = viewModelScope.launch {
            slots.withPermit {
                if (!isCurrent()) return@withPermit
                val content = fetch({ catalog.shelf(category) }) { error ->
                    if (isCurrent()) _sections.update { it + (category to KugouSection(error = error)) }
                }
                if (content != null && isCurrent()) {
                    _sections.update { it + (category to KugouSection(content)) }
                }
            }
        }
    }

    fun open(kind: KugouShelf, item: KugouCollection) {
        detailJob?.cancel()
        _detail.value = KugouDetail(item, kind)
        detailJob = viewModelScope.launch {
            val tracks = fetch({ catalog.collection(kind, item) }) { error ->
                _detail.value = KugouDetail(item, kind, KugouSection(error = error))
            }
            if (tracks != null) _detail.value = KugouDetail(item, kind, KugouSection(KugouShelfContent(songs = tracks)))
        }
    }
    fun close() {
        detailJob?.cancel()
        _detail.value = null
    }
    fun search(term: String) {
        val query = term.trim().take(100)
        if (query.isEmpty()) return
        searchJob?.cancel()
        _search.value = KugouSearch(query)
        searchJob = viewModelScope.launch {
            val tracks = fetch({ catalog.search(query) }) { error ->
                _search.value = KugouSearch(query, KugouSection(error = error))
            }
            if (tracks != null) _search.value = KugouSearch(query, KugouSection(KugouShelfContent(songs = tracks)))
        }
    }
}
