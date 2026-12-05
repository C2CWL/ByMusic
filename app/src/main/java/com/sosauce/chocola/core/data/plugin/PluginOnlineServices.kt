package com.sosauce.chocola.core.data.plugin

import com.sosauce.chocola.R
import com.sosauce.chocola.core.data.diagnostics.DiagLogger
import com.sosauce.chocola.core.data.plugin.MusicFreeItems.artworkUrl
import com.sosauce.chocola.core.data.plugin.MusicFreeItems.string
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.online.OnlineLyricsProvider
import com.sosauce.chocola.core.domain.online.OnlineLyricsText
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.OnlineMediaResolver
import com.sosauce.chocola.core.domain.online.OnlineResolveException
import com.sosauce.chocola.core.domain.online.OnlineUrlPolicy
import com.sosauce.chocola.core.domain.online.QualityTier
import com.sosauce.chocola.core.domain.online.ResolveRequest
import com.sosauce.chocola.core.domain.online.ResolvedMedia
import com.sosauce.chocola.core.domain.online.tryInOrder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Base64

/** One page of music search results from one plugin. */
data class OnlineSearchPage(
    val pluginId: String,
    val tracks: List<CuteTrack>,
    val isEnd: Boolean
)

/** What getMediaSource returned for one quality key. */
data class PluginMediaSource(
    val url: String,
    val headers: Map<String, String>,
    val userAgent: String?,
    val quality: String?,
    val fromGetMediaSource: Boolean = false
)

/**
 * The MusicFree calls ByMusic's screens and player use: search (music), getMediaSource,
 * getLyric, getMusicInfo and the chart methods. Other protocol methods are callable through
 * [PluginManager.call] and get their screens in later steps.
 */
class PluginMusicService(
    private val manager: PluginManager,
    private val items: OnlineMusicItemStore
) {

    suspend fun searchMusic(pluginId: String, query: String, page: Int): OnlineSearchPage {
        val runtime = manager.runtime(pluginId)
        val manifest = runtime.manifest
        if (!manifest.canSearchMusic) throw PluginException(PluginErrorType.METHOD_MISSING, "这个插件不支持搜歌")
        val result = runtime.call(
            "search",
            listOf(JsonPrimitive(query), JsonPrimitive(page), JsonPrimitive("music"))
        ) as? JsonObject ?: return OnlineSearchPage(pluginId, emptyList(), true)
        val data = result["data"] as? kotlinx.serialization.json.JsonArray
        return rememberTracks(pluginId, manifest, data.orEmpty().filterIsInstance<JsonObject>(), result)
    }

    private suspend fun rememberTracks(
        pluginId: String,
        manifest: PluginManifest,
        songs: List<JsonObject>,
        response: JsonObject?
    ): OnlineSearchPage = withContext(Dispatchers.IO) {
        val remembered = LinkedHashMap<OnlineMediaId, JsonObject>()
        val tracks = songs.mapNotNull { item ->
            val withPlatform = MusicFreeItems.withPlatform(item, manifest.platform)
            val track = MusicFreeItems.toTrack(pluginId, manifest.effectivePrimaryKey, withPlatform)
                ?: return@mapNotNull null
            OnlineMediaId.parse(track.mediaId)?.let { remembered[it] = withPlatform }
            track
        }.distinctBy { it.mediaId }
        items.putAll(remembered)
        val isEnd = (response?.get("isEnd") as? JsonPrimitive)?.booleanOrNull ?: true
        OnlineSearchPage(pluginId, tracks, isEnd || tracks.isEmpty())
    }

    /** Loads the plugin if needed; throws when it is missing, disabled or fails to load. */
    suspend fun ensureUsable(pluginId: String) {
        manager.runtime(pluginId)
    }

    /** The item to hand back to the plugin: the one it returned earlier, or a minimal one. */
    suspend fun itemFor(id: OnlineMediaId, platform: String): JsonObject {
        val stored = withContext(Dispatchers.IO) { items.get(id) }
        if (stored != null) return stored
        return JsonObject(mapOf("id" to JsonPrimitive(id.trackId), "platform" to JsonPrimitive(platform)))
    }

    suspend fun mediaSource(id: OnlineMediaId, qualityKey: String): PluginMediaSource? {
        val runtime = manager.runtime(id.pluginId)
        val item = itemFor(id, runtime.manifest.platform)
        val quality = (item["qualities"] as? JsonObject)?.get(qualityKey) as? JsonObject
        val fallback = listOfNotNull(quality?.string("url"), item.string("url"))
            .mapNotNull { acceptedSource(it, emptyMap(), null, null) }
            .firstOrNull()
        if (!runtime.manifest.has("getMediaSource")) return fallback

        val raw = withTimeoutOrNull(MEDIA_SOURCE_TIMEOUT_MS) {
            try {
                runtime.call("getMediaSource", listOf(item, JsonPrimitive(qualityKey)), MEDIA_SOURCE_TIMEOUT_MS)
            } catch (e: PluginException) {
                // The runtime can map a timeout or QuickJS interruption to a plugin error.
                coroutineContext.ensureActive()
                throw e
            }
        } ?: throw PluginException(PluginErrorType.TIMEOUT, "插件响应超时")
        val result = raw as? JsonObject
        val url = ((raw as? JsonPrimitive) ?: (result?.get("url") as? JsonPrimitive))
            ?.takeIf { it.isString }?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return fallback
        val headers = (result?.get("headers") as? JsonObject).orEmpty()
            .mapNotNull { (key, value) -> (value as? JsonPrimitive)?.contentOrNull?.let { key to it } }
            .toMap()
        return normalizedSource(url, headers, result?.string("userAgent"), result?.string("quality"))
            ?.copy(fromGetMediaSource = true) ?: fallback
    }

    /** getLyric → raw lyrics + optional translation; falls back to the remembered item. */
    suspend fun lyrics(id: OnlineMediaId): OnlineLyricsText? {
        val runtime = manager.runtime(id.pluginId)
        val item = itemFor(id, runtime.manifest.platform)
        val fallback = lyricsFromJson(item)
        if (!runtime.manifest.has("getLyric")) return fallback
        val result = runtime.call("getLyric", listOf(item))
        return lyricsFromJson(result) ?: fallback
    }

    /** MusicFree fetches display metadata when a track becomes current. Use just the
     * cover, so a plugin response cannot replace the remembered identity, audio URL or headers. */
    suspend fun coverInfo(id: OnlineMediaId): String? {
        val runtime = manager.runtime(id.pluginId)
        if (!runtime.manifest.has("getMusicInfo")) return null
        val item = itemFor(id, runtime.manifest.platform)
        val extra = withTimeoutOrNull(COVER_INFO_TIMEOUT_MS) {
            runtime.call("getMusicInfo", listOf(item), timeoutMillis = COVER_INFO_TIMEOUT_MS)
        } as? JsonObject
        return extra?.artworkUrl()
    }

    /** Generic, method-whitelisted call for the remaining MusicFree protocol methods. */
    suspend fun callMethod(
        pluginId: String,
        method: String,
        args: List<JsonElement> = emptyList(),
        timeoutMillis: Long = 20_000L
    ): JsonElement {
        require(method in MusicFreeProtocol.METHODS) { "未知的插件协议方法：$method" }
        return manager.call(pluginId, method, args, timeoutMillis)
    }

    suspend fun albumInfo(id: OnlineMediaId): JsonElement {
        val platform = manager.runtime(id.pluginId).manifest.platform
        return callMethod(id.pluginId, "getAlbumInfo", listOf(itemFor(id, platform)))
    }

    suspend fun musicSheetInfo(id: OnlineMediaId): JsonElement {
        val platform = manager.runtime(id.pluginId).manifest.platform
        return callMethod(id.pluginId, "getMusicSheetInfo", listOf(itemFor(id, platform)))
    }

    suspend fun topLists(pluginId: String): List<MusicFreeChartGroup> =
        MusicFreeCharts.groups(callMethod(pluginId, "getTopLists"))

    suspend fun topListDetail(pluginId: String, item: JsonObject, page: Int? = null): OnlineSearchPage {
        val runtime = manager.runtime(pluginId)
        val args = if (page == null) listOf(item) else listOf(item, JsonPrimitive(page))
        val result = runtime.call("getTopListDetail", args)
        return rememberTracks(pluginId, runtime.manifest, MusicFreeCharts.songs(result), result as? JsonObject)
    }

    suspend fun recommendSheetTags(pluginId: String): MusicFreeRecommendations =
        MusicFreeRecommendationParser.tags(callMethod(pluginId, "getRecommendSheetTags"))

    suspend fun recommendSheetsByTag(
        pluginId: String,
        tag: MusicFreeSheetTag,
        page: Int
    ): MusicFreeSheetPage = MusicFreeRecommendationParser.sheets(
        callMethod(pluginId, "getRecommendSheetsByTag", listOf(tag.item, JsonPrimitive(page)))
    )

    suspend fun sheetInfo(pluginId: String, sheet: MusicFreeSheetItem, page: Int): OnlineSearchPage {
        val runtime = manager.runtime(pluginId)
        val item = MusicFreeItems.withPlatform(sheet.item, runtime.manifest.platform)
        val result = runtime.call("getMusicSheetInfo", listOf(item, JsonPrimitive(page)))
        return rememberTracks(pluginId, runtime.manifest, MusicFreeCharts.songs(result), result as? JsonObject)
    }

    suspend fun musicComments(id: OnlineMediaId): JsonElement {
        val platform = manager.runtime(id.pluginId).manifest.platform
        return callMethod(id.pluginId, "getMusicComments", listOf(itemFor(id, platform)))
    }
}

/**
 * Connects the player's resolve step (#36) to the plugin's getMediaSource. Quality is
 * requested from the top of [ResolveRequest.quality] (by default the highest tier) and
 * steps down one tier at a time. Tiers that share a MusicFree key are asked only once.
 */
class PluginOnlineMediaResolver(
    private val service: PluginMusicService,
    private val getString: (Int) -> String
) : OnlineMediaResolver {

    override suspend fun resolve(request: ResolveRequest): ResolvedMedia {
        // A missing, disabled or broken plugin fails right away instead of once per tier.
        try {
            service.ensureUsable(request.id.pluginId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw OnlineResolveException(getString(R.string.online_resolve_plugin_unavailable))
        }

        val asked = HashMap<String, Result<PluginMediaSource?>>()
        var firstError: Int? = null
        val outcome = request.quality.tryInOrder { tier ->
            val key = tier.musicFreeKey
            val result = asked.getOrPut(key) {
                try {
                    Result.success(service.mediaSource(request.id, key))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val type = e.resolveErrorType()
                    val reason = if ((e as? PluginException)?.type == PluginErrorType.TIMEOUT) {
                        R.string.online_resolve_timeout
                    } else {
                        R.string.online_resolve_plugin_error
                    }
                    if (firstError == null) {
                        firstError = reason
                        DiagLogger.w("PluginOnlineServices", "stage=resolve tier=$key error=$type")
                    }
                    Result.failure(OnlineResolveException(getString(reason)))
                }
            }
            val source = result.getOrThrow() ?: return@tryInOrder null
            if (!OnlineUrlPolicy.isAllowedMedia(source.url, source.fromGetMediaSource)) {
                throw OnlineResolveException(getString(R.string.online_resolve_invalid_url))
            }
            source
        } ?: throw OnlineResolveException(getString(firstError ?: R.string.online_resolve_invalid_url))

        val source = outcome.value
        return ResolvedMedia(
            url = source.url,
            headers = source.headers,
            userAgent = source.userAgent,
            // Only what the plugin reports; real quality is measured in a later step.
            servedTier = QualityTier.fromMusicFreeKey(source.quality),
            attempts = outcome.attempts,
            fromGetMediaSource = source.fromGetMediaSource
        )
    }
}

private const val COVER_INFO_TIMEOUT_MS = 4_000L
private const val MEDIA_SOURCE_TIMEOUT_MS = 12_000L

private fun Exception.resolveErrorType(): String =
    (this as? PluginException)?.type?.name ?: javaClass.simpleName

internal data class NormalizedSourceUrl(val url: String, val authorization: String?)

/**
 * MusicFree strips `user:password@` from a plugin URL and sends it as
 * `Authorization: Basic`. ByMusic otherwise rejects any URL with userinfo,
 * so the same source plays in MusicFree and fails here.
 */
private fun normalizeMusicFreeSourceUrl(raw: String): NormalizedSourceUrl? {
    val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
    val userInfo = uri.rawUserInfo?.takeIf { it.isNotEmpty() } ?: return NormalizedSourceUrl(uri.toString(), null)
    val decoded = runCatching {
        URLDecoder.decode(userInfo.replace("+", "%2B"), StandardCharsets.UTF_8)
    }.getOrNull() ?: return null
    val separator = decoded.indexOf(':')
    if (separator <= 0 || separator == decoded.lastIndex) return null
    val token = Base64.getEncoder().encodeToString(decoded.toByteArray(StandardCharsets.UTF_8))
    val stripped = stripUserInfo(raw.trim()) ?: return null
    return NormalizedSourceUrl(stripped, "Basic $token")
}

private fun acceptedSource(
    rawUrl: String?,
    headers: Map<String, String>,
    userAgent: String?,
    quality: String?
): PluginMediaSource? {
    val source = normalizedSource(rawUrl, headers, userAgent, quality) ?: return null
    if (!OnlineUrlPolicy.isAllowedMedia(source.url)) return null
    return source
}

/** Converts MusicFree-style userinfo URLs without applying the final URL policy. */
private fun normalizedSource(
    rawUrl: String?,
    headers: Map<String, String>,
    userAgent: String?,
    quality: String?
): PluginMediaSource? {
    if (rawUrl.isNullOrBlank()) return null
    val normalized = normalizeMusicFreeSourceUrl(rawUrl) ?: return null
    val merged = buildMap {
        putAll(headers)
        val auth = normalized.authorization
        if (auth != null && keys.none { it.equals("Authorization", ignoreCase = true) }) put("Authorization", auth)
    }
    return PluginMediaSource(normalized.url, merged, userAgent, quality)
}

/** Removes `user:password@` without re-encoding the path or query. */
private fun stripUserInfo(raw: String): String? {
    val scheme = raw.indexOf("://")
    if (scheme < 0) return null
    val authority = scheme + 3
    val at = raw.indexOf('@', authority)
    val end = raw.indexOfAny(charArrayOf('/', '?', '#'), authority).let { if (it < 0) raw.length else it }
    if (at < 0 || at > end) return null
    return raw.removeRange(authority, at + 1)
}

private fun JsonObject.firstNonBlank(vararg keys: String): String? {
    for (key in keys) {
        val value = string(key)?.trim().orEmpty()
        if (value.isNotEmpty()) return value
    }
    return null
}

private fun lyricsFromJson(value: JsonElement?): OnlineLyricsText? {
    return when (value) {
        is JsonObject -> {
            (value["data"] as? JsonObject)?.let { lyricsFromJson(it) }?.let { return it }
            val raw = value.firstNonBlank("rawLrc", "lrc", "lyric", "content") ?: return null
            val translation = value.firstNonBlank(
                "translation",
                "translate",
                "translatedLrc",
                "translationLrc"
            )
            OnlineLyricsText(raw, translation)
        }
        is JsonPrimitive -> value.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }?.let { OnlineLyricsText(it) }
        else -> null
    }
}

class PluginOnlineLyricsProvider(private val service: PluginMusicService) : OnlineLyricsProvider {
    override suspend fun lyrics(id: OnlineMediaId): OnlineLyricsText? = try {
        service.lyrics(id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }
}
