package c2cw.bymusic.feature.kugou.data

import c2cw.bymusic.core.domain.online.QualityRequest
import c2cw.bymusic.core.domain.online.QualityTier
import c2cw.bymusic.core.domain.online.tryInOrder
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KugouQualityTierTest {
    @Test
    fun mapsQualityTiersToKugouValues() {
        assertEquals("64", QualityTier.LOSSY_LOW.kugouQuality())
        assertEquals("128", QualityTier.LOSSY_128.kugouQuality())
        assertEquals("192", QualityTier.LOSSY_192.kugouQuality())
        assertEquals("320", QualityTier.LOSSY_320.kugouQuality())
        assertEquals("flac", QualityTier.LOSSLESS.kugouQuality())
        assertEquals("hires", QualityTier.HIRES.kugouQuality())
        assertEquals("spatial", QualityTier.SPATIAL.kugouQuality())
    }

    @Test
    fun defaultQualityStaysExact128k() {
        val quality = kugouDefaultQuality()
        assertEquals(listOf(QualityTier.LOSSY_128), quality.chain)
        assertEquals(QualityRequest.Mode.EXACT, quality.mode)
    }

    @Test
    fun parsesServedTierFromResponseFields() {
        assertEquals(QualityTier.LOSSY_128, JSONObject().put("quality", "128").toString().kugouServedTier())
        assertEquals(QualityTier.LOSSY_320, JSONObject().put("bitrate", 320).toString().kugouServedTier())
        assertEquals(QualityTier.LOSSLESS, JSONObject().put("format", "FLAC").toString().kugouServedTier())
        assertEquals(QualityTier.HIRES, JSONObject().put("quality", "hi_res").toString().kugouServedTier())
        assertNull(JSONObject().put("quality", "unknown").toString().kugouServedTier())
    }

    @Test
    fun rejectsOnlyResponsesBelowTheRequestedTier() {
        assertTrue(JSONObject().put("quality", "320").toString().kugouServedTierAtLeast(QualityTier.LOSSY_192))
        assertTrue(JSONObject().put("quality", "flac").toString().kugouServedTierAtLeast(QualityTier.LOSSLESS))
        assertTrue(JSONObject().put("quality", "unknown").toString().kugouServedTierAtLeast(QualityTier.HIRES))
        assertEquals(false, JSONObject().put("quality", "128").toString().kugouServedTierAtLeast(QualityTier.LOSSY_192))
    }

    @Test
    fun qualityChainFallsBackToTheNextUsableTier() = runBlocking {
        val outcome = QualityRequest.preferred(QualityTier.LOSSY_320).tryInOrder<String> { tier: QualityTier ->
            if (tier == QualityTier.LOSSY_320) null else "url:${tier.name}"
        }!!
        assertEquals(QualityTier.LOSSY_192, outcome.tier)
        assertEquals("url:LOSSY_192", outcome.value)
        assertEquals("no result", outcome.attempts.first().error)
    }
}
