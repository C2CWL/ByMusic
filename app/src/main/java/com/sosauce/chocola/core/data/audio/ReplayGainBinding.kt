package com.sosauce.chocola.core.data.audio

import android.content.Context
import android.net.Uri
import android.util.LruCache
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.kyant.taglib.TagLib
import com.sosauce.chocola.core.data.datastore.PreferencesKeys
import com.sosauce.chocola.core.data.datastore.dataStore
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.player.ReplayGainMode
import com.sosauce.chocola.core.domain.player.ReplayGainTags
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@UnstableApi
internal class ReplayGainBinding(
    private val player: Player,
    private val processor: ReplayGainAudioProcessor,
    context: Context,
    scope: CoroutineScope,
) : AutoCloseable {
    private val currentUri = MutableStateFlow(player.currentMediaItem?.replayGainUri())
    private val cache = LruCache<Uri, ReplayGainTags>(64)
    private val listener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val uri = mediaItem?.replayGainUri()
            // A delayed tag read from the previous song must not alter the new song.
            if (currentUri.value != uri) processor.multiplier = 1f
            currentUri.value = uri
        }
    }

    private val job = scope.launch {
        val mode = context.dataStore.data
            .map { ReplayGainMode.stored(it[PreferencesKeys.REPLAY_GAIN_MODE]) }
            .distinctUntilChanged()
            .catch { if (it is IOException) emit(ReplayGainMode.OFF) else throw it }

        combine(mode, currentUri, ::Pair).collectLatest { (selected, uri) ->
            if (selected == ReplayGainMode.OFF || uri == null) {
                processor.multiplier = 1f
                return@collectLatest
            }
            val tags = cache.get(uri) ?: withContext(Dispatchers.IO) { context.readReplayGain(uri) }
                ?.also { cache.put(uri, it) }
            processor.multiplier = tags?.multiplier(selected) ?: 1f
        }
    }

    init {
        player.addListener(listener)
    }

    override fun close() {
        job.cancel()
        player.removeListener(listener)
        processor.multiplier = 1f
    }

    private fun MediaItem.replayGainUri(): Uri? =
        localConfiguration?.uri?.takeUnless { OnlineMediaId.isOnline(mediaId) }
            ?.takeIf { it.scheme == "content" || it.scheme == "file" }

    private fun Context.readReplayGain(uri: Uri): ReplayGainTags? = runCatching {
        contentResolver.openFileDescriptor(uri, "r")?.use { fd ->
            val duplicate = fd.dup()?.detachFd() ?: return@use null
            val properties = TagLib.getMetadata(duplicate, readPictures = false)?.propertyMap
                ?: return@use null
            ReplayGainTags.read { key ->
                properties.asSequence().filter { it.key.equals(key, ignoreCase = true) }
                    .flatMap { it.value.asSequence() }
            }
        }
    }.getOrNull()
}
