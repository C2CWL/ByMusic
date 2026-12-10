package c2cw.bymusic.feature.netease

import c2cw.bymusic.R
import c2cw.bymusic.core.data.plugin.PluginRedirects
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.online.OnlineResolveException
import c2cw.bymusic.core.domain.online.OnlineTracks
import c2cw.bymusic.core.domain.online.OnlineUrlPolicy
import c2cw.bymusic.core.domain.online.QualityTier
import c2cw.bymusic.core.domain.online.ResolvedMedia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException

internal const val NETEASE_SOURCE = "bymusic.netease"
private const val HOME = "https://music.163.com/"
private val numericId = Regex("[1-9][0-9]{0,18}")
internal data class NeteasePlaylist(val id: String, val name: String, val cover: String?)
internal class NeteaseError(val resource: Int) : Exception()

internal class NeteaseCatalog(client: OkHttpClient) {
    private val client = client.newBuilder().callTimeout(15, TimeUnit.SECONDS).build()

    private suspend fun request(path: String, vararg params: Pair<String, String>): JSONObject {
        val url = requireNotNull(HOME.toHttpUrl().resolve(path)).newBuilder().apply {
            params.forEach { (key, value) -> addQueryParameter(key, value) }
        }.build()
        val request = Request.Builder().url(url).header("Referer", HOME)
            .header("User-Agent", "Mozilla/5.0").header("Accept", "application/json")
            .tag(PluginRedirects::class.java, PluginRedirects(follow = false)).build()
        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) =
                    continuation.resumeWithException(NeteaseError(R.string.netease_network_error))

                override fun onResponse(call: Call, response: Response) {
                    continuation.resumeWith(runCatching {
                        response.use {
                            if (!it.isSuccessful) throw NeteaseError(R.string.netease_network_error)
                            val source = it.body?.source() ?: throw NeteaseError(R.string.netease_response_error)
                            if (source.request(4_194_305L)) throw NeteaseError(R.string.netease_response_error)
                            val json = JSONObject(source.readUtf8())
                            if (json.optInt("code") != 200) throw NeteaseError(R.string.netease_response_error)
                            json
                        }
                    }.recoverCatching { e ->
                        when (e) {
                            is IOException -> throw NeteaseError(R.string.netease_network_error)
                            is JSONException -> throw NeteaseError(R.string.netease_response_error)
                            else -> throw e
                        }
                    })
                }
            })
        }
    }

    suspend fun playlists(charts: Boolean): List<NeteasePlaylist> {
        val json = if (charts) request("api/toplist") else
            request("api/playlist/list", "cat" to "全部", "order" to "hot", "limit" to "30", "offset" to "0")
        return json.rows(if (charts) "list" else "playlists").mapNotNull { row ->
            val id = row.id() ?: return@mapNotNull null
            val name = row.text("name") ?: return@mapNotNull null
            NeteasePlaylist(id, name, OnlineUrlPolicy.normalizeArtwork(row.text("coverImgUrl")))
        }.distinctBy { it.id }
    }

    suspend fun tracks(playlist: NeteasePlaylist): List<CuteTrack> {
        val root = request("api/v6/playlist/detail", "id" to playlist.id, "n" to "50")
        return neteaseTracks(root.optJSONObject("playlist")?.optJSONArray("tracks"))
    }

    suspend fun search(query: String): List<CuteTrack> {
        val root = request("api/cloudsearch/pc", "s" to query, "type" to "1", "limit" to "40", "offset" to "0")
        return neteaseTracks(root.optJSONObject("result")?.optJSONArray("songs"))
    }

    suspend fun resolve(id: OnlineMediaId, unavailable: String): ResolvedMedia {
        if (!numericId.matches(id.trackId)) throw OnlineResolveException(unavailable)
        val root = try {
            request("api/song/enhance/player/url", "ids" to "[${id.trackId}]", "br" to "128000")
        } catch (e: CancellationException) {
            throw e
        } catch (_: NeteaseError) {
            throw OnlineResolveException(unavailable)
        }
        val url = neteaseStream(root.optJSONArray("data"), id.trackId) ?: throw OnlineResolveException(unavailable)
        return ResolvedMedia(url, servedTier = QualityTier.LOSSY_128)
    }
}

private fun JSONObject.text(key: String) = if (isNull(key)) null else optString(key).trim().takeIf(String::isNotEmpty)
private fun JSONObject.id() = text("id")?.takeIf(numericId::matches)
private fun JSONArray?.rows(): List<JSONObject> = (0 until minOf(this?.length() ?: 0, 100)).mapNotNull { this?.optJSONObject(it) }
private fun JSONObject.rows(key: String) = optJSONArray(key).rows()

internal fun neteaseTracks(rows: JSONArray?): List<CuteTrack> = rows.rows().mapNotNull { track ->
    val id = track.id() ?: return@mapNotNull null
    val title = track.text("name") ?: return@mapNotNull null
    val album = track.optJSONObject("al") ?: track.optJSONObject("album")
    val artists = (track.optJSONArray("ar") ?: track.optJSONArray("artists")).rows()
    OnlineTracks.create(OnlineMediaId(NETEASE_SOURCE, id), title,
        artists.mapNotNull { it.text("name") }.joinToString(" / "),
        album?.text("name").orEmpty(), album?.text("picUrl"), track.optLong("dt", track.optLong("duration")))
}.distinctBy { it.mediaId }

internal fun neteaseStream(rows: JSONArray?, id: String): String? = rows.rows()
    .firstOrNull { it.id() == id && it.optInt("code") == 200 && it.isNull("freeTrialInfo") }
    ?.text("url")?.takeIf { OnlineUrlPolicy.isAllowedMedia(it) }

internal fun neteaseSongLink(id: OnlineMediaId): String? = id.trackId
    .takeIf { id.pluginId == NETEASE_SOURCE && numericId.matches(it) }
    ?.let { "${HOME}song?id=$it" }
