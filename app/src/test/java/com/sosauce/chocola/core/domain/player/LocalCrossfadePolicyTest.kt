package com.sosauce.chocola.core.domain.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCrossfadePolicyTest {
    @Test fun onlyExplicitlyLocalProvidersCanPrefetch() {
        assertTrue(LocalCrossfadePolicy.isLocal("file", null, "app.files"))
        assertTrue(LocalCrossfadePolicy.isLocal("content", "media", "app.files"))
        assertTrue(LocalCrossfadePolicy.isLocal("content", "com.android.externalstorage.documents", "app.files"))
        assertTrue(LocalCrossfadePolicy.isLocal("content", "app.files", "app.files"))
        assertFalse(LocalCrossfadePolicy.isLocal("content", "cloud.provider", "app.files"))
        assertFalse(LocalCrossfadePolicy.isLocal("https", "media", "app.files"))
        assertFalse(LocalCrossfadePolicy.isLocal("file", "remote", "app.files"))
    }

    @Test fun overlapSkipsSameTrackAlbumShuffleRepeatOneAndVariableSpeed() {
        fun eligible(source: String = "one", target: String = "two", sourceAlbum: String = "A",
                     targetAlbum: String = "B", shuffle: Boolean = false, repeatOne: Boolean = false,
                     speed: Float = 1f) =
            LocalCrossfadePolicy.eligible(source, target, sourceAlbum, targetAlbum, shuffle, repeatOne, speed)
        assertTrue(eligible())
        assertTrue(eligible(sourceAlbum = "", targetAlbum = ""))
        assertFalse(eligible(target = "one"))
        assertFalse(eligible(targetAlbum = "a"))
        assertFalse(eligible(shuffle = true))
        assertFalse(eligible(repeatOne = true))
        assertFalse(eligible(speed = 1.2f))
    }

    @Test fun gainProgressTracksOutgoingTimeAndStaysBounded() {
        assertEquals(0f, LocalCrossfadePolicy.progress(4_001L, 4_000L), 0f)
        assertEquals(0.5f, LocalCrossfadePolicy.progress(2_000L, 4_000L), 0f)
        assertEquals(1f, LocalCrossfadePolicy.progress(-10L, 4_000L), 0f)
    }
}
