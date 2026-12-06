@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.core.designsystem.theme

import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor as COUILocalContentColor
import io.github.suqi8.coui.kmp.theme.lightColorScheme
import io.github.suqi8.coui.kmp.theme.darkColorScheme
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicMaterialThemeState
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.CuteTheme
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.core.presentation.preferences.rememberPaletteStyle
import c2cw.bymusic.core.presentation.preferences.rememberRandomLaunchAccent
import c2cw.bymusic.core.presentation.preferences.rememberUseArtTheme
import c2cw.bymusic.core.presentation.preferences.rememberUseSystemFont
import c2cw.bymusic.core.presentation.util.toPaletteStyle

@Composable
fun ChocolaTheme(
    artImageBitmap: ImageBitmap? = null,
    content: @Composable () -> Unit,
) {

    val activity = LocalActivity.current
    val window = activity?.window
    var theme by rememberAppTheme()
    var oledBlack by rememberOledBlack()
    val useArtTheme by rememberUseArtTheme()
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val useSystemFont by rememberUseSystemFont()
    val paletteStyle by rememberPaletteStyle()
    val isDark = isEffectiveDark(theme, isSystemInDarkTheme)
    val applyOled = shouldApplyOledBlack(theme, oledBlack, isSystemInDarkTheme)
    val seedColor = rememberRandomLaunchAccent() ?: rememberSeedColor(
        isDark = isDark,
        useMaterialArt = useArtTheme,
        imageBitmap = artImageBitmap
    )

    val state = rememberDynamicMaterialThemeState(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = applyOled,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
        style = paletteStyle.toPaletteStyle()
    )

    LaunchedEffect(theme) {
        if (theme == CuteTheme.AMOLED) {
            oledBlack = true
            theme = CuteTheme.DARK
        }
    }

    LaunchedEffect(isDark, applyOled, window) {
        if (window == null) return@LaunchedEffect

        SystemUiController.setSystemBarsColors(
            window = window,
            isLight = !isDark
        )
        window.decorView.setBackgroundColor(
            if (applyOled) android.graphics.Color.BLACK else android.graphics.Color.TRANSPARENT
        )
    }
    DynamicMaterialExpressiveTheme(
        state = state,
        motionScheme = MotionScheme.expressive(),
        typography = if (useSystemFont) MaterialTheme.typography else GoogleSansFlexTypography
    ) {
        OledPageBackgroundTheme(enabled = applyOled) {
            val material = MaterialTheme.colorScheme
            val colors = androidx.compose.runtime.remember(isDark, material) {
                (if (isDark) darkColorScheme() else lightColorScheme()).copy(
                    primary = material.primary, onPrimary = material.onPrimary,
                    // Miuix surface/onSurface/background/onBackground map to COUI
                    // backgroundWithCard/labelPrimary/backgroundElevated/labelPrimary.
                    backgroundWithCard = material.background,
                    labelPrimary = material.onSurface,
                    backgroundElevated = material.surfaceContainerLow,
                )
            }
            COUITheme(colors = colors) {
                // M3 1.5 and this COUI theme overload do not provide LocalContentColor;
                // without it, Text/Icon default to black on OLED surfaces.
                CompositionLocalProvider(
                    LocalContentColor provides colors.labelPrimary,
                    COUILocalContentColor provides colors.labelPrimary
                ) {
                    content()
                }
            }
        }
    }
}

val googleSansFlexFontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            resId = R.font.google_sans_flex,
            weight = weight,
            variationSettings = FontVariation.Settings(
                FontVariation.Setting("ROND", 35f),
                FontVariation.weight(weight.weight),
                FontVariation.width(100f)
            )
        )
    }
)

fun sansFlexCustomWidth(width: Float): FontFamily {
    return FontFamily(
        Font(
            resId = R.font.google_sans_flex,
            variationSettings = FontVariation.Settings(
                FontVariation.Setting("ROND", 100f),
                FontVariation.weight(750),
                FontVariation.width(width)
            )
        )
    )
}

val GoogleSansFlexTypography = Typography().run {
    copy(
        displayLarge = displayLarge.copy(
            fontFamily = googleSansFlexFontFamily,
        ),
        displayMedium = displayMedium.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        displaySmall = displaySmall.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineLarge = headlineLarge.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineMedium = headlineMedium.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineSmall = headlineSmall.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleLarge = titleLarge.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleMedium = titleMedium.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleSmall = titleSmall.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodyLarge = bodyLarge.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodyMedium = bodyMedium.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodySmall = bodySmall.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelLarge = labelLarge.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelMedium = labelMedium.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelSmall = labelSmall.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        displayLargeEmphasized = displayLargeEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        displayMediumEmphasized = displayMediumEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        displaySmallEmphasized = displaySmallEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineLargeEmphasized = headlineLargeEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineMediumEmphasized = headlineMediumEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        headlineSmallEmphasized = headlineSmallEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleLargeEmphasized = titleLargeEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleMediumEmphasized = titleMediumEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        titleSmallEmphasized = titleSmallEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodyLargeEmphasized = bodyLargeEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodyMediumEmphasized = bodyMediumEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        bodySmallEmphasized = bodySmallEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelLargeEmphasized = labelLargeEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelMediumEmphasized = labelMediumEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        ),
        labelSmallEmphasized = labelSmallEmphasized.copy(
            fontFamily = googleSansFlexFontFamily
        )
    )
}

