package c2cw.bymusic.core.designsystem.theme

import kotlin.random.Random

// Seed colors, not surface/text colors: MaterialKolor derives the contrast-safe tones.
private val launchAccentSeeds = intArrayOf(
    0xFF3B6FE0.toInt(),
    0xFF00897B.toInt(),
    0xFF43A047.toInt(),
    0xFF7E57C2.toInt(),
    0xFFD81B60.toInt(),
    0xFF1E88E5.toInt(),
    0xFF5C6BC0.toInt(),
    0xFF00ACC1.toInt(),
    0xFFEC407A.toInt(),
    0xFF607D8B.toInt(),
)

/** Choose from all seeds except the previous one. Store the color, not the palette index. */
internal fun pickRandomLaunchAccent(previous: Int?, random: Random = Random.Default): Int {
    val previousIndex = if (previous == null) -1 else launchAccentSeeds.indexOf(previous)
    if (previousIndex < 0) return launchAccentSeeds[random.nextInt(launchAccentSeeds.size)]
    val next = random.nextInt(launchAccentSeeds.lastIndex)
    return launchAccentSeeds[if (next >= previousIndex) next + 1 else next]
}
