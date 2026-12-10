package c2cw.bymusic.feature.kugou.data

import org.junit.Assert.*
import c2cw.bymusic.core.domain.online.OnlineMediaId
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Test

class KugouProtocolTest {
    @Test fun signsSortedQueryAndExactBody() {
        val query = linkedMapOf("userid" to "0", "appid" to "3116")
        assertEquals("d784147633614c19c2f8360e2f3283e8", kugouSignature(query, "", web = true))
        assertEquals("827e0cfad610f4d7faedaa7408e88caa", kugouSignature(query, "{}", web = false))
        assertNotEquals(kugouSignature(query, "{}", web = false), kugouSignature(query, "{ }", web = false))
    }

    @Test fun validatesInputsBeforeTransport() {
        assertTrue(validMobile("13" + "0".repeat(9)))
        assertFalse(validMobile("+86" + "13" + "0".repeat(9)))
        assertTrue(validSmsCode("012345"))
        assertFalse(validSmsCode("１２３４５６"))
        assertFalse(validSmsCode("123"))
    }

    @Test fun preventsHeaderInjectionThroughCredentials() {
        assertEquals("42", KgSession("42", "fixture-token").user)
        assertThrows(KugouError::class.java) { KgSession("42", "first\r\nsecond") }
    }
    @Test fun recognitionDownsamplesMonoPcmWithAveraging() {
        val input = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            .putShort(100).putShort(200).putShort((-200).toShort()).putShort((-400).toShort()).array()
        val output = ByteBuffer.wrap(pcm8k(input, 16_000)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(150, output.short.toInt())
        assertEquals(-300, output.short.toInt())
        assertFalse(output.hasRemaining())
        assertArrayEquals(input, pcm8k(input, 8_000))
    }

    @Test fun kuGouTrackIdsKeepAlbumAndAudioContext() {
        val hash = "A".repeat(32)
        val track = kugouTrack(hash, "Title", "Artist", albumId = "7", audioId = "9")!!
        assertEquals(OnlineMediaId(KUGOU_SOURCE, "${hash.lowercase()}:7:9"), OnlineMediaId.parse(track.mediaId))
        assertNull(kugouTrack("invalid", "Title", null))
    }

    @Test fun binarySignatureUsesActualBytesInsteadOfBase64() {
        assertEquals("88793b7448ba1fcbfe179629808272c8", kugouBinarySignature(mapOf("fpid" to "1"), byteArrayOf(0, 1, -1)))
    }
    @Test fun personalFmUsesNumericAccountId() {
        assertEquals(4_294_967_295L, personalFmUserId("4294967295"))
        assertThrows(KugouError::class.java) { personalFmUserId("0") }
        assertThrows(KugouError::class.java) { personalFmUserId("999999999999999999999") }
    }
}
