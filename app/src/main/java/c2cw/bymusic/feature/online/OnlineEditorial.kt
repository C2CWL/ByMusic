package c2cw.bymusic.feature.online

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image

internal data class EditorialColors(val background: Color, val ink: Color, val muted: Color,
    val panel: Color, val line: Color, val accent: Color)

internal val LocalEditorialColors = compositionLocalOf<EditorialColors> { error("Missing online palette") }

@Composable
internal fun editorialColors(): EditorialColors = if (MaterialTheme.colorScheme.background.luminance() < .35f) {
    EditorialColors(Color(0xFF141412), Color(0xFFF7F4EE), Color(0xFFB9B2A7), Color(0xFF24221F),
        Color(0xFF38342E), Color(0xFFFFB856))
} else {
    EditorialColors(Color(0xFFFFFDFA), Color(0xFF1C1A17), Color(0xFF655D53), Color(0xFFF1EDE7),
        Color(0xFFE8E1D7), Color(0xFF9F5100))
}

@Composable
internal fun EditorialText(text: String, size: Int, modifier: Modifier = Modifier,
    color: Color = LocalEditorialColors.current.ink, weight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE) {
    BasicText(text, modifier, style = TextStyle(color = color, fontSize = size.sp,
        fontWeight = weight, lineHeight = (size + 5).sp), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

@Composable
internal fun EditorialIcon(drawable: Int, label: String?, modifier: Modifier = Modifier.size(20.dp),
    tint: Color = LocalEditorialColors.current.ink) {
    Image(painterResource(drawable), label, modifier, colorFilter = ColorFilter.tint(tint))
}

@Composable
internal fun EditorialIconAction(drawable: Int, label: String, onClick: () -> Unit) {
    Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        EditorialIcon(drawable, null)
    }
}

@Composable
internal fun EditorialAction(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val palette = LocalEditorialColors.current
    Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(8.dp)).background(palette.panel)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center) {
        EditorialText(label, 13, color = if (enabled) palette.accent else palette.muted, weight = FontWeight.SemiBold)
    }
}
