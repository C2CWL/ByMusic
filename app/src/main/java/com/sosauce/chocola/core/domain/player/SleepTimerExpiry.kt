package com.sosauce.chocola.core.domain.player

internal enum class SleepTimerExpiryAction { Fade, WaitForTrackEnd, NoOp }

internal fun sleepTimerExpiryAction(
    finishCurrentTrack: Boolean,
    playbackRequested: Boolean,
    boundaryArmed: Boolean,
): SleepTimerExpiryAction = when {
    !finishCurrentTrack -> SleepTimerExpiryAction.Fade
    boundaryArmed -> SleepTimerExpiryAction.WaitForTrackEnd
    playbackRequested -> SleepTimerExpiryAction.Fade
    else -> SleepTimerExpiryAction.NoOp
}
