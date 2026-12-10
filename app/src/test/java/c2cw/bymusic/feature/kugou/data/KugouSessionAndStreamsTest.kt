package c2cw.bymusic.feature.kugou.data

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
}
