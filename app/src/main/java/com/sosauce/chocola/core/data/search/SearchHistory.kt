package com.sosauce.chocola.core.data.search

import java.util.Locale

private const val MAX_TERMS = 25
private const val MAX_TERM_LENGTH = 4_096

internal sealed interface SearchHistoryChange {
    data class Record(val term: String) : SearchHistoryChange
    data class Remove(val term: String) : SearchHistoryChange
    data object Clear : SearchHistoryChange
}

internal fun normalizeSearchHistory(terms: List<String>): List<String> =
    terms.asSequence()
        .map(String::trim)
        .filter { it.isNotEmpty() && it.length <= MAX_TERM_LENGTH }
        .distinctBy(String::searchKey)
        .take(MAX_TERMS)
        .toList()

internal fun reduceSearchHistory(terms: List<String>, change: SearchHistoryChange): List<String> =
    when (change) {
        is SearchHistoryChange.Record -> normalizeSearchHistory(listOf(change.term) + terms)
        is SearchHistoryChange.Remove -> terms.filterNot { it.searchKey() == change.term.searchKey() }
        SearchHistoryChange.Clear -> emptyList()
    }

private fun String.searchKey(): String = trim().lowercase(Locale.ROOT)
