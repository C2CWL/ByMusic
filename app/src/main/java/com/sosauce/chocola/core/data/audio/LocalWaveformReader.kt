package com.sosauce.chocola.core.data.audio

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** On-demand, in-memory waveform cache; at most one local decoder is active per app process. */
internal object LocalWaveformReader {
    private data class Source(val mediaId: String, val uri: String, val durationMs: Long)

    private data class CachedWaveform(val bars: FloatArray?, val retryAfter: Long)

    private val mutex = Mutex()
    private val cache = LinkedHashMap<Source, CachedWaveform>(CACHE_ENTRIES, 0.75f, true)

    suspend fun read(context: Context, mediaId: String, uri: String, durationMs: Long): FloatArray? {
        if (mediaId.isEmpty() || !isLocalWaveformUri(uri) || durationMs !in 1..WAVEFORM_MAX_DURATION_MS) return null
        val key = Source(mediaId, uri, durationMs)
        return withContext(Dispatchers.IO) {
            mutex.withLock {
                val now = SystemClock.elapsedRealtime()
                cache[key]?.let {
                    if (it.bars != null || now < it.retryAfter) return@withLock it.bars
                }
                val result = try {
                    decode(context, Uri.parse(uri), durationMs)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Unsupported/removed/expired source: keep the regular seek bar.
                    null
                }
                coroutineContext.ensureActive()
                // Transient codec contention and missing permissions can change while the app stays open.
                cache[key] = CachedWaveform(result, SystemClock.elapsedRealtime() + RETRY_COOLDOWN_MS)
                if (cache.size > CACHE_ENTRIES) cache.remove(cache.keys.first())
                result
            }
        }
    }

    private suspend fun decode(context: Context, uri: Uri, durationMs: Long): FloatArray? {
        val deadline = SystemClock.elapsedRealtime() + MAX_ANALYSIS_MS
        val extractor = MediaExtractor()
        try {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { asset ->
                // A local provider may expose a pipe or omit length; neither is safe to probe here.
                val length = asset.length
                if (length !in 1..MAX_SOURCE_BYTES) return null
                extractor.setDataSource(asset.fileDescriptor, asset.startOffset, length)
            } ?: return null
            val index = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null
            val format = extractor.getTrackFormat(index)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            if (format.readInt(MediaFormat.KEY_MAX_INPUT_SIZE, 0) > MAX_CODEC_BUFFER_BYTES ||
                format.readInt(MediaFormat.KEY_CHANNEL_COUNT, 0) !in 1..MAX_CHANNELS ||
                format.readInt(MediaFormat.KEY_SAMPLE_RATE, 0) !in 1..MAX_RATE
            ) return null
            extractor.selectTrack(index)
            coroutineContext.ensureActive()
            if (SystemClock.elapsedRealtime() >= deadline) return null
            val codec = MediaCodec.createDecoderByType(mime)
            try {
                codec.configure(format, null, null, 0)
                codec.start()
                val sourceDurationUs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    format.getLong(MediaFormat.KEY_DURATION).takeIf { it in 1..WAVEFORM_MAX_DURATION_MS * 1_000L }
                } else null
                return collect(codec, extractor, sourceDurationUs ?: durationMs * 1_000L, deadline)
            } finally {
                codec.release()
            }
        } finally {
            extractor.release()
        }
    }

    private suspend fun collect(
        codec: MediaCodec,
        extractor: MediaExtractor,
        durationUs: Long,
        deadline: Long,
    ): FloatArray? {
        val envelope = WaveformEnvelope(durationUs)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        var channels = 0
        var sampleRate = 0
        var frameSize = 0
        var pcm: WaveformPcm? = null
        var firstPtsUs: Long? = null
        var decodedBytes = 0L
        val scope = coroutineContext
        while (!outputDone && SystemClock.elapsedRealtime() < deadline) {
            scope.ensureActive()
            var progressed = false
            if (!inputDone) {
                val inputIndex = codec.dequeueInputBuffer(0)
                if (inputIndex >= 0) {
                    progressed = true
                    val input = codec.getInputBuffer(inputIndex) ?: return null
                    val pts = extractor.sampleTime
                    val sampleSize = extractor.sampleSize
                    if (pts < 0 || sampleSize < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        if (sampleSize > minOf(input.capacity(), MAX_CODEC_BUFFER_BYTES)) return null
                        if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED != 0) return null
                        input.clear()
                        val size = extractor.readSampleData(input, 0)
                        if (size < 0) return null
                        codec.queueInputBuffer(inputIndex, 0, size, pts, 0)
                        extractor.advance()
                    }
                }
            }
            when (val index = codec.dequeueOutputBuffer(info, 0)) {
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    progressed = true
                    val format = codec.outputFormat
                    channels = format.readInt(MediaFormat.KEY_CHANNEL_COUNT, 0)
                    sampleRate = format.readInt(MediaFormat.KEY_SAMPLE_RATE, 0)
                    if (channels !in 1..MAX_CHANNELS || sampleRate !in 1..MAX_RATE) return null
                    val encoding = format.readInt(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                    pcm = when (encoding) {
                        AudioFormat.ENCODING_PCM_16BIT -> WaveformPcm.SIGNED_16
                        AudioFormat.ENCODING_PCM_24BIT_PACKED -> WaveformPcm.SIGNED_24_PACKED
                        AudioFormat.ENCODING_PCM_32BIT -> WaveformPcm.SIGNED_32
                        AudioFormat.ENCODING_PCM_FLOAT -> WaveformPcm.FLOAT
                        else -> return null
                    }
                    frameSize = channels * pcm.bytesPerSample
                }
                in 0..Int.MAX_VALUE -> {
                    progressed = true
                    try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val output = codec.getOutputBuffer(index)?.order(ByteOrder.nativeOrder()) ?: return null
                            val encoding = pcm ?: return null
                            if (info.size > MAX_CODEC_BUFFER_BYTES || info.size % frameSize != 0 ||
                                info.offset < 0 || info.offset > output.limit() - info.size
                            ) return null
                            decodedBytes += info.size
                            if (decodedBytes > MAX_DECODED_BYTES) return null
                            val firstPts = firstPtsUs ?: info.presentationTimeUs.also { firstPtsUs = it }
                            val baseTime = (info.presentationTimeUs - firstPts).coerceAtLeast(0)
                            val frames = info.size / frameSize
                            // Decimate only the envelope measurement, not codec input; measure all channels.
                            val stride = (sampleRate / PROBES_PER_SECOND).coerceAtLeast(1)
                            for (frame in 0 until frames step stride) {
                                val frameOffset = info.offset + frame * frameSize
                                var peak = 0f
                                for (channel in 0 until channels) {
                                    val sampleOffset = frameOffset + channel * encoding.bytesPerSample
                                    peak = maxOf(peak, encoding.amplitude(output, sampleOffset))
                                }
                                envelope.add(baseTime + frame * 1_000_000L / sampleRate, peak)
                            }
                        }
                    } finally {
                        codec.releaseOutputBuffer(index, false)
                    }
                    outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
            }
            // Do not wait on every compressed frame or spin when both queues are idle.
            if (!progressed) delay(1)
        }
        return if (outputDone) envelope.finish() else null
    }

    private fun MediaFormat.readInt(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default

    private const val CACHE_ENTRIES = 24
    private const val MAX_SOURCE_BYTES = 256L * 1024 * 1024
    private const val MAX_DECODED_BYTES = 384L * 1024 * 1024
    private const val MAX_CODEC_BUFFER_BYTES = 2 * 1024 * 1024
    private const val MAX_ANALYSIS_MS = 12_000L
    private const val RETRY_COOLDOWN_MS = 30_000L
    private const val MAX_CHANNELS = 8
    private const val MAX_RATE = 192_000
    private const val PROBES_PER_SECOND = 4_000
}
