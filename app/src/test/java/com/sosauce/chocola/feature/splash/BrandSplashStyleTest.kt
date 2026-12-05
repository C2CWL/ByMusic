package com.sosauce.chocola.feature.splash

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BrandSplashStyleTest {
    @Test
    fun unknownAndUnsetPreferencesKeepClassic() {
        assertEquals(BrandSplashStyle.Classic, BrandSplashStyle.fromKey(null))
        assertEquals(BrandSplashStyle.Classic, BrandSplashStyle.fromKey("future_style"))
        assertEquals(BrandSplashStyle.entries.size, BrandSplashStyle.entries.map { it.key }.toSet().size)
        BrandSplashStyle.entries.forEach { assertEquals(it, BrandSplashStyle.fromKey(it.key)) }
    }

    @Test
    fun addedArtworkStartsInvisibleAndFinishesWithNoBackwardStep() {
        val values = (0..100).map { BrandSplashStyle.artworkAlpha(it / 100f) }
        assertEquals(0f, values.first(), 0f)
        assertEquals(1f, values.last(), 0f)
        assertTrue(values.zipWithNext().all { (from, to) -> to >= from && to - from < 0.02f })
    }

    @Test
    fun wordmarkDoesNotFlashAtHandoff() {
        assertEquals(0f, BrandSplashStyle.wordmarkAlpha(0f), 0f)
        assertEquals(0f, BrandSplashStyle.wordmarkAlpha(0.38f), 0f)
        assertEquals(0.5f, BrandSplashStyle.wordmarkAlpha(0.655f), 0.001f)
        assertEquals(1f, BrandSplashStyle.wordmarkAlpha(1f), 0f)
    }
}
