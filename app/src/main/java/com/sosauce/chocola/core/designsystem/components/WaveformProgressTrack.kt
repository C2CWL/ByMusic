@file:OptIn(ExperimentalMaterial3Api::class)

package com.sosauce.chocola.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Visual track only: the surrounding Material Slider retains touch, keyboard and a11y seeking. */
@Composable
internal fun WaveformProgressTrack(bars: FloatArray, state: SliderState) {
    val colors = MaterialTheme.colorScheme
    val played = colors.primary
    val remaining = colors.onSurfaceVariant.copy(alpha = 0.38f)
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        if (bars.isEmpty() || size.width <= 0f) return@Canvas
        val range = state.trackRange
        val fraction = ((state.value - range.start) / (range.endInclusive - range.start))
            .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val stride = size.width / bars.size
        val stroke = minOf(2.dp.toPx(), stride * 0.62f)
        val rtl = layoutDirection == LayoutDirection.Rtl
        bars.forEachIndexed { index, amplitude ->
            val progress = (index + 0.5f) / bars.size
            val x = size.width * if (rtl) 1f - progress else progress
            val halfHeight = (1.dp.toPx() + amplitude * (size.height * 0.5f - 1.5.dp.toPx()))
                .coerceAtLeast(0f)
            drawLine(
                color = if (progress <= fraction) played else remaining,
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}
