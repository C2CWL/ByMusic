package c2cw.bymusic.core.designsystem.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import c2cw.bymusic.R

/** A fixed seek step, not a track skip: the displayed number is the real interval. */
@Composable
internal fun SeekStepIcon(
    seconds: Int,
    forward: Boolean,
    tint: Color = LocalContentColor.current,
    iconSize: Dp = 24.dp,
) {
    val label = pluralStringResource(
        if (forward) R.plurals.seek_step_forward else R.plurals.seek_step_back,
        seconds, seconds,
    )
    // Treat the numeral as part of the glyph. The accessible label contains the actual step.
    val fontScale = LocalDensity.current.fontScale
    val amount = "%d".format(seconds)
    val numeralSize = (iconSize.value * if (amount.length > 2) .33f else .42f) / fontScale
    Box(
        Modifier.size(iconSize).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val side = size.minDimension
            val stroke = side * .075f
            val radius = side * .365f
            val arcTopLeft = center - Offset(radius, radius)
            scale(scaleX = if (forward) -1f else 1f, scaleY = 1f) {
                drawArc(
                    color = tint, startAngle = -131f, sweepAngle = 290f, useCenter = false,
                    topLeft = arcTopLeft, size = Size(2 * radius, 2 * radius),
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
                val tip = center + Offset(radius * -.6561f, radius * -.7547f)
                drawLine(tint, tip, tip + Offset(side * .05f, -side * .165f), stroke, StrokeCap.Round)
                drawLine(tint, tip, tip + Offset(side * .17f, side * .015f), stroke, StrokeCap.Round)
            }
        }
        Text(
            text = amount,
            modifier = Modifier.clearAndSetSemantics { },
            color = tint,
            fontSize = numeralSize.sp,
            lineHeight = numeralSize.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
