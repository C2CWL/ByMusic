package c2cw.bymusic.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A surface for how all list items should look like
 */
@Composable
fun CuteListItem(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    backgroundColor: Color = Color.Transparent,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)? = null,
    leadingContent: @Composable () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null,
    verticalPadding: Dp = 12.dp,
    horizontalPadding: Dp = 8.dp,
    textInset: Dp = 12.dp,
    pinTrailingActions: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {

    val container = modifier.padding(horizontal = if (pinTrailingActions) 4.dp else 8.dp, vertical = 2.dp)
        .clip(shape)
        .background(backgroundColor)
    if (pinTrailingActions) {
        // COUI's general-purpose row prioritizes the title and can measure the
        // action area narrower for long titles. Keep both things aligned in Songs:
        // measure the action group at full size and give the remaining space to text.
        val click = if (onClick == null && onLongClick == null) Modifier else Modifier.combinedClickable(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
        )
        Row(
            modifier = container.fillMaxWidth().heightIn(min = 72.dp)
                .then(click).padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box { leadingContent() }
            Spacer(Modifier.width(2.dp))
            Column(Modifier.weight(1f).padding(horizontal = textInset), content = content)
            if (trailingContent != null) {
                Row(verticalAlignment = Alignment.CenterVertically) { trailingContent() }
            }
        }
        return
    }
    // BasicComponent handles taps; a combined gesture owns both actions for selectable rows.
    io.github.suqi8.coui.kmp.basic.BasicComponent(
        modifier = if (onLongClick == null) container else container.combinedClickable(
            onClick = { onClick?.invoke() }, onLongClick = onLongClick
        ),
        onClick = if (onLongClick == null) onClick else null,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = horizontalPadding, vertical = verticalPadding),
        startAction = leadingContent,
        endActions = trailingContent?.let { trailing -> { trailing() } },
    ) { Column(Modifier.padding(horizontal = textInset), content = content) }
}
