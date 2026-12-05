package com.sosauce.chocola.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.sosauce.chocola.R

internal data class LauncherIcon(val alias: String, val label: String, @DrawableRes val image: Int)
internal val launcherIcons = listOf(
    LauncherIcon("Icon01MinimalDark", "01 · 深色", R.drawable.bymusic_01_minimal_dark),
    LauncherIcon("Icon01MinimalLight", "01 · 浅色", R.drawable.bymusic_01_minimal_light),
    LauncherIcon("Icon02GradientDark", "02 · 深色", R.drawable.bymusic_02_gradient_dark),
    LauncherIcon("Icon02GradientLight", "02 · 浅色", R.drawable.bymusic_02_gradient_light),
    LauncherIcon("Icon03GlassDark", "03 · 深色", R.drawable.bymusic_03_glass_dark),
    LauncherIcon("Icon03GlassLight", "03 · 浅色", R.drawable.bymusic_03_glass_light),
    LauncherIcon("Icon04GeometricDark", "04 · 深色", R.drawable.bymusic_04_geometric_dark),
    LauncherIcon("Icon04GeometricLight", "04 · 浅色", R.drawable.bymusic_04_geometric_light),
    LauncherIcon("Icon05WarmDark", "05 · 深色", R.drawable.bymusic_05_warm_dark),
    LauncherIcon("Icon05WarmLight", "05 · 浅色", R.drawable.bymusic_05_warm_light),
    LauncherIcon("Icon06WaveDark", "06 · 深色", R.drawable.bymusic_06_wave_dark),
    LauncherIcon("Icon06WaveLight", "06 · 浅色", R.drawable.bymusic_06_wave_light),
)

// The full-tile illustrations include a perimeter outside the intended tile face.
internal const val LAUNCHER_ART_FACE_FRACTION = 0.86f
internal const val LAUNCHER_ART_CORNER_FRACTION = 0.23f

private const val DEFAULT_LAUNCHER_ALIAS = "Icon04GeometricLight"

internal fun LauncherIcon.component(context: Context): ComponentName =
    ComponentName(context.packageName, "com.sosauce.chocola." + alias)

// Shared by the picker and About surfaces so an in-process icon switch is visible immediately.
private val selectedLauncherIcon = mutableStateOf<LauncherIcon?>(null)

internal fun onLauncherIconChanged(icon: LauncherIcon) {
    selectedLauncherIcon.value = icon
}

@Composable
internal fun displayedLauncherIcon(context: Context): LauncherIcon =
    selectedLauncherIcon.value ?: remember(context) { currentLauncherIcon(context) }

internal fun currentLauncherIcon(context: Context): LauncherIcon =
    launcherIcons.firstOrNull { icon ->
        when (context.packageManager.getComponentEnabledSetting(icon.component(context))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon.alias == DEFAULT_LAUNCHER_ALIAS
            else -> false
        }
    } ?: launcherIcons.first { it.alias == DEFAULT_LAUNCHER_ALIAS }
