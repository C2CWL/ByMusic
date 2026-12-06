package c2cw.bymusic.core.data.lyrics

import c2cw.bymusic.core.domain.model.Lyrics

/** Recovers a heavily repeated Latin-original/Han-translation source format, not any mixed line. */
internal object LyricsBilingualSeparator {
    private val han = Regex("""\p{IsHan}""")
    private val latinWord = Regex("""\p{IsLatin}{2,}""")

    fun separate(lines: List<Lyrics>, allowInference: Boolean = true): List<Lyrics> {
        val candidates = if (allowInference) {
            lines.asSequence()
                .filter { it.translation.isNullOrBlank() && it.lineLyrics.isNotBlank() && !it.isAccompaniment && !it.isTranslationOnly }
                .toList()
        } else emptyList()
        val inferred = candidates.mapNotNull { line ->
            infer(line.lineLyrics)?.let { (head, tail) -> line to (head to tail) }
        }
        val confident = inferred.size >= 4 &&
            inferred.size.toLong() * 5 >= candidates.size.toLong() * 4 &&
            inferred.map { it.second.first }.distinct().size >= 4
        val inferredByLine = if (confident) inferred.toMap() else emptyMap()

        return lines.map { line ->
            val explicit = line.translation?.trim()?.takeIf(String::isNotEmpty)
            if (explicit != null) {
                val raw = line.lineLyrics.trimEnd()
                val head = raw.removeSuffix(explicit).trimEnd()
                // Only remove a verbatim, script-separated suffix. A genuinely bilingual
                // original with a different explicit translation remains untouched.
                if (head != raw && han.containsMatchIn(explicit) &&
                    !han.containsMatchIn(head) && latinWord.findAll(head).take(2).count() == 2
                ) {
                    line.originalOnly(head, explicit)
                } else line
            } else {
                inferredByLine[line]?.let { (head, tail) -> line.originalOnly(head, tail) } ?: line
            }
        }
    }

    private fun infer(raw: String): Pair<String, String>? {
        if ('\n' in raw || '\r' in raw) return null
        val split = han.find(raw)?.range?.first ?: return null
        if (split == 0) return null
        val head = raw.substring(0, split).trimEnd()
        val tail = raw.substring(split).trim()
        // A lone English word in a Chinese line, repeated choruses alone, and a
        // second language switch later in the line are not reliable boundaries.
        if (latinWord.findAll(head).take(3).count() < 3 ||
            han.findAll(tail).take(4).count() < 4 ||
            tail.any { it.isLetter() && Character.UnicodeScript.of(it.code) != Character.UnicodeScript.HAN }
        ) return null
        return head to tail
    }

    private fun Lyrics.originalOnly(head: String, tail: String): Lyrics {
        // Keep trustworthy word timing only when the timed text is an exact match
        // for the parser's line. Never attach timestamps to different characters.
        val originalWords = when {
            words.isEmpty() -> words
            words.joinToString("") { it.text } == head -> words
            words.joinToString("") { it.text } != lineLyrics -> return this
            else -> {
                var remaining = head.length
                words.asSequence().takeWhile { remaining > 0 }.map { word ->
                    val count = minOf(remaining, word.text.length)
                    remaining -= count
                    if (count == word.text.length) word else word.copy(text = word.text.take(count), phonetic = null)
                }.toList()
            }
        }
        return copy(lineLyrics = head, translation = tail, words = originalWords)
    }
}
