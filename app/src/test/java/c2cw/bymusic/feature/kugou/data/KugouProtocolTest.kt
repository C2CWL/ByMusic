package c2cw.bymusic.feature.kugou.data

import org.junit.Assert.*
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
}
