package c2cw.bymusic.core.domain.online

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OnlineQualityPreferenceTest {
    @Test
    fun unknownKeyFallsBackToAuto() {
        assertEquals(OnlineQualityPreference.AUTO, OnlineQualityPreference.fromKey(null))
        assertEquals(OnlineQualityPreference.AUTO, OnlineQualityPreference.fromKey("bogus"))
        assertEquals(OnlineQualityPreference.HIGH_320, OnlineQualityPreference.fromKey("high_320"))
    }

    @Test
    fun autoUsesFullFallbackChain() {
        val request = OnlineQualityPreference.AUTO.qualityRequest()
        assertEquals(QualityRequest.Mode.AUTO_FROM_TOP, request.mode)
        assertEquals(QualityTier.HIRES, request.requested)
        assertFalse(QualityTier.SPATIAL in request.chain)
    }

    @Test
    fun concreteTierFallsBackButSpatialStaysExact() {
        val high = OnlineQualityPreference.HIGH_320.qualityRequest()
        assertEquals(QualityTier.LOSSY_320, high.requested)
        assertEquals(QualityRequest.Mode.PREFERRED_THEN_DOWN, high.mode)
        assertEquals(listOf(QualityTier.LOSSY_320, QualityTier.LOSSY_192, QualityTier.LOSSY_128, QualityTier.LOSSY_LOW), high.chain)

        val spatial = OnlineQualityPreference.SPATIAL.qualityRequest()
        assertEquals(QualityRequest.Mode.EXACT, spatial.mode)
        assertEquals(listOf(QualityTier.SPATIAL), spatial.chain)
    }
}
