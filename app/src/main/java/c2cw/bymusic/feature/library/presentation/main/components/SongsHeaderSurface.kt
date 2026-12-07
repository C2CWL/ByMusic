package c2cw.bymusic.feature.library.presentation.main.components

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import c2cw.bymusic.core.presentation.preferences.rememberLightweightGlass
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest

/** The Songs header samples only the wallpaper. It does not capture or blur scrolling rows. */
@Composable
internal fun SongsHeaderSurface(
    wallpaper: String,
    wallpaperAlpha: Float,
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassEnabled by rememberLightweightGlass()
    val windowSize = LocalWindowInfo.current.containerSize
    val frosted = glassEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        wallpaper.isNotEmpty() && windowSize.width > 0 && windowSize.height > 0

    val hairline = MaterialTheme.colorScheme.onSurface.copy(alpha = if (frosted) .12f else .08f)
    Box(
        modifier.fillMaxWidth().background(background).drawWithContent {
            drawContent()
            drawLine(hairline, Offset(0f, size.height - .5f), Offset(size.width, size.height - .5f))
        },
    ) {
        if (frosted) {
            val context = LocalContext.current
            // Decode at a fraction of screen resolution: the blurred strip cannot benefit
            // from full-resolution pixels, and Coil caches the request across scrolls.
            val artwork = remember(context, wallpaper, windowSize) {
                ImageRequest.Builder(context)
                    .data(wallpaper)
                    .size((windowSize.width / 3).coerceAtLeast(1), (windowSize.height / 3).coerceAtLeast(1))
                    .build()
            }
            val painter = rememberAsyncImagePainter(artwork)
            val targetHeight = windowSize.height.toFloat()
            Canvas(
                Modifier.matchParentSize()
                    .alpha(wallpaperAlpha)
                    .blur(14.dp, BlurredEdgeTreatment.Rectangle)
            ) {
                val intrinsic = painter.intrinsicSize
                if (intrinsic == Size.Unspecified || !intrinsic.width.isFinite() || !intrinsic.height.isFinite() ||
                    intrinsic.width <= 0f || intrinsic.height <= 0f
                ) return@Canvas
                // Same centered crop as the page wallpaper, sampled without a full-page layer.
                val scale = maxOf(size.width / intrinsic.width, targetHeight / intrinsic.height)
                val sampled = Size(intrinsic.width * scale, intrinsic.height * scale)
                translate((size.width - sampled.width) / 2f, (targetHeight - sampled.height) / 2f) {
                    with(painter) { draw(size = sampled) }
                }
            }
            // Lift text contrast without blurring or tinting the scrolling wallpaper below.
            Box(Modifier.matchParentSize().background(background.copy(alpha = .32f)))
        }
        Column(content = content)
    }
}
