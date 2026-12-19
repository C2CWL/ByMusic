package c2cw.bymusic.core.presentation.player

import c2cw.bymusic.core.domain.model.CuteTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueueEditsTest {
    @Test fun absentTrackDoesNotDisplaceAnUnrelatedItem() {
        assertEquals(NextEdit(null, 1), planNext(listOf("C", "E", "A"), 0, "B"))
    }

    @Test fun appendAtEndOrIntoEmptyQueue() {
        assertEquals(NextEdit(null, 0), planNext(emptyList(), -1, "B"))
        assertEquals(NextEdit(null, 2), planNext(listOf("A", "C"), 1, "B"))
    }

    @Test fun movingExistingItemsAccountsForIndexShift() {
        val ids = listOf("A", "B", "C", "D")
        assertEquals(NextEdit(0, 2), planNext(ids, 2, "A"))
        assertEquals(NextEdit(3, 2), planNext(ids, 1, "D"))
        assertNull(planNext(ids, 1, "B"))
        assertNull(planNext(ids, -1, "D"))
    }

    @Test fun preferUpcomingCopy() {
        assertEquals(NextEdit(2, 2), planNext(listOf("A", "B", "A"), 1, "A"))
    }

    @Test fun deduplicateWithinBatchAndAgainstQueueById() {
        val b = CuteTrack(mediaId = "B")
        assertEquals(listOf(b), queueAdditions(listOf("A"), listOf(
            CuteTrack(mediaId = "A", isFavorite = true), b, b.copy(artUri = "new")
        )))
    }
}
