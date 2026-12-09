@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.core.designsystem.theme

import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.TextStyles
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontVariation
import com.materialkolor.DynamicMaterialExpressiveTheme
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicMaterialThemeState
import c2cw.bymusic.R
import c2cw.bymusic.core.data.fonts.ImportedFonts
import c2cw.bymusic.core.designsystem.CuteTheme
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.core.presentation.preferences.rememberPaletteStyle
import c2cw.bymusic.core.presentation.preferences.rememberRandomLaunchAccent
import c2cw.bymusic.core.presentation.preferences.rememberUseArtTheme
import c2cw.bymusic.core.presentation.preferences.rememberUseSystemFont
import c2cw.bymusic.core.presentation.util.toPaletteStyle

internal val LocalEffectiveDarkTheme = staticCompositionLocalOf { false }
internal val LocalOledPageTheme = staticCompositionLocalOf { false }

internal val LocalImportedAppFont = staticCompositionLocalOf<FontFamily?> { null }
internal val LocalLyricsFont = staticCompositionLocalOf { googleSansFlexFontFamily }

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
    val appContext = LocalContext.current.applicationContext
    val importedFonts by ImportedFonts.selection.collectAsStateWithLifecycle()
    LaunchedEffect(appContext) { ImportedFonts.load(appContext) }
    val importedApp = importedFonts.app
    val lyricFont = importedFonts.lyrics ?: googleSansFlexFontFamily
    val materialBase = if (useSystemFont) MaterialTheme.typography else GoogleSansFlexTypography
    val couiBase = COUITheme.textStyles
    val typography = remember(materialBase, importedApp) {
        if (importedApp == null) materialBase else materialBase.withFamily(importedApp)
    }
    val couiTypography = remember(couiBase, importedApp) {
        if (importedApp == null) couiBase else couiBase.withFamily(importedApp)
    }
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
        typography = typography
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
            COUITheme(colors = colors, textStyles = couiTypography) {
                // M3 1.5 and this COUI theme overload do not provide LocalContentColor;
                // without it, Text/Icon default to black on OLED surfaces.
                CompositionLocalProvider(
                    LocalContentColor provides colors.labelPrimary,
                    COUILocalContentColor provides colors.labelPrimary,
                    LocalEffectiveDarkTheme provides isDark,
                    LocalOledPageTheme provides applyOled,
                    LocalImportedAppFont provides importedApp,
                    LocalLyricsFont provides lyricFont,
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

val GoogleSansFlexTypography = Typography().withFamily(googleSansFlexFontFamily)

private fun Typography.withFamily(family: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = family),
    displayMedium = displayMedium.copy(fontFamily = family),
    displaySmall = displaySmall.copy(fontFamily = family),
    displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = family),
    displayMediumEmphasized = displayMediumEmphasized.copy(fontFamily = family),
    displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = family),
    headlineLarge = headlineLarge.copy(fontFamily = family),
    headlineMedium = headlineMedium.copy(fontFamily = family),
    headlineSmall = headlineSmall.copy(fontFamily = family),
    headlineLargeEmphasized = headlineLargeEmphasized.copy(fontFamily = family),
    headlineMediumEmphasized = headlineMediumEmphasized.copy(fontFamily = family),
    headlineSmallEmphasized = headlineSmallEmphasized.copy(fontFamily = family),
    titleLarge = titleLarge.copy(fontFamily = family),
    titleMedium = titleMedium.copy(fontFamily = family),
    titleSmall = titleSmall.copy(fontFamily = family),
    titleLargeEmphasized = titleLargeEmphasized.copy(fontFamily = family),
    titleMediumEmphasized = titleMediumEmphasized.copy(fontFamily = family),
    titleSmallEmphasized = titleSmallEmphasized.copy(fontFamily = family),
    bodyLarge = bodyLarge.copy(fontFamily = family),
    bodyMedium = bodyMedium.copy(fontFamily = family),
    bodySmall = bodySmall.copy(fontFamily = family),
    bodyLargeEmphasized = bodyLargeEmphasized.copy(fontFamily = family),
    bodyMediumEmphasized = bodyMediumEmphasized.copy(fontFamily = family),
    bodySmallEmphasized = bodySmallEmphasized.copy(fontFamily = family),
    labelLarge = labelLarge.copy(fontFamily = family),
    labelMedium = labelMedium.copy(fontFamily = family),
    labelSmall = labelSmall.copy(fontFamily = family),
    labelLargeEmphasized = labelLargeEmphasized.copy(fontFamily = family),
    labelMediumEmphasized = labelMediumEmphasized.copy(fontFamily = family),
    labelSmallEmphasized = labelSmallEmphasized.copy(fontFamily = family),
)

private fun TextStyles.withFamily(family: FontFamily): TextStyles = copy(
    displayL = displayL.copy(fontFamily = family),
    display = display.copy(fontFamily = family),
    displayM = displayM.copy(fontFamily = family),
    displayS = displayS.copy(fontFamily = family),
    displayXS = displayXS.copy(fontFamily = family),
    headlineL = headlineL.copy(fontFamily = family),
    headlineM = headlineM.copy(fontFamily = family),
    headlineS = headlineS.copy(fontFamily = family),
    headlineXS = headlineXS.copy(fontFamily = family),
    bodyXL = bodyXL.copy(fontFamily = family),
    bodyL = bodyL.copy(fontFamily = family),
    bodyM = bodyM.copy(fontFamily = family),
    bodyS = bodyS.copy(fontFamily = family),
    bodyXS = bodyXS.copy(fontFamily = family),
    buttonL = buttonL.copy(fontFamily = family),
    buttonM = buttonM.copy(fontFamily = family),
    buttonS = buttonS.copy(fontFamily = family),
    description = description.copy(fontFamily = family),
    caption = caption.copy(fontFamily = family),
    tag = tag.copy(fontFamily = family),
)
