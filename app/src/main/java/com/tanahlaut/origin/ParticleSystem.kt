package com.tanahlaut.origin

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class ParticleSystem {

    private data class Particle(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var size: Float,
        var color: Int,
        var life: Float,
        val maxLife: Float
    )

    private data class Firefly(
        var x: Float,
        var y: Float,
        var phase: Float,
        val speed: Float
    )

    private val particles = mutableListOf<Particle>()
    private val fireflies = mutableListOf<Firefly>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun initFireflies(worldW: Float, worldH: Float, count: Int = 36) {
        fireflies.clear()
        for (i in 0 until count) {
            fireflies.add(
                Firefly(
                    x = Random.nextFloat() * worldW,
                    y = Random.nextFloat() * worldH,
                    phase = Random.nextFloat() * 6.28f,
                    speed = 0.7f + Random.nextFloat() * 1.1f
                )
            )
        }
    }

    fun burst(x: Float, y: Float, count: Int, color: Int, speed: Float = 190f) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * (Math.PI.toFloat() * 2f)
            val spd = speed * (0.4f + Random.nextFloat() * 0.85f)
            val maxL = 0.25f + Random.nextFloat() * 0.48f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * spd,
                    vy = sin(angle) * spd,
                    size = 4f + Random.nextFloat() * 6f,
                    color = color,
                    life = maxL,
                    maxLife = maxL
                )
            )
        }
    }

    fun update(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.92f
            p.vy *= 0.92f
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
        for (f in fireflies) {
            f.phase += dt * f.speed
            f.x += cos(f.phase * 0.7f) * 14f * dt
            f.y += sin(f.phase) * 12f * dt
        }
    }

    fun draw(canvas: Canvas, camX: Float, camY: Float, viewW: Float, viewH: Float) {
        for (f in fireflies) {
            val fx = f.x - camX
            val fy = f.y - camY
            if (fx < -20f || fx > viewW + 20f || fy < -20f || fy > viewH + 20f) continue
            val pulse = 0.45f + 0.55f * sin(f.phase * 2.2f)
            val alGlow = (pulse * 80f).toInt().coerceIn(10, 90)
            val alCore = (pulse * 225f).toInt().coerceIn(40, 230)
            paint.color = Color.argb(alGlow, 255, 224, 108)
            canvas.drawCircle(fx, fy, 9f, paint)
            paint.color = Color.argb(alCore, 255, 246, 188)
            canvas.drawCircle(fx, fy, 3.2f, paint)
        }
        for (p in particles) {
            val alpha = ((p.life / p.maxLife) * 255f).toInt().coerceIn(0, 255)
            paint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
            canvas.drawCircle(p.x - camX, p.y - camY, p.size * (p.life / p.maxLife), paint)
        }
    }

    fun clear() {
        particles.clear()
    }
}
