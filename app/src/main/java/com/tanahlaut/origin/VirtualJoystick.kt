package com.tanahlaut.origin

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.hypot

class VirtualJoystick {
    var baseX: Float = 180f
    var baseY: Float = 1200f
    var baseRadius: Float = 115f
    var knobRadius: Float = 48f

    var knobX: Float = baseX
    var knobY: Float = baseY
    var activePointerId: Int = -1

    var dirX: Float = 0f
        private set
    var dirY: Float = 0f
        private set

    private var baseBitmap: Bitmap? = null
    private var knobBitmap: Bitmap? = null

    private val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 63, 214, 200)
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }

    fun setSprites(base: Bitmap, knob: Bitmap) {
        baseBitmap = base
        knobBitmap = knob
    }

    fun layout(screenWidth: Float, screenHeight: Float) {
        baseRadius = (screenWidth.coerceAtMost(screenHeight) * 0.145f).coerceIn(90f, 138f)
        knobRadius = baseRadius * 0.44f
        baseX = baseRadius + 46f
        baseY = screenHeight - baseRadius - 60f
        if (activePointerId == -1) {
            knobX = baseX
            knobY = baseY
        }
    }

    fun handleDown(pointerId: Int, x: Float, y: Float): Boolean {
        if (activePointerId != -1) return false
        val dist = hypot(x - baseX, y - baseY)
        if (dist <= baseRadius * 1.48f) {
            activePointerId = pointerId
            updateKnob(x, y)
            return true
        }
        return false
    }

    fun handleMove(pointerId: Int, x: Float, y: Float) {
        if (pointerId == activePointerId) {
            updateKnob(x, y)
        }
    }

    fun handleUp(pointerId: Int) {
        if (pointerId == activePointerId) {
            activePointerId = -1
            knobX = baseX
            knobY = baseY
            dirX = 0f
            dirY = 0f
        }
    }

    private fun updateKnob(x: Float, y: Float) {
        val dx = x - baseX
        val dy = y - baseY
        val dist = hypot(dx, dy)
        if (dist > 0.001f) {
            val clamped = dist.coerceAtMost(baseRadius)
            dirX = (dx / dist) * (clamped / baseRadius)
            dirY = (dy / dist) * (clamped / baseRadius)
            knobX = baseX + dirX * baseRadius
            knobY = baseY + dirY * baseRadius
        } else {
            dirX = 0f
            dirY = 0f
            knobX = baseX
            knobY = baseY
        }
    }

    fun draw(canvas: Canvas) {
        val bb = baseBitmap
        val kb = knobBitmap
        if (bb != null) {
            canvas.drawBitmap(bb, baseX - bb.width / 2f, baseY - bb.height / 2f, null)
        } else {
            canvas.drawCircle(baseX, baseY, baseRadius, fallbackPaint)
        }
        if (kb != null) {
            canvas.drawBitmap(kb, knobX - kb.width / 2f, knobY - kb.height / 2f, null)
        }
    }
}
