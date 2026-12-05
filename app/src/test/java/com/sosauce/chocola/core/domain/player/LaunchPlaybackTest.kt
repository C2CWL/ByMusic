package com.sosauce.chocola.core.domain.player

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchPlaybackTest {
    @Test fun waitsForSavedQueueAndController() {
        assertEquals(LaunchPlaybackAction.Wait, launchPlaybackAction(LaunchPlayback.Pending, true, "other"))
        assertEquals(LaunchPlaybackAction.Wait, launchPlaybackAction(LaunchPlayback.Resolved("saved"), true, ""))
    }

    @Test fun opensOnlyForTheRestoredTrack() {
        assertEquals(LaunchPlaybackAction.OpenPlayer, launchPlaybackAction(LaunchPlayback.Resolved("saved"), true, "saved"))
        assertEquals(LaunchPlaybackAction.StayInLibrary, launchPlaybackAction(LaunchPlayback.Resolved("saved"), true, "other"))
    }

    @Test fun emptyQueueDoesNotOpenOnFirstManualPlay() {
        assertEquals(LaunchPlaybackAction.StayInLibrary, launchPlaybackAction(LaunchPlayback.Resolved(null), true, "first"))
        assertEquals(LaunchPlaybackAction.StayInLibrary, launchPlaybackAction(LaunchPlayback.Resolved(""), true, null))
    }

    @Test fun navigationCancelsAutomaticOpen() {
        assertEquals(LaunchPlaybackAction.StayInLibrary, launchPlaybackAction(LaunchPlayback.Pending, false, null))
        assertEquals(LaunchPlaybackAction.StayInLibrary, launchPlaybackAction(LaunchPlayback.Resolved("saved"), false, "saved"))
    }
}
