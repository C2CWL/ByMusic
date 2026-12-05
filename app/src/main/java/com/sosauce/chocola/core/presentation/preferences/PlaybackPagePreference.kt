package com.sosauce.chocola.core.presentation.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.datastore.preferences.core.stringPreferencesKey
import com.sosauce.chocola.core.data.datastore.PreferencesKeys.USE_TURNTABLE
import com.sosauce.chocola.core.data.datastore.dataStore
import com.sosauce.chocola.core.designsystem.PlaybackPageStyle
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val PLAYBACK_PAGE_STYLE = stringPreferencesKey("playback_page_style")

@Composable
internal fun rememberPlaybackPageStyle(): Pair<PlaybackPageStyle, (PlaybackPageStyle) -> Unit> {
    val store = LocalContext.current.dataStore
    val scope = rememberCoroutineScope()
    val styles = remember(store) {
        store.data.map { PlaybackPageStyle.restore(it[PLAYBACK_PAGE_STYLE], it[USE_TURNTABLE]) }
    }
    val style by styles.collectAsStateWithLifecycle(PlaybackPageStyle.VINYL)
    val update: (PlaybackPageStyle) -> Unit = remember(store, scope) {
        { selected ->
            scope.launch {
                store.edit {
                    it[PLAYBACK_PAGE_STYLE] = selected.id
                    // Preserve the meaning of this setting for older backups/builds.
                    it[USE_TURNTABLE] = selected == PlaybackPageStyle.VINYL
                }
            }
            Unit
        }
    }
    return style to update
}
