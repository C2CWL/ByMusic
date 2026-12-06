package c2cw.bymusic.core.data.lyrics

import c2cw.bymusic.core.domain.model.LyricWord
import c2cw.bymusic.core.domain.model.Lyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsBilingualSeparatorTest {
    private val source = listOf(
        "Let the wind carry me" to "任由清风带我远行",
        "I keep walking home" to "我仍朝回家的方向走",
        "We hear the morning" to "我们听见清晨的声音",
        "Light falls on the hill" to "阳光洒落在山坡上",
    )

    @Test fun consistentlyJoinedLinesSeparateWithoutChangingTiming() {
        val input = source.mapIndexed { index, (original, translation) ->
            Lyrics(index * 1000, original + translation, endTimestamp = index * 1000 + 800)
        }
        val result = LyricsBilingualSeparator.separate(input)
        assertEquals(source.map { it.first }, result.map { it.lineLyrics })
        assertEquals(source.map { it.second }, result.map { it.translation })
        assertEquals(input.map { it.timestamp }, result.map { it.timestamp })
        assertEquals(input.map { it.endTimestamp }, result.map { it.endTimestamp })
    }

    @Test fun oneMixedLineOrRepeatedChorusIsNotSufficientEvidence() {
        val only = Lyrics(lineLyrics = "I can speak 中文也能说 English")
        val repeated = Lyrics(lineLyrics = "I have four words再来一次")
        val input = listOf(only) + List(4) { repeated.copy(id = it) }
        assertEquals(input, LyricsBilingualSeparator.separate(input))
        assertNull(LyricsBilingualSeparator.separate(listOf(only)).single().translation)
    }

    @Test fun explicitMetadataCanRemoveMatchingSuffixAndKeepAlignedWordTimings() {
        val words = listOf(LyricWord("Let the ", 10, 20), LyricWord("wind", 20, 30), LyricWord("清风吹过", 30, 100))
        val input = Lyrics(10, "Let the wind清风吹过", endTimestamp = 100, words = words, translation = "清风吹过")
        val result = LyricsBilingualSeparator.separate(listOf(input), allowInference = false).single()
        assertEquals("Let the wind", result.lineLyrics)
        assertEquals("清风吹过", result.translation)
        assertEquals(words.take(2), result.words)
        assertEquals(input.endTimestamp, result.endTimestamp)
    }

    @Test fun matchingIsConservativeAroundUnalignedTimingsAndTrueBilingualOriginals() {
        val mixed = Lyrics(lineLyrics = "I say 你好 every time", translation = "我每次都打招呼")
        val wrongTiming = Lyrics(
            lineLyrics = "Let the wind清风吹过", words = listOf(LyricWord("unrelated", 10, 20)),
            translation = "清风吹过",
        )
        val input = listOf(mixed, wrongTiming)
        assertEquals(input, LyricsBilingualSeparator.separate(input))
    }

    @Test fun externalTranslationsDisableHeuristicInference() {
        val input = source.map { (head, tail) -> Lyrics(lineLyrics = head + tail) }
        assertEquals(input, LyricsBilingualSeparator.separate(input, allowInference = false))
    }
}
