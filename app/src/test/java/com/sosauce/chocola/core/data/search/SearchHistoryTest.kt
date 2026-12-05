package com.sosauce.chocola.core.data.search

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHistoryTest {
    @Test fun recordTrimsAndPromotesCaseInsensitiveDuplicate() {
        val history = listOf("Moon", "sun")
        assertEquals(
            listOf("SUN", "Moon"),
            reduceSearchHistory(history, SearchHistoryChange.Record("  SUN ")),
        )
    }

    @Test fun historyKeepsOnlyTheMostRecentTwentyFiveNonBlankTerms() {
        val initial = (1..30).map { "song $it" }
        assertEquals((1..25).map { "song $it" }, normalizeSearchHistory(listOf("  ") + initial))
        assertEquals(
            listOf("latest") + initial.take(24),
            reduceSearchHistory(initial, SearchHistoryChange.Record("latest")),
        )
    }

    @Test fun removeAndClearDoNotMutateTheirInput() {
        val initial = listOf("Moon", "sun")
        assertEquals(listOf("sun"), reduceSearchHistory(initial, SearchHistoryChange.Remove(" moon ")))
        assertEquals(emptyList<String>(), reduceSearchHistory(initial, SearchHistoryChange.Clear))
        assertEquals(listOf("Moon", "sun"), initial)
    }

    @Test fun blankAndOverlongSearchesAreNotRetained() {
        val initial = listOf("Moon")
        assertEquals(initial, reduceSearchHistory(initial, SearchHistoryChange.Record("   ")))
        assertEquals(initial, reduceSearchHistory(initial, SearchHistoryChange.Record("x".repeat(4097))))
    }
}
