package c2cw.bymusic.feature.splash

/** Minimum time for the app-owned transition, excluding Android's launch frame. */
internal enum class BrandSplashPace(val key: String, private val presetMs: Int) {
    Off("off", 0),
    Fast("fast", 1000),
    Standard("standard", 1600),
    Slow("slow", 2400),
    Custom("custom", 0);

    fun timing(customMs: Int): BrandSplashTiming? = when (this) {
        Off -> null
        Custom -> BrandSplashTiming(customMs.coerceIn(MIN_MS, MAX_MS))
        else -> BrandSplashTiming(presetMs)
    }

    companion object {
        const val MIN_MS = 900
        const val MAX_MS = 3000
        const val STEP_MS = 100
        const val DEFAULT_MS = 1600

        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: Standard
    }
}

internal data class BrandSplashTiming(val totalMs: Int) {
    val revealMs = (totalMs * 0.34f).toInt().coerceIn(290, 800)
    val wordmarkMs = (totalMs * 0.11f).toInt().coerceIn(100, 240)
    val exitMs = (totalMs * 0.19f).toInt().coerceIn(200, 360)
    val holdMs = totalMs - revealMs - wordmarkMs - exitMs
}

internal data class BrandSplashLaunchSettings(
    val style: BrandSplashStyle,
    val pace: BrandSplashPace,
    val customMs: Int,
    val destination: String,
)
