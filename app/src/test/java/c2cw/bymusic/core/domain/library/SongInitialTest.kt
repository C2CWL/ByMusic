package c2cw.bymusic.core.domain.library

import c2cw.bymusic.core.domain.model.CuteTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class SongInitialTest {
    @Test
    fun groupsNumbersLettersAndFallbackWithoutDroppingDuplicates() {
        val tracks = listOf(" beta", "3 strikes", "A", "", "a", "#", "A").map { CuteTrack(title = it) }
        assertEquals(
            listOf("3 strikes", "A", "a", "A", " beta", "", "#"),
            tracks.groupBySongInitial(true).map { it.title },
        )
        assertEquals(
            listOf("", "#", " beta", "A", "a", "A", "3 strikes"),
            tracks.groupBySongInitial(false).map { it.title },
        )
    }
}
