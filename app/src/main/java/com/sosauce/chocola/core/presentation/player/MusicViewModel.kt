@file:OptIn(ExperimentalCoroutinesApi::class)

package com.sosauce.chocola.core.presentation.player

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
import com.google.common.util.concurrent.MoreExecutors
import com.sosauce.chocola.R
import com.sosauce.chocola.app.PlaybackService
import com.sosauce.chocola.core.data.datastore.UserPreferences
import com.sosauce.chocola.core.data.library.AbstractTracksScanner
import com.sosauce.chocola.core.data.local.FavoriteAlbumEntity
import com.sosauce.chocola.core.data.local.FavoriteArtistEntity
import com.sosauce.chocola.core.data.local.FavoriteTrackEntity
import com.sosauce.chocola.core.data.local.FavoritesDao
import com.sosauce.chocola.core.data.lyrics.LyricsParser
import com.sosauce.chocola.core.data.mapper.toMediaItem
import com.sosauce.chocola.core.data.mapper.toSnapshot
import com.sosauce.chocola.core.domain.online.OnlineLyricsProvider
import com.sosauce.chocola.core.domain.online.OnlineMediaId
import com.sosauce.chocola.core.domain.online.PlayableTrackLookup
import com.sosauce.chocola.core.domain.library.orderAlbumTrackNumber
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlaySource
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.domain.util.copyMutate
import com.sosauce.chocola.core.presentation.util.changeRepeatMode
import com.sosauce.chocola.core.presentation.util.pauseWithFadeOut
import com.sosauce.chocola.core.presentation.util.playOrPause
import com.sosauce.chocola.core.presentation.util.playRandom
import com.sosauce.chocola.core.presentation.util.restartCurrentTrackIfRepeatOne
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.Duration

class MusicViewModel(
    private val application: Application,
    private val userPreferences: UserPreferences,
    private val lyricsParser: LyricsParser,
    private val abstractTracksScanner: AbstractTracksScanner,
    private val favoritesDao: FavoritesDao,
    private val onlineLyrics: OnlineLyricsProvider
) : AndroidViewModel(application) {

    private var mediaController: MediaController? = null
    private val _musicState = MutableStateFlow(MusicState())
    val musicState = _musicState.asStateFlow()

    private val _isControllerConnected = MutableStateFlow(false)
    val isControllerConnected = _isControllerConnected.asStateFlow()

    private val tracks = abstractTracksScanner.latestTracks()
    private var lyricsJob: Job? = null
    private var positionJob: Job? = null
    private var artJob: Job? = null
    @Volatile
    private var favoriteTrackIds: Set<Long> = emptySet()

    var artworkImageBitmap by mutableStateOf<ImageBitmap?>(null)
        private set

    var sleepCountdownTimer: CountDownTimer? = null
    private val playerListener =
        @UnstableApi
        object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (OnlineMediaId.isOnline(mediaController?.currentMediaItem?.mediaId)) {
                    Toast.makeText(application, R.string.online_play_failed, Toast.LENGTH_SHORT).show()
                }
            }


            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                super.onMediaItemTransition(mediaItem, reason)

                if (mediaItem == null) return

                _musicState.update { it.copy(isPlayerReady = true) }

                // Local library first (unchanged); online ids fall back to the item's own metadata.
                PlayableTrackLookup.find(
                    mediaId = mediaItem.mediaId,
                    library = tracks.value,
                    snapshot = { mediaItem.toSnapshot() }
                )?.also { track ->
                    val trackWithFavorite =
                        track.copy(isFavorite = track.mediaId.toLongOrNull() in favoriteTrackIds)
                    _musicState.update {
                        it.copy(
                            track = trackWithFavorite
                        )
                    }
                    loadNewArt(trackWithFavorite.artUri?.toUri())
                    if (trackWithFavorite.isOnline) {
                        // Online lyrics come from the plugin (getLyric); never read a local file.
                        loadOnlineLyrics(trackWithFavorite.mediaId)
                    } else {
                        parseLyrics(trackWithFavorite.path)
                    }

                }
            }

            // timeline = queue/playlist, window = 1 song: that's easier to remember
            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                super.onTimelineChanged(timeline, reason)
                updateLoadedMedias(timeline)
                if (timeline.windowCount > 0) {
                    _musicState.update { it.copy(isPlayerReady = true) }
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

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                super.onPlayWhenReadyChanged(playWhenReady, reason)
                _musicState.update { it.copy(playWhenReady = playWhenReady) }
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
                    persistSnapshot()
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


            override fun onPlaybackStateChanged(playbackState: Int) {
                super.onPlaybackStateChanged(playbackState)
                // Intentionally does not touch isPlayerReady: STATE_IDLE is also
                // reported when the session disconnects in the background while the
                // queue is intact. Readiness is driven by media/timeline arrival
                // and StopPlayback, so the mini player never vanishes on resume.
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
                if (reason == Player.DISCONTINUITY_REASON_SEEK) persistSnapshot()
            }


            override fun onEvents(player: Player, events: Player.Events) {
                super.onEvents(player, events)
                _musicState.update {
                    it.copy(
                        duration = sanitizeDuration(player.duration, it.duration)
                    )
                }


                if (player.isPlaying && positionJob?.isActive != true) {
                    startPositionUpdates(player)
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
        val window = Timeline.Window()
        val newTracks = buildList(timeline.windowCount) {

            var currentWindowIndex =
                timeline.getFirstWindowIndex(mediaController!!.shuffleModeEnabled)

            while (currentWindowIndex != C.INDEX_UNSET) {
                timeline.getWindow(currentWindowIndex, window)

                val mediaItem = window.mediaItem
                val found = PlayableTrackLookup.find(
                    mediaId = mediaItem.mediaId,
                    library = allTracks,
                    snapshot = { mediaItem.toSnapshot() }
                )
                found?.let { add(it) }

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
            var polls = 0
            while (isActive && LyricsPositionClock.shouldPollWhilePlaying(player.isPlaying)) {
                delay(LyricsPositionClock.PLAYING_POLL_MS)
                if (!isActive || !player.isPlaying) break
                snapshotPlaybackPosition(player)
                // Periodic snapshot so a killed process (where onCleared never runs)
                // still restores near the last heard position. ~5s at a 50ms poll.
                if (++polls % PERSIST_EVERY_N_POLLS == 0) {
                    runCatching { userPreferences.saveSavedMusicState(musicState.value) }
                }
            }
        }
    }

    /** Best-effort snapshot at a discrete playback event (pause / seek). */
    private fun persistSnapshot() {
        viewModelScope.launch {
            runCatching { userPreferences.saveSavedMusicState(musicState.value) }
        }
    }

    private fun stopPositionUpdates() {
        positionJob?.cancel()
        positionJob = null
    }

    private fun clearLyrics() {
        lyricsJob?.cancel()
        _musicState.update { it.copy(lyrics = emptyList()) }
        LyricsDisplayStore.clearLyrics(mediaController?.currentMediaItem?.mediaId)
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
                if (state.track.mediaId != mediaId) state else state.copy(lyrics = lyrics)
            }
            LyricsDisplayStore.setLyrics(mediaId, lyrics)
        }
    }

    private fun parseLyrics(trackPath: String, requireCurrentTrack: Boolean = true) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch(Dispatchers.IO) {
            val lyrics = lyricsParser.parseLyrics(trackPath)
            ensureActive()
            _musicState.update { state ->
                if (requireCurrentTrack && state.track.path != trackPath) state
                else state.copy(lyrics = lyrics)
            }
            LyricsDisplayStore.setLyrics(_musicState.value.track.mediaId, lyrics)
        }
    }

    /**
     * Imports a picked LRC or TTML file. Reads it through the content resolver first;
     * if that yields nothing, falls back to the old path-based lookup.
     */
    private fun loadPickedLyrics(uri: Uri) {
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch(Dispatchers.IO) {
            var lyrics = lyricsParser.parseLyricsUri(uri)
            if (lyrics.isEmpty()) {
                val lyricsPath = uri.path
                if (lyricsPath != null) lyrics = lyricsParser.parseLyrics(lyricsPath)
            }
            ensureActive()
            _musicState.update { it.copy(lyrics = lyrics) }
            LyricsDisplayStore.setLyrics(_musicState.value.track.mediaId, lyrics)
        }
    }

    init {
        viewModelScope.launch {
            favoritesDao.observeTrackIds().collect { ids ->
                favoriteTrackIds = ids.toSet()
                _musicState.update { state ->
                    state.copy(track = state.track.copy(isFavorite = state.track.mediaId.toLongOrNull() in ids))
                }
            }
        }
        MediaController
            .Builder(
                application,
                SessionToken(
                    application,
                    ComponentName(application, PlaybackService::class.java)
                )
            )
            .buildAsync()
            .apply {
                addListener(
                    {
                        mediaController = get()
                        mediaController!!.addListener(playerListener)
                        _isControllerConnected.value = true
                        loadPlaybackPreferences()
                    },
                    MoreExecutors.directExecutor()
                )
            }
    }


    @androidx.annotation.OptIn(UnstableApi::class)
    private fun loadPlaybackPreferences() {
        viewModelScope.launch {

            val savedMusicState = userPreferences.getSavedMusicState()

            mediaController?.run {
                if (mediaItemCount > 0 || currentMediaItem != null) {
                    syncFromLiveController(this)
                    return@launch
                }

                repeatMode = savedMusicState.repeatMode
                shuffleModeEnabled = savedMusicState.shuffle
                mediaController!!.playbackParameters =
                    mediaController!!.playbackParameters.withSpeed(savedMusicState.speed)
                mediaController!!.playbackParameters =
                    mediaController!!.playbackParameters.withPitch(savedMusicState.pitch)
                val mediaItems = savedMusicState.loadedMedias.fastMap { it.toMediaItem() }
                val index = savedMusicState.loadedMedias.indexOf(savedMusicState.track)


                if (savedMusicState.loadedMedias.isNotEmpty()) {
                    setMediaItems(
                        mediaItems,
                        index,
                        savedMusicState.position
                    )
                    _musicState.update {
                        it.copy(
                            track = savedMusicState.track,
                            loadedMedias = savedMusicState.loadedMedias,
                            position = savedMusicState.position
                        )
                    }
                    prepare()
                }
            }
        }
    }


    private fun sanitizeDuration(rawDuration: Long, previousDuration: Long): Long =
        if (rawDuration == C.TIME_UNSET || rawDuration < 0) previousDuration else rawDuration

    /**
     * Restores playback from service if it was already running
     */
    private fun syncFromLiveController(controller: MediaController) {
        val liveTrack = controller.currentMediaItem?.let { mediaItem ->
            PlayableTrackLookup.find(
                mediaId = mediaItem.mediaId,
                library = tracks.value,
                snapshot = { mediaItem.toSnapshot() }
            )
        }
        liveTrack?.let { track ->
            val trackWithFavorite =
                track.copy(isFavorite = track.mediaId.toLongOrNull() in favoriteTrackIds)
            _musicState.update { it.copy(track = trackWithFavorite) }
        }
        updateLoadedMedias(controller.currentTimeline)

        _musicState.update {
            it.copy(
                isPlaying = controller.isPlaying,
                playWhenReady = controller.playWhenReady,
                position = controller.currentPosition.coerceAtLeast(0),
                duration = sanitizeDuration(controller.duration, it.duration),
                shuffle = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode,
                speed = controller.playbackParameters.speed,
                pitch = controller.playbackParameters.pitch,
                isPlayerReady = it.isPlayerReady ||
                    controller.mediaItemCount > 0 ||
                    controller.currentMediaItem != null
            )
        }

        liveTrack?.let { track ->
            loadNewArt(track.artUri?.toUri())
            if (track.isOnline) loadOnlineLyrics(track.mediaId) else parseLyrics(track.path)
        }
    }


    override fun onCleared() {
        stopPositionUpdates()
        runBlocking { userPreferences.saveSavedMusicState(musicState.value) }
        _isControllerConnected.value = false
        mediaController!!.removeListener(playerListener)
        mediaController!!.release()
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun handlePlayerActions(action: PlayerActions) {
        when (action) {
            is PlayerActions.RestartSong -> mediaController!!.seekTo(0)
            is PlayerActions.PlayRandom -> mediaController!!.playRandom()
            is PlayerActions.PlayOrPause -> mediaController!!.playOrPause()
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

            is PlayerActions.Shuffle -> mediaController!!.shuffleModeEnabled =
                !mediaController!!.shuffleModeEnabled

            is PlayerActions.ChangeRepeatMode -> mediaController!!.changeRepeatMode()
            is PlayerActions.SetSpeed -> mediaController!!.playbackParameters =
                mediaController!!.playbackParameters.withSpeed(action.speed)

            is PlayerActions.SetPitch -> mediaController!!.playbackParameters =
                mediaController!!.playbackParameters.withPitch(action.pitch)

            is PlayerActions.CancelSleepTimer -> {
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

                // Cancel any active timer before setting a new one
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
                        mediaController!!.pauseWithFadeOut()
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

/** Snapshot cadence while playing: 100 polls x 50ms = ~5s. */
private const val PERSIST_EVERY_N_POLLS = 100

/** Same settle time the vinyl tonearm waits after a skip before landing. */
private const val ART_SETTLE_MS = 350L

/** The app-color bitmap is only used for color picking; no full-size decode. */
private const val ART_DECODE_PX = 512
