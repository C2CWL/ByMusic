package com.sosauce.chocola.feature.splash

enum class BrandSplashStyle(val key: String) {
    Classic("classic"),
    Royal("royal"),
    Refined("refined"),
    Obsidian("obsidian");

    companion object {
        const val REVEAL_MS = 620

        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: Classic

        fun artworkAlpha(progress: Float) = ramp(progress, 0.08f, 0.78f)
        fun wordmarkAlpha(progress: Float) = ramp(progress, 0.38f, 0.93f)

        private fun ramp(progress: Float, start: Float, end: Float) =
            ((progress - start) / (end - start)).coerceIn(0f, 1f)
    }
}
