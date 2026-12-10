package c2cw.bymusic.core.data.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException

class NetworkAccessControllerTest {
    private val resolver = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            listOf(InetAddress.getLoopbackAddress())
    }

    @Test
    fun disableTakesEffectBeforePersistenceAndSurvivesRestart() = runBlocking<Unit> {
        var saved = false
        val commit = CompletableDeferred<Unit>()
        val gate = NetworkGate { "Network blocked" }
        val dns = gate.protectDns(resolver)
        val controller = NetworkAccessController(gate, this, { saved }) {
            commit.await()
            saved = it
        }
        controller.status.first { !it.busy }
        assertTrue(dns.lookup("example.com").isNotEmpty())

        controller.setBlocked(true)
        assertTrue(controller.status.value.busy)
        assertFalse(saved)
        assertThrows(UnknownHostException::class.java) { dns.lookup("example.com") }
        commit.complete(Unit)
        assertTrue(controller.status.first { !it.busy }.blocked)
        assertTrue(saved)

        val restarted = NetworkGate { "Network blocked" }
        val restored = NetworkAccessController(restarted, this, { saved }) { saved = it }
        assertTrue(restored.status.first { !it.busy }.blocked)
        assertThrows(UnknownHostException::class.java) { restarted.protectDns(resolver).lookup("example.com") }
    }

    @Test
    fun pickingCurrentModeDoesNotWritePreferencesOrRestartOnlineWork() = runBlocking<Unit> {
        val gate = NetworkGate { "Network blocked" }
        var writes = 0
        var cancellations = 0
        val controller = NetworkAccessController(gate, this, { true }, { cancellations++ }) { writes++ }
        controller.status.first { !it.busy }
        controller.setBlocked(true)
        assertFalse(controller.status.value.busy)
        assertEquals(0, writes)
        assertEquals(1, cancellations)

        controller.setBlocked(false)
        assertFalse(controller.status.first { !it.busy }.blocked)
        controller.setBlocked(false)
        assertFalse(controller.status.value.busy)
        assertEquals(1, writes)
    }

    @Test
    fun enableWaitsForSuccessfulPersistenceAndStaysBlockedOnIoFailure() = runBlocking<Unit> {
        val commit = CompletableDeferred<Unit>()
        val gate = NetworkGate { "Network blocked" }
        val dns = gate.protectDns(resolver)
        val controller = NetworkAccessController(gate, this, { true }) { commit.await() }
        controller.status.first { !it.busy }

        controller.setBlocked(false)
        assertTrue(controller.status.value.blocked)
        assertThrows(UnknownHostException::class.java) { dns.lookup("example.com") }
        commit.completeExceptionally(IOException("disk unavailable"))
        val result = controller.status.first { !it.busy }
        assertTrue(result.blocked)
        assertTrue(result.storageError)
        assertThrows(UnknownHostException::class.java) { dns.lookup("example.com") }
    }
}
