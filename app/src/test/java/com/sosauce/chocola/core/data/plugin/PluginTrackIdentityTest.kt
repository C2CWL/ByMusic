package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.core.data.plugin.MusicFreeItems.string
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.QualityRequest
import com.sosauce.chocola.core.domain.online.QualityTier
import com.sosauce.chocola.core.domain.online.ResolveRequest
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PluginTrackIdentityTest {
    private lateinit var dir: File
    private lateinit var manager: PluginManager

    @Before fun setUp() {
        dir = Files.createTempDirectory("bymusic-identity").toFile()
        manager = PluginManager(
            store = PluginStore(dir),
            host = PluginTestSupport.host(),
            fetcher = PluginSourceFetcher { error("no network in tests") },
        )
    }

    @After fun tearDown() {
        runBlocking { manager.closeAll() }
        dir.deleteRecursively()
    }

    private suspend fun install(code: String) =
        manager.install(manager.inspect(code.trimIndent(), PluginSourceKind.LOCAL_FILE))

    @Test fun duplicatePageRowsAndLaterPagesKeepTheDisplayedTrackPayload() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'duplicate-test',
              search(query, page) {
                const first = { id: 'same', title: 'Displayed', token: 'correct' };
                const wrong = { id: 'same', title: 'Wrong', token: 'wrong' };
                return page === 1 ? { data: [first, wrong], isEnd: false }
                  : { data: [wrong, { id: 'new', title: 'New', token: 'new' }], isEnd: true };
              },
              getMediaSource(item) { return 'https://cdn.example.com/' + item.token + '.mp3'; }
            };
            """
        )
        val service = PluginMusicService(manager, OnlineMusicItemStore(null))
        val first = service.searchMusic("duplicate-test", "q", 1).tracks.single()
        val id = OnlineMediaId("duplicate-test", "same")
        assertEquals("Displayed", first.title)
        assertEquals("https://cdn.example.com/correct.mp3", service.mediaSource(id, "low")?.url)
        val second = service.searchMusic("duplicate-test", "q", 2, setOf(first.mediaId)).tracks
        assertEquals(2, second.size)
        assertEquals("https://cdn.example.com/correct.mp3", service.mediaSource(id, "low")?.url)
        assertEquals(
            "https://cdn.example.com/new.mp3",
            service.mediaSource(OnlineMediaId("duplicate-test", "new"), "low")?.url,
        )
    }

    @Test fun customKeyDoesNotCollapseDifferentIdsAndCanRestoreAnEvictedOriginalId() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'composite-test',
              primaryKey: ['collection'],
              search() {
                return { data: [
                  { id: 101, collection: 'same', title: 'First' },
                  { id: 202, collection: 'same', title: 'Second' }
                ] };
              },
              getMediaSource(item) {
                if (item.collection !== 'same' || typeof item.id !== 'number') throw new Error('wrong identity');
                return 'https://cdn.example.com/' + item.id + '.mp3';
              }
            };
            """
        )
        val service = PluginMusicService(manager, OnlineMusicItemStore(null, maxEntries = 1))
        val tracks = service.searchMusic("composite-test", "q", 1).tracks
        assertEquals(listOf("First", "Second"), tracks.map { it.title })
        assertNotEquals(tracks[0].mediaId, tracks[1].mediaId)
        val first = checkNotNull(OnlineMediaId.parse(tracks.first().mediaId))
        val restored = service.itemFor(first, "composite-test")
        assertEquals("101", restored.string("id"))
        assertEquals("https://cdn.example.com/101.mp3", service.mediaSource(first, "low")?.url)
        assertNull(MusicFreeItems.restoreTrackItem("[\"same\"]", listOf("collection", "id"), "composite-test"))
    }

    @Test fun emptyPageCanStillLeadToLaterResultsWhenThePluginSaysSo() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'empty-page',
              search(query, page) {
                return page === 1 ? { isEnd: false, data: [] } :
                  { isEnd: true, data: [{ id: 'x', title: 'Track' }] };
              }
            };
            """
        )
        val service = PluginMusicService(manager, OnlineMusicItemStore(null))
        val first = service.searchMusic("empty-page", "q", 1)
        assertTrue(first.tracks.isEmpty())
        assertFalse(first.isEnd)
        assertEquals("Track", service.searchMusic("empty-page", "q", 2).tracks.single().title)
    }

    @Test fun samePluginLowerTierBeatsTheDirectPreview() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'exact-track',
              search() { return { data: [{ id: 'x', title: 'Track', url: 'https://cdn.example.com/preview.mp3' }] }; },
              getMediaSource(item, quality) {
                if (quality === 'standard') return { url: 'https://cdn.example.com/' + item.id + '.mp3', quality };
                return null;
              }
            };
            """
        )
        val service = PluginMusicService(manager, OnlineMusicItemStore(null))
        service.searchMusic("exact-track", "q", 1)
        val result = PluginOnlineMediaResolver(service) { "error $it" }.resolve(
            ResolveRequest(OnlineMediaId("exact-track", "x"), QualityRequest.autoFromTop()),
        )
        assertEquals("https://cdn.example.com/x.mp3", result.url)
        assertEquals(QualityTier.LOSSY_320, result.servedTier)
        assertTrue(result.fromGetMediaSource)
    }

    @Test fun sameItemEmbeddedQualityBeatsUnspecifiedDirectLink() = runBlocking {
        install(
            """
            module.exports = {
              platform: 'embedded-track',
              search() { return { data: [{
                id: 'x', title: 'Track', url: 'https://cdn.example.com/preview.mp3',
                source: { high: { url: 'https://cdn.example.com/x.flac', headers: { Authorization: 'not forwarded' } } }
              }] }; }
            };
            """
        )
        val service = PluginMusicService(manager, OnlineMusicItemStore(null))
        service.searchMusic("embedded-track", "q", 1)
        val result = PluginOnlineMediaResolver(service) { "error $it" }.resolve(
            ResolveRequest(OnlineMediaId("embedded-track", "x"), QualityRequest.autoFromTop()),
        )
        assertEquals("https://cdn.example.com/x.flac", result.url)
        assertEquals(QualityTier.LOSSLESS, result.servedTier)
        assertTrue(result.headers.isEmpty())
    }
}
