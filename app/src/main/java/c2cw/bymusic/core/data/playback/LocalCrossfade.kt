package c2cw.bymusic.core.data.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import c2cw.bymusic.core.data.diagnostics.DiagLogger
import c2cw.bymusic.core.domain.online.OnlineMediaId
import c2cw.bymusic.core.domain.player.LocalCrossfadePolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * The incoming track is decoded once, then becomes the media session player. Never seek
 * a second decoder to an estimated timestamp at the handoff or prefetch an online item.
 * All calls, including the player factory and promotion, run on the player application looper.
 */
@UnstableApi
internal class LocalCrossfade(
    initial: ExoPlayer,
    private val scope: CoroutineScope,
    private val ownAuthority: String,
    private val newStandby: () -> ExoPlayer,
    private val releaseStandby: (ExoPlayer) -> Unit,
    private val promote: (outgoing: ExoPlayer, incoming: ExoPlayer) -> Unit,
    private val mayOverlap: () -> Boolean = { true },
) : Player.Listener {
    private data class Pairing(val source: MediaItem, val target: MediaItem, val targetIndex: Int)
    private data class Fade(
        val pairing: Pairing,
        val player: ExoPlayer,
        val baseVolume: Float,
        var windowMs: Long? = null,
    )

    private var primary = initial
    private var enabled = false
    private var gaplessEnabled = false
    private var preloading = false
    private var queueIsLocal: Boolean? = null
    private var lastSkippedReason: String? = null
    private var ticker: Job? = null
    private var fade: Fade? = null
    private var retiring = false
    private var failedPairing: Pairing? = null

    init { primary.addListener(this) }

    fun setOptions(crossfade: Boolean, gapless: Boolean) {
        if (enabled != crossfade || gaplessEnabled != gapless) {
            DiagLogger.i("LocalTransition", "crossfade=$crossfade gapless=$gapless")
            lastSkippedReason = null
        }
        enabled = crossfade
        gaplessEnabled = gapless
        refreshTicker()
        refreshGapless()
    }

    private fun refreshGapless() {
        // Media3 can advance the preload window before its app-thread callbacks fire.
        // Only enable it for an all-local queue, so it cannot prefetch a later online item.
        val localNext = gaplessEnabled && primary.playWhenReady && mayOverlap() &&
            localPair() != null && isEntireQueueLocal()
        val crossfade = if (enabled && localNext) pairing() else null
        val readyToOverlap = crossfade != null && crossfade != failedPairing &&
            LocalCrossfadePolicy.window(durationOf(primary, crossfade.source), Long.MAX_VALUE) > 0
        val shouldPreload = LocalCrossfadePolicy.gaplessPreload(gaplessEnabled, localNext, readyToOverlap)
        if (preloading == shouldPreload) return
        preloading = shouldPreload
        primary.setPreloadConfiguration(
            if (preloading) ExoPlayer.PreloadConfiguration(LocalCrossfadePolicy.GAPLESS_PRELOAD_US)
            else ExoPlayer.PreloadConfiguration.DEFAULT
        )
    }

    private fun isEntireQueueLocal(): Boolean =
        queueIsLocal ?: (0 until primary.mediaItemCount).all { primary.getMediaItemAt(it).isLocal() }
            .also { queueIsLocal = it }

    override fun onEvents(player: Player, events: Player.Events) {
        if (player === primary && !retiring && events.containsAny(
                Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_REPEAT_MODE_CHANGED,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED
            )
        ) refreshGapless()
    }

    private fun refreshTicker() {
        if (!enabled || !primary.isPlaying) {
            ticker?.cancel()
            ticker = null
            cancel()
        } else if (ticker == null) {
            ticker = scope.launch {
                while (isActive) {
                    tick()
                    delay(if (fade == null) 250L else 25L)
                }
            }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) = refreshTicker()

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION && enabled && fade != null) {
            DiagLogger.i("LocalTransition", "normal playback continued before crossfade handoff")
        }
        failedPairing = null
        lastSkippedReason = null
        // Covers user seeks, skip/previous, removals, and the normal transition if a
        // standby missed the handoff window. Leave natural session playback intact.
        cancel()
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            queueIsLocal = null
            failedPairing = null
            lastSkippedReason = null
            cancel()
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
        if (playbackParameters.speed != 1f || playbackParameters.pitch != 1f) cancel()
    }

    override fun onRepeatModeChanged(repeatMode: Int) { cancel() }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { cancel() }

    fun release() {
        enabled = false
        gaplessEnabled = false
        refreshGapless()
        ticker?.cancel()
        ticker = null
        cancel()
        primary.removeListener(this)
    }

    private fun cancel() {
        val active = fade ?: return
        fade = null
        primary.volume = active.baseVolume
        releaseStandby(active.player)
    }

    private fun MediaItem.isLocal(): Boolean {
        if (OnlineMediaId.isOnline(mediaId)) return false
        val uri = localConfiguration?.uri ?: return false
        return uri.encodedQuery == null && uri.encodedFragment == null &&
            LocalCrossfadePolicy.isLocal(uri.scheme, uri.authority, uri.encodedPath, ownAuthority)
    }

    private fun localPair(): Pairing? {
        val source = primary.currentMediaItem ?: return null
        val nextIndex = primary.nextMediaItemIndex
        if (!LocalCrossfadePolicy.hasNextItem(primary.currentMediaItemIndex, nextIndex, primary.mediaItemCount)) return null
        val target = primary.getMediaItemAt(nextIndex)
        if (!source.isLocal() || !target.isLocal()) return null
        return Pairing(source, target, nextIndex)
    }

    private fun pairing(): Pairing? {
        val pair = localPair() ?: return null
        val (source, target) = pair
        if (primary.playbackParameters.pitch != 1f) return null
        if (!LocalCrossfadePolicy.eligible(
                source.mediaId, target.mediaId,
                source.mediaMetadata.albumTitle?.toString(), target.mediaMetadata.albumTitle?.toString(),
                primary.shuffleModeEnabled, primary.repeatMode == Player.REPEAT_MODE_ONE,
                primary.playbackParameters.speed,
            )
        ) return null
        return pair
    }

    private fun durationOf(player: ExoPlayer, item: MediaItem): Long =
        player.duration.takeIf { it > 0L } ?: item.mediaMetadata.durationMs?.takeIf { it > 0L } ?: 0L

    private fun skipOnce(reason: String) {
        if (lastSkippedReason != reason) {
            lastSkippedReason = reason
            DiagLogger.i("LocalTransition", "crossfade skipped: $reason")
        }
    }

    private fun fail(pair: Pairing, reason: String) {
        failedPairing = pair
        skipOnce(reason)
        cancel()
        refreshGapless()
    }

    private fun tick() {
        if (retiring || !primary.isPlaying) return
        val source = primary.currentMediaItem ?: return
        val duration = durationOf(primary, source)
        val remaining = duration - primary.currentPosition
        if (remaining !in 1..(LocalCrossfadePolicy.DURATION_MS + LocalCrossfadePolicy.PREPARE_MS)) {
            cancel()
            if (duration <= 0) skipOnce("duration unavailable")
            return
        }
        if (!mayOverlap()) {
            skipOnce("sleep timer is waiting for this track to end")
            cancel()
            return
        }
        val pairing = pairing()
        if (pairing == null || LocalCrossfadePolicy.window(duration, Long.MAX_VALUE) == 0L) {
            val reason = when {
                primary.shuffleModeEnabled -> "shuffle"
                primary.repeatMode == Player.REPEAT_MODE_ONE -> "repeat one"
                !LocalCrossfadePolicy.hasNextItem(primary.currentMediaItemIndex, primary.nextMediaItemIndex, primary.mediaItemCount) -> "no next item"
                localPair() == null -> "source or next item is not a supported local URI"
                primary.playbackParameters.speed != 1f || primary.playbackParameters.pitch != 1f -> "speed or pitch changed"
                pairing == null -> "same album or track"
                else -> "source track is too short"
            }
            skipOnce(reason)
            cancel()
            return
        }
        if (fade?.pairing != null && fade?.pairing != pairing) cancel()
        if (pairing == failedPairing) return
        val active = fade ?: run {
            // Don't retry on the final few frames when preparation cannot finish in time.
            if (remaining < LocalCrossfadePolicy.MIN_FADE_MS) {
                fail(pairing, "not enough time to prepare the next track")
                return
            }
            val standby = try { newStandby() } catch (_: RuntimeException) {
                fail(pairing, "could not create the next decoder")
                return
            }
            try {
                standby.volume = 0f
                standby.setMediaItem(pairing.target)
                standby.prepare()
            } catch (_: RuntimeException) {
                releaseStandby(standby)
                fail(pairing, "could not prepare the next decoder")
                return
            }
            DiagLogger.i("LocalTransition", "preparing next decoder")
            Fade(pairing, standby, primary.volume).also { fade = it }
        }
        val standby = active.player
        if (standby.playerError != null) {
            fail(pairing, "next decoder reported an error")
            return
        }
        if (standby.playbackState != Player.STATE_READY) {
            if (active.windowMs != null || remaining < LocalCrossfadePolicy.MIN_FADE_MS) {
                fail(pairing, "next decoder was not ready in time")
            }
            return
        }
        if (active.windowMs == null) {
            val targetDuration = durationOf(standby, pairing.target)
            val window = LocalCrossfadePolicy.window(duration, targetDuration)
            if (window == 0L) {
                fail(pairing, "next track duration is unavailable or too short")
                return
            }
            if (remaining > window) return
            if (remaining < LocalCrossfadePolicy.MIN_FADE_MS) {
                fail(pairing, "missed the fade window")
                return
            }
            active.windowMs = remaining
            standby.play()
            DiagLogger.i("LocalTransition", "crossfade started windowMs=$remaining")
            return
        }
        if (!standby.isPlaying) {
            if (remaining < 200L) fail(pairing, "next decoder could not start playback")
            return
        }
        val progress = LocalCrossfadePolicy.progress(remaining, checkNotNull(active.windowMs))
        // Complementary linear gains leave headroom even when the two signals correlate.
        primary.volume = active.baseVolume * (1f - progress)
        standby.volume = active.baseVolume * progress
        if (remaining <= 55L) handoff(active)
    }

    private fun handoff(active: Fade) {
        val old = primary
        val incoming = active.player
        val nextIndex = active.pairing.targetIndex
        retiring = true
        try {
            fade = null
            old.removeListener(this)
            // Inserting around the current timeline item keeps its running decoder
            // and exact position, unlike setMediaItems/prepare/seek on another player.
            incoming.addMediaItems(0, List(nextIndex) { old.getMediaItemAt(it) })
            incoming.addMediaItems(
                List(old.mediaItemCount - nextIndex - 1) { old.getMediaItemAt(nextIndex + 1 + it) }
            )
            incoming.repeatMode = old.repeatMode
            incoming.volume = active.baseVolume
            primary = incoming
            preloading = false
            queueIsLocal = null
            incoming.addListener(this)
            promote(old, incoming)
            lastSkippedReason = null
            refreshGapless()
            DiagLogger.i("LocalTransition", "crossfade handoff complete")
        } finally {
            retiring = false
        }
    }
}
