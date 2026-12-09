package c2cw.bymusic.feature.library.presentation.main.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import c2cw.bymusic.core.designsystem.components.GlassBackdrop
import c2cw.bymusic.core.presentation.preferences.rememberLightweightGlass
import kotlin.math.ceil

private const val HEADER_BLUR_DP = 22
private const val HEADER_TINT_LIGHT = .60f
private const val HEADER_TINT_DARK = .60f
private const val HEADER_TINT_DENSE = .84f

/**
 * Samples the wallpaper and scrolling rows behind the header. The refraction affects
 * only a padded header-sized render node; foreground controls never go through the filter.
 */
@Composable
internal fun SongsHeaderSurface(
    backdrop: GlassBackdrop,
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassEnabled by rememberLightweightGlass()
    val live = glassEnabled && GlassBackdrop.isSupported
    // Android 9-11 cannot blur: keep the list visible through a dense tint instead.
    val denseFallback = glassEnabled && !GlassBackdrop.isSupported
    val sample = if (live) rememberGraphicsLayer() else null
    var origin by remember { mutableStateOf(Offset.Zero) }
    val dark = background.luminance() < .5f
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier.fillMaxWidth()
            .then(if (live) Modifier.onGloballyPositioned { origin = it.positionInWindow() } else Modifier)
            .clipToBounds()
            .drawWithCache {
                // The blur reads up to ~2x its radius outside the header, so pad the sample by that.
                val pad = ceil(HEADER_BLUR_DP.dp.toPx() * 2f).toInt()
                val haze = HEADER_BLUR_DP.dp.toPx()
                val shader = if (live && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    size.width > 0f && size.height > 0f
                ) {
                    // Some GPU drivers reject runtime effects. Keep the API 31 effect on those devices.
                    try {
                        createHeaderLens(size.width, size.height, pad.toFloat(), haze, 8.dp.toPx())
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                } else null
                val effect = if (shader != null) {
                    shader.asComposeRenderEffect()
                } else if (live && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    createHeaderHaze(haze).asComposeRenderEffect()
                } else null
                // One even layer top to bottom, so rows under the header never show through sharply.
                val tintAlpha = when {
                    live -> if (dark) HEADER_TINT_DARK else HEADER_TINT_LIGHT
                    else -> HEADER_TINT_DENSE
                }
                val tint = background.copy(alpha = tintAlpha)
                val lowerRim = Brush.verticalGradient(
                    0f to Color.Transparent,
                    1f to Color.White.copy(alpha = if (dark) .16f else .44f),
                    startY = (size.height - 4.dp.toPx()).coerceAtLeast(0f),
                    endY = size.height.coerceAtLeast(1f),
                )
                val sampledSize = IntSize(
                    ceil(size.width).toInt().coerceAtLeast(1) + 2 * pad,
                    ceil(size.height).toInt().coerceAtLeast(1) + 2 * pad,
                )
                onDrawWithContent {
                    if (!denseFallback) drawRect(background)
                    val source = if (effect != null) backdrop.layer else null
                    if (effect != null && sample != null && source != null && backdrop.recorded) {
                        sample.renderEffect = effect
                        val offset = backdrop.sourceOffset - origin
                        sample.record(size = sampledSize) {
                            drawRect(background)
                            translate(offset.x + pad, offset.y + pad) { drawLayer(source) }
                        }
                        translate(-pad.toFloat(), -pad.toFloat()) { drawLayer(sample) }
                        drawRect(tint)
                        if (shader != null) drawRect(lowerRim)
                    } else if (denseFallback) {
                        drawRect(tint)
                    }
                    drawContent()
                    val bottom = (size.height - .5f).coerceAtLeast(0f)
                    drawLine(onSurface.copy(alpha = if (shader != null) .16f else .09f),
                        Offset(0f, bottom), Offset(size.width, bottom))
                }
            },
    ) {
        Column(content = content)
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun createHeaderHaze(radius: Float): RenderEffect =
    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createHeaderLens(
    width: Float, height: Float, pad: Float, haze: Float, lift: Float,
): RenderEffect {
    val lens = RuntimeShader(HEADER_LENS)
    lens.setFloatUniform("viewport", width, height)
    lens.setFloatUniform("inset", pad)
    lens.setFloatUniform("bend", lift)
    // Blur a little before bending the light, not the other way around: the rim
    // should still visibly displace card lines and wallpaper detail.
    return RenderEffect.createChainEffect(
        RenderEffect.createRuntimeShaderEffect(lens, "source"),
        createHeaderHaze(haze),
    )
}

private const val HEADER_LENS = """
    uniform shader source;
    uniform float2 viewport;
    uniform float inset;
    uniform float bend;

    half4 main(float2 p) {
        float2 local = p - float2(inset);
        float d = max(0.0, viewport.y - local.y);
        float x = clamp((local.x / max(viewport.x, 1.0)) * 2.0 - 1.0, -1.0, 1.0);
        float rim = 1.0 - smoothstep(0.0, bend * 2.8, d);
        float2 refraction = float2(-x * bend * 0.6, bend) * rim * rim;
        return source.eval(p + refraction);
    }
"""
