package c2cw.bymusic.core.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicSearchTextTest {
    @Test fun compactQueryMatchesSpacedSongName() {
        assertEquals("4Days(Explicit)", "4 Days (Explicit)".compactMusicSearchText())
        assertEquals("4Days", "4\u00a0\tDays".compactMusicSearchText())
        assertEquals("4Days", "4Days".compactMusicSearchText())
    }

    @Test fun pluginRetryAddsOnlyLetterNumberBoundaries() {
        assertEquals("4 Days", "4Days".musicSearchSpacingAlternative())
        assertEquals("Track 4 Days", "Track4Days".musicSearchSpacingAlternative())
        assertNull("4 Days".musicSearchSpacingAlternative())
        assertNull("同一首歌".musicSearchSpacingAlternative())
    }
}
