package c2cw.bymusic.feature.kugou.data

import c2cw.bymusic.core.domain.online.OnlineUrlPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class KugouSessionAndStreamsTest {
    @Test
    fun renewingTheSameUserStillChangesTheSessionGeneration() {
        val signedIn = KugouSessionState().replacedBy("42")
        val renewed = signedIn.replacedBy("42")
        assertEquals(signedIn.user, renewed.user)
        assertNotEquals(signedIn.generation, renewed.generation)
        assertEquals(KugouSessionState(null, 3), renewed.replacedBy(null))
    }

    @Test
    fun readsExplicitAudioFieldsInBothEnvelopeShapes() {
        val json = """
            {"url":[" https://media.example/primary.mp3 ", false, null],
             "data":{"play_url":"https://media.example/alternate.mp3",
                     "backup_url":["https://media.example/primary.mp3", "https://media.example/backup.mp3"]}}
        """.trimIndent()
        assertEquals(
            listOf("https://media.example/primary.mp3", "https://media.example/alternate.mp3",
                "https://media.example/backup.mp3"),
            kugouStreamCandidates(json),
        )
    }

    @Test
    fun doesNotTreatOtherUrlsOrErrorMetadataAsAudio() {
        val json = """{"data":{"cover":"https://media.example/cover.jpg","url":{"href":"https://media.example/not-audio"}}}"""
        assertEquals(emptyList<String>(), kugouStreamCandidates(json))
    }

    @Test
    fun keepsCleartextCandidatesUnchanged() {
        val json = """{"data":{"url":["http://cdn.example/a.mp3?token=a%2Fb"]}}"""
        assertEquals(listOf("http://cdn.example/a.mp3?token=a%2Fb"), kugouStreamCandidates(json))
    }

    @Test
    fun cleartextKuGouCdnIsAllowedOnlyForTrustedMediaSource() {
        val url = "http://fs.youthandroid2.kugou.com/track.mp3?token=a%2Fb"
        // KuGou CDN has no matching HTTPS certificate; upgrading the scheme breaks playback.
        assertEquals(false, OnlineUrlPolicy.isAllowedMedia(url))
        assertEquals(true, OnlineUrlPolicy.isAllowedMedia(url, fromGetMediaSource = true))
    }

    @Test
    fun cleartextMediaCdnWhitelistIsSuffixExact() {
        for (host in listOf("kugou.com.example", "notkugou.com", "127.0.0.1", "media.example")) {
            val url = "http://$host/track.mp3"
            assertEquals(host, false, OnlineUrlPolicy.isAllowedMedia(url, fromGetMediaSource = true))
        }
    }
}
