package c2cw.bymusic.core.data.plugin

import c2cw.bymusic.R
import c2cw.bymusic.core.data.plugin.PluginTestSupport.fictionalPlugin
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.online.OnlineResolveException
import c2cw.bymusic.core.domain.online.QualityRequest
import c2cw.bymusic.core.domain.online.QualityTier
import c2cw.bymusic.core.domain.online.ResolveRequest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PluginOnlineServicesTest {

    private lateinit var dir: File
    private val logs = PluginTestSupport.LogSink()
    private lateinit var manager: PluginManager
    private lateinit var service: PluginMusicService

    @Before
    fun setUp() {
        dir = Files.createTempDirectory("bymusic-online").toFile()
        manager = PluginManager(
            store = PluginStore(dir),
            host = PluginTestSupport.host(logs = logs),
            fetcher = PluginSourceFetcher { error("no network in tests") }
        )
        service = PluginMusicService(manager, OnlineMusicItemStore(File(dir, "online_items.json")))
    }

    @After
    fun tearDown() {
        runBlocking { manager.closeAll() }
        dir.deleteRecursively()
    }

    private suspend fun install(code: String) {
        manager.install(manager.inspect(code, PluginSourceKind.LOCAL_FILE))
    }

    private fun resolver() = PluginOnlineMediaResolver(service) { resource ->
        when (resource) {
            R.string.online_resolve_plugin_unavailable -> "当前音源插件不可用"
            R.string.online_resolve_timeout -> "音源插件获取播放地址超时"
            R.string.online_resolve_plugin_error -> "音源插件获取播放地址时出错"
            R.string.online_resolve_invalid_url -> "音源插件没有提供有效的公网音频链接"
            else -> error("Unexpected string resource: $resource")
        }
    }

    @Test
    fun legacyPluginSourceContractsResolveWithoutSearchingForAnotherSong() = runBlocking {
        install("""
            module.exports = {
              platform: 'legacy-qq',
              primaryKey: ['id', 'songmid'],
              supportedSearchType: ['music'],
              search() { return { data: [{ id: 7, songmid: 'wanted', title: 'Synthetic song' }] }; },
              getMediaSource(item, quality) {
                if (item.songmid !== 'wanted' || quality !== 'standard') return null;
                return { url: 'http://isure.stream.qqmusic.qq.com/demo.m4a?x=a%2Bb' };
              }
            };
        """.trimIndent())
        install("""
            module.exports = {
              platform: 'legacy-netease',
              supportedSearchType: ['music'],
              search() { return { data: [{ id: 9, title: 'Synthetic song' }] }; },
              getMediaSource(item, quality) {
                if (item.id !== 9 || quality !== 'standard') return;
                return { url: 'https://music.163.com/song/media/outer/url?id=9.mp3' };
              }
            };
        """.trimIndent())
        val request = QualityRequest.autoFromTop()
        for ((platform, expected) in mapOf(
            "legacy-qq" to "https://isure.stream.qqmusic.qq.com/demo.m4a?x=a%2Bb",
            "legacy-netease" to "https://music.163.com/song/media/outer/url?id=9.mp3",
        )) {
            val track = service.searchMusic(platform, "Synthetic song", 1).tracks.single()
            val id = requireNotNull(OnlineMediaId.parse(track.mediaId))
            val result = resolver().resolve(ResolveRequest(id, request))
            assertEquals(expected, result.url)
            assertTrue(result.fromGetMediaSource)
        }
    }

    @Test
    fun searchMapsItemsToOnlineTracks() = runBlocking {
        install(fictionalPlugin)
        val page = service.searchMusic("虚构音源", "周", 1)
        assertEquals(false, page.isEnd)
        assertEquals(2, page.tracks.size)
        val first = page.tracks[0]
        assertEquals(OnlineMediaId("虚构音源", "1").encode(), first.mediaId)
        assertEquals("晴&天", first.title)
        assertEquals("甲", first.artist)
        assertEquals("乙", first.album)
        assertEquals(200_000L, first.durationMillis)
        assertEquals("https://img.example.com/1.jpg", first.artUri)
        assertTrue(first.isOnline)
        assertEquals(185_000L, page.tracks[1].durationMillis)
    }

    @Test
    fun coverEnrichmentUsesPluginItemAndDoesNotOverwritePlaybackIdentity() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'cover-meta',
              supportedSearchType: ['music'],
              async search() {
                return { isEnd: true, data: [{
                  id: 'song', title: 'Original', token: 'required',
                  url: 'https://cdn.example.com/song.mp3'
                }] };
              },
              async getMusicInfo(item) {
                if (item.token !== 'required') throw new Error('missing custom field');
                return {
                  id: 'different', platform: 'other', url: 'https://elsewhere.example/a.mp3',
                  artwork: '//img.example.com/a.jpg?sig=a%2Fb',
                  headers: { Authorization: 'do-not-forward' }
                };
              }
            };
            """.trimIndent()
        )
        val track = service.searchMusic("cover-meta", "song", 1).tracks.single()
        val id = OnlineMediaId("cover-meta", "song")
        assertNull(track.artUri)
        assertEquals("https://img.example.com/a.jpg?sig=a%2Fb", service.coverInfo(id))
        assertEquals("https://cdn.example.com/song.mp3", service.mediaSource(id, "low")?.url)
        assertNull(service.mediaSource(id, "low")?.headers?.get("Authorization"))
    }

    @Test
    fun pluginWithoutCoverEnrichmentKeepsSearchArtwork() = runBlocking {
        install(fictionalPlugin)
        val track = service.searchMusic("虚构音源", "周", 1).tracks.first()
        assertEquals("https://img.example.com/1.jpg", track.artUri)
        assertNull(service.coverInfo(OnlineMediaId("虚构音源", "1")))
    }

    @Test
    fun chartDetailReceivesTheOriginalItemAndRemembersSongsForPlayback() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'chart-only',
              async getTopLists() {
                return [{ title: 'Group', data: [{ id: 1, title: 'Daily', route: 'custom' }] }];
              },
              async getTopListDetail(item, page) {
                if (item.id !== 1 || item.route !== 'custom' || page !== 1) throw new Error('wrong chart arguments');
                return { isEnd: false, musicList: [{ id: 'song', title: 'First', token: 'abc' }] };
              },
              async getMediaSource(item) {
                if (item.token !== 'abc') throw new Error('missing song data');
                return { url: 'https://cdn.example.com/song.mp3' };
              }
            };
            """.trimIndent()
        )
        val chart = service.topLists("chart-only").single().charts.single()
        val result = service.topListDetail("chart-only", chart.item, page = 1)
        val id = OnlineMediaId("chart-only", "song")
        assertEquals(false, result.isEnd)
        assertEquals(id.encode(), result.tracks.single().mediaId)
        assertEquals(
            "https://cdn.example.com/song.mp3",
            service.mediaSource(id, "standard")?.url
        )
    }

    @Test
    fun mediaSourceStartsAtTopAndStepsDownOneTierAtATime() = runBlocking {
        install(fictionalPlugin)
        service.searchMusic("虚构音源", "周", 1)
        val resolver = resolver()
        val media = resolver.resolve(
            ResolveRequest(OnlineMediaId("虚构音源", "1"), QualityRequest.autoFromTop())
        )
        assertEquals("https://cdn.example.com/1/standard.mp3", media.url)
        assertEquals(QualityTier.LOSSY_320, media.servedTier)
        assertEquals("FictionalUA/1.0", media.userAgent)
        assertEquals("https://www.example.com/", media.headers["Referer"])
        assertEquals(
            listOf(QualityTier.HIRES, QualityTier.LOSSLESS, QualityTier.LOSSY_320),
            media.attempts.map { it.tier }
        )
        assertEquals("音源插件获取播放地址时出错", media.attempts[0].error)
        assertNull(media.attempts.last().error)
    }

    @Test
    fun sameMusicFreeKeyIsAskedOnlyOnce() = runBlocking {
        install(
            """
            module.exports = {
              platform: '总失败',
              async getMediaSource(item, quality) {
                console.log('ask ' + quality);
                throw new Error('https://example.com/?token=' + quality);
              }
            };
            """.trimIndent()
        )
        val resolver = resolver()
        try {
            resolver.resolve(ResolveRequest(OnlineMediaId("总失败", "x"), QualityRequest.autoFromTop()))
            fail("expected failure")
        } catch (e: OnlineResolveException) {
            assertEquals("音源插件获取播放地址时出错", e.message)
            assertNull(e.cause)
            assertFalse(e.message!!.contains("token"))
        }
        assertEquals(listOf("ask super", "ask high", "ask standard", "ask low"), logs.lines.filter { it.startsWith("ask") })
    }

    @Test
    fun withoutGetMediaSourceTheItemUrlIsUsed() = runBlocking {
        install(
            """
            module.exports = {
              platform: '直链',
              async search() { return { isEnd: true, data: [{ id: 'a', title: 'T', url: 'https://cdn.example.com/a.mp3' }] }; }
            };
            """.trimIndent()
        )
        service.searchMusic("直链", "q", 1)
        val media = resolver().resolve(
            ResolveRequest(OnlineMediaId("直链", "a"), QualityRequest.autoFromTop())
        )
        assertEquals("https://cdn.example.com/a.mp3", media.url)
    }

    @Test
    fun withoutGetMediaSourceQualityUrlTakesPrecedenceOverItemUrl() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'quality-direct',
              search() { return { data: [{ id: 'a', title: 'T', url: 'https://cdn.example.com/a.mp3',
                  qualities: { high: { url: 'https://cdn.example.com/a.flac' },
                               low: { url: 'http://cdn.example.com/insecure.mp3' } } }] }; }
            };
            """.trimIndent()
        )
        service.searchMusic("quality-direct", "q", 1)
        val id = OnlineMediaId("quality-direct", "a")
        assertEquals("https://cdn.example.com/a.flac", service.mediaSource(id, "high")?.url)
        assertEquals("https://cdn.example.com/a.mp3", service.mediaSource(id, "low")?.url)
    }

    @Test
    fun nullOrUndefinedMediaSourceFallsBackToTheRequestedQualityUrl() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'quality-fallback',
              search() { return { data: [{ id: 'a', title: 'T', url: 'https://cdn.example.com/generic.mp3',
                  qualities: { high: { url: 'https://cdn.example.com/a.flac' },
                               low: { url: 'https://cdn.example.com/a.mp3' } } }] }; },
              getMediaSource(item, quality) {
                if (quality === 'super') return { url: 'http://cdn.example.com/a.flac' };
                if (quality === 'high') return null;
              }
            };
            """.trimIndent()
        )
        service.searchMusic("quality-fallback", "q", 1)
        val id = OnlineMediaId("quality-fallback", "a")
        // An omitted result falls back to that quality, then to the item's own url.
        assertEquals("https://cdn.example.com/a.mp3", service.mediaSource(id, "low")?.url)
        assertEquals("https://cdn.example.com/generic.mp3", service.mediaSource(id, "standard")?.url)
        val media = resolver().resolve(ResolveRequest(id, QualityRequest.autoFromTop()))
        assertEquals("https://cdn.example.com/a.flac", media.url)
        assertEquals("音源插件没有提供有效的公网音频链接", media.attempts.first().error)
        assertFalse(media.fromGetMediaSource)
    }

    @Test
    fun stringSourceKeepsEmbeddedCredentialsAsBasicAuthorization() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'auth-source',
              search() { return { data: [{ id: 'a', title: 'T' }] }; },
              getMediaSource(item, quality) {
                return quality === 'super'
                    ? 'https://user:pass@cdn.example.com/a.mp3?sig=1'
                    : 'https://cdn.example.com/a.mp3?sig=1';
              }
            };
            """.trimIndent()
        )
        service.searchMusic("auth-source", "q", 1)
        val id = OnlineMediaId("auth-source", "a")
        val media = resolver().resolve(ResolveRequest(id, QualityRequest.autoFromTop()))
        assertEquals("url", "https://cdn.example.com/a.mp3?sig=1", media.url)
        assertEquals(
            "auth",
            "Basic " + java.util.Base64.getEncoder().encodeToString("user:pass".toByteArray()),
            media.headers["Authorization"]
        )
        assertEquals(QualityTier.HIRES, media.attempts.single().tier)
        assertNull(media.attempts.single().error)
    }

    @Test
    fun onlyGetMediaSourceCanSupplyCleartextCdnAudio() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'cleartext-media',
              search() { return { data: [{ id: 'a', title: 'T', url: 'http://m1.music.126.net/item.mp3' }] }; },
              getMediaSource(item, quality) {
                if (quality === 'high') return { url: 'http://m1.music.126.net/source.mp3' };
              }
            };
            """.trimIndent()
        )
        service.searchMusic("cleartext-media", "q", 1)
        val id = OnlineMediaId("cleartext-media", "a")
        assertNull(service.mediaSource(id, "super"))
        val media = resolver().resolve(ResolveRequest(id, QualityRequest.autoFromTop()))
        assertEquals("http://m1.music.126.net/source.mp3", media.url)
        assertTrue(media.fromGetMediaSource)
    }

    @Test
    fun nonHttpUrlsAreRefused() = runBlocking {
        install(
            """
            module.exports = {
              platform: '坏链接',
              async getMediaSource() { return { url: 'file:///data/data/x' }; }
            };
            """.trimIndent()
        )
        try {
            resolver().resolve(
                ResolveRequest(OnlineMediaId("坏链接", "x"), QualityRequest.autoFromTop())
            )
            fail("file: must be refused")
        } catch (e: OnlineResolveException) {
            assertTrue(e.message!!.isNotBlank())
        }
    }

    @Test
    fun disabledOrMissingPluginFailsFast() = runBlocking {
        install(fictionalPlugin)
        manager.setEnabled("虚构音源", false)
        val resolver = resolver()
        for (id in listOf("虚构音源", "不存在")) {
            try {
                resolver.resolve(ResolveRequest(OnlineMediaId(id, "1"), QualityRequest.autoFromTop()))
                fail("expected failure for $id")
            } catch (e: OnlineResolveException) {
                assertTrue(e.message!!.isNotBlank())
            }
        }
    }

    @Test
    fun lyricsComeFromGetLyric() = runBlocking {
        install(fictionalPlugin)
        service.searchMusic("虚构音源", "周", 1)
        val lyrics = service.lyrics(OnlineMediaId("虚构音源", "1"))!!
        assertEquals("[00:01.00]晴&天", lyrics.raw)
        assertEquals("[00:01.00]译文", lyrics.translation)
    }

    @Test
    fun searchIsHiddenForPluginsWithoutMusicSearch() = runBlocking {
        install("module.exports = { platform: '只搜专辑', supportedSearchType: ['album'], async search() { return {}; } };")
        val entry = manager.plugins.value.single()
        assertTrue(!entry.manifest.canSearchMusic)
        try {
            service.searchMusic("只搜专辑", "q", 1)
            fail("expected refusal")
        } catch (e: PluginException) {
            assertEquals(PluginErrorType.METHOD_MISSING, e.type)
        }
    }
}
