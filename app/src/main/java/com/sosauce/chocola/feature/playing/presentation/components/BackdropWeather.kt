package com.sosauce.chocola.feature.playing.presentation.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.sosauce.chocola.feature.playing.presentation.expand.systemAnimationsDisabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Backdrop weather behind the now playing page. Stored by [name]; off by default. */
internal enum class BackdropWeather {
    OFF,
    SNOW,
    RAIN,
}

/**
 * Drifting specks over the whole page, behind the record. Keeps moving while
 * playback is paused; only the page being covered, backgrounded, or system
 * animations being off stops it.
 */
@Composable
internal fun BackdropWeatherLayer(weather: BackdropWeather) {
    if (weather == BackdropWeather.OFF) return
    val paused = LocalTurntableMotionPaused.current
    val animationsDisabled = systemAnimationsDisabled()
    if (paused || animationsDisabled) return

    val epoch = remember { SystemClock.uptimeMillis() }
    var seconds by remember { mutableFloatStateOf(0f) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                withFrameNanos { seconds = (SystemClock.uptimeMillis() - epoch) / 1000f }
            }
        }
    }
    val flakes = remember { weatherFlakes() }
    Canvas(Modifier.fillMaxSize()) {
        val time = seconds
        val w = size.width
        val h = size.height
        val span = w.coerceAtLeast(1f)
        for (flake in flakes) {
            val travel = ((flake.y + time * flake.speed) % 1.15f)
            val y = travel * h
            val sway = sin((time * flake.sway + flake.phase) * 2.0 * PI).toFloat() * span * flake.drift
            val x = ((flake.x + sway / span) % 1f) * w
            val twinkle = 0.65f + 0.35f * cos((time / flake.period + flake.phase) * 2.0 * PI).toFloat()
            when (weather) {
                BackdropWeather.SNOW -> rotate(sway * 40f, Offset(x, y)) {
                    drawCircle(Color.White, flake.size * span, Offset(x, y), alpha = flake.alpha * twinkle)
                }
                BackdropWeather.RAIN -> drawLine(
                    Color.White.copy(alpha = flake.alpha * .8f),
                    Offset(x, y),
                    Offset(x - span * .012f, y + flake.size * span * 7f),
                    strokeWidth = span * .0014f,
                    cap = StrokeCap.Round,
                )
                BackdropWeather.OFF -> Unit
            }
        }
    }
}

private data class WeatherFlake(
    val x: Float,
    val y: Float,
    val size: Float,
    val speed: Float,
    val drift: Float,
    val sway: Float,
    val alpha: Float,
    val period: Float,
    val phase: Float,
)

private fun weatherFlakes(): List<WeatherFlake> {
    val random = Random(4417)
    return List(70) {
        WeatherFlake(
            x = random.nextFloat(),
            y = random.nextFloat(),
            size = .0016f + random.nextFloat() * .0034f,
            speed = .03f + random.nextFloat() * .06f,
            drift = .012f + random.nextFloat() * .02f,
            sway = .4f + random.nextFloat() * .8f,
            alpha = .18f + random.nextFloat() * .45f,
            period = 2f + random.nextFloat() * 3f,
            phase = random.nextFloat(),
        )
    }
}
