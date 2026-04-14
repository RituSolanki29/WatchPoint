package com.watchpoint.app.ui.main

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator

class CountdownRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var progress: Float = 1f
    private var animatedProgress: Float = 1f

    var isActive: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val strokeWidth = 18f
    private val rect = RectF()

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@CountdownRingView.strokeWidth
        color = Color.parseColor("#1E2A40")
    }

    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@CountdownRingView.strokeWidth
        strokeCap = Paint.Cap.ROUND
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = this@CountdownRingView.strokeWidth + 10f
        strokeCap = Paint.Cap.ROUND
        maskFilter = BlurMaskFilter(30f, BlurMaskFilter.Blur.NORMAL)
    }

    private var animator: ValueAnimator? = null

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val padding = strokeWidth / 2
        rect.set(padding, padding, width - padding, height - padding)

        // 🔥 Gradient sweep (premium look)
        val gradient = SweepGradient(
            width / 2f,
            height / 2f,
            intArrayOf(
                Color.parseColor("#00FFAA"), // green
                Color.parseColor("#C8F24A"),
                Color.parseColor("#FFD54F"),
                Color.parseColor("#FF7043"),
                Color.parseColor("#FF3D00")  // red
            ),
            null
        )

        arcPaint.shader = gradient
        glowPaint.shader = gradient

        // Track
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        if (!isActive) return

        val sweep = 360f * animatedProgress

        // Pulse effect when low time
        if (animatedProgress < 0.15f) {
            glowPaint.alpha = 120
        } else {
            glowPaint.alpha = 70
        }

        // Glow
        canvas.drawArc(rect, -90f, sweep, false, glowPaint)

        // Main arc
        canvas.drawArc(rect, -90f, sweep, false, arcPaint)
    }

    // 🔥 Smooth animation (iPhone-like)
    fun setProgress(target: Float) {
        val newValue = target.coerceIn(0f, 1f)

        animator?.cancel()
        animator = ValueAnimator.ofFloat(animatedProgress, newValue).apply {
            duration = 300
            interpolator = LinearInterpolator()

            addUpdateListener {
                animatedProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }

        progress = newValue
    }
}