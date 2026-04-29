package com.watchpoint.app.ui.main

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * A circular countdown ring view styled for the purple WatchPoint design.
 */
class CountdownRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress: Float = 1f   // 1.0 = full, 0.0 = empty
    var isActive: Boolean = false
        set(value) { field = value; invalidate() }

    // Track (background ring)
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style  = Paint.Style.STROKE
        color  = 0xFFEDE8FB.toInt()   // light purple tint
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
    }

    // Progress arc
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style  = Paint.Style.STROKE
        color  = 0xFF6C3CE1.toInt()   // brand purple
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
    }

    // Inactive state arc
    private val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style  = Paint.Style.STROKE
        color  = 0xFFE2E8F0.toInt()
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
    }

    private val oval = RectF()

    fun setProgress(p: Float) {
        progress = p.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = 14f
        oval.set(pad, pad, width - pad, height - pad)

        // Draw track
        canvas.drawArc(oval, -90f, 360f, false, trackPaint)

        // Draw progress or inactive ring
        val sweep = if (isActive) progress * 360f else 0f
        if (isActive && sweep > 0f) {
            canvas.drawArc(oval, -90f, sweep, false, progressPaint)
        } else if (!isActive) {
            canvas.drawArc(oval, -90f, 360f, false, inactivePaint)
        }
    }
}