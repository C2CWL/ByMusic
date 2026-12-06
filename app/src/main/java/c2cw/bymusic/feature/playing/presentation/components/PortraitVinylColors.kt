package c2cw.bymusic.feature.playing.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.lerp

internal val portraitLabelColor = Color(0xFF1D2025)
internal val portraitLabelIcon = Color(0xFFE4E4E4)
private val portraitSurface = Color(0xFF151515)
private val neutralVinylAccent = Color(0xFF89919E)
internal val LocalPortraitVinylAccent = compositionLocalOf { neutralVinylAccent }

private val portraitScheme =
    darkColorScheme(
        primary = portraitLabelIcon,
        onPrimary = portraitSurface,
        primaryContainer = Color(0xFF474747),
        onPrimaryContainer = Color(0xFFEDEDED),
        inversePrimary = Color(0xFF535353),
        tertiary = Color(0xFFCBCBCB),
        onTertiary = Color(0xFF262626),
        tertiaryContainer = Color(0xFF333333),
        onTertiaryContainer = Color(0xFFE8E8E8),
        surfaceTint = portraitSurface,
        background = portraitSurface,
        onBackground = Color(0xFFEDEDED),
        surface = portraitSurface,
        onSurface = Color(0xFFEDEDED),
        surfaceVariant = Color(0xFF343434),
        onSurfaceVariant = Color(0xFFB6B6B6),
        surfaceContainerLowest = Color(0xFF101010),
        surfaceContainerLow = Color(0xFF1B1B1B),
        surfaceContainer = Color(0xFF202020),
        surfaceContainerHigh = Color(0xFF282828),
        surfaceContainerHighest = Color(0xFF303030),
        surfaceBright = Color(0xFF353535),
        surfaceDim = portraitSurface,
        outline = Color(0xFF858585),
        outlineVariant = Color(0xFF404040),
        inverseSurface = Color(0xFFE5E5E5),
        inverseOnSurface = Color(0xFF292929),
        secondary = Color(0xFFC6C6C6),
        onSecondary = Color(0xFF282828),
        secondaryContainer = Color(0xFF373737),
        onSecondaryContainer = Color(0xFFE5E5E5),
    )

/** Keep the cover hue, but bound how dark, bright, or saturated its light can be. */
internal fun portraitVinylAccent(seed: Color?): Color {
    if (seed == null) return neutralVinylAccent
    val max = maxOf(seed.red, seed.green, seed.blue)
    val min = minOf(seed.red, seed.green, seed.blue)
    val chroma = max - min
    if (chroma < .02f) return neutralVinylAccent
    // Preserve channel order (the hue). Ease in chroma for nearly gray covers
    // rather than amplifying compression noise into a strong color.
    val strength = ((chroma - .02f) / .20f).coerceIn(0f, 1f)

    fun channel(value: Float) = .15f + (value - min) / chroma * .61f
    val light = Color(channel(seed.red), channel(seed.green), channel(seed.blue))
    return lerp(neutralVinylAccent, light, strength)
}

internal fun portraitVinylTint(seed: Color?): Color {
    val color = seed?.convert(ColorSpaces.Srgb) ?: return Color(0xFF243755)
    val high = maxOf(color.red, color.green, color.blue)
    val low = minOf(color.red, color.green, color.blue)
    val chroma = high - low
    if (chroma < .06f) return Color(0xFF293546)

    val sector = when (high) {
        color.red -> (color.green - color.blue) / chroma
        color.green -> 2f + (color.blue - color.red) / chroma
        else -> 4f + (color.red - color.green) / chroma
    }
    val hue = (sector * 60f + 360f) % 360f
    // Cyan cover highlights should read as deep blue on the pressed material,
    // not as a luminous turquoise lamp. The tint still follows warm artwork.
    val pressingHue = if (hue in 165f..225f) lerpHue(hue, 222f, .62f) else hue
    return Color.hsv(pressingHue, (chroma / high).coerceIn(.58f, .86f), .58f)
}

private fun lerpHue(from: Float, to: Float, amount: Float): Float = from + (to - from) * amount

internal fun portraitPlayButtonColor(accent: Color): Color = lerp(accent, Color.White, .25f)

internal fun portraitVinylFooterColor(accent: Color): Color = lerp(portraitSurface, accent, .15f)

internal fun portraitVinylMetalColor(accent: Color): Color = lerp(accent, turntableSteelLight, .36f)

@Composable
internal fun rememberPortraitVinylAccent(seed: Color?): State<Color> =
    animateColorAsState(
        targetValue = remember(seed) { portraitVinylAccent(seed) },
        animationSpec = tween(TURNTABLE_COLOR_CHANGE_MS),
        label = "Vinyl reflected color",
    )

@Composable
@Suppress("ktlint:standard:function-naming")
internal fun PortraitVinylColors(
    accent: Color,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = portraitScheme) {
        CompositionLocalProvider(
            LocalPortraitVinylAccent provides accent,
            LocalContentColor provides portraitScheme.onSurface,
            content = content,
        )
    }
}

@Composable
internal fun Modifier.portraitVinylBackdrop(accent: Color): Modifier =
    background(
        remember(accent) {
            Brush.verticalGradient(
                0f to portraitSurface,
                .78f to portraitSurface,
                1f to portraitVinylFooterColor(accent),
            )
        },
    )
