package com.watchpoint.app.ui.main

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.sqrt

/**
 * 3x3 pattern lock view.
 * Usage:
 *   patternLockView.onPatternComplete = { pattern -> ... }
 *   val stored = patternLockView.getPatternString()
 *   patternLockView.reset()
 *   patternLockView.showError()
 */
class PatternLockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onPatternComplete: ((List<Int>) -> Unit)? = null

    private val dotRadius = 18f
    private val selectedRadius = 24f
    private val hitRadius = 60f

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1E2A40")
        style = Paint.Style.FILL
    }

    private val selectedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8F24A")
        style = Paint.Style.FILL
    }

    private val errorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF4B6E")
        style = Paint.Style.FILL
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8F24A")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val lineErrorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF4B6E")
        strokeWidth = 4f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#C8F24A")
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    private val dots = Array(9) { PointF() }
    private val pattern = mutableListOf<Int>()

    private var currentX = 0f
    private var currentY = 0f
    private var isDrawing = false
    private var showError = false

    private fun setupDots() {
        val step = width / 3f
        val half = step / 2f
        for (row in 0..2) {
            for (col in 0..2) {
                dots[row * 3 + col] = PointF(col * step + half, row * step + half)
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        setupDots()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val activeLine = if (showError) lineErrorPaint else linePaint
        val activeDot = if (showError) errorPaint else selectedPaint

        ringPaint.color = if (showError) {
            Color.parseColor("#FF4B6E")
        } else {
            Color.parseColor("#C8F24A")
        }

        // Draw lines
        for (i in 1 until pattern.size) {
            val a = dots[pattern[i - 1]]
            val b = dots[pattern[i]]
            canvas.drawLine(a.x, a.y, b.x, b.y, activeLine)
        }

        // Line to finger
        if (isDrawing && pattern.isNotEmpty()) {
            val last = dots[pattern.last()]
            canvas.drawLine(last.x, last.y, currentX, currentY, activeLine)
        }

        // Draw dots
        for (i in dots.indices) {
            val p = dots[i]

            if (i in pattern) {
                canvas.drawCircle(p.x, p.y, selectedRadius, activeDot)
                canvas.drawCircle(p.x, p.y, selectedRadius + 10f, ringPaint)
            } else {
                canvas.drawCircle(p.x, p.y, dotRadius, dotPaint)
                canvas.drawCircle(p.x, p.y, dotRadius + 8f, ringPaint)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (showError) return true

        when (event.action) {
            MotionEvent.ACTION_DOWN,
            MotionEvent.ACTION_MOVE -> {
                isDrawing = true
                currentX = event.x
                currentY = event.y
                checkDotHit(event.x, event.y)
                invalidate()
            }

            MotionEvent.ACTION_UP -> {
                isDrawing = false

                if (pattern.size >= 4) {
                    onPatternComplete?.invoke(pattern.toList())
                } else if (pattern.isNotEmpty()) {
                    showError()
                }

                invalidate()
            }
        }
        return true
    }

    private fun checkDotHit(x: Float, y: Float) {
        for (i in dots.indices) {
            if (i in pattern) continue

            val d = dots[i]
            val dist = sqrt((x - d.x) * (x - d.x) + (y - d.y) * (y - d.y))

            if (dist < hitRadius) {
                pattern.add(i)
                break
            }
        }
    }

    fun showError() {
        showError = true
        pattern.clear()
        invalidate()

        postDelayed({
            showError = false
            invalidate()
        }, 800)
    }

    fun reset() {
        pattern.clear()
        isDrawing = false
        showError = false
        invalidate()
    }

    fun getPatternString(): String {
        return pattern.joinToString(",")
    }
}