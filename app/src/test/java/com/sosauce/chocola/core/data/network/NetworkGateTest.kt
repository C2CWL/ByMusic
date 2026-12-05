package com.sosauce.chocola.core.data.network

import com.sosauce.chocola.core.data.plugin.PluginNetwork
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

class NetworkGateTest {
    private val gate = NetworkGate { "Network blocked" }
    private val request = Request.Builder().url("https://www.example.com/track").build()
    private val hits = AtomicInteger()

    @Test
    fun beforePolicyLoadsNothingReachesTransport() {
        val client = syntheticClient()
        assertThrows(IOException::class.java) { client.newCall(request).execute() }
        assertEquals(0, hits.get())
    }

    @Test
    fun restoredOfflinePolicyBlocksBothOriginalClientAndDerivedClients() {
        gate.setAllowed(false)
        val client = syntheticClient()
        val derived = client.newBuilder().readTimeout(30, TimeUnit.SECONDS).build()
        for (target in listOf(client, derived)) {
            assertThrows(IOException::class.java) { target.newCall(request).execute() }
        }
        assertEquals(0, hits.get())
        gate.setAllowed(true)
        derived.newCall(request).execute().close()
        assertEquals(1, hits.get())
    }

    @Test
    fun networkDnsDoesNotReachUnderlyingResolverWhenOffline() {
        val dns = gate.protectDns(object : Dns {
            override fun lookup(hostname: String): List<InetAddress> {
                hits.incrementAndGet()
                return listOf(InetAddress.getLoopbackAddress())
            }
        })
        gate.setAllowed(false)
        assertThrows(UnknownHostException::class.java) { dns.lookup("www.example.com") }
        assertEquals(0, hits.get())
        gate.setAllowed(true)
        assertEquals(1, dns.lookup("www.example.com").size)
    }

    @Test
    fun disablingBetweenRedirectHopsBlocksTheFollowUp() {
        gate.setAllowed(true)
        val base = gate.configure(OkHttpClient.Builder()).addInterceptor { chain ->
            hits.incrementAndGet()
            gate.setAllowed(false)
            reply(chain.request(), code = 302).newBuilder()
                .header("Location", "/another-track")
                .build()
        }.build()
        val client = PluginNetwork.client(base)
        assertThrows(IOException::class.java) { client.newCall(request).execute() }
        assertEquals(1, hits.get())
    }

    @Test
    fun disableCancelsOpenSynchronousResponseBody() {
        // Use a loopback fixture with the gate alone, not the SSRF-protected production client.
        gate.setAllowed(true)
        val client = gate.configure(OkHttpClient.Builder()).readTimeout(3, TimeUnit.SECONDS).build()
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 3000
            val fixture = thread(isDaemon = true) {
                server.accept().use { socket ->
                    socket.soTimeout = 3000
                    val input = socket.getInputStream().bufferedReader()
                    while (!input.readLine().isNullOrEmpty()) { /* drain request headers */ }
                    socket.getOutputStream().apply {
                        write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\n\r\na".toByteArray())
                        flush()
                    }
                    // Last byte is never sent: wait for the client to close the connection.
                    input.read()
                }
            }
            val call = client.newCall(request.newBuilder().url("http://127.0.0.1:${server.localPort}/").build())
            call.execute().use { response ->
                val body = checkNotNull(response.body)
                assertEquals('a'.code, body.byteStream().read())
                assertFalse(call.isCanceled())
                gate.setAllowed(false)
                assertTrue(call.isCanceled())
                assertThrows(IOException::class.java) { body.byteStream().read() }
            }
            fixture.join(3000)
            assertFalse(fixture.isAlive)
        }
    }

    private fun syntheticClient() = gate.configure(OkHttpClient.Builder()).addInterceptor {
        hits.incrementAndGet()
        reply(it.request(), code = 200)
    }.build()

    private fun reply(request: Request, code: Int): Response = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("Fixture")
        .body("response".toResponseBody())
        .build()
}
