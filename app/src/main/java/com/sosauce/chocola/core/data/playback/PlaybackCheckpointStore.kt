package com.sosauce.chocola.core.data.playback

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.sosauce.chocola.core.data.datastore.PreferencesKeys.LAST_MUSIC_STATE
import com.sosauce.chocola.core.data.datastore.PreferencesKeys.PLAYBACK_CHECKPOINT
import com.sosauce.chocola.core.data.datastore.dataStore
import com.sosauce.chocola.core.data.diagnostics.DiagLogger
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlaybackCheckpoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException

/** One ordered, app-scoped writer so a service shutdown does not cancel the last save. */
internal class PlaybackCheckpointStore(
    context: Context,
    ioScope: CoroutineScope,
) {
    private val dataStore = context.dataStore
    private val writes = Channel<PlaybackCheckpoint>(Channel.CONFLATED)

    @Volatile private var latest: PlaybackCheckpoint? = null

    @Volatile private var persisted: PlaybackCheckpoint? = null

    init {
        ioScope.launch {
            for (checkpoint in writes) {
                try {
                    val json = Json.encodeToString(checkpoint)
                    dataStore.edit { it[PLAYBACK_CHECKPOINT] = json }
                    persisted = checkpoint
                } catch (e: IOException) {
                    DiagLogger.w("PlaybackCheckpoint", "Could not save playback position", e)
                }
            }
        }
    }

    // Main-thread producer: captures are ordered the same way as player events.
    fun save(checkpoint: PlaybackCheckpoint) {
        if (persisted == checkpoint && latest == checkpoint) return
        latest = checkpoint
        writes.trySend(checkpoint)
    }

    suspend fun read(): PlaybackCheckpoint? =
        withContext(Dispatchers.IO) {
            latest?.let { return@withContext it.forRestore() }
            val saved =
                try {
                    val prefs = dataStore.data.first()
                    val current = prefs[PLAYBACK_CHECKPOINT]
                    when {
                        current != null -> {
                            Json.decodeFromString<PlaybackCheckpoint>(current).forRestore()
                        }

                        else -> {
                            prefs[LAST_MUSIC_STATE]?.let {
                                PlaybackCheckpoint.fromLegacy(Json.decodeFromString<MusicState>(it)).forRestore()
                            }
                        }
                    }
                } catch (e: IOException) {
                    DiagLogger.w("PlaybackCheckpoint", "Could not read playback position", e)
                    null
                } catch (_: IllegalArgumentException) {
                    DiagLogger.w("PlaybackCheckpoint", "Ignored an invalid saved queue")
                    null
                }
            latest?.forRestore() ?: saved
        }
}
