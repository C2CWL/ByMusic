@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

/*
 * Copyright 2021 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

// The drawer layout and accessibility behavior are adapted from AndroidX NavigationDrawer.kt.
package com.sosauce.chocola.feature.library.presentation.main.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerDefaults
import androidx.compose.material3.Scrim
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.sosauce.chocola.R

@Composable
internal fun SwipeModalDrawer(
    drawerState: SwipeDrawerState,
    paneName: String,
    onDismiss: () -> Unit,
    drawerContent: @Composable () -> Unit,
    gesturesEnabled: Boolean = true,
    pushContent: Boolean = false,
    pinnedFooterHeightPx: Int = 0,
    content: @Composable (Modifier) -> Unit,
) {
    val appDensity = LocalDensity.current
    val anchorDensity = remember(appDensity.density) { drawerAnchorDensity(appDensity) }
    val velocityThreshold = rememberUpdatedState(with(anchorDensity) { 125.dp.toPx() })
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(drawerState.isOpen, drawerState.isVisible) {
        if (drawerState.isOpen && drawerState.isVisible) focusRequester.requestFocus()
    }

    BackHandler(enabled = drawerState.backEnabled, onBack = onDismiss)

    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val visible = drawerState.isVisible
    val dismissLabel = stringResource(R.string.close)
    val offsetContent = if (pushContent) {
        // offset is relative to layout direction and read during placement, not composition.
        Modifier.offset { IntOffset(drawerState.pushOffsetPx, 0) }
    } else Modifier
    val overlayBottomPadding = with(appDensity) {
        (if (pushContent) pinnedFooterHeightPx else 0).toDp()
    }
    CompositionLocalProvider(LocalDensity provides anchorDensity) {
        // Keep touch slop during animation so a tap can still reach the scrim and buttons.
        val dragModifier = Modifier.draggable(
            state = drawerState.draggableState,
            orientation = Orientation.Horizontal,
            reverseDirection = isRtl,
            enabled = gesturesEnabled,
            startDragImmediately = false,
            onDragStopped = { velocity -> drawerState.settle(velocity, velocityThreshold.value) },
        )
        Box(Modifier.fillMaxSize().clipToBounds().then(dragModifier)) {
            Box {
                CompositionLocalProvider(LocalDensity provides appDensity) {
                    content(offsetContent)
                }
            }
            Box(Modifier.fillMaxSize().padding(bottom = overlayBottomPadding)) {
                Scrim(
                    contentDescription = dismissLabel,
                    onClick = if (visible) onDismiss else null,
                    alpha = { drawerState.progress },
                    // Push mode still dismisses on tapping the exposed page, but does not dim it.
                    color = if (pushContent) Color.Transparent else DrawerDefaults.scrimColor,
                )
                Layout(
                    content = {
                        CompositionLocalProvider(LocalDensity provides appDensity, content = drawerContent)
                    },
                    modifier = Modifier
                        .offset {
                            IntOffset(drawerState.sheetOffsetPx, 0)
                        }
                        .semantics {
                            if (visible) {
                                paneTitle = paneName
                                dismiss {
                                    onDismiss()
                                    true
                                }
                            }
                        }
                        .onKeyEvent {
                            if (drawerState.backEnabled && it.type == KeyEventType.KeyUp && it.key == Key.Escape) {
                                onDismiss()
                                true
                            } else {
                                false
                            }
                        }
                        .focusRequester(focusRequester),
                ) { measurables, constraints ->
                    val drawerWidth = if (pushContent) {
                        pushDrawerWidthPx(constraints.maxWidth, 160.dp.roundToPx(), 280.dp.roundToPx())
                    } else null
                    val sheetConstraints = constraints.copy(
                        minWidth = drawerWidth ?: 0,
                        maxWidth = drawerWidth ?: constraints.maxWidth,
                        minHeight = 0,
                    )
                    val sheets = measurables.map { it.measure(sheetConstraints) }
                    val width = sheets.maxOfOrNull { it.width } ?: 0
                    val height = sheets.maxOfOrNull { it.height } ?: 0
                    layout(width, height) {
                        drawerState.updateWidth(width)
                        if (drawerState.isVisible) sheets.forEach { it.placeRelative(0, 0) }
                    }
                }
            }
        }
    }
}
