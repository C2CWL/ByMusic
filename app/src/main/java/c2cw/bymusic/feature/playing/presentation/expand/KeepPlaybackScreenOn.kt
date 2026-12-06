package c2cw.bymusic.feature.playing.presentation.expand

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import c2cw.bymusic.core.presentation.preferences.rememberKeepPlaybackScreenOn

/** Only a foreground, fully open player requests screen-on. Does not change the system timeout. */
@Composable
internal fun KeepPlaybackScreenOn(isFullPlayer: Boolean) {
    val enabled by rememberKeepPlaybackScreenOn()
    if (!enabled || !isFullPlayer) return

    val view = LocalView.current
    LifecycleResumeEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onPauseOrDispose { view.keepScreenOn = previous }
    }
}
