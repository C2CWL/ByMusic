package c2cw.bymusic.core.domain.library

import android.icu.text.AlphabeticIndex
import c2cw.bymusic.core.domain.model.CuteTrack
import java.util.Locale

private val chineseIndex by lazy {
    AlphabeticIndex<Any>(Locale.SIMPLIFIED_CHINESE).addLabels(Locale.ENGLISH).buildImmutableIndex()
}

internal fun songInitial(title: String): Char {
    val first = title.firstOrNull { !it.isWhitespace() } ?: return '#'
    if (first.isDigit()) return '0'
    if (first.uppercaseChar() in 'A'..'Z') return first.uppercaseChar()
    if (!first.isLetter()) return '#'
    val index = chineseIndex
    val label = index.getBucket(index.getBucketIndex(first.toString()))?.label
    return label?.singleOrNull()?.takeIf { it in 'A'..'Z' } ?: '#'
}

// Keep the scanner's order inside each section and put SAF tracks in the same index.
internal fun List<CuteTrack>.groupBySongInitial(ascending: Boolean): List<CuteTrack> {
    val groups = groupBy { songInitial(it.title) }
    val order = "0ABCDEFGHIJKLMNOPQRSTUVWXYZ#"
    return (if (ascending) order else order.reversed()).flatMap { groups[it].orEmpty() }
}
