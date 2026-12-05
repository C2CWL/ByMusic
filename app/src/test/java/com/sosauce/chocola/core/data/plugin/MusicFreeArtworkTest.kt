package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.core.data.plugin.MusicFreeItems.artworkUrl
import com.sosauce.chocola.core.domain.online.OnlineUrlPolicy
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicFreeArtworkTest {
    @Test
    fun normalizesLegacyHttpAndSchemeRelativeArtworkWithoutChangingSignedParameters() {
        val cover = "img.example.com/p%20cover.png?sig=a%2Fb%2Bc&size=300"
        assertEquals("https://$cover", OnlineUrlPolicy.normalizeArtwork(" http://$cover "))
        assertEquals("https://$cover", OnlineUrlPolicy.normalizeArtwork("//$cover"))
        assertEquals("https://$cover", OnlineUrlPolicy.normalizeArtwork("https://$cover"))
    }

    @Test
    fun blankMalformedAndUnsafeArtFallThroughToValidCoverField() {
        val item = buildJsonObject {
            put("id", "1")
            put("title", "Song")
            put("artwork", "http://localhost/a.jpg")
            put("coverImg", "//img.example.com/1.png")
            put("cover", "https://img.example.com/other.png")
        }
        assertEquals("https://img.example.com/1.png", item.artworkUrl())
        assertEquals("https://img.example.com/1.png", MusicFreeItems.toTrack("sample", listOf("id"), item)?.artUri)
        val malformed = buildJsonObject {
            put("artwork", 42)
            put("coverImg", "   ")
            put("cover", "https://img.example.com/fallback.jpg")
        }
        assertEquals("https://img.example.com/fallback.jpg", malformed.artworkUrl())
    }

    @Test
    fun rejectsCredentialsPrivateHostsAndNonNetworkReferences() {
        val rejected = listOf(
            "/cover.jpg",
            "ftp://img.example.com/a.jpg",
            "file:///sdcard/a.jpg",
            "content://example/a",
            "data:image/png;base64,abcd",
            "//localhost/a.jpg",
            "http://192.168.1.10/a.jpg",
            "https://user:secret@img.example.com/a.jpg",
            "//user:secret@img.example.com/a.jpg",
        )
        rejected.forEach { assertNull(it, OnlineUrlPolicy.normalizeArtwork(it)) }
    }
}
