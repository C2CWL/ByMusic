@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.data.fonts.FontSlot
import c2cw.bymusic.core.data.fonts.ImportedFonts
import c2cw.bymusic.core.designsystem.theme.LocalImportedAppFont
import c2cw.bymusic.core.designsystem.CutePaletteStyle
import c2cw.bymusic.core.designsystem.CuteTheme
import c2cw.bymusic.core.designsystem.theme.resolveAppearancePrefs
import c2cw.bymusic.core.designsystem.theme.selectThemeMode
import c2cw.bymusic.core.designsystem.theme.setOledBlackPreference
import c2cw.bymusic.core.designsystem.theme.anyDarkColorScheme
import c2cw.bymusic.core.designsystem.theme.anyLightColorScheme
import c2cw.bymusic.core.presentation.preferences.rememberAppTheme
import c2cw.bymusic.core.presentation.preferences.rememberOledBlack
import c2cw.bymusic.core.presentation.preferences.rememberPaletteStyle
import c2cw.bymusic.core.presentation.preferences.rememberShowShuffleButton
import c2cw.bymusic.core.presentation.preferences.rememberUseArtTheme
import c2cw.bymusic.core.presentation.preferences.rememberUseRandomAccent
import c2cw.bymusic.core.presentation.preferences.rememberUseSystemFont
import com.sosauce.chocola.feature.settings.presentation.components.PaletteTile
import com.sosauce.chocola.feature.settings.presentation.components.SelectableTile
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsGroup
import com.sosauce.chocola.feature.settings.presentation.components.SettingsPicker
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch
import kotlinx.coroutines.launch

/** Look & feel page content (appearance + now playing). Meant to be placed in a SettingsPage. */
@Composable
fun ColumnScope.SettingsLookAndFeel(
    onNavigateToNowPlayingButtons: () -> Unit
) {
    var theme by rememberAppTheme()
    var oledBlack by rememberOledBlack()
    val appearance = resolveAppearancePrefs(theme, oledBlack)
    var useSystemFont by rememberUseSystemFont()
    val customApp = LocalImportedAppFont.current != null
    val fontContext = LocalContext.current
    val fontScope = rememberCoroutineScope()
    val chooseBuiltInFont: (Boolean) -> Unit = { system ->
        fontScope.launch {
            if (ImportedFonts.reset(fontContext.applicationContext, FontSlot.App)) useSystemFont = system
            else Toast.makeText(fontContext, R.string.custom_font_read_error, Toast.LENGTH_SHORT).show()
        }
    }
    var showShuffleButton by rememberShowShuffleButton()
    var useMaterialArt by rememberUseArtTheme()
    var useRandomAccent by rememberUseRandomAccent()
    var paletteStyle by rememberPaletteStyle()
    val anyDark = anyDarkColorScheme()
    val anyLight = anyLightColorScheme()
    val isSystemDark = isSystemInDarkTheme()

    val themes = listOf(
        ThemeOption(
            value = CuteTheme.SYSTEM,
            label = R.string.system,
            icon = R.drawable.system_theme,
            background = if (isSystemDark) anyDark.surfaceContainerHighest else anyLight.surfaceContainerHighest,
            iconColor = if (isSystemDark) anyDark.onSurface else anyLight.onSurface
        ),
        ThemeOption(
            value = CuteTheme.DARK,
            label = R.string.dark_mode,
            icon = R.drawable.dark_mode,
            background = anyDark.surfaceContainerHighest,
            iconColor = anyDark.onSurface
        ),
        ThemeOption(
            value = CuteTheme.LIGHT,
            label = R.string.light_mode,
            icon = R.drawable.light_mode,
            background = anyLight.surfaceContainerHighest,
            iconColor = anyLight.onSurface
        )
    )

    val palettes = listOf(
        CutePaletteStyle.TONAL_SPOT,
        CutePaletteStyle.EXPRESSIVE,
        CutePaletteStyle.VIBRANT,
        CutePaletteStyle.FIDELITY,
        CutePaletteStyle.NEUTRAL,
        CutePaletteStyle.MONOCHROME,
        CutePaletteStyle.FRUIT_SALAD
    )

    SettingsGroup(title = stringResource(R.string.appearance)) {
        LauncherIconSetting()
        BrandSplashStyleSetting()
        BrandSplashPaceSetting()
        LibraryAppearanceSettings()
        SettingsPicker(title = stringResource(R.string.theme)) {
            items(themes) { option ->
                SelectableTile(
                    selected = appearance.themeMode == option.value,
                    onClick = {
                        val updated = selectThemeMode(theme, oledBlack, option.value)
                        oledBlack = updated.oledBlack
                        theme = updated.themeMode
                    },
                    label = stringResource(option.label),
                    containerColor = option.background
                ) {
                    Icon(
                        painter = painterResource(option.icon),
                        contentDescription = null,
                        tint = option.iconColor
                    )
                }
            }
        }
        SettingsPicker(title = stringResource(R.string.palette)) {
            items(palettes) { palette ->
                PaletteTile(
                    paletteStyle = palette,
                    selected = palette == paletteStyle,
                    onClick = { paletteStyle = palette }
                )
            }
        }
        SettingsSwitch(
            title = stringResource(R.string.amoled_mode),
            description = stringResource(R.string.amoled_mode_desc),
            checked = appearance.oledBlack,
            onCheckedChange = { enabled ->
                val updated = setOledBlackPreference(theme, enabled)
                oledBlack = updated.oledBlack
                theme = updated.themeMode
            }
        )
        SettingsPicker(title = stringResource(R.string.font)) {
            item {
                FontTile(
                    selected = !customApp && !useSystemFont,
                    onClick = { chooseBuiltInFont(false) },
                    icon = R.drawable.match_case,
                    label = R.string.default_text
                )
            }
            item {
                FontTile(
                    selected = !customApp && useSystemFont,
                    onClick = { chooseBuiltInFont(true) },
                    icon = R.drawable.system_font,
                    label = R.string.system
                )
            }
        }
        FontFileSettings(FontSlot.App) { useSystemFont = false }
        SettingsSwitch(
            title = stringResource(R.string.random_accent),
            description = stringResource(R.string.random_accent_description),
            checked = useRandomAccent,
            onCheckedChange = { useRandomAccent = it },
        )
        SettingsSwitch(
            title = stringResource(R.string.use_art),
            checked = useMaterialArt,
            enabled = !useRandomAccent,
            onCheckedChange = { useMaterialArt = it },
        )
        SettingsSwitch(
            title = stringResource(R.string.show_shuffle_btn),
            checked = showShuffleButton,
            onCheckedChange = { showShuffleButton = !showShuffleButton }
        )
    }

    SettingsGroup(title = stringResource(R.string.now_playing)) {
        SettingsClickable(
            title = stringResource(R.string.now_playing_buttons),
            description = stringResource(R.string.now_playing_buttons_desc),
            icon = R.drawable.unhide,
            onClick = onNavigateToNowPlayingButtons
        )
    }

    SettingsNowPlaying()
}

@Composable
private fun FontTile(
    selected: Boolean,
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    @StringRes label: Int
) {
    SelectableTile(
        selected = selected,
        onClick = onClick,
        label = stringResource(label)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(26.dp)
        )
    }
}

private data class ThemeOption(
    val value: String,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    val background: Color,
    val iconColor: Color
)
