package c2cw.bymusic.feature.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandSplashPaceTest {
    @Test
    fun installsWithoutTheSettingUseStandardAndOffHasNoAnimation() {
        assertEquals(BrandSplashPace.Standard, BrandSplashPace.fromKey(null))
        assertEquals(BrandSplashPace.Standard, BrandSplashPace.fromKey("invalid"))
        for (pace in BrandSplashPace.entries) {
            assertEquals(pace, BrandSplashPace.fromKey(pace.key))
        }
        assertNull(BrandSplashPace.Off.timing(2000))
    }

    @Test
    fun presetsAndCustomLeaveTimeForTheFullyFormedArtwork() {
        assertEquals(1000, requireNotNull(BrandSplashPace.Fast.timing(2300)).totalMs)
        assertEquals(1600, requireNotNull(BrandSplashPace.Standard.timing(2300)).totalMs)
        assertEquals(2400, requireNotNull(BrandSplashPace.Slow.timing(2300)).totalMs)
        assertEquals(900, requireNotNull(BrandSplashPace.Custom.timing(Int.MIN_VALUE)).totalMs)
        assertEquals(3000, requireNotNull(BrandSplashPace.Custom.timing(Int.MAX_VALUE)).totalMs)
        for (ms in BrandSplashPace.MIN_MS..BrandSplashPace.MAX_MS) {
            val timing = requireNotNull(BrandSplashPace.Custom.timing(ms))
            assertEquals(ms, timing.revealMs + timing.wordmarkMs + timing.exitMs + timing.holdMs)
            assertTrue("Full artwork hold at ${ms}ms", timing.holdMs >= 280)
        }
    }
}
