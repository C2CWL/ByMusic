package com.sosauce.chocola.core.domain.player

import org.junit.Assert.assertEquals
import org.junit.Test

class SleepTimerExpiryTest {
    @Test fun defaultsToExistingFade() {
        assertEquals(SleepTimerExpiryAction.Fade, sleepTimerExpiryAction(false, true, false))
    }

    @Test fun selectedModeUsesThePlayerBoundaryWithoutFading() {
        assertEquals(SleepTimerExpiryAction.WaitForTrackEnd, sleepTimerExpiryAction(true, true, true))
    }

    @Test fun selectedModeNeverStartsPausedPlayback() {
        assertEquals(SleepTimerExpiryAction.NoOp, sleepTimerExpiryAction(true, false, false))
    }

    @Test fun playingMediaWithoutAUsableBoundaryFallsBackToFade() {
        assertEquals(SleepTimerExpiryAction.Fade, sleepTimerExpiryAction(true, true, false))
    }
}
