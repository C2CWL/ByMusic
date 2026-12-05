package com.sosauce.chocola.core.domain.player

internal sealed interface LaunchPlayback {
    data object Pending : LaunchPlayback
    data class Resolved(val mediaId: String?) : LaunchPlayback

    companion object {
        const val PREFERENCE_VALUE = "now_playing"
    }
}

internal enum class LaunchPlaybackAction { Wait, StayInLibrary, OpenPlayer }

internal fun launchPlaybackAction(
    target: LaunchPlayback,
    atLibraryRoot: Boolean,
    connectedTrackId: String?,
): LaunchPlaybackAction {
    if (!atLibraryRoot) return LaunchPlaybackAction.StayInLibrary
    if (target == LaunchPlayback.Pending) return LaunchPlaybackAction.Wait
    val restoredMediaId = (target as LaunchPlayback.Resolved).mediaId
    return when {
        restoredMediaId.isNullOrEmpty() -> LaunchPlaybackAction.StayInLibrary
        connectedTrackId.isNullOrEmpty() -> LaunchPlaybackAction.Wait
        connectedTrackId == restoredMediaId -> LaunchPlaybackAction.OpenPlayer
        else -> LaunchPlaybackAction.StayInLibrary
    }
}
