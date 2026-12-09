package com.sosauce.chocola.core.data.download

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import com.kyant.taglib.Picture
import com.kyant.taglib.TagLib
import c2cw.bymusic.core.data.diagnostics.DiagLogger
import c2cw.bymusic.core.data.plugin.PluginErrorType
import c2cw.bymusic.core.data.plugin.PluginException
import c2cw.bymusic.core.data.plugin.PluginMusicService
import c2cw.bymusic.core.data.plugin.PluginNetwork
import c2cw.bymusic.core.domain.online.OnlineLyricsProvider
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.online.QualityRequest
import c2cw.bymusic.core.domain.online.QualityTier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit

internal sealed interface OnlineDownloadResult {
    data class Saved(val uri: Uri, val quality: QualityTier, val downgraded: Boolean) : OnlineDownloadResult
    data class Rejected(val failures: List<DownloadFailure>) : OnlineDownloadResult
    data object UnsupportedAndroid : OnlineDownloadResult
}

internal data class OnlineDownloadMetadata(
    val title: String,
    val artist: String?,
    val album: String?,
    val artUri: String?,
    val lyrics: String?
)

internal class OnlineDownloadPipeline(
    private val context: Context,
    private val music: PluginMusicService,
    private val transfer: DownloadTransfer,
    private val lyricsProvider: OnlineLyricsProvider,
    client: OkHttpClient
) {
    private val artworkClient = client.newBuilder()
        .connectTimeout(ART_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .readTimeout(ART_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        .build()

    suspend fun download(
        id: OnlineMediaId,
        metadata: OnlineDownloadMetadata,
        expectedDurationMs: Long?,
        quality: QualityRequest
    ): OnlineDownloadResult = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return@withContext OnlineDownloadResult.UnsupportedAndroid
        }
        music.ensureUsable(id.pluginId)
        val temporary = File.createTempFile("online-download-", ".part", context.cacheDir)
        try {
            val result = validateDownload(quality, expectedDurationMs) { key ->
                val source = try {
                    music.mediaSource(id, key)
                } catch (e: PluginException) {
                    val reason = if (e.type == PluginErrorType.TIMEOUT) "timeout" else "plugin_exception"
                    DiagLogger.w(TAG, "tier=$key stage=resolve $reason type=${e.type}")
                    return@validateDownload DownloadAttempt.Failed(DownloadRejection.UNAVAILABLE)
                }
                if (source == null) {
                    DiagLogger.w(TAG, "tier=$key stage=resolve no_source")
                    return@validateDownload DownloadAttempt.Failed(DownloadRejection.UNAVAILABLE)
                }
                if (!transfer.fetch(source, temporary)) {
                    DiagLogger.w(TAG, "tier=$key stage=transfer failed")
                    return@validateDownload DownloadAttempt.Failed(DownloadRejection.UNAVAILABLE)
                }
                val audio = sniffDownload(temporary)
                    ?: return@validateDownload DownloadAttempt.Failed(DownloadRejection.INVALID_AUDIO)
                DownloadAttempt.Ready(audio, audio.container)
            }
            when (result) {
                is DownloadValidation.Rejected -> OnlineDownloadResult.Rejected(result.failures)
                is DownloadValidation.Accepted -> {
                    // Lyrics are optional metadata, not part of WorkManager's 10 KiB input.
                    val lyrics = metadata.lyrics ?: withTimeoutOrNull(8_000) {
                        try {
                            lyricsProvider.lyrics(id)?.raw
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null // A lyrics failure must not discard validated audio.
                        }
                    }
                    OnlineDownloadResult.Saved(
                        publish(temporary, metadata.copy(lyrics = lyrics), result.value),
                        result.measuredQuality,
                        result.downgraded
                    )
                }
            }
        } finally {
            temporary.delete()
        }
    }

    /** Reads only the file header; a full MediaCodec decode is not a download requirement. */
    private fun sniffDownload(file: File): DownloadAudio? {
        val length = file.length()
        if (length <= 0) return null
        val header = file.inputStream().buffered().use { input ->
            val bytes = ByteArray(AudioSniffer.HEADER_BYTES)
            var offset = 0
            while (offset < bytes.size) {
                val count = input.read(bytes, offset, bytes.size - offset)
                if (count <= 0) break
                offset += count
            }
            bytes.copyOf(offset)
        }
        val sniff = AudioSniffer.sniff(header)
        if (!sniff.container.isAudio) return null
        return DownloadAudio(sniff.container, length, sniff.flac)
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private suspend fun publish(file: File, metadata: OnlineDownloadMetadata, container: AudioContainer): Uri {
        val job = currentCoroutineContext()
        job.ensureActive()
        DiagLogger.i(TAG, "stage=publish")
        val resolver = context.contentResolver
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val safeTitle = metadata.title.map { if (it.isISOControl() || it == '/' || it == '\\') '_' else it }
            .joinToString("").trim(' ', '.').take(80).ifBlank { "ByMusic" }
        val values = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, "$safeTitle.${requireNotNull(container.extension)}")
            put(MediaStore.Audio.Media.MIME_TYPE, requireNotNull(container.mimeType))
            put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/ByMusic")
            put(MediaStore.Audio.Media.TITLE, metadata.title.take(200))
            metadata.artist?.takeIf { it.isNotBlank() }?.let { put(MediaStore.Audio.Media.ARTIST, it.take(200)) }
            metadata.album?.takeIf { it.isNotBlank() }?.let { put(MediaStore.Audio.Media.ALBUM, it.take(200)) }
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw IOException("MediaStore insert failed")
        var published = false
        try {
            val output = resolver.openOutputStream(uri) ?: throw IOException("MediaStore output missing")
            output.use {
                file.inputStream().use { input ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        job.ensureActive()
                        val count = input.read(buffer)
                        if (count == -1) break
                        output.write(buffer, 0, count)
                    }
                }
            }
            job.ensureActive()
            writeTags(resolver, uri, metadata)
            job.ensureActive()
            val ready = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
            if (resolver.update(uri, ready, null, null) != 1) throw IOException("MediaStore publish failed")
            published = true
            return uri
        } finally {
            if (!published) runCatching { resolver.delete(uri, null, null) }
        }
    }

    private fun writeTags(resolver: ContentResolver, uri: Uri, metadata: OnlineDownloadMetadata) {
        val descriptor = resolver.openFileDescriptor(uri, "rw")
        if (descriptor == null) {
            Log.w(TAG, "tag write skipped: no rw descriptor")
            return
        }
        descriptor.use {
            val properties = HashMap<String, Array<String>>()
            properties["TITLE"] = arrayOf(metadata.title.take(200))
            metadata.artist?.takeIf { it.isNotBlank() }?.let { properties["ARTIST"] = arrayOf(it.take(200)) }
            metadata.album?.takeIf { it.isNotBlank() }?.let { properties["ALBUM"] = arrayOf(it.take(200)) }
            metadata.lyrics?.takeIf { it.isNotBlank() }?.let { properties["LYRICS"] = arrayOf(it.take(8_000)) }
            runCatching { TagLib.savePropertyMap(it.dup().detachFd(), properties) }
                .onFailure { e -> Log.w(TAG, "save tags failed: ${e.message}") }
            readArtwork(resolver, metadata.artUri)?.let { (bytes, mimeType) ->
                runCatching {
                    TagLib.savePictures(it.dup().detachFd(), arrayOf(Picture(bytes, "Front cover", "Front Cover", mimeType)))
                }.onFailure { e -> Log.w(TAG, "save artwork failed: ${e.message}") }
            }
        }
    }

    private fun readArtwork(resolver: ContentResolver, artUri: String?): Pair<ByteArray, String>? {
        if (artUri.isNullOrBlank()) return null
        return try {
            when {
                artUri.startsWith("http://", ignoreCase = true) || artUri.startsWith("https://", ignoreCase = true) -> {
                    val url = PluginNetwork.parseUrl(artUri) ?: return null
                    artworkClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                        if (!response.isSuccessful) return null
                        val body = response.body ?: return null
                        val mime = body.contentType()?.toString()?.substringBefore(';') ?: "image/jpeg"
                        body.byteStream().readLimited(MAX_ART_BYTES) to mime
                    }
                }
                else -> {
                    val uri = Uri.parse(artUri)
                    val mime = resolver.getType(uri)?.substringBefore(';')?.trim().orEmpty()
                        .ifBlank { "image/jpeg" }
                    resolver.openInputStream(uri)?.use { stream -> stream.readLimited(MAX_ART_BYTES) to mime }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "read artwork failed: ${e.javaClass.simpleName}")
            null
        }
    }

    private fun InputStream.readLimited(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (total < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - total))
            if (count <= 0) break
            output.write(buffer, 0, count)
            total += count
        }
        return output.toByteArray()
    }

    private companion object {
        const val TAG = "OnlineDownload"
        const val ART_TIMEOUT_MS = 8_000L
        const val MAX_ART_BYTES = 2_000_000
    }
}
