package c2cw.bymusic.core.data.auto

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidAutoPagingTest {
    @Test
    fun `paging handles normal requests and legacy unpaged requests`() {
        val tracks = (1..10).asSequence()
        assertEquals(listOf(4, 5, 6), pageLibraryItems(tracks, page = 1, pageSize = 3))
        assertEquals((1..10).toList(), pageLibraryItems(tracks, page = 0, pageSize = Int.MAX_VALUE))
    }

    @Test
    fun `invalid or overflowing pages do not return entire library`() {
        val tracks = (1..10).asSequence()
        assertEquals(emptyList<Int>(), pageLibraryItems(tracks, page = 0, pageSize = 0))
        assertEquals(emptyList<Int>(), pageLibraryItems(tracks, page = Int.MAX_VALUE, pageSize = 2))
    }
}
