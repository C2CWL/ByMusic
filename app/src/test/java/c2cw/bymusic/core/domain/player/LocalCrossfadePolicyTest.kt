package c2cw.bymusic.core.domain.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalCrossfadePolicyTest {
    @Test fun onlyExplicitlyLocalProvidersCanPrefetch() {
        fun local(scheme: String?, authority: String?, path: String?) =
            LocalCrossfadePolicy.isLocal(scheme, authority, path, "app.files")

        assertTrue(local("file", null, "/storage/music.mp3"))
        assertTrue(local("content", "media", "/external/audio/media/42"))
        assertTrue(local("content", "com.android.externalstorage.documents", "/document/primary%3AMusic%2Ffile.flac"))
        assertTrue(local("content", "app.files", "/cache/song.flac"))
        assertTrue(local("content", "com.android.providers.media.documents", "/document/audio%3A42"))
        assertTrue(local("content", "com.android.providers.downloads.documents", "/document/raw%3A%2Fstorage%2Fsong.flac"))
        assertFalse(local("content", "com.android.providers.downloads.documents", "/document/msf%3A42"))
        assertFalse(local("content", "com.android.providers.media.documents", "/document/video%3A42"))
        assertFalse(local("content", "cloud.provider", "/document/audio%3A42"))
        assertFalse(local("content", "media", "/picker/0/cloud.provider/media/42"))
        assertFalse(local("https", "media", "/external/audio/media/42"))
        assertFalse(local("file", "remote", "/music/song.mp3"))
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
        assertFalse(eligible(sourceAlbum = " A ", targetAlbum = "a"))
        assertTrue(eligible(sourceAlbum = "<unknown>", targetAlbum = "<unknown>"))
        assertTrue(eligible(sourceAlbum = " <UNKNOWN> ", targetAlbum = "<unknown>"))
        assertFalse(eligible(shuffle = true))
        assertFalse(eligible(repeatOne = true))
        assertFalse(eligible(speed = 1.2f))
    }

    @Test fun repeatAllCanWrapButAOneTrackQueueCannotFadeIntoItself() {
        assertTrue(LocalCrossfadePolicy.hasNextItem(0, 1, 2))
        assertTrue(LocalCrossfadePolicy.hasNextItem(1, 0, 2))
        assertFalse(LocalCrossfadePolicy.hasNextItem(0, 0, 1))
        assertFalse(LocalCrossfadePolicy.hasNextItem(0, -1, 2))
        assertFalse(LocalCrossfadePolicy.hasNextItem(0, 2, 2))
    }

    @Test fun gainProgressTracksOutgoingTimeAndStaysBounded() {
        assertEquals(0f, LocalCrossfadePolicy.progress(4_001L, 4_000L), 0f)
        assertEquals(0.5f, LocalCrossfadePolicy.progress(2_000L, 4_000L), 0f)
        assertEquals(1f, LocalCrossfadePolicy.progress(-10L, 4_000L), 0f)
    }

    @Test fun shorterTracksUseABoundedOverlapInsteadOfSilentlySkipping() {
        assertEquals(4_000L, LocalCrossfadePolicy.window(60_000L, 60_000L))
        assertEquals(2_500L, LocalCrossfadePolicy.window(5_000L, 60_000L))
        assertEquals(1_500L, LocalCrossfadePolicy.window(60_000L, 3_000L))
        assertEquals(0L, LocalCrossfadePolicy.window(60_000L, 900L))
        assertEquals(0L, LocalCrossfadePolicy.window(0L, 60_000L))
    }

    @Test fun gaplessPreloadDoesNotRunConcurrentlyWithCrossfadeOrForAnOnlinePair() {
        assertTrue(LocalCrossfadePolicy.gaplessPreload(enabled = true, hasLocalNext = true, willCrossfade = false))
        assertFalse(LocalCrossfadePolicy.gaplessPreload(enabled = true, hasLocalNext = true, willCrossfade = true))
        assertFalse(LocalCrossfadePolicy.gaplessPreload(enabled = true, hasLocalNext = false, willCrossfade = false))
        assertFalse(LocalCrossfadePolicy.gaplessPreload(enabled = false, hasLocalNext = true, willCrossfade = false))
    }
}
