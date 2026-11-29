package com.sosauce.chocola.feature.library.presentation.main.drawer

import androidx.compose.ui.unit.Density

/** Pixel density for drawer anchors and velocity, independent of the chat content's font scale. */
internal fun drawerAnchorDensity(density: Density): Density = Density(density.density, 1f)
