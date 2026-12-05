package com.sosauce.chocola.core.data.search

import android.content.Context
import android.util.AtomicFile
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/** App-private history: deliberately excluded from Android and app backups. */
class OnlineSearchHistoryStore(context: Context, appScope: CoroutineScope) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "online-search-history.json"))
    private val changes = Channel<SearchHistoryChange>(Channel.UNLIMITED)
    private val _terms = MutableStateFlow<List<String>>(emptyList())
    val terms = _terms.asStateFlow()

    init {
        // A singleton, single writer keeps operations ordered, even if the Online screen is closed.
        appScope.launch {
            _terms.value = read()
            for (change in changes) {
                val updated = reduceSearchHistory(_terms.value, change)
                val changed = updated != _terms.value
                _terms.value = updated
                if (changed || change == SearchHistoryChange.Clear) persist(updated)
            }
        }
    }

    fun record(term: String) { changes.trySend(SearchHistoryChange.Record(term)) }
    fun remove(term: String) { changes.trySend(SearchHistoryChange.Remove(term)) }
    fun clear() { changes.trySend(SearchHistoryChange.Clear) }

    private fun read(): List<String> = runCatching {
        normalizeSearchHistory(Json.decodeFromString<List<String>>(file.readFully().decodeToString()))
    }.getOrDefault(emptyList())

    private fun persist(terms: List<String>) {
        val output = runCatching { file.startWrite() }.getOrNull() ?: return
        try {
            output.write(Json.encodeToString(terms).encodeToByteArray())
            file.finishWrite(output)
        } catch (_: Exception) {
            file.failWrite(output)
        }
    }
}
