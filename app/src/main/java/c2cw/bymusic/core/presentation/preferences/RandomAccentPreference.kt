package c2cw.bymusic.core.presentation.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import c2cw.bymusic.core.data.datastore.PreferencesKeys
import c2cw.bymusic.core.data.datastore.UserPreferences

@Composable
internal fun rememberUseRandomAccent() =
    rememberPreference(key = PreferencesKeys.USE_RANDOM_ACCENT, defaultValue = false)

@Composable
internal fun rememberRandomLaunchAccent(): Color? {
    val context = LocalContext.current.applicationContext
    val enabled by rememberUseRandomAccent()
    val seed by produceState<Int?>(null, context, enabled) {
        value = if (enabled) UserPreferences(context).randomAccentForLaunch() else null
    }
    return if (enabled) seed?.let { Color(it) } else null
}
