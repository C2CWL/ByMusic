@file:kotlin.OptIn(ExperimentalCoroutinesApi::class)

package com.sosauce.chocola.app

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Process
import androidx.annotation.OptIn
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioTrackAudioOutputProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommands
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.google.common.util.concurrent.SettableFuture
import c2cw.bymusic.R
import c2cw.bymusic.BuildConfig
import com.sosauce.chocola.core.data.audio.AudioOutputMode
import com.sosauce.chocola.core.data.audio.NativeAudioOutput
import com.sosauce.chocola.core.data.audio.ObservedAudioTrackProvider
import com.sosauce.chocola.core.data.audio.UsbAudioOutput
import com.sosauce.chocola.core.data.audio.AudioDiagnostics
import com.sosauce.chocola.core.data.audio.EqualizerManager
import com.sosauce.chocola.core.data.audio.OptionalFfmpegDecoder
import com.sosauce.chocola.core.data.audio.enableOptionalFfmpegFallback
import com.sosauce.chocola.core.data.audio.PlaybackRenderersFactory
import com.sosauce.chocola.core.data.audio.ReplayGainAudioProcessor
import com.sosauce.chocola.core.data.audio.ReplayGainBinding
import c2cw.bymusic.core.data.diagnostics.DiagLogger
import c2cw.bymusic.core.data.datastore.PreferencesKeys.ONLINE_QUALITY
import c2cw.bymusic.core.data.online.OnlineDataSourceResolver
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.data.online.OnlineDataSources
import c2cw.bymusic.core.data.online.OnlinePlaybackCache
import c2cw.bymusic.core.domain.online.OnlineMediaResolver
import c2cw.bymusic.core.data.auto.AndroidAutoHelper
import c2cw.bymusic.core.data.library.AbstractTracksScanner
import c2cw.bymusic.core.data.mapper.toMediaItem
import com.sosauce.chocola.core.data.bakery.PlaybackSnapshot
import com.sosauce.chocola.core.data.bakery.StatsRecorder
import c2cw.bymusic.core.data.datastore.PreferencesKeys.FFMPEG_DECODER_FALLBACK
import c2cw.bymusic.core.data.datastore.PreferencesKeys.REPLAY_GAIN_MODE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.KEEP_ALIVE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.AUDIO_OUTPUT_MODE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.EQUALIZER_ENABLED
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LOCAL_CROSSFADE
import c2cw.bymusic.core.data.datastore.PreferencesKeys.LOCAL_GAPLESS_PRELOAD
import c2cw.bymusic.core.data.online.OnlineLinkRetryPolicy
import c2cw.bymusic.core.data.datastore.dataStore
import c2cw.bymusic.core.data.playback.LocalCrossfade
import c2cw.bymusic.core.data.playback.PlaybackCheckpointStore
import c2cw.bymusic.core.data.playback.PlaybackQueue
import c2cw.bymusic.core.data.playback.SleepAtTrackEnd
import c2cw.bymusic.core.data.widgets.WIDGET_ART
import c2cw.bymusic.core.data.widgets.WIDGET_ARTIST
import c2cw.bymusic.core.data.widgets.WIDGET_IS_PLAYING
import c2cw.bymusic.core.data.widgets.WIDGET_TITLE
import c2cw.bymusic.core.data.widgets.WidgetsHelper
import c2cw.bymusic.core.designsystem.CUTE_MUSIC_ID
import c2cw.bymusic.core.domain.player.PlaybackCheckpoint
import c2cw.bymusic.core.domain.player.PlaybackOrder
import c2cw.bymusic.core.domain.player.ReplayGainMode
import c2cw.bymusic.core.domain.player.LaunchPlayback
import c2cw.bymusic.core.domain.player.isPlaybackRequested
import c2cw.bymusic.core.domain.player.playOrPause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class PlaybackService : MediaLibraryService(), KoinComponent {


    private var mediaLibrarySession: MediaLibrarySession? = null
    private val equalizerManager by inject<EqualizerManager>()
    private val androidAutoHelper by inject<AndroidAutoHelper>()
    private var libraryObserver: Job? = null
    private val widgetsHelper by inject<WidgetsHelper>()

    private val statsRecorder by inject<StatsRecorder>()

    // Online playback. The resolver and HTTP client are injected lazily and the cache
    // opens its files lazily, so local-only playback never initialises any of them.
    private val onlineMediaResolver by inject<OnlineMediaResolver>()
    private val okHttpClient by inject<OkHttpClient>()
    private val onlinePlaybackCache by lazy { OnlinePlaybackCache(applicationContext) }
    private val audioAttributes = AudioAttributes
        .Builder()
        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
        .setUsage(C.USAGE_MEDIA)
        .build()

    private var keepAliveEnabled = false
    private var keepAliveJob: Job? = null
    private var usbAudioOutput: UsbAudioOutput? = null
    private val replayGainBindings = mutableMapOf<ExoPlayer, ReplayGainBinding>()
    private var localCrossfade: LocalCrossfade? = null
    private var equalizerInitJob: Job? = null
    private var widgetShowsPause = false
    private val checkpointStore by inject<PlaybackCheckpointStore>()
    private val tracksScanner by inject<AbstractTracksScanner>()
    private val playbackQueue = PlaybackQueue()
    private var periodicSave: Job? = null
    private var queueTouched = false
    private var pendingRestore: ListenableFuture<RestoreQueue?>? = null
    private val audioDiagnosticsListener by lazy {
        AudioDiagnostics.analyticsListener(getSystemService(AudioManager::class.java))
    }

    val listener = object : Player.Listener {

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            super.onIsPlayingChanged(isPlaying)
            DiagLogger.i("PlaybackService", "isPlaying=$isPlaying")
            playbackSnapshot()?.let(statsRecorder::onIsPlayingChanged)
            periodicSave?.cancel()
            periodicSave = if (isPlaying) lifecycleScope.launch {
                while (true) {
                    delay(CHECKPOINT_INTERVAL_MS)
                    saveCheckpoint()
                }
            } else null
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
                queueTouched = true
                playbackQueue.invalidate()
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_PLAYBACK_PARAMETERS_CHANGED
                )
            ) {
                saveCheckpoint()
            }
            if (events.containsAny(Player.EVENT_PLAYBACK_STATE_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED)) {
                updateWidgetTransport(isPlaybackRequested(player.playWhenReady, player.playbackState))
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            super.onPlaybackStateChanged(playbackState)
            DiagLogger.i("PlaybackService", "playbackState=$playbackState")
            if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                statsRecorder.onPlaybackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            super.onPlayerError(error)
            DiagLogger.e(
                "PlaybackService",
                "player error code=${error.errorCode} name=${error.errorCodeName}",
                error
            )
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            super.onMediaItemTransition(mediaItem, reason)
            val item = mediaItem ?: return
            playbackSnapshot(item)?.let(statsRecorder::onMediaItemTransition)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            super.onPositionDiscontinuity(oldPosition, newPosition, reason)
            if (
                reason == Player.DISCONTINUITY_REASON_SEEK ||
                reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
            ) {
                playbackSnapshot()?.let(statsRecorder::onSeek)
            }
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            super.onPlaybackParametersChanged(playbackParameters)
            playbackSnapshot()?.let(statsRecorder::onPlaybackSpeedChanged)
        }

        @SuppressLint("UnsafeOptInUsageError")
        override fun onAudioSessionIdChanged(audioSessionId: Int) {
            super.onAudioSessionIdChanged(audioSessionId)
            DiagLogger.i("PlaybackService", "audioSessionIdChanged session=$audioSessionId")
            equalizerInitJob?.cancel()
            equalizerInitJob = lifecycleScope.launch { equalizerManager.initDynamicsProcessing(audioSessionId) }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            super.onMediaMetadataChanged(mediaMetadata)
            widgetsHelper.updateMusicWidgetData(
                key = WIDGET_TITLE,
                value = mediaMetadata.title?.toString() ?: "<unknown>"
            )
            widgetsHelper.updateMusicWidgetData(
                key = WIDGET_ARTIST,
                value = mediaMetadata.artist?.toString() ?: "<unknown>"
            )

            widgetsHelper.updateMusicWidgetData(
                key = WIDGET_ART,
                value = widgetsHelper.artToByteArrayString(mediaMetadata.artworkData)
            )

        }
    }

    private fun saveCheckpoint() {
        val player = mediaLibrarySession?.player ?: return
        // An idle service (e.g. a System UI metadata query) must not erase the previous queue.
        if (!queueTouched && player.mediaItemCount == 0) return
        checkpointStore.save(playbackQueue.capture(player) { tracksScanner.latestTracks().value })
    }

    private data class RestoreQueue(val checkpoint: PlaybackCheckpoint, val items: List<MediaItem>) {
        fun applySettings(player: Player) {
            PlaybackOrder.from(checkpoint.repeatMode, checkpoint.shuffle).applyTo(player)
            player.playbackParameters = PlaybackParameters(checkpoint.speed, checkpoint.pitch)
        }

        @OptIn(UnstableApi::class)
        fun startPosition() = MediaSession.MediaItemsWithStartPosition(items, checkpoint.index, checkpoint.positionMs)
    }

    @OptIn(UnstableApi::class)
    private fun readRestoreQueue(): ListenableFuture<RestoreQueue?> {
        pendingRestore?.let { return it }
        val result = SettableFuture.create<RestoreQueue?>()
        pendingRestore = result
        val job = lifecycleScope.launch {
            val restored = withContext(Dispatchers.IO) {
                checkpointStore.read()?.let { saved ->
                    RestoreQueue(saved, saved.queue.map { it.toMediaItem().buildUpon().setTag(it).build() })
                }
            }
            result.set(restored)
        }
        job.invokeOnCompletion { failure ->
            pendingRestore = null
            if (failure != null) result.setException(failure)
        }
        return result
    }

    @OptIn(UnstableApi::class)
    private fun loadSavedQueue(session: MediaSession) {
        val player = session.player
        if (queueTouched || player.mediaItemCount != 0) {
            _launchPlayback.value = LaunchPlayback.Resolved(player.currentMediaItem?.mediaId)
            return
        }
        val restore = readRestoreQueue()
        restore.addListener({
            if (mediaLibrarySession !== session) return@addListener
            if (queueTouched || player.mediaItemCount != 0) {
                // Preserve an earlier restore's result, but never treat the user's
                // first manual play during a cold restore as the startup target.
                if (_launchPlayback.value == LaunchPlayback.Pending) {
                    _launchPlayback.value = LaunchPlayback.Resolved(null)
                }
                return@addListener
            }
            val saved = runCatching { Futures.getDone(restore) }.getOrNull()
            if (saved != null) {
                saved.applySettings(player)
                if (saved.items.isNotEmpty()) {
                    // Stay idle: opening the app must not start or resolve a stream.
                    player.setMediaItems(saved.items, saved.checkpoint.index, saved.checkpoint.positionMs)
                }
            }
            _launchPlayback.value = LaunchPlayback.Resolved(player.currentMediaItem?.mediaId)
        }, MoreExecutors.directExecutor())
    }

    private fun updateWidgetTransport(showPause: Boolean) {
        if (widgetShowsPause == showPause) return
        widgetShowsPause = showPause
        widgetsHelper.updateMusicWidgetData(WIDGET_IS_PLAYING, showPause)
    }

    private fun playbackSnapshot(mediaItem: MediaItem? = null): PlaybackSnapshot? {
        val player = mediaLibrarySession?.player ?: return null
        val item = mediaItem ?: player.currentMediaItem ?: return null
        val metadata = item.mediaMetadata

        return PlaybackSnapshot(
            mediaId = item.mediaId,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString().orEmpty(),
            artworkUri = metadata.artworkUri?.toString(),
            durationMillis = player.duration.takeIf { it > 0 }
                ?: metadata.durationMs?.takeIf { it > 0 }
                ?: 0L,
            positionMillis = player.currentPosition,
            playbackSpeed = player.playbackParameters.speed,
            isPlaying = player.isPlaying
        )
    }

    val callback = object : MediaLibrarySession.Callback {


        @UnstableApi
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {

            val access = playbackControllerAccess(session, controller)
            if (access == PlaybackControllerAccess.DENIED) return MediaSession.ConnectionResult.reject()

            val playerCommands = when (access) {
                PlaybackControllerAccess.APP -> MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS
                PlaybackControllerAccess.LIBRARY -> libraryPlayerCommands
                PlaybackControllerAccess.TRANSPORT -> transportPlayerCommands
                PlaybackControllerAccess.DENIED -> Player.Commands.EMPTY
            }
            val sessionCommands = when (access) {
                PlaybackControllerAccess.APP, PlaybackControllerAccess.LIBRARY ->
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                else -> SessionCommands.EMPTY
            }
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .setAvailablePlayerCommands(playerCommands)
                .build()
        }

        @UnstableApi
        override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
            if (controller.uid == Process.myUid() && !session.isMediaNotificationController(controller)) {
                loadSavedQueue(session)
            }
        }

        @UnstableApi
        override fun onMediaButtonEvent(
            session: MediaSession, controllerInfo: MediaSession.ControllerInfo, intent: Intent
        ): Boolean = !PlaybackStartIntents.isAuthorized(intent) &&
            playbackControllerAccess(session, controllerInfo) == PlaybackControllerAccess.DENIED

        @UnstableApi
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            return when (playbackControllerAccess(mediaSession, controller)) {
                PlaybackControllerAccess.APP -> super.onAddMediaItems(mediaSession, controller, mediaItems)
                PlaybackControllerAccess.LIBRARY -> {
                    // Resolve IDs against our visible library; never use a caller-supplied URI.
                    val items = mediaItems.map { item ->
                        val resolved = if (item.mediaId != MediaItem.DEFAULT_MEDIA_ID) {
                            androidAutoHelper.getMediaItem(item.mediaId)
                        } else {
                            item.requestMetadata.searchQuery?.takeIf { it.isNotBlank() }?.let {
                                androidAutoHelper.getChildrenMediaItems(0, 1, it).firstOrNull()
                            }
                        }
                        resolved ?: return Futures.immediateFailedFuture(
                            IllegalArgumentException("Item is not in the visible library")
                        )
                    }
                    Futures.immediateFuture(items)
                }
                else -> Futures.immediateFailedFuture(SecurityException("Cannot select library items"))
            }
        }

        @UnstableApi
        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            isForPlayback: Boolean
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            if (playbackControllerAccess(mediaSession, controller) == PlaybackControllerAccess.DENIED) {
                return Futures.immediateFailedFuture(SecurityException("Playback resumption requires a trusted controller"))
            }
            return Futures.transform(Futures.nonCancellationPropagating(readRestoreQueue()), { saved ->
                check(mediaLibrarySession === mediaSession) { "Playback session has ended" }
                val player = mediaSession.player
                val current = player.currentMediaItem
                when {
                    current != null && !isForPlayback ->
                        MediaSession.MediaItemsWithStartPosition(listOf(current), 0, player.currentPosition)
                    current != null ->
                        // A controller chose a queue while we were reading disk. Do not replace it.
                        throw IllegalStateException("Live playlist changed during resumption")
                    queueTouched || saved == null || saved.items.isEmpty() ->
                        MediaSession.MediaItemsWithStartPosition(emptyList(), C.INDEX_UNSET, C.TIME_UNSET)
                    isForPlayback -> {
                        saved.applySettings(player)
                        saved.startPosition()
                    }
                    else -> MediaSession.MediaItemsWithStartPosition(
                        listOf(saved.items[saved.checkpoint.index]), 0, saved.checkpoint.positionMs
                    )
                }
            }, MoreExecutors.directExecutor())
        }

        @UnstableApi
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> {
            if (libraryObserver == null) {
                libraryObserver = lifecycleScope.launch {
                    androidAutoHelper.tracks.collect { tracks ->
                        session.notifyChildrenChanged(ROOT_ID, tracks.size, null)
                    }
                }
            }
            return Futures.immediateFuture(LibraryResult.ofItem(libraryRoot(), params))
        }

        @UnstableApi
        override fun onGetItem(
            session: MediaLibrarySession, browser: MediaSession.ControllerInfo, mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val item = if (mediaId == ROOT_ID) libraryRoot() else androidAutoHelper.getMediaItem(mediaId)
            return Futures.immediateFuture(
                if (item == null) LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                else LibraryResult.ofItem(item, null)
            )
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = Futures.immediateFuture(
            LibraryResult.ofItemList(
                if (parentId == ROOT_ID) androidAutoHelper.getChildrenMediaItems(page, pageSize) else emptyList(),
                params
            )
        )

        @UnstableApi
        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<Void>> {
            session.notifySearchResultChanged(browser, query, androidAutoHelper.searchCount(query), params)
            return Futures.immediateFuture(LibraryResult.ofVoid())
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = Futures.immediateFuture(
            LibraryResult.ofItemList(androidAutoHelper.getChildrenMediaItems(page, pageSize, query), params)
        )
    }

    @OptIn(UnstableApi::class)
    private fun libraryRoot(): MediaItem = MediaItem.Builder()
        .setMediaId(ROOT_ID)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(getString(R.string.app_name))
                .setIsBrowsable(true)
                .setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                .build()
        ).build()

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? =
        mediaLibrarySession


    private fun ffmpegFallbackRequested(): Boolean = try {
        // Only queried in builds with the optional extension. The policy is fixed when
        // the player is created; changing it must not interrupt an active queue.
        runBlocking(Dispatchers.IO) {
            applicationContext.dataStore.data.first()[FFMPEG_DECODER_FALLBACK] ?: false
        }
    } catch (_: IOException) {
        false
    }

    private fun requestedOnlineQuality() = try {
        runBlocking(Dispatchers.IO) {
            OnlineQualityPreference.fromKey(
                applicationContext.dataStore.data.first()[ONLINE_QUALITY]
            ).qualityRequest()
        }
    } catch (_: IOException) {
        OnlineQualityPreference.AUTO.qualityRequest()
    }

    @OptIn(ExperimentalApi::class)
    @UnstableApi
    override fun onCreate() {
        super.onCreate()
        _launchPlayback.value = LaunchPlayback.Pending
        DiagLogger.i("PlaybackService", "onCreate")
        val resolver = OnlineDataSourceResolver(
            resolverProvider = { onlineMediaResolver },
            qualityProvider = ::requestedOnlineQuality
        )
        val dataSourceFactory = OnlineDataSources.create(
            context = applicationContext,
            resolver = resolver,
            cache = onlinePlaybackCache,
            callFactory = { okHttpClient }
        )
        val usbOutput = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            UsbAudioOutput(applicationContext)
        } else null
        usbAudioOutput = usbOutput
        val nativeOutput = if (BuildConfig.NATIVE_AUDIO_ENABLED) NativeAudioOutput(applicationContext) else null
        val ffmpegEnabled = OptionalFfmpegDecoder.available && ffmpegFallbackRequested()
        fun createPlayer(primary: Boolean): ExoPlayer {
            val replayGain = ReplayGainAudioProcessor()
            // Each decoder owns its sink and providers, including after promotion.
            val base = ObservedAudioTrackProvider(
                AudioTrackAudioOutputProvider.Builder(applicationContext).build()
            )
            val system = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                usbOutput?.provider(base) ?: base
            } else base
            val provider = nativeOutput?.provider(system) ?: system
            val renderers = PlaybackRenderersFactory(applicationContext, replayGain, outputProvider = provider)
            if (ffmpegEnabled) renderers.enableOptionalFfmpegFallback()
            return ExoPlayer.Builder(applicationContext, renderers)
                .setMediaSourceFactory(
                    DefaultMediaSourceFactory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(OnlineLinkRetryPolicy(resolver::invalidateRejectedLink))
                )
                .setDeviceVolumeControlEnabled(true)
                .setHandleAudioBecomingNoisy(primary)
                .setAudioAttributes(audioAttributes, primary)
                .build().also { player ->
                    replayGainBindings[player] = ReplayGainBinding(player, replayGain, applicationContext, lifecycleScope)
                }
        }
        val player = createPlayer(primary = true)
        mediaLibrarySession = MediaLibrarySession
            .Builder(this, player, callback)
            .setId(CUTE_MUSIC_ID)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()


        setMediaNotificationProvider(PlaybackNotificationProvider(this))

        player.addListener(listener)
        player.addAnalyticsListener(audioDiagnosticsListener)
        SleepAtTrackEnd.attach(player)
        localCrossfade = LocalCrossfade(
            initial = player,
            scope = lifecycleScope,
            ownAuthority = "$packageName.diag.fileprovider",
            newStandby = { createPlayer(primary = false) },
            releaseStandby = ::releasePlaybackDecoder,
            promote = ::promoteCrossfadePlayer,
            mayOverlap = { !SleepAtTrackEnd.pending.value },
        )

        keepAliveJob = lifecycleScope.launch {
            applicationContext.dataStore.data.collectLatest { preferences ->
                val mode = AudioOutputMode.parse(preferences[AUDIO_OUTPUT_MODE])
                val routeMode = when {
                    mode == AudioOutputMode.USB_MIXER && usbOutput != null -> mode
                    mode.oboeApi != null && nativeOutput != null -> mode
                    else -> AudioOutputMode.SYSTEM
                }
                val effectsEnabled = preferences[EQUALIZER_ENABLED] == true ||
                    ReplayGainMode.stored(preferences[REPLAY_GAIN_MODE]) != ReplayGainMode.OFF

                keepAliveEnabled = preferences[KEEP_ALIVE] == true
                // Stop any concurrent decoder before allowing a non-system output.
                val crossfadeEnabled = routeMode == AudioOutputMode.SYSTEM &&
                    preferences[LOCAL_CROSSFADE] == true
                val gaplessEnabled = routeMode == AudioOutputMode.SYSTEM &&
                    preferences[LOCAL_GAPLESS_PRELOAD] == true
                if (routeMode != AudioOutputMode.SYSTEM) localCrossfade?.setOptions(false, false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    usbOutput?.updatePreference(routeMode == AudioOutputMode.USB_MIXER, effectsEnabled)
                }
                nativeOutput?.updatePreference(routeMode, effectsEnabled)
                if (routeMode == AudioOutputMode.SYSTEM) localCrossfade?.setOptions(crossfadeEnabled, gaplessEnabled)
            }
        }

    }


    @UnstableApi
    override fun onDestroy() {
        DiagLogger.i("PlaybackService", "onDestroy")
        keepAliveJob?.cancel()
        keepAliveJob = null
        releasePlaybackSession()
        statsRecorder.release()
        onlinePlaybackCache.release()
        DiagLogger.flush()
        super.onDestroy()
    }


    @UnstableApi
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaLibrarySession?.player
        val playbackRequested = player?.let { isPlaybackRequested(it.playWhenReady, it.playbackState) } == true
        val stayInBackground = keepAliveEnabled && playbackRequested && isPlaybackOngoing()
        DiagLogger.i(
            "PlaybackService",
            "onTaskRemoved keepAlive=$keepAliveEnabled playbackRequested=$playbackRequested retained=$stayInBackground"
        )
        if (stayInBackground) {
            // Media3's default onTaskRemoved checks isPlaying, which is false while buffering.
            DiagLogger.flush()
            return
        }
        pauseAllPlayersAndStopSelf()
        // Disconnect bound controllers too; stopSelf alone will not do that.
        releasePlaybackSession()
    }

    @UnstableApi
    private fun releasePlaybackSession() {
        val session = mediaLibrarySession ?: return
        saveCheckpoint()
        mediaLibrarySession = null
        libraryObserver?.cancel()
        libraryObserver = null
        keepAliveJob?.cancel()
        keepAliveJob = null
        _launchPlayback.value = LaunchPlayback.Pending
        periodicSave?.cancel()
        periodicSave = null
        equalizerInitJob?.cancel()
        equalizerInitJob = null
        statsRecorder.onPlaybackEnded()
        equalizerManager.releaseDynamicsProcessing()
        localCrossfade?.release()
        localCrossfade = null
        val player = session.player
        SleepAtTrackEnd.detach(player)
        player.removeListener(listener)
        if (player is ExoPlayer) player.removeAnalyticsListener(audioDiagnosticsListener)
        session.release()
        if (player is ExoPlayer) releasePlaybackDecoder(player) else player.release()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) usbAudioOutput?.close()
        usbAudioOutput = null
        updateWidgetTransport(false)
    }

    private fun releasePlaybackDecoder(player: ExoPlayer) {
        replayGainBindings.remove(player)?.close()
        player.release()
    }

    @UnstableApi
    private fun promoteCrossfadePlayer(outgoing: ExoPlayer, incoming: ExoPlayer) {
        val session = checkNotNull(mediaLibrarySession)
        outgoing.removeListener(listener)
        outgoing.removeAnalyticsListener(audioDiagnosticsListener)
        incoming.setHandleAudioBecomingNoisy(true)
        incoming.setAudioAttributes(audioAttributes, true)
        incoming.addListener(listener)
        incoming.addAnalyticsListener(audioDiagnosticsListener)
        SleepAtTrackEnd.attach(incoming)
        session.setPlayer(incoming)
        releasePlaybackDecoder(outgoing)

        // The running decoder doesn't emit a fresh transition when the session is
        // attached to it. Refresh the service-owned state explicitly.
        playbackQueue.invalidate()
        listener.onAudioSessionIdChanged(incoming.audioSessionId)
        listener.onMediaMetadataChanged(incoming.mediaMetadata)
        listener.onMediaItemTransition(incoming.currentMediaItem, Player.MEDIA_ITEM_TRANSITION_REASON_AUTO)
        listener.onIsPlayingChanged(incoming.isPlaying)
        updateWidgetTransport(isPlaybackRequested(incoming.playWhenReady, incoming.playbackState))
        saveCheckpoint()
    }

    @OptIn(UnstableApi::class)
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        DiagLogger.i(
            "PlaybackService",
            "onStartCommand startId=$startId flags=$flags action=${intent?.action ?: "-"}"
        )
        if (intent != null && !PlaybackStartIntents.isAuthorized(intent)) {
            // Do not forward untrusted started-service intents to Media3. Binding is separate.
            // Media3 promotes itself synchronously before its own start intent arrives.
            // Do not forward that intent either: no untrusted extras reach the session.
            val result = super.onStartCommand(null, flags, startId)
            if (!isPlaybackOngoing()) stopSelfResult(startId)
            return result
        }
        when (intent?.action) {
            WIDGET_ACTION_PLAY_PAUSE -> mediaLibrarySession?.player?.playOrPause()
            WIDGET_ACTION_SKIP_NEXT -> mediaLibrarySession?.player?.seekToNext()
            WIDGET_ACTION_SKIP_PREVIOUS -> mediaLibrarySession?.player?.seekToPrevious()
        }
        return super.onStartCommand(intent, flags, startId)
    }


    companion object {
        // The service and the library UI run in the same process.
        private val _launchPlayback = MutableStateFlow<LaunchPlayback>(LaunchPlayback.Pending)
        internal val launchPlayback = _launchPlayback.asStateFlow()

        private val transportPlayerCommands = Player.Commands.Builder().addAll(
            Player.COMMAND_PLAY_PAUSE, Player.COMMAND_PREPARE, Player.COMMAND_STOP,
            Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_DEFAULT_POSITION,
            Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_BACK, Player.COMMAND_SEEK_FORWARD, Player.COMMAND_SEEK_TO_MEDIA_ITEM,
            Player.COMMAND_GET_CURRENT_MEDIA_ITEM, Player.COMMAND_GET_TIMELINE, Player.COMMAND_GET_METADATA,
            Player.COMMAND_SET_REPEAT_MODE, Player.COMMAND_SET_SHUFFLE_MODE
        ).build()
        private val libraryPlayerCommands = transportPlayerCommands.buildUpon()
            .add(Player.COMMAND_SET_MEDIA_ITEM)
            .build()

        private const val ROOT_ID = "CHOCOLA_ROOT_ID"
        private const val CHECKPOINT_INTERVAL_MS = 5_000L

        const val WIDGET_ACTION_PLAY_PAUSE = "0"
        const val WIDGET_ACTION_SKIP_NEXT = "1"
        const val WIDGET_ACTION_SKIP_PREVIOUS = "2"
    }
}