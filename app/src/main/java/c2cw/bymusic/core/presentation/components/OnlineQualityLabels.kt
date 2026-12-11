package c2cw.bymusic.core.presentation.components

import androidx.annotation.StringRes
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.domain.online.QualityTier

@StringRes
internal fun QualityTier?.qualityLabelRes(): Int = when (this) {
    null -> R.string.online_download_quality_auto
    QualityTier.LOSSY_LOW -> R.string.online_download_quality_low
    QualityTier.LOSSY_128 -> R.string.online_download_quality_128
    QualityTier.LOSSY_192 -> R.string.online_download_quality_192
    QualityTier.LOSSY_320 -> R.string.online_download_quality_320
    QualityTier.LOSSLESS -> R.string.quality_lossless
    QualityTier.HIRES -> R.string.quality_hi_res
    QualityTier.SPATIAL -> R.string.online_download_quality_spatial
}

@StringRes
internal fun OnlineQualityPreference.qualityLabelRes(): Int = tier.qualityLabelRes()
