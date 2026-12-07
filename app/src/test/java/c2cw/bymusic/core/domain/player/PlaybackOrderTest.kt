package c2cw.bymusic.core.domain.player

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PlaybackOrderTest {
    @Test fun sequentialStartsTheCycleAndDoesNotWrap() {
        val order = PlaybackOrder.SEQUENTIAL
        assertEquals(Player.REPEAT_MODE_OFF, order.repeatMode)
        assertFalse(order.shuffle)
        val cycle = generateSequence(order) { it.next() }.take(5).toList()
        assertEquals(listOf(order, PlaybackOrder.LOOP_QUEUE, PlaybackOrder.LOOP_TRACK, PlaybackOrder.SHUFFLE, order), cycle)
    }

    @Test fun allModesAreMutuallyExclusiveAndRoundTrip() {
        PlaybackOrder.entries.forEach { mode ->
            assertFalse(mode.shuffle && mode.repeatMode != Player.REPEAT_MODE_OFF)
            assertEquals(mode, PlaybackOrder.from(mode.repeatMode, mode.shuffle))
        }
    }

    @Test fun oldCombinationsRestoreTheMostRelevantSingleMode() {
        assertEquals(PlaybackOrder.LOOP_TRACK, PlaybackOrder.from(Player.REPEAT_MODE_ONE, true))
        assertEquals(PlaybackOrder.SHUFFLE, PlaybackOrder.from(Player.REPEAT_MODE_ALL, true))
    }
}
