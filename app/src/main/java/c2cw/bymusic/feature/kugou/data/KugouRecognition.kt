package c2cw.bymusic.feature.kugou.data

import c2cw.bymusic.R
import c2cw.bymusic.feature.recognition.data.WavFormat
import c2cw.bymusic.feature.recognition.domain.PluginErrorKind
import c2cw.bymusic.feature.recognition.domain.RecognitionAudio
import c2cw.bymusic.feature.recognition.domain.RecognitionOutcome
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginInfo
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginRegistry
import c2cw.bymusic.feature.recognition.domain.RecognizedSong
import c2cw.bymusic.feature.recognition.domain.SongRecognitionPlugin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal const val KUGOU_RECOGNITION_ID = "bymusic.kugou.recognition"

internal class KugouRecognition(private val api: KugouApi) : SongRecognitionPlugin {
    override val info = RecognitionPluginInfo(KUGOU_RECOGNITION_ID, "KuGou / 酷狗", "kugou")

    override suspend fun recognize(audio: RecognitionAudio): RecognitionOutcome = withContext(Dispatchers.IO) {
        val size = audio.file.length()
        if (audio.mimeType != WavFormat.MIME_TYPE || audio.channelCount != 1 ||
            audio.sampleRateHz !in 8_000..48_000 || size !in 46..1_600_000) {
            return@withContext RecognitionOutcome.PluginError(PluginErrorKind.SCRIPT_ERROR)
        }
        val bytes = try {
            audio.file.readBytes()
        } catch (_: java.io.IOException) {
            return@withContext RecognitionOutcome.PluginError(PluginErrorKind.SCRIPT_ERROR)
        }
        if (bytes.size != size.toInt() || bytes.size % 2 != 0) {
            return@withContext RecognitionOutcome.PluginError(PluginErrorKind.SCRIPT_ERROR)
        }
        val pcm = pcm8k(bytes.copyOfRange(WavFormat.HEADER_SIZE, bytes.size), audio.sampleRateHz)
        val data = try {
            api.call(GATEWAY, "/fingerprint.service/v1/music_trackid_mulit",
                mapOf("fpid" to System.currentTimeMillis().toString(), "area_code" to "1",
                    "useid" to "0", "multi_result" to "1"),
                method = "POST", headers = mapOf("User-Agent" to "KuGou/11490 (Android)"), pcm = pcm)
        } catch (e: KugouError) {
            return@withContext if (e.resource == R.string.kugou_invalid_response)
                RecognitionOutcome.PluginError(PluginErrorKind.SCRIPT_ERROR) else RecognitionOutcome.NetworkError()
        }
        val hits = data.optJSONArray("data")
        if (hits == null) {
            return@withContext if (data.optInt("status") == 1) RecognitionOutcome.NoMatch
                else RecognitionOutcome.PluginError(PluginErrorKind.SCRIPT_ERROR)
        }
        val best = (0 until hits.length()).mapNotNull(hits::optJSONObject)
            .filter { it.kgText("songname", "song_name", "filename", "name") != null }
            .minByOrNull { it.optDouble("dist").takeIf(Double::isFinite) ?: 1.0 }
            ?: return@withContext RecognitionOutcome.NoMatch
        RecognitionOutcome.Match(RecognizedSong(
            title = best.kgText("songname", "song_name", "filename", "name").orEmpty(),
            artist = best.kgText("singername", "singer_name", "author_name").orEmpty(),
            album = best.kgText("albumname", "album_name", "album"),
            durationMs = best.optLong("timelength").takeIf { it > 0 },
            platform = info.platform,
            platformSongId = best.kgText("hash", "hash_128", "FileHash"),
            sourcePluginId = info.id,
            sourcePluginName = info.name,
        ))
    }
}

internal class BuiltInRecognitionRegistry(kugou: KugouRecognition) : RecognitionPluginRegistry {
    override val plugins = MutableStateFlow<List<SongRecognitionPlugin>>(listOf(kugou)).asStateFlow()
}

/** Box-filter before downsampling mono little-endian PCM16. */
internal fun pcm8k(source: ByteArray, hz: Int): ByteArray {
    if (hz == 8_000) return source
    val input = ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    val count = input.limit() * 8_000L / hz
    val output = ByteBuffer.allocate(count.toInt() * 2).order(ByteOrder.LITTLE_ENDIAN)
    for (i in 0 until count) {
        val from = (i * hz / 8_000).toInt()
        val to = ((i + 1) * hz / 8_000).toInt()
        var sum = 0
        for (index in from until to) sum += input[index]
        output.putShort((sum / (to - from)).toShort())
    }
    return output.array()
}
