package c2cw.bymusic.feature.settings.presentation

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
import c2cw.bymusic.R
import c2cw.bymusic.core.presentation.preferences.rememberBrandSplashStyle
import c2cw.bymusic.feature.splash.BrandSplashStyle
import c2cw.bymusic.feature.splash.DiscGeometry
import c2cw.bymusic.feature.splash.presentation.accentResource
import c2cw.bymusic.feature.splash.presentation.darkResource
import c2cw.bymusic.feature.splash.presentation.drawBrandDisc
import c2cw.bymusic.feature.splash.presentation.drawSplashArtwork
import com.sosauce.chocola.feature.settings.presentation.components.SelectableTile
import com.sosauce.chocola.feature.settings.presentation.components.SettingsPicker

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
