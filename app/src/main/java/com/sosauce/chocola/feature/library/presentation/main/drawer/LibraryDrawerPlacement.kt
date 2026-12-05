package com.sosauce.chocola.feature.library.presentation.main.drawer

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import com.sosauce.nekobites.components.LoadingBox

/** Offset the page above the footer; measure the footer without moving it. */
internal data class LibraryDrawerPlacement(
    val pushed: Modifier = Modifier,
    val pinnedFooter: Modifier = Modifier,
)

/** Standalone destinations keep their existing layout and no drawer offset. */
internal val LocalLibraryDrawerPlacement = staticCompositionLocalOf { LibraryDrawerPlacement() }

@Composable
internal fun LibraryDrawerLoadingBox(isLoading: Boolean, content: @Composable () -> Unit) {
    val pushed = LocalLibraryDrawerPlacement.current.pushed
    if (pushed == Modifier) {
        LoadingBox(isLoading, content)
    } else {
        Box(pushed.fillMaxSize()) { LoadingBox(isLoading, content) }
    }
}
