package com.sosauce.chocola.feature.splash.presentation

import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.em
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.sosauce.chocola.R
import com.sosauce.chocola.app.LAUNCHER_ART_CORNER_FRACTION
import com.sosauce.chocola.app.LAUNCHER_ART_FACE_FRACTION
import com.sosauce.chocola.core.designsystem.theme.SystemUiController
import com.sosauce.chocola.feature.splash.BrandSplashGate
import com.sosauce.chocola.feature.splash.BrandSplashLayout
import com.sosauce.chocola.feature.splash.BrandSplashMotion
import com.sosauce.chocola.feature.splash.BrandSplashStyle
import com.sosauce.chocola.feature.splash.SplashIconBounds
import com.sosauce.chocola.feature.splash.DiscGeometry
import kotlin.math.roundToInt

private val cormorantGaramond = FontFamily(
    Font(resId = R.font.cormorant_garamond, weight = FontWeight.Normal)
)

/**
 * In-app splash. [grow] and [chrome] are read only in draw / graphicsLayer
 * lambdas, so the per-frame animation never recomposes this tree.
 *
 * The selected launcher art leads the transition, then dissolves into the
 * existing vinyl drawing. [systemIcon] gives the placement of the system slot.
 */
@Composable
fun BrandSplashScreen(
    modifier: Modifier = Modifier,
    grow: () -> Float = { 1f },
    chrome: () -> Float = { 1f },
    ringActive: Boolean = true,
    style: BrandSplashStyle = BrandSplashStyle.Classic,
    systemIcon: SplashIconBounds? = null,
    @DrawableRes launcherIconRes: Int,
) {
    val launcherIcon = painterResource(launcherIconRes)
    val classic = style == BrandSplashStyle.Classic
    val accent = colorResource(style.accentResource())
    val darkAccent = colorResource(style.darkResource())
    val appName = stringResource(R.string.app_name)
    val activity = LocalActivity.current
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val animatorScale = rememberAnimatorDurationScale()
    val animateRing = classic && ringActive && BrandSplashGate.shouldAnimateRing(animatorScale) &&
        lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    var originInWindow by remember { mutableStateOf(Offset.Zero) }

    DisposableEffect(activity) {
        val window = activity?.window
        if (window != null) {
            SystemUiController.setSystemBarsColors(window, isLight = false)
            window.decorView.setBackgroundColor(android.graphics.Color.BLACK)
        }
        onDispose { }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { originInWindow = it.positionInWindow() }
            .semantics { contentDescription = appName }
    ) {
        if (classic) Image(
            painter = painterResource(R.drawable.splash_vinyl_bg),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = BrandSplashMotion.artAlpha(grow()) },
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopStart
        )
        val iconClip = remember { Path() }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = grow()
            val discAlpha = BrandSplashMotion.discAlpha(t)
            val origin = originInWindow
            val start = systemIcon
                ?.let {
                    BrandSplashMotion.startFromIcon(
                        it.copy(left = it.left - origin.x, top = it.top - origin.y)
                    )
                }
                ?: BrandSplashMotion.defaultStart(size.width, size.height, density)
            val disc = if (classic) {
                BrandSplashMotion.discAt(t, start, BrandSplashMotion.recordGeometry(size.width, size.height))
            } else {
                val radius = minOf(size.width, size.height) * 0.235f
                val end = DiscGeometry(size.width * 0.5f, size.height * 0.42f, radius)
                BrandSplashMotion.discAt(t, start, end)
            }
            val iconAlpha = BrandSplashMotion.launcherIconAlpha(t)
            if (classic) {
                drawBrandDisc(
                    center = Offset(disc.centerX, disc.centerY),
                    radius = disc.radius,
                    alpha = discAlpha * (1f - iconAlpha)
                )
            } else {
                drawSplashArtwork(style, disc, t, accent, darkAccent)
            }
            if (iconAlpha > 0f) {
                val side = disc.radius * 2f
                val corner = CornerRadius(side * LAUNCHER_ART_CORNER_FRACTION)
                iconClip.reset()
                iconClip.addRoundRect(RoundRect(Rect(0f, 0f, side, side), corner))
                translate(disc.centerX - disc.radius, disc.centerY - disc.radius) {
                    clipPath(iconClip) {
                        scale(1f / LAUNCHER_ART_FACE_FRACTION, pivot = Offset(side / 2f, side / 2f)) {
                            with(launcherIcon) { draw(Size(side, side), alpha = iconAlpha) }
                        }
                    }
                }
            }
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = chrome().coerceIn(0f, 1f) }
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val density = LocalDensity.current
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val scale = (widthPx / BrandSplashLayout.PREVIEW_WIDTH_PX).coerceIn(0.85f, 1.25f)
            val fontPx = BrandSplashLayout.WORDMARK_FONT_PX_AT_1080 * scale
            val fontSp = with(density) { fontPx.toSp() }
            val ringRadius = with(density) {
                (BrandSplashLayout.RING_RADIUS_PX_AT_1080 * scale).toDp()
            }
            val ringStrokePx = (BrandSplashLayout.RING_STROKE_PX_AT_1080 * scale)
                .coerceAtLeast(BrandSplashLayout.RING_STROKE_MIN_PX)

            var baselineY = heightPx * if (classic) BrandSplashLayout.WORDMARK_BASELINE_FRACTION else 0.68f
            var ringCenterY = heightPx * BrandSplashLayout.RING_CENTER_FRACTION
            val ringBottom = ringCenterY + with(density) { ringRadius.toPx() }
            if (ringBottom > heightPx) {
                val shift = ringBottom - heightPx
                baselineY -= shift
                ringCenterY -= shift
            }
            baselineY = baselineY.coerceAtLeast(fontPx)
            ringCenterY = ringCenterY.coerceAtLeast(baselineY + fontPx)

            Text(
                text = appName,
                color = if (classic) BrandSplashLayout.wordmarkColor else accent,
                fontSize = fontSp,
                fontFamily = cormorantGaramond,
                fontWeight = FontWeight.Normal,
                letterSpacing = BrandSplashLayout.WORDMARK_TRACKING_EM.em,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        IntOffset(0, (baselineY - fontPx * 0.82f).roundToInt())
                    }
            )
            if (classic) BrandSplashRing(
                animate = animateRing,
                radius = ringRadius,
                strokePx = ringStrokePx,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset {
                        IntOffset(
                            0,
                            (ringCenterY - with(density) { ringRadius.toPx() }).roundToInt()
                        )
                    }
            )
        }
    }
}

@Composable
private fun BrandSplashRing(
    animate: Boolean,
    radius: Dp,
    strokePx: Float,
    modifier: Modifier = Modifier,
) {
    val rotation = if (animate) {
        val transition = rememberInfiniteTransition(label = "brand-splash-ring")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = BrandSplashLayout.RING_ROTATION_MS,
                    easing = LinearEasing
                )
            ),
            label = "brand-splash-ring-angle"
        )
        angle
    } else {
        0f
    }

    val diameter = radius * 2
    Canvas(modifier = modifier.size(diameter)) {
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val topLeft = Offset(inset, inset)
        drawArc(
            color = BrandSplashLayout.ringDimColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx)
        )
        drawArc(
            color = BrandSplashLayout.ringArcColor,
            startAngle = BrandSplashLayout.RING_ARC_START_DEG + rotation,
            sweepAngle = BrandSplashLayout.RING_ARC_SWEEP_DEG,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round)
        )
    }
}

@Composable
internal fun rememberAnimatorDurationScale(): Float {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
}
