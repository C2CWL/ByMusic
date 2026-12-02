package com.sosauce.chocola.core.data.online

import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.OnlinePlaybackUri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineLinkRetryPolicyTest {
    private val uri = OnlinePlaybackUri.of(OnlineMediaId("plugin", "song"))

    @Test
    fun `only plugin links rejected as unauthorized forbidden or gone are refreshed`() {
        for (status in listOf(401, 403, 410)) assertTrue(shouldRefreshOnlineLink(uri, status))
        for (status in listOf(404, 416, 429, 500, 503)) assertFalse(shouldRefreshOnlineLink(uri, status))
        assertFalse(shouldRefreshOnlineLink("https://example.invalid/audio.mp3", 403))
        assertFalse(shouldRefreshOnlineLink("content://media/external/audio/media/1", 403))
    }

    @Test
    fun `a load can spend its retry only once and completing it clears bookkeeping`() {
        val budget = OnlineLinkRetryBudget()
        assertFalse(budget.wasUsed(1))
        assertTrue(budget.tryUse(1))
        assertTrue(budget.wasUsed(1))
        assertFalse(budget.tryUse(1))
        assertTrue(budget.tryUse(2))
        budget.finish(1)
        assertFalse(budget.wasUsed(1))
        assertTrue(budget.wasUsed(2))
    }
}
