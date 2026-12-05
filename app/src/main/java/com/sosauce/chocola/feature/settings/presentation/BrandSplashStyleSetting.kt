package com.sosauce.chocola.feature.settings.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.presentation.preferences.rememberBrandSplashStyle
import com.sosauce.chocola.feature.splash.BrandSplashStyle
import com.sosauce.chocola.feature.splash.DiscGeometry
import com.sosauce.chocola.feature.splash.presentation.accentResource
import com.sosauce.chocola.feature.splash.presentation.darkResource
import com.sosauce.chocola.feature.splash.presentation.drawBrandDisc
import com.sosauce.chocola.feature.splash.presentation.drawSplashArtwork
import com.sosauce.nekobites.components.settings.SelectableTile
import com.sosauce.nekobites.components.settings.SettingsPicker

@Composable
internal fun BrandSplashStyleSetting() {
    var key by rememberBrandSplashStyle()
    val selectedStyle = BrandSplashStyle.fromKey(key)
    SettingsPicker(title = stringResource(R.string.splash_animation_style)) {
        items(BrandSplashStyle.entries, key = { it.key }) { style ->
            val label = when (style) {
                BrandSplashStyle.Classic -> R.string.splash_style_classic
                BrandSplashStyle.Royal -> R.string.splash_style_royal
                BrandSplashStyle.Refined -> R.string.splash_style_refined
                BrandSplashStyle.Obsidian -> R.string.splash_style_obsidian
            }
            val accent = colorResource(style.accentResource())
            val dark = colorResource(style.darkResource())
            SelectableTile(
                selected = selectedStyle == style,
                onClick = { key = style.key },
                label = stringResource(label),
            ) {
                Canvas(Modifier.size(28.dp)) {
                    val radius = size.minDimension * 0.39f
                    if (style == BrandSplashStyle.Classic) {
                        drawBrandDisc(center, radius, 1f)
                    } else {
                        drawSplashArtwork(style, DiscGeometry(center.x, center.y, radius), 1f, accent, dark)
                    }
                }
            }
        }
    }
}
