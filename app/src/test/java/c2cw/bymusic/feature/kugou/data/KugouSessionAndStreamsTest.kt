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
    fun parsesAndUpgradesCleartextCandidates() {
        val json = """{"data":{"url":["http://cdn.example/a.mp3"]}}"""
        assertEquals(listOf("https://cdn.example/a.mp3"), kugouStreamCandidates(json))
    }

    @Test
    fun upgradesCleartextKuGouLinkToHttpsKeepingSignedQuery() {
        val raw = "http://cdn.example/track.mp3?token=a%2Fb&exp=1"
        val upgraded = upgradeKugouStreamUrl(raw)
        assertEquals("https://cdn.example/track.mp3?token=a%2Fb&exp=1", upgraded)
        assertEquals(false, OnlineUrlPolicy.isAllowedMedia(raw))
        assertEquals(true, OnlineUrlPolicy.isAllowedMedia(upgraded))
    }

    @Test
    fun keepsHttpsAndUnrelatedSchemesUnchanged() {
        assertEquals("https://cdn.example/track.mp3", upgradeKugouStreamUrl("https://cdn.example/track.mp3"))
        assertEquals("ftp://cdn.example/track.mp3", upgradeKugouStreamUrl("ftp://cdn.example/track.mp3"))
    }
}
