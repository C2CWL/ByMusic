package c2cw.bymusic.feature.kugou.data

import android.util.Base64
import c2cw.bymusic.core.domain.online.OnlineLyricsProvider
import c2cw.bymusic.core.domain.online.OnlineLyricsText
import c2cw.bymusic.core.domain.online.OnlineMediaId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

class KugouOnlineLyricsProvider(private val client: OkHttpClient) : OnlineLyricsProvider {
    override suspend fun lyrics(id: OnlineMediaId): OnlineLyricsText? = withContext(Dispatchers.IO) {
        val hash = id.trackId.split(':').first().takeIf { Regex("[0-9a-fA-F]{32}").matches(it) }
            ?: return@withContext null
        val search = get("https://lyrics.kugou.com/search?ver=1&man=yes&client=pc&hash=$hash")
            ?: return@withContext null
        val candidate = JSONObject(search).optJSONArray("candidates")?.let { array ->
            (0 until array.length()).mapNotNull { array.optJSONObject(it) }.firstOrNull()
        } ?: return@withContext null
        val lyricId = candidate.optLong("id")
        val accessKey = URLEncoder.encode(candidate.optString("accesskey"), "UTF-8")
        val download = get("https://lyrics.kugou.com/download?ver=1&client=pc&id=$lyricId&accesskey=$accessKey&fmt=lrc&charset=utf8")
            ?: return@withContext null
        val content = JSONObject(download).optString("content")
        val raw = try {
            String(Base64.decode(content, Base64.DEFAULT), StandardCharsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            return@withContext null
        }
        raw.takeIf { it.isNotBlank() }?.let(::OnlineLyricsText)
    }

    private fun get(url: String): String? = try {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            response.body?.string()?.takeIf { response.isSuccessful }
        }
    } catch (_: IOException) {
        null
    }
}
