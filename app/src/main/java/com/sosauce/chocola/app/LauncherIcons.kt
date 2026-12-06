package com.sosauce.chocola.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import c2cw.bymusic.R

// Keep the manifest-default alias component stable so existing launcher slots survive updates.
private const val DEFAULT_LAUNCHER_ALIAS = "Icon04GeometricLight"
private const val LEGACY_GEOMETRIC_LIGHT_ALIAS = "Icon04GeometricLightLegacy"

internal data class LauncherIcon(val alias: String, val label: String?, @DrawableRes val image: Int)

@Composable
internal fun LauncherIcon.displayLabel(): String = label ?: stringResource(R.string.launcher_ice_blue_default)
internal val launcherIcons = listOf(
    LauncherIcon(DEFAULT_LAUNCHER_ALIAS, null, R.drawable.bymusic_ice_blue),
    LauncherIcon("Icon01MinimalDark", "01 · 深色", R.drawable.bymusic_01_minimal_dark),
    LauncherIcon("Icon01MinimalLight", "01 · 浅色", R.drawable.bymusic_01_minimal_light),
    LauncherIcon("Icon02GradientDark", "02 · 深色", R.drawable.bymusic_02_gradient_dark),
    LauncherIcon("Icon02GradientLight", "02 · 浅色", R.drawable.bymusic_02_gradient_light),
    LauncherIcon("Icon03GlassDark", "03 · 深色", R.drawable.bymusic_03_glass_dark),
    LauncherIcon("Icon03GlassLight", "03 · 浅色", R.drawable.bymusic_03_glass_light),
    LauncherIcon("Icon04GeometricDark", "04 · 深色", R.drawable.bymusic_04_geometric_dark),
    LauncherIcon(LEGACY_GEOMETRIC_LIGHT_ALIAS, "04 · 浅色", R.drawable.bymusic_04_geometric_light),
    LauncherIcon("Icon05WarmDark", "05 · 深色", R.drawable.bymusic_05_warm_dark),
    LauncherIcon("Icon05WarmLight", "05 · 浅色", R.drawable.bymusic_05_warm_light),
    LauncherIcon("Icon06WaveDark", "06 · 深色", R.drawable.bymusic_06_wave_dark),
    LauncherIcon("Icon06WaveLight", "06 · 浅色", R.drawable.bymusic_06_wave_light),
)

// The full-tile illustrations include a perimeter outside the intended tile face.
internal const val LAUNCHER_ART_FACE_FRACTION = 0.86f
internal const val LAUNCHER_ART_CORNER_FRACTION = 0.23f

internal fun LauncherIcon.component(context: Context): ComponentName =
    ComponentName(context.packageName, "com.sosauce.chocola." + alias)

// Shared by the picker and About surfaces so an in-process icon switch is visible immediately.
private val selectedLauncherIcon = mutableStateOf<LauncherIcon?>(null)

internal fun chooseLauncherIcon(context: Context, icon: LauncherIcon) {
    val states = launcherIcons.map {
        val state = when {
            it != icon -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            it.alias == DEFAULT_LAUNCHER_ALIAS -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            else -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        it.component(context) to state
    }
    context.packageManager.applyLauncherIconStates(states)
    selectedLauncherIcon.value = icon
}

internal fun migrateExplicitGeometricLightSelection(context: Context) {
    val pm = context.packageManager
    val default = launcherIcons.first { it.alias == DEFAULT_LAUNCHER_ALIAS }.component(context)
    // Previous versions wrote ENABLED when this old artwork was chosen explicitly.
    // A stock/default install holds DEFAULT, and keeps the same launcher component.
    if (pm.getComponentEnabledSetting(default) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) return
    val previous = launcherIcons.first { it.alias == LEGACY_GEOMETRIC_LIGHT_ALIAS }.component(context)
    pm.applyLauncherIconStates(listOf(
        previous to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
        default to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
    ))
}

private fun PackageManager.applyLauncherIconStates(states: List<Pair<ComponentName, Int>>) {
    if (Build.VERSION.SDK_INT >= 33) {
        setComponentEnabledSettings(states.map { (component, state) ->
            PackageManager.ComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        })
    } else {
        // Enable (or restore the manifest-default) first so the launcher never loses its entry.
        states.sortedBy { (_, state) -> if (state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) 1 else 0 }
            .forEach { (component, state) ->
                setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
            }
    }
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
