package com.sosauce.chocola.feature.playing.presentation.components

import com.sosauce.chocola.feature.playing.presentation.VinylLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** A deterministic pressing shared by the player and the lyrics transition. */
internal object PressedVinylTexture {
    data class Groove(
        val radius: Float,
        val alpha: Float,
        val seam: Boolean,
    )

    data class Speck(
        val x: Float,
        val y: Float,
        val size: Float,
        val alpha: Float,
    )

    val grooves =
        Random(719).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .028f
            val count = 122
            val seams = setOf(2, 11, 29, 54, 81, 103, 115)
            List(count) { index ->
                val fraction = (index + random.nextFloat() * .42f) / count
                val seam = index in seams
                Groove(
                    radius = inner + fraction * (.978f - inner),
                    alpha = if (seam) .079f + random.nextFloat() * .040f else .028f + random.nextFloat() * .060f,
                    seam = seam,
                )
            }
        }

    val grain =
        Random(7193).let { random ->
            val inner = VinylLayout.PORTRAIT_COVER_FRACTION + .050f
            val outer = .959f
            List(430) { index ->
                val angle = random.nextDouble() * 2 * PI
                val distance = sqrt(inner * inner + random.nextFloat() * (outer * outer - inner * inner))
                val coarse = index % 34 == 0
                Speck(
                    x = cos(angle).toFloat() * distance,
                    y = sin(angle).toFloat() * distance,
                    size = if (coarse) .0018f + random.nextFloat() * .0012f else .00065f + random.nextFloat() * .0012f,
                    alpha = if (coarse) .13f + random.nextFloat() * .11f else .024f + random.nextFloat() * .105f,
                )
            }
        }

    val cometGrooves = grooves.filter { it.radius in .55f..0.94f }
}

/** Fixed slots, following the same respawn pattern as TurntableStarField. */
internal class PressedVinylLights(seed: Int = TurntableMotion.STAR_SEED) {
    private val random = Random(seed)
    private var previousSeconds: Float? = null

    class Comet {
        var radius = 0f
        var angle = 0f
        var speed = 0f
        var tail = 0f
        var peak = 0f
        var age = 0f
        var lifetime = 1f

        val alpha: Float get() = peak * lightFade(age, lifetime)
    }

    class Dust {
        var x = 0f
        var y = 0f
        var vx = 0f
        var vy = 0f
        var size = 0f
        var peak = 0f
        var age = 0f
        var lifetime = 1f

        val radius: Float get() = sqrt(x * x + y * y)

        val alpha: Float
            get() {
                val distance = radius
                val inner = ((distance - VinylLayout.PORTRAIT_COVER_FRACTION) / .035f).coerceIn(0f, 1f)
                val outer = ((1.08f - distance) / .07f).coerceIn(0f, 1f)
                val twinkle = .82f + .18f * cos(age * 3f + size * 12f)
                return peak * lightFade(age, lifetime) * inner * outer * twinkle
            }
    }

    val comets = Array(5) { index ->
        Comet().apply {
            spawn(this)
            age = lifetime * (.1f + index * .18f)
            angle = (angle + speed * age) % 360f
        }
    }

    val dust = Array(84) {
        Dust().apply {
            spawn(this)
            age = random.nextFloat() * lifetime
        }
    }

    fun update(seconds: Float, radiusDp: Float) {
        val delta = (seconds - (previousSeconds ?: seconds)).coerceIn(0f, .05f)
        previousSeconds = seconds
        if (delta == 0f || radiusDp <= 0f) return

        for (comet in comets) {
            comet.age += delta
            comet.angle = (comet.angle + comet.speed * delta) % 360f
            if (comet.age >= comet.lifetime) spawn(comet)
        }
        val step = delta / radiusDp
        for (particle in dust) {
            particle.age += delta
            particle.x += particle.vx * step
            particle.y += particle.vy * step
            val distance = particle.radius
            if (particle.age >= particle.lifetime || distance < VinylLayout.PORTRAIT_COVER_FRACTION || distance > 1.08f) {
                spawn(particle)
            }
        }
    }

    private fun spawn(comet: Comet) {
        val grooves = PressedVinylTexture.cometGrooves
        comet.radius = grooves[random.nextInt(grooves.size)].radius
        comet.angle = random.nextFloat() * 360f
        comet.speed = 20f + random.nextFloat() * 50f
        comet.tail = 25f + random.nextFloat() * 35f
        comet.peak = .55f + random.nextFloat() * .30f
        comet.lifetime = 4f + random.nextFloat() * 5f
        comet.age = 0f
    }

    private fun spawn(particle: Dust) {
        val angle = random.nextFloat() * (2 * PI).toFloat()
        val distance = sqrt(.55f * .55f + random.nextFloat() * (1.05f * 1.05f - .55f * .55f))
        val x = cos(angle)
        val y = sin(angle)
        val outward = 3f + random.nextFloat() * 4f
        particle.x = x * distance
        particle.y = y * distance
        particle.vx = x * outward
        particle.vy = y * outward - 3.5f
        particle.size = .3f + random.nextFloat() * .7f
        particle.peak = .25f + random.nextFloat() * .65f
        particle.lifetime = 5f + random.nextFloat() * 7f
        particle.age = 0f
    }
}

private fun lightFade(age: Float, lifetime: Float): Float =
    minOf(age / .8f, (lifetime - age) / .9f).coerceIn(0f, 1f)
