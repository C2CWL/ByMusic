@file:OptIn(ExperimentalCoroutinesApi::class)

package c2cw.bymusic.core.presentation.player

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import android.os.CountDownTimer
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastMap
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.toBitmap
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.MoreExecutors
import c2cw.bymusic.R
import c2cw.bymusic.core.data.plugin.OnlineSourceNotAudioException
import c2cw.bymusic.feature.kugou.data.KugouError
import com.sosauce.chocola.app.PlaybackService
import c2cw.bymusic.core.data.datastore.UserPreferences
import c2cw.bymusic.core.data.library.AbstractTracksScanner
import com.sosauce.chocola.core.data.local.FavoriteAlbumEntity
import com.sosauce.chocola.core.data.local.FavoriteArtistEntity
import com.sosauce.chocola.core.data.local.FavoriteTrackEntity
import com.sosauce.chocola.core.data.local.FavoritesDao
import c2cw.bymusic.core.data.lyrics.LyricsParser
import c2cw.bymusic.core.data.mapper.toMediaItem
import c2cw.bymusic.core.data.mapper.toSnapshot
import c2cw.bymusic.core.data.playback.toTrack
import c2cw.bymusic.core.data.playback.SleepAtTrackEnd
import c2cw.bymusic.core.domain.player.SleepTimerExpiryAction
import c2cw.bymusic.core.domain.player.sleepTimerExpiryAction
import c2cw.bymusic.core.data.plugin.PluginMusicService
import c2cw.bymusic.core.domain.online.OnlineLyricsProvider
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.library.orderAlbumTrackNumber
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.model.LyricTimingOffset
import c2cw.bymusic.core.domain.online.OnlineTracks
import c2cw.bymusic.core.domain.player.MusicState
import c2cw.bymusic.core.domain.player.PlaySource
import c2cw.bymusic.core.domain.player.PlayerActions
import c2cw.bymusic.core.domain.player.SetPlaybackOrder
import c2cw.bymusic.core.domain.player.playOrPause
import c2cw.bymusic.core.domain.util.copyMutate
import c2cw.bymusic.core.domain.player.PlaybackOrder
import c2cw.bymusic.core.presentation.util.pauseWithFadeOut
import c2cw.bymusic.core.presentation.util.playRandom
import c2cw.bymusic.core.presentation.util.restartCurrentTrackIfRepeatOne
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.Duration

class MusicViewModel(
    private val application: Application,
    private val userPreferences: UserPreferences,
    private val lyricsParser: LyricsParser,
    private val abstractTracksScanner: AbstractTracksScanner,
    private val favoritesDao: FavoritesDao,
    private val onlineLyrics: OnlineLyricsProvider,
    private val pluginMusic: PluginMusicService,
) : AndroidViewModel(application) {

    private var mediaController: MediaController? = null
    private val controllerFuture = MediaController.Builder(
        application,
        SessionToken(application, ComponentName(application, PlaybackService::class.java))
    ).setListener(object : MediaController.Listener {
        override fun onDisconnected(controller: MediaController) {
            if (mediaController !== controller) return
            _isControllerConnected.value = false
            stopPositionUpdates()
        }
    }).buildAsync()
    private val _musicState = MutableStateFlow(MusicState())
    val musicState = _musicState.asStateFlow()

    private val _isControllerConnected = MutableStateFlow(false)
    val isControllerConnected = _isControllerConnected.asStateFlow()

    private val tracks = abstractTracksScanner.latestTracks()
    private var lyricsJob: Job? = null
    private var positionJob: Job? = null
    private var artJob: Job? = null
    private var coverInfoJob: Job? = null
    private val onlineCoverCache = object : LinkedHashMap<String, String?>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String?>?): Boolean =
            size > 64
    }
    @Volatile
    private var favoriteTrackIds: Set<Long> = emptySet()

    var artworkImageBitmap by mutableStateOf<ImageBitmap?>(null)
        private set

    private var sleepCountdownTimer: CountDownTimer? = null
    private val playerListener =
        @UnstableApi
        object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (OnlineMediaId.isOnline(mediaController?.currentMediaItem?.mediaId)) {
                    val causes = generateSequence<Throwable>(error) { it.cause }.take(12).toList()
                    val providerMessage = causes.filterIsInstance<KugouError>().firstOrNull()?.resource
                        ?.takeIf { it == R.string.kugou_play_verification || it == R.string.kugou_play_no_stream }
                    Toast.makeText(
                        application,
                        providerMessage ?: if (causes.any { it is OnlineSourceNotAudioException }) R.string.online_play_not_audio
                        else R.string.online_play_failed,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }


            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)

                if (mediaItem == null) {
                    clearLyrics()
                    artJob?.cancel()
                    coverInfoJob?.cancel()
                    artworkImageBitmap = null
                    _musicState.update { it.copy(track = CuteTrack(), position = 0, duration = 0, isPlayerReady = false).withLyricTimingOffset(0) }
                    return
                }

                _musicState.update { it.copy(isPlayerReady = true) }

                syncTrack(mediaItem)
            }

            // timeline = queue/playlist, window = 1 song: that's easier to remember
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                super.onTimelineChanged(timeline, reason)
                updateLoadedMedias(timeline)
                if (timeline.windowCount > 0) {
                    val position = mediaController?.currentPosition?.coerceAtLeast(0) ?: 0L
                    _musicState.update { it.copy(isPlayerReady = true, position = position) }
                }
            }

            override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) {
                super.onDeviceVolumeChanged(volume, muted)

                viewModelScope.launch {
                    val shouldMuteOnPause = userPreferences.getPauseOnMute().first()
                    if ((muted || volume == 0) && shouldMuteOnPause) mediaController!!.pause()
                }
            }


            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                super.onAudioSessionIdChanged(audioSessionId)
                _musicState.update {
                    it.copy(
                        audioSessionAudio = audioSessionId
                    )
                }
            }

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                super.onPlaybackParametersChanged(playbackParameters)
                _musicState.update {
                    it.copy(
                        speed = playbackParameters.speed,
                        pitch = playbackParameters.pitch
                    )
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                super.onIsPlayingChanged(isPlaying)
                _musicState.update {
                    it.copy(
                        isPlaying = isPlaying
                    )
                }
                val player = mediaController ?: return
                if (isPlaying) {
                    startPositionUpdates(player)
                } else {
                    stopPositionUpdates()
                    snapshotPlaybackPosition(player)
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                super.onShuffleModeEnabledChanged(shuffleModeEnabled)
                _musicState.update {
                    it.copy(
                        shuffle = shuffleModeEnabled
                    )
                }
                updateLoadedMedias(mediaController!!.currentTimeline)
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                super.onRepeatModeChanged(repeatMode)
                _musicState.update {
                    it.copy(
                        repeatMode = repeatMode
                    )
                }
            }


            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int
            ) {
                super.onPositionDiscontinuity(oldPosition, newPosition, reason)
                _musicState.update {
                    it.copy(
                        position = newPosition.positionMs.coerceAtLeast(0)
                    )
                }
            }


            override fun onEvents(player: Player, events: Player.Events) {
                super.onEvents(player, events)
                _musicState.update {
                    it.copy(
                        // Restored items remain idle; use their metadata until the source is prepared.
                        duration = sanitizeDuration(player.duration, knownDuration(it)),
                        // Transport state is separate from queue readiness (isPlayerReady).
                        playWhenReady = player.playWhenReady,
                        playbackState = player.playbackState
                    )
                }


                if (player.isPlaying && positionJob?.isActive != true) {
                    startPositionUpdates(player)
                }

                if (player.isPlaying && (events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
                        events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION))
                ) {
                    player.currentMediaItem?.mediaId?.let(::loadOnlineCoverInfo)
                }
            }
        }

    private fun loadNewArt(art: Uri?) {
        // Fast skipping: drop the cover job of the track skipped past, so an
        // older, slower decode can never land after the newer one.
        artJob?.cancel()
        val keepPrevious = artworkImageBitmap != null
        artJob = viewModelScope.launch {
            // This bitmap only seeds the app colors. Wait until skipping has
            // settled before recoloring, and decode at a bounded size.
            if (keepPrevious) delay(ART_SETTLE_MS)
            val request = ImageRequest.Builder(application)
                .data(art)
                .size(ART_DECODE_PX)
                //.allowHardware(false)
                .build()
            val result = application.imageLoader.execute(request)
            ensureActive()
            artworkImageBitmap = result.image?.toBitmap()?.asImageBitmap()
        }
    }

    private fun updateLoadedMedias(timeline: Timeline) {
        val allTracks = tracks.value
        val byId = allTracks.associateBy { it.mediaId }
        val window = Timeline.Window()
        val newTracks = buildList(timeline.windowCount) {

            var currentWindowIndex =
                timeline.getFirstWindowIndex(mediaController!!.shuffleModeEnabled)

            while (currentWindowIndex != C.INDEX_UNSET) {
                timeline.getWindow(currentWindowIndex, window)

                val mediaItem = window.mediaItem
                add(resolveTrack(mediaItem, byId[mediaItem.mediaId]))

                currentWindowIndex = timeline.getNextWindowIndex(
                    currentWindowIndex,
                    Player.REPEAT_MODE_OFF,
                    mediaController!!.shuffleModeEnabled
                )
            }
        }

        _musicState.update {
            it.copy(
                loadedMedias = newTracks,
                mediaIndex = newTracks.indexOf(it.track),
            )
        }
    }


    private fun snapshotPlaybackPosition(player: Player) {
        _musicState.update {
            it.copy(position = player.currentPosition.coerceAtLeast(0))
        }
    }

    private fun startPositionUpdates(player: Player) {
        if (!LyricsPositionClock.shouldPollWhilePlaying(player.isPlaying)) {
            snapshotPlaybackPosition(player)
            return
        }
        positionJob?.cancel()
        positionJob = viewModelScope.launch {
            snapshotPlaybackPosition(player)
            while (isActive && LyricsPositionClock.shouldPollWhilePlaying(player.isPlaying)) {
                delay(LyricsPositionClock.PLAYING_POLL_MS)
                if (!isActive || !player.isPlaying) break
                snapshotPlaybackPosition(player)
            }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun clearLyrics() {
        lyricsJob?.cancel()
        _musicState.update { it.withSourceLyrics(emptyList()) }
    }

    /** Asks the track's plugin for lyrics. Shows nothing until (and unless) they arrive. */
    private fun loadOnlineLyrics(mediaId: String) {
        clearLyrics()
        val id = OnlineMediaId.parse(mediaId) ?: return
        lyricsJob = viewModelScope.launch(Dispatchers.IO) {
            val raw = try {
                onlineLyrics.lyrics(id)
            } catch (e: kotlin.coroutines.cancellation.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (raw == null || raw.raw.isBlank()) return@launch
            val lyrics = lyricsParser.parseLyricsText(raw.raw, raw.translation)
            ensureActive()
            _musicState.update { state ->
                if (state.track.mediaId != mediaId) state else state.withSourceLyrics(lyrics)
            }
        }
    }

    private fun parseLyrics(trackPath: String, requireCurrentTrack: Boolean = true) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch(Dispatchers.IO) {
            val lyrics = lyricsParser.parseLyrics(trackPath)
            ensureActive()
            _musicState.update { state ->
                if (requireCurrentTrack && state.track.path != trackPath) state
                else state.withSourceLyrics(lyrics)
            }
        }
    }

    /**
     * Imports a picked LRC or TTML file. Reads it through the content resolver first;
     * if that yields nothing, falls back to the old path-based lookup.
     */
    private fun loadPickedLyrics(uri: Uri) {
        val target = musicState.value.track.lyricTimingKey() ?: return
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch(Dispatchers.IO) {
            var lyrics = lyricsParser.parseLyricsUri(uri)
            if (lyrics.isEmpty()) {
                val lyricsPath = uri.path
                if (lyricsPath != null) lyrics = lyricsParser.parseLyrics(lyricsPath)
            }
            ensureActive()
            _musicState.update { if (it.track.lyricTimingKey() == target) it.withSourceLyrics(lyrics) else it }
        }
    }

    private fun CuteTrack.lyricTimingKey() =
        LyricTimingOffset.trackKey(mediaId, uriText, isOnline)

    init {
        viewModelScope.launch {
            SleepAtTrackEnd.pending.collect { waiting ->
                _musicState.update { it.copy(sleepTimerWaitingForTrackEnd = waiting) }
            }
        }
        viewModelScope.launch {
            musicState.map { it.track }.distinctUntilChanged()
                .map { it.lyricTimingKey() }.distinctUntilChanged()
                .collectLatest { key ->
                    if (key != null) {
                        userPreferences.observeLyricTimingOffset(key).collect { offset ->
                            _musicState.update {
                                if (it.track.lyricTimingKey() == key) it.withLyricTimingOffset(offset)
                                else it
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            favoritesDao.observeTrackIds().collect { ids ->
                favoriteTrackIds = ids.toSet()
                _musicState.update { state ->
                    state.copy(track = state.track.copy(isFavorite = state.track.mediaId.toLongOrNull() in ids))
                }
            }
        }
        viewModelScope.launch {
            tracks.collect {
                val controller = mediaController ?: return@collect
                val item = controller.currentMediaItem ?: return@collect
                // The MediaStore scan can finish after the player has restored its queue.
                updateLoadedMedias(controller.currentTimeline)
                if (!OnlineMediaId.isOnline(item.mediaId)) {
                    syncTrack(item)
                    _musicState.update { state ->
                        state.copy(duration = sanitizeDuration(controller.duration, knownDuration(state)))
                    }
                }
            }
        }
        controllerFuture.addListener({
            val controller = runCatching { Futures.getDone(controllerFuture) }.getOrNull()
                ?: return@addListener
            mediaController = controller
            controller.addListener(playerListener)
            syncFromLiveController(controller)
            _isControllerConnected.value = true
        }, MoreExecutors.directExecutor())
    }

    /** Preserve the queue and local playback when switching offline. */
    fun pauseOnlinePlayback() {
        mediaController?.let { controller ->
            if (OnlineMediaId.isOnline(controller.currentMediaItem?.mediaId)) controller.pause()
        }
    }

    private fun resolveTrack(item: MediaItem, local: CuteTrack?): CuteTrack =
        local ?: OnlineTracks.fromSnapshot(item.toSnapshot()) ?: item.toTrack()

    private fun syncTrack(item: MediaItem) {
        val newTrack = resolveTrack(item, tracks.value.firstOrNull { it.mediaId == item.mediaId }).let {
            it.copy(
                isFavorite = it.mediaId.toLongOrNull() in favoriteTrackIds,
                artUri = if (it.isOnline) onlineCoverCache[it.mediaId] ?: it.artUri else it.artUri,
            )
        }
        val previous = musicState.value.track
        if (previous.mediaId != newTrack.mediaId) coverInfoJob?.cancel()
        _musicState.update { state ->
            val updated = state.copy(track = newTrack)
            when {
                state.track.mediaId != newTrack.mediaId ->
                    updated.withSourceLyrics(emptyList()).withLyricTimingOffset(0)
                state.track.lyricTimingKey() != newTrack.lyricTimingKey() ->
                    updated.withLyricTimingOffset(0)
                else -> updated
            }
        }
        if (previous.mediaId != newTrack.mediaId || previous.artUri != newTrack.artUri) {
            loadNewArt(newTrack.artUri?.toUri())
        }
        if (newTrack.isOnline) {
            if (previous.mediaId != newTrack.mediaId) {
                loadOnlineLyrics(newTrack.mediaId)
            }
        } else if (previous.mediaId != newTrack.mediaId || previous.path != newTrack.path) {
            if (newTrack.path.isNotEmpty()) parseLyrics(newTrack.path)
            else clearLyrics()
        }
    }

    private fun loadOnlineCoverInfo(mediaId: String) {
        if (musicState.value.track.mediaId != mediaId ||
            coverInfoJob?.isActive == true || onlineCoverCache.containsKey(mediaId)
        ) return
        val id = OnlineMediaId.parse(mediaId) ?: return
        coverInfoJob = viewModelScope.launch {
            val cover = try {
                pluginMusic.coverInfo(id)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // Enrichment is best effort; playback and the search cover are unchanged.
                return@launch
            }
            ensureActive()
            onlineCoverCache[mediaId] = cover
            if (cover == null || musicState.value.track.mediaId != mediaId ||
                musicState.value.track.artUri == cover
            ) return@launch
            _musicState.update { state ->
                if (state.track.mediaId == mediaId) state.copy(track = state.track.copy(artUri = cover))
                else state
            }
            loadNewArt(cover.toUri())
        }
    }

    private fun knownDuration(state: MusicState): Long =
        state.track.durationMillis.takeIf { it > 0L } ?: state.duration

    private fun sanitizeDuration(rawDuration: Long, previousDuration: Long): Long =
        if (rawDuration == C.TIME_UNSET || rawDuration < 0) previousDuration else rawDuration

    /**
     * Restores playback from service if it was already running
     */
    private fun syncFromLiveController(controller: MediaController) {
        controller.currentMediaItem?.let(::syncTrack)
        updateLoadedMedias(controller.currentTimeline)

        _musicState.update {
            it.copy(
                isPlaying = controller.isPlaying,
                playWhenReady = controller.playWhenReady,
                playbackState = controller.playbackState,
                position = controller.currentPosition.coerceAtLeast(0),
                duration = sanitizeDuration(controller.duration, knownDuration(it)),
                shuffle = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                speed = controller.playbackParameters.speed,
                pitch = controller.playbackParameters.pitch,
                isPlayerReady = it.isPlayerReady ||
                    controller.mediaItemCount > 0 ||
                    controller.currentMediaItem != null
            )
        }

        if (controller.isPlaying) {
            startPositionUpdates(controller)
            controller.currentMediaItem?.mediaId?.let(::loadOnlineCoverInfo)
        }
    }


    override fun onCleared() {
        sleepCountdownTimer?.cancel()
        sleepCountdownTimer = null
        stopPositionUpdates()
        _isControllerConnected.value = false
        mediaController?.removeListener(playerListener)
        mediaController = null
        MediaController.releaseFuture(controllerFuture)
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun handlePlayerActions(action: PlayerActions) {
        when (action) {
            is PlayerActions.RestartSong -> mediaController!!.seekTo(0)
            is PlayerActions.PlayRandom -> mediaController!!.playRandom()
            is PlayerActions.PlayOrPause -> mediaController?.playOrPause()
            is PlayerActions.SeekToNextMusic -> {
                if (mediaController?.restartCurrentTrackIfRepeatOne() != true) {
                    mediaController?.seekToNextMediaItem()
                }
            }
            is PlayerActions.SeekToPreviousMusic -> {
                if (mediaController?.restartCurrentTrackIfRepeatOne() != true) {
                    mediaController?.seekToPreviousMediaItem()
                }
            }
            is PlayerActions.SeekTo -> mediaController!!.seekTo(mediaController!!.currentPosition + action.position)
            is PlayerActions.SeekToSlider -> mediaController!!.seekTo(action.position)
            is PlayerActions.SeekToAndPlay -> {
                val controller = mediaController!!
                controller.seekTo(action.position)
                if (!controller.isPlaying) controller.play()
            }
            is PlayerActions.RewindTo -> mediaController!!.seekTo(mediaController!!.currentPosition - action.position)
            is PlayerActions.PlayTrack -> {
                val controller = mediaController ?: return
                val targetMediaId = action.track.mediaId
                val existingIndex = (0 until controller.mediaItemCount).firstOrNull { index ->
                    controller.getMediaItemAt(index).mediaId == targetMediaId
                }
                if (existingIndex != null) {
                    controller.seekTo(existingIndex, 0)
                } else {
                    val appendIndex = controller.mediaItemCount
                    controller.addMediaItem(appendIndex, action.track.toMediaItem())
                    controller.seekTo(appendIndex, 0)
                }
                controller.play()
            }

            is PlayerActions.StopPlayback -> {
                mediaController?.run {
                    stop()
                    clearMediaItems()
                    seekTo(0)
                }

                _musicState.update {
                    it.copy(
                        loadedMedias = emptyList(),
                        isPlayerReady = false
                    )
                }
            }

            is PlayerActions.Shuffle -> mediaController?.let { controller ->
                val mode = PlaybackOrder.from(controller.repeatMode, controller.shuffleModeEnabled)
                (if (mode == PlaybackOrder.SHUFFLE) PlaybackOrder.SEQUENTIAL else PlaybackOrder.SHUFFLE)
                    .applyTo(controller)
            }

            is SetPlaybackOrder -> mediaController?.let { controller ->
                action.order.applyTo(controller)
            }

            is PlayerActions.ChangeRepeatMode, is PlayerActions.CyclePlaybackOrder -> mediaController?.let { controller ->
                PlaybackOrder.from(controller.repeatMode, controller.shuffleModeEnabled).next().applyTo(controller)
            }
            is PlayerActions.SetSpeed -> mediaController!!.playbackParameters =
                mediaController!!.playbackParameters.withSpeed(action.speed)

            is PlayerActions.SetPitch -> mediaController!!.playbackParameters =
                mediaController!!.playbackParameters.withPitch(action.pitch)

            is PlayerActions.CancelSleepTimer -> {
                SleepAtTrackEnd.cancel()
                sleepCountdownTimer?.cancel()
                sleepCountdownTimer = null
                _musicState.update {
                    it.copy(
                        sleepTimerRemainingDuration = 0
                    )
                }
            }

            is PlayerActions.PlayFromSource -> {
                val controller = mediaController
                if (controller == null || !controller.isConnected) {
                    if (OnlineMediaId.isOnline(action.mediaId)) {
                        Toast.makeText(application, R.string.online_player_not_ready, Toast.LENGTH_SHORT).show()
                    }
                    return
                }

                val currentTracks = tracks.value
                val random = action.mediaId == null


                val targetTracks = when (val source = action.source) {
                    is PlaySource.All -> currentTracks
                    is PlaySource.Album -> currentTracks.fastFilter { it.album == source.name }
                        .orderAlbumTrackNumber()

                    is PlaySource.Artist -> currentTracks.fastFilter { it.artist == source.name }
                    is PlaySource.ExplicitTracks -> source.tracks
                }

                if (targetTracks.isEmpty()) return
                if (random) {
                    controller.setMediaItems(targetTracks.fastMap { it.toMediaItem() })
                    if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
                    PlaybackOrder.SHUFFLE.applyTo(controller)
                    controller.playRandom()
                    return
                }

                val startIndex = targetTracks.indexOfFirst { it.mediaId == action.mediaId }
                if (startIndex < 0) return
                // Keep the current queue when its order matches the selected source.
                val sameQueue = controller.mediaItemCount == targetTracks.size &&
                    targetTracks.indices.all {
                        controller.getMediaItemAt(it).mediaId == targetTracks[it].mediaId
                    }
                if (!controller.shuffleModeEnabled && sameQueue) {
                    controller.seekTo(startIndex, 0)
                } else {
                    controller.setMediaItems(targetTracks.fastMap { it.toMediaItem() }, startIndex, 0)
                }
                if (controller.playbackState == Player.STATE_IDLE) controller.prepare()
                controller.play()

            }

            is PlayerActions.UpdateCurrentPosition -> {
                _musicState.update {
                    it.copy(
                        position = action.position
                    )
                }
            }

            is PlayerActions.SetSleepTimer -> {
                val totalTimeMillis =
                    Duration.ofHours(action.hours).plusMinutes(action.minutes).toMillis()

                // Cancel any active or waiting timer before setting a new one.
                SleepAtTrackEnd.cancel()
                sleepCountdownTimer?.cancel()
                sleepCountdownTimer = null

                sleepCountdownTimer = object : CountDownTimer(totalTimeMillis, 1000) {
                    override fun onTick(millisUntilFinished: Long) {
                        _musicState.update {
                            it.copy(
                                sleepTimerRemainingDuration = millisUntilFinished
                            )
                        }
                    }

                    override fun onFinish() {
                        val controller = mediaController
                        when (sleepTimerExpiryAction(
                            finishCurrentTrack = action.finishCurrentTrack,
                            playbackRequested = controller?.playWhenReady == true,
                            boundaryArmed = action.finishCurrentTrack && SleepAtTrackEnd.arm(),
                        )) {
                            SleepTimerExpiryAction.Fade -> controller?.pauseWithFadeOut()
                            SleepTimerExpiryAction.WaitForTrackEnd, SleepTimerExpiryAction.NoOp -> Unit
                        }
                        cancel()
                        sleepCountdownTimer = null
                        _musicState.update {
                            it.copy(
                                sleepTimerRemainingDuration = 0
                            )
                        }
                    }


                }
                sleepCountdownTimer?.start()
            }

            // Cannot be called when shuffle is on
            is PlayerActions.ReArrangeQueue -> {
                mediaController!!.moveMediaItem(
                    action.from,
                    action.to
                )
                val loadedMedias = musicState.value.loadedMedias.copyMutate {
                    val itemToMove = this[action.from]
                    removeAt(action.from)
                    add(action.to, itemToMove)
                }


                _musicState.update {
                    it.copy(
                        loadedMedias = loadedMedias
                    )
                }
            }

            // Cannot be called when shuffle is on
            is PlayerActions.RemoveFromQueue -> {
                val index = musicState.value.loadedMedias.indexOf(action.track)
                if (index != -1) {
                    mediaController?.removeMediaItem(index)
                }
            }

            is PlayerActions.AddToQueue -> {
                val newUniqueTracks =
                    action.cuteTracks.fastFilter { it !in musicState.value.loadedMedias }


                if (newUniqueTracks.isNotEmpty()) {
                    _musicState.update {
                        it.copy(
                            loadedMedias = it.loadedMedias + newUniqueTracks
                        )
                    }

                    mediaController?.addMediaItems(
                        newUniqueTracks.fastMap { it.toMediaItem() }
                    )
                }
            }

            is PlayerActions.PlayNext -> {
                val mediaController = mediaController!!

                mediaController.shuffleModeEnabled = false

                val isCurrentlyPlayingMedia =
                    mediaController.currentMediaItem?.mediaId == action.cuteTrack.mediaId
                if (!isCurrentlyPlayingMedia) {
                    // Removes the requested track from the playing list before adding it back to prevent duplicate
                    tracks.value.indexOf(action.cuteTrack).takeIf { it != -1 }
                        ?.let { oldTrackIndex ->
                            mediaController.removeMediaItem(oldTrackIndex)
                        }
                    mediaController.addMediaItem(
                        mediaController.nextMediaItemIndex,
                        action.cuteTrack.toMediaItem()
                    )
                }
            }

            is PlayerActions.LoadLyrics -> loadPickedLyrics(action.uri)
            is PlayerActions.SetLyricTimingOffset -> {
                val key = action.track.lyricTimingKey() ?: return
                viewModelScope.launch {
                    try {
                        userPreferences.setLyricTimingOffset(key, action.offsetMs)
                    } catch (_: IOException) {
                        Toast.makeText(application, R.string.lyric_timing_save_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }

            is PlayerActions.ToggleFavorite -> viewModelScope.launch {
                if (favoritesDao.isTrackFavorite(action.mediaId)) favoritesDao.removeTrack(action.mediaId)
                else favoritesDao.addTrack(
                    FavoriteTrackEntity(
                        action.mediaId,
                        System.currentTimeMillis()
                    )
                )
            }

            is PlayerActions.ToggleAlbumFavorite -> viewModelScope.launch {
                if (favoritesDao.isAlbumFavorite(action.mediaId)) favoritesDao.removeAlbum(action.mediaId)
                else favoritesDao.addAlbum(
                    FavoriteAlbumEntity(
                        action.mediaId,
                        System.currentTimeMillis()
                    )
                )
            }

            is PlayerActions.ToggleArtistFavorite -> viewModelScope.launch {
                if (favoritesDao.isArtistFavorite(action.mediaId)) favoritesDao.removeArtist(action.mediaId)
                else favoritesDao.addArtist(
                    FavoriteArtistEntity(
                        action.mediaId,
                        System.currentTimeMillis()
                    )
                )
            }

            is PlayerActions.StartPlaylist -> {
                mediaController!!.shuffleModeEnabled = false
                val currentTracks = tracks.value


                val targetTracks = when (val source = action.source) {
                    is PlaySource.All -> currentTracks
                    is PlaySource.Album -> currentTracks.fastFilter { it.album == source.name }
                        .orderAlbumTrackNumber()

                    is PlaySource.Artist -> currentTracks.fastFilter { it.artist == source.name }
                    is PlaySource.ExplicitTracks -> source.tracks
                }

                mediaController!!.setMediaItems(targetTracks.fastMap { it.toMediaItem() }, 0, 0)
                mediaController!!.play()
            }
        }
    }
}

/** Same settle time the vinyl tonearm waits after a skip before landing. */
private const val ART_SETTLE_MS = 350L

/** The app-color bitmap is only used for color picking; no full-size decode. */
private const val ART_DECODE_PX = 512
