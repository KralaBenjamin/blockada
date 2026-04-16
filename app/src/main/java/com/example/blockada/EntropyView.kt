package com.example.blockada

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class EntropyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val points = List(36) {
        Point(Random.nextFloat(), Random.nextFloat())
    }
    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = min(width, height) * 0.32f
        val cx = width / 2f
        val cy = height / 2f
        points.forEachIndexed { index, point ->
            val angle = (Math.PI * 2.0 * index / points.size).toFloat()
            val orderedX = cx + cos(angle) * radius
            val orderedY = cy + sin(angle) * radius
            val chaosX = point.x * width
            val chaosY = point.y * height
            val x = chaosX + (orderedX - chaosX) * progress
            val y = chaosY + (orderedY - chaosY) * progress
            paint.alpha = (90 + 165 * progress).toInt()
            canvas.drawCircle(x, y, 5f + 3f * progress, paint)
        }
    }

    private data class Point(val x: Float, val y: Float)
}
