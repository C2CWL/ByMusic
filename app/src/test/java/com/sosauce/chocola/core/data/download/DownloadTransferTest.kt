package com.sosauce.chocola.core.data.download

import com.sosauce.chocola.core.data.plugin.PluginMediaSource
import com.sosauce.chocola.core.data.plugin.PluginNetwork
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class DownloadTransferTest {
    @get:Rule val files = TemporaryFolder()

    @Test fun keepsMediaHeadersButStripsCredentialsOnCrossOriginRedirect() = runBlocking {
        val requests = mutableListOf<Request>()
        val transfer = transfer { request ->
            requests += request
            when (request.url.host) {
                "source.example" -> response(request, 302, location = "https://cdn.example/song")
                else -> response(request, 200, body = "audio bytes")
            }
        }
        val file = files.newFile()
        assertTrue(transfer.fetch(source(), file))
        assertEquals("audio bytes", file.readText())
        assertEquals(2, requests.size)
        assertEquals("test", requests.first().header("Authorization"))
        assertNull(requests.last().header("Authorization"))
        assertNull(requests.last().header("Cookie"))
        assertEquals("plugin", requests.last().header("User-Agent"))
        assertEquals("https://source.example/", requests.last().header("Referer"))
    }

    @Test fun keepsPluginCredentialsOnSameOriginRedirect() = runBlocking {
        val requests = mutableListOf<Request>()
        val transfer = transfer { request ->
            requests += request
            if (request.url.encodedPath == "/song") response(request, 302, location = "/audio")
            else response(request, 200, body = "audio")
        }
        assertTrue(transfer.fetch(source(), files.newFile()))
        assertEquals(2, requests.size)
        assertEquals("test", requests.last().header("Authorization"))
        assertEquals("session=test", requests.last().header("Cookie"))
    }

    @Test fun onlyGetMediaSourceAudioCanFollowCleartextCdnRedirect() = runBlocking {
        val urls = mutableListOf<String>()
        val transfer = transfer { request ->
            urls += request.url.toString()
            if (request.url.isHttps) response(request, 302, location = "http://m1.music.126.net/song")
            else response(request, 200, body = "audio")
        }
        assertFalse(transfer.fetch(source().copy(fromGetMediaSource = false), files.newFile()))
        assertEquals(listOf("https://source.example/song"), urls)
        urls.clear()
        assertTrue(transfer.fetch(source(), files.newFile()))
        assertEquals(listOf("https://source.example/song", "http://m1.music.126.net/song"), urls)
        assertTrue(transfer.fetch(source().copy(url = "http://m1.music.126.net/song"), files.newFile()))
        assertFalse(transfer.fetch(source().copy(url = "http://localhost/song"), files.newFile()))
    }

    @Test fun rejectsLocalRedirectBeforeConnecting() = runBlocking {
        val hosts = mutableListOf<String>()
        val transfer = transfer { request ->
            hosts += request.url.host
            response(request, 302, location = "https://localhost/song")
        }
        assertFalse(transfer.fetch(source(), files.newFile()))
        assertEquals(listOf("source.example"), hosts)
    }

    @Test fun acceptsPartialResponseLikeMusicFree() = runBlocking {
        val requests = mutableListOf<Request>()
        val transfer = transfer { request ->
            requests += request
            response(request, 206, body = "partial")
        }
        val file = files.newFile()
        assertTrue(transfer.fetch(source(), file))
        assertEquals("partial", file.readText())
        assertNull(requests.single().header("Range"))
    }

    @Test fun ignoresContentRangeChecks() = runBlocking {
        for (range in listOf("bytes 0-4/5", "bytes 1-5/6", "bytes 0-4/10", "bytes 0-7/8", "bytes 0-4/*")) {
            val transfer = transfer { request ->
                response(request, 206, body = "audio")
                    .newBuilder().header("Content-Range", range).build()
            }
            val file = files.newFile()
            assertTrue(transfer.fetch(source(), file))
            assertEquals("audio", file.readText())
        }
    }

    @Test fun rejectsFailedConnectionSoTheNextQualityCanBeTried() = runBlocking {
        val transfer = transfer { throw IOException("connection unavailable") }
        assertFalse(transfer.fetch(source(), files.newFile()))
    }

    private fun source() = PluginMediaSource(
        "https://source.example/song",
        mapOf(
            "Authorization" to "test",
            "Cookie" to "session=test",
            "Range" to "bytes=0-",
            "Referer" to "https://source.example/"
        ),
        "plugin",
        null,
        fromGetMediaSource = true
    )

    private fun transfer(reply: (Request) -> Response) = DownloadTransfer(
        PluginNetwork.client(OkHttpClient.Builder().addInterceptor { reply(it.request()) }.build())
    )

    private fun response(request: Request, code: Int, body: String = "", location: String? = null): Response =
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .apply { if (location != null) header("Location", location) }
            .body(body.toResponseBody()).build()
}
