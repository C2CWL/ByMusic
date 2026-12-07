package c2cw.bymusic.core.data.plugin

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PluginHttpPolicyTest {

    private fun check(url: String, method: String = "GET") =
        PluginHttpPolicy.check(PluginHttpRequest(method = method, url = url))

    @Test
    fun publicHttpsIsAllowed() {
        assertNull(check("https://api.example.com/search?q=1"))
        assertNull(check("https://example.org/first.js"))
        assertNull(check("https://93.184.216.34/"))
    }

    @Test
    fun localAndPrivateAddressesAreBlocked() {
        listOf(
            "http://localhost/",
            "https://foo.localhost/",
            "https://printer.local/",
            "https://local/",
            "https://127.0.0.1/",
            "https://10.1.2.3/",
            "https://172.16.0.1/",
            "https://192.168.1.1/",
            "https://169.254.169.254/latest/meta-data",
            "https://100.64.0.1/",
            "https://0.0.0.0/",
            "https://[::1]/",
            "https://[fd00::1]/",
            "https://[fe80::1]/",
            "https://[::ffff:192.168.0.1]/"
        ).forEach { assertNotNull(it, check(it)) }
    }

    @Test
    fun otherSchemesAndMethodsAreBlocked() {
        assertNotNull(check("http://api.example.com/"))
        assertNotNull(check("file:///data/data/com.sosauce.chocola/files/x"))
        assertNotNull(check("content://media/external"))
        assertNotNull(check("ftp://example.com/"))
        assertNotNull(check("https://example.com/", method = "CONNECT"))
    }

    @Test
    fun legacyQqLyricAndPlaylistRequestsOnlyGoOutOverHttps() = runBlocking {
        val seen = mutableListOf<Request>()
        val base = PluginNetwork.client(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            seen += request
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .message("test").code(200).body("{}".toResponseBody()).build()
        }.build())
        val client = OkHttpPluginHttpClient(base)
        val metadata = listOf(
            "http://c.y.qq.com/lyric/fcgi-bin/fcg_query_lyric_new.fcg?songmid=x%2By",
            "http://c.y.qq.com/qzone/fcg-bin/fcg_ucc_getcdinfo_byids_cp.fcg?disstid=1",
            "http://u.y.qq.com/cgi-bin/musicu.fcg?data=%7B%22x%22%3A1%7D",
        )
        for (url in metadata) assertEquals(200, client.execute(PluginHttpRequest(url = url)).status)
        assertEquals(metadata.map { "https" + it.substring(4) }, seen.map { it.url.toString() })

        listOf(
            "http://c.y.qq.com/unknown",
            "http://c.y.qq.com:8080/lyric/fcgi-bin/fcg_query_lyric_new.fcg",
            "http://c.y.qq.com.evil.example/lyric/fcgi-bin/fcg_query_lyric_new.fcg",
            "http://c.y.qq.com@127.0.0.1/lyric/fcgi-bin/fcg_query_lyric_new.fcg",
        ).forEach { assertEquals("ERR_BLOCKED", client.execute(PluginHttpRequest(url = it)).code) }
        assertEquals(metadata.size, seen.size)
    }

    @Test
    fun audioCompatibilityUpgradesQqButDoesNotChangeNeteasePolicy() {
        val qq = "http://isure.stream.qqmusic.qq.com/track.m4a?k=x%2By%2Fz"
        assertEquals("https" + qq.substring(4), PluginNetwork.upgradeLegacyQqAudio(qq))
        val qqImpostor = "http://isure.stream.qqmusic.qq.com.other.example/track.m4a"
        assertEquals(qqImpostor, PluginNetwork.upgradeLegacyQqAudio(qqImpostor))
        val netease = "http://m1.music.126.net/track.mp3"
        assertEquals(netease, PluginNetwork.upgradeLegacyQqAudio(netease))
        assertNull(PluginNetwork.parseMediaUrl(netease, fromGetMediaSource = false))
    }

    @Test
    fun cleartextCdnIsReservedForGetMediaSourceAudio() {
        val url = "http://m1.music.126.net/song"
        assertNotNull(check(url))
        assertNull(PluginNetwork.parseMediaUrl(url, fromGetMediaSource = false))
        assertNotNull(PluginNetwork.parseMediaUrl(url, fromGetMediaSource = true))
        for (host in listOf("m1.music.126.net.example", "p1.126.net", "music.163.com", "a.163cn.tv", "127.0.0.1")) {
            assertNull(host, PluginNetwork.parseMediaUrl("http://$host/song", fromGetMediaSource = true))
        }
    }

    @Test
    fun playbackRejectsProviderErrorPageWithoutReadingItAsAudio() {
        val base = PluginNetwork.client(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val (code, location, content) = when (request.url.encodedPath) {
                "/song/media/outer/url" -> Triple(302, "http://music.163.com/404", "")
                "/error.mp3" -> Triple(200, null, " \n<!DOCTYPE html><html>Unavailable</html>")
                else -> Triple(206, null, "ID3synthetic")
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .message("fixture").code(code).apply { if (location != null) header("Location", location) }
                .body(content.toResponseBody()).build()
        }.build())
        val tagged = PluginNetwork.mediaCalls(base, PluginNetwork.MediaRequest.SOURCE)
        fun call(url: String) = tagged.newCall(Request.Builder().url(url).build()).execute()
        val unavailable = runCatching { call("https://music.163.com/song/media/outer/url").close() }.exceptionOrNull()
        assertEquals("provider_has_no_stream", (unavailable as? OnlineSourceNotAudioException)?.message)
        val error = runCatching { call("https://cdn.example/error.mp3").close() }.exceptionOrNull()
        assertEquals("html_response", (error as? OnlineSourceNotAudioException)?.message)
        call("https://cdn.example/track.mp3").use { assertEquals("ID3synthetic", it.body!!.string()) }
        // The same public web response still works for plugin API/non-media traffic.
        base.newCall(Request.Builder().url("https://cdn.example/error.mp3").build()).execute().use {
            assertEquals(200, it.code)
        }
    }

    @Test
    fun pluginApiCannotFollowCleartextMediaRedirect() = runBlocking {
        val requests = mutableListOf<Request>()
        val base = PluginNetwork.client(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests += request
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .message("redirect").code(302).header("Location", "http://m1.music.126.net/song")
                .body("".toResponseBody()).build()
        }.build())
        val response = OkHttpPluginHttpClient(base).execute(PluginHttpRequest(url = "https://api.example/start"))
        assertNotNull(response.error)
        assertEquals(1, requests.size)
    }

    @Test
    fun pluginApiDoesNotForwardMediaHeadersOnCrossOriginRedirect() = runBlocking {
        val requests = mutableListOf<Request>()
        val base = PluginNetwork.client(OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests += request
            val redirect = request.url.host == "api.example"
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .message("test").code(if (redirect) 302 else 200)
                .apply { if (redirect) header("Location", "https://other.example/api") }
                .body("".toResponseBody()).build()
        }.build())
        val response = OkHttpPluginHttpClient(base).execute(
            PluginHttpRequest(
                url = "https://api.example/start",
                headers = mapOf("User-Agent" to "plugin", "Referer" to "https://api.example/", "Cookie" to "a=b")
            )
        )
        assertEquals(200, response.status)
        assertEquals(2, requests.size)
        assertEquals("plugin", requests.first().header("User-Agent"))
        assertNull(requests.last().header("User-Agent"))
        assertNull(requests.last().header("Referer"))
        assertNull(requests.last().header("Cookie"))
    }

    @Test
    fun timeoutsAreCapped() {
        assertEquals(PluginHttpPolicy.DEFAULT_TIMEOUT_MS, PluginHttpPolicy.timeoutOf(PluginHttpRequest(url = "https://a.b/")))
        assertEquals(
            PluginHttpPolicy.MAX_TIMEOUT_MS,
            PluginHttpPolicy.timeoutOf(PluginHttpRequest(url = "https://a.b/", timeoutMs = 600_000))
        )
    }

    @Test
    fun trackIdUsesPrimaryKeys() {
        val item = buildJsonObject {
            put("id", 7)
            put("mid", "m")
        }
        assertEquals("7", MusicFreeItems.trackIdOf(item, listOf("id")))
        assertEquals("7", MusicFreeItems.trackIdOf(item, emptyList()))
        assertEquals("""[7,"m"]""", MusicFreeItems.trackIdOf(item, listOf("id", "mid")))
        assertNull(MusicFreeItems.trackIdOf(buildJsonObject { put("title", JsonPrimitive("x")) }, listOf("id")))
    }
}
