package c2cw.bymusic.core.data.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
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
    private var ticker: Job? = null
    private var fade: Fade? = null
    private var retiring = false
    private var failedPairing: Pairing? = null

    init { primary.addListener(this) }

    fun setEnabled(value: Boolean) {
        enabled = value
        refreshTicker()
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
        failedPairing = null
        // Covers user seeks, skip/previous, removals, and the normal transition if a
        // standby missed the handoff window. Leave natural session playback intact.
        cancel()
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) {
        if (reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED) {
            failedPairing = null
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

    private fun pairing(): Pairing? {
        val source = primary.currentMediaItem ?: return null
        val nextIndex = primary.nextMediaItemIndex
        if (!LocalCrossfadePolicy.hasNextItem(primary.currentMediaItemIndex, nextIndex, primary.mediaItemCount)) return null
        val target = primary.getMediaItemAt(nextIndex)
        if (!source.isLocal() || !target.isLocal() || primary.playbackParameters.pitch != 1f) return null
        if (!LocalCrossfadePolicy.eligible(
                source.mediaId, target.mediaId,
                source.mediaMetadata.albumTitle?.toString(), target.mediaMetadata.albumTitle?.toString(),
                primary.shuffleModeEnabled, primary.repeatMode == Player.REPEAT_MODE_ONE,
                primary.playbackParameters.speed,
            )
        ) return null
        return Pairing(source, target, nextIndex)
    }

    private fun tick() {
        if (!mayOverlap()) {
            cancel()
            return
        }
        if (retiring || !primary.isPlaying) return
        val pairing = pairing()
        val duration = primary.duration
        val remaining = duration - primary.currentPosition
        if (pairing == null || duration < LocalCrossfadePolicy.DURATION_MS * 2 ||
            remaining !in 1..(LocalCrossfadePolicy.DURATION_MS + LocalCrossfadePolicy.PREPARE_MS)
        ) {
            cancel()
            return
        }
        if (fade?.pairing != null && fade?.pairing != pairing) cancel()
        if (pairing == failedPairing) return
        val active = fade ?: run {
            // Don't retry on the final few frames when preparation cannot finish in time.
            if (remaining < 1_500L) return
            val standby = runCatching(newStandby).getOrElse {
                failedPairing = pairing
                return
            }
            try {
                standby.volume = 0f
                standby.setMediaItem(pairing.target)
                standby.prepare()
            } catch (_: RuntimeException) {
                failedPairing = pairing
                releaseStandby(standby)
                return
            }
            Fade(pairing, standby, primary.volume).also { fade = it }
        }
        val standby = active.player
        if (standby.playerError != null) {
            failedPairing = pairing
            cancel()
            return
        }
        if (remaining > LocalCrossfadePolicy.DURATION_MS ||
            standby.playbackState != Player.STATE_READY
        ) {
            if (active.windowMs != null && !standby.isPlaying) {
                failedPairing = pairing
                cancel()
            }
            return
        }
        if (active.windowMs == null) {
            if (remaining < 1_000L || standby.duration < LocalCrossfadePolicy.DURATION_MS * 2) return
            active.windowMs = remaining
            standby.play()
            return
        }
        if (!standby.isPlaying) return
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
            incoming.addListener(this)
            promote(old, incoming)
        } finally {
            retiring = false
        }
    }
}
