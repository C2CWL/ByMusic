package c2cw.bymusic.core.designsystem.theme

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RandomLaunchAccentTest {
    @Test
    fun excludesTheLastColorAcrossSuccessiveLaunches() {
        val random = Random(19)
        var previous: Int? = null
        val seen = mutableSetOf<Int>()
        repeat(200) {
            val next = pickRandomLaunchAccent(previous, random)
            assertNotEquals(previous, next)
            assertEquals(255, next ushr 24)
            seen += next
            previous = next
        }
        assertEquals(10, seen.size)
    }

    @Test
    fun missingOrUnknownPreviousColorDoesNotRestrictThePalette() {
        assertEquals(
            pickRandomLaunchAccent(null, Random(2)),
            pickRandomLaunchAccent(0, Random(2)),
        )
    }
}
