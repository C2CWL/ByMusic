package c2cw.bymusic.core.domain.online

/**
 * Persisted user choice for online playback quality. "auto" keeps the existing
 * highest-to-lowest fallback; a concrete tier tries that tier first and then falls back.
 */
enum class OnlineQualityPreference(val key: String, val tier: QualityTier?) {
    AUTO("auto", null),
    LOW("low", QualityTier.LOSSY_LOW),
    STANDARD_128("standard_128", QualityTier.LOSSY_128),
    STANDARD_192("standard_192", QualityTier.LOSSY_192),
    HIGH_320("high_320", QualityTier.LOSSY_320),
    LOSSLESS("lossless", QualityTier.LOSSLESS),
    HI_RES("hi_res", QualityTier.HIRES),
    SPATIAL("spatial", QualityTier.SPATIAL);

    fun qualityRequest(): QualityRequest = tier?.let(::preferredTier) ?: QualityRequest.autoFromTop()

    private fun preferredTier(tier: QualityTier): QualityRequest =
        QualityRequest.preferred(tier, allowDowngrade = tier != QualityTier.SPATIAL)

    companion object {
        fun fromKey(key: String?): OnlineQualityPreference =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: AUTO

        /** UI list: spatial audio depends on device decoders, so it is not offered by default. */
        val visibleEntries: List<OnlineQualityPreference> = entries.filter { it != SPATIAL }
    }
}
