package com.watchpoint.app.ui.main

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/**
 * 3×3 pattern lock view styled for the purple WatchPoint design.
 */
class PatternLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onPatternComplete: ((List<Int>) -> Unit)? = null

    private val selectedDots = mutableListOf<Int>()
    private var currentX = 0f
    private var currentY = 0f
    private var isDrawing = false
    private var showErrorState = false

    // Colours
    private val colourPurple   = 0xFF6C3CE1.toInt()
    private val colourError    = 0xFFEF4444.toInt()
    private val colourDotIdle  = 0xFFE2E8F0.toInt()
    private val colourDotRing  = 0xFFEDE8FB.toInt()
    private val colourLine     = 0xFF6C3CE1.toInt()

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 4f
    }

    private val dotPositions = Array(9) { PointF() }

    private var dotRadius = 0f
    private var ringRadius = 0f
    private var errorAnimHandler = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cols = 3; val rows = 3
        val cellW = w / cols.toFloat()
        val cellH = h / rows.toFloat()
        dotRadius = minOf(cellW, cellH) * 0.15f
        ringRadius = dotRadius * 2f

        for (row in 0 until rows) {
            for (col in 0 until cols) {
                val idx = row * cols + col
                dotPositions[idx].set(cellW * col + cellW / 2, cellH * row + cellH / 2)
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val lineColour = if (showErrorState) colourError else colourLine
        val dotActive  = if (showErrorState) colourError else colourPurple
        val ringColour = if (showErrorState) 0x30EF4444.toInt() else colourDotRing

        // Draw connecting lines
        linePaint.color = lineColour
        linePaint.alpha = 160
        if (selectedDots.size > 1) {
            for (i in 0 until selectedDots.size - 1) {
                val a = dotPositions[selectedDots[i]]
                val b = dotPositions[selectedDots[i + 1]]
                canvas.drawLine(a.x, a.y, b.x, b.y, linePaint)
            }
        }
        // Line to current touch
        if (isDrawing && selectedDots.isNotEmpty()) {
            val last = dotPositions[selectedDots.last()]
            canvas.drawLine(last.x, last.y, currentX, currentY, linePaint)
        }

        // Draw dots
        for (i in 0 until 9) {
            val pos = dotPositions[i]
            val isSelected = selectedDots.contains(i)

            if (isSelected) {
                // Ring
                ringPaint.color = ringColour
                ringPaint.strokeWidth = 3f
                canvas.drawCircle(pos.x, pos.y, ringRadius, ringPaint)
                // Filled dot
                dotPaint.color = dotActive
                canvas.drawCircle(pos.x, pos.y, dotRadius, dotPaint)
                // White centre
                dotPaint.color = 0xFFFFFFFF.toInt()
                canvas.drawCircle(pos.x, pos.y, dotRadius * 0.4f, dotPaint)
            } else {
                // Idle dot
                dotPaint.color = colourDotIdle
                canvas.drawCircle(pos.x, pos.y, dotRadius, dotPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                reset()
                isDrawing = true
                currentX = event.x; currentY = event.y
                checkDotHit(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_MOVE -> {
                currentX = event.x; currentY = event.y
                checkDotHit(event.x, event.y)
                invalidate()
            }
            MotionEvent.ACTION_UP -> {
                isDrawing = false
                invalidate()
                if (selectedDots.size >= 4) {
                    onPatternComplete?.invoke(selectedDots.toList())
                } else if (selectedDots.isNotEmpty()) {
                    showError()
                }
            }
        }
        return true
    }

    private fun checkDotHit(x: Float, y: Float) {
        for (i in 0 until 9) {
            if (!selectedDots.contains(i)) {
                val pos = dotPositions[i]
                val dist = Math.hypot((x - pos.x).toDouble(), (y - pos.y).toDouble())
                if (dist <= ringRadius * 1.4) {
                    selectedDots.add(i)
                    break
                }
            }
        }
    }

    fun showError() {
        showErrorState = true
        invalidate()
        errorAnimHandler.removeCallbacksAndMessages(null)
        errorAnimHandler.postDelayed({
            showErrorState = false
            selectedDots.clear()
            invalidate()
        }, 800)
    }

    fun reset() {
        selectedDots.clear()
        showErrorState = false
        isDrawing = false
        invalidate()
    }
}