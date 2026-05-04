package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper

class PatternSetupActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var patternView: PatternLockView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var stepDot1: TextView
    private lateinit var stepDot2: TextView

    private var firstPattern: String? = null
    private var intervalMinutes = 15
    private lateinit var currentUsername: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_pattern_lock)

        db = DatabaseHelper(this)
        intervalMinutes = intent.getIntExtra("interval_minutes", 15)
        currentUsername = intent.getStringExtra("username") ?: run {
            getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
                .getString("logged_in_username", "") ?: ""
        }

        patternView = findViewById(R.id.patternLockView)
        tvTitle     = findViewById(R.id.tvPatternTitle)
        tvSubtitle  = findViewById(R.id.tvPatternSubtitle)
        tvHint      = findViewById(R.id.tvPatternHint)
        stepDot1    = findViewById(R.id.stepDot1)
        stepDot2    = findViewById(R.id.stepDot2)

        // Match light theme — purple dots on white card
        patternView.setColors(
            dotNormal  = 0xFFD1C4E9.toInt(),
            dotSelected= 0xFF6C3CE1.toInt(),
            dotError   = 0xFFEF4444.toInt(),
            lineColor  = 0xFF6C3CE1.toInt()
        )

        applyStep(1)

        patternView.onPatternComplete = { pattern ->
            val patStr = pattern.joinToString(",")
            if (firstPattern == null) {
                firstPattern = patStr
                applyStep(2)
                patternView.reset()
            } else {
                if (patStr == firstPattern) {
                    db.savePattern(currentUsername, patStr)
                    startHomeWithTimer()
                } else {
                    tvHint.text = "Patterns don't match. Start over."
                    firstPattern = null
                    applyStep(1)
                    patternView.showError()
                }
            }
        }

        findViewById<android.view.View>(R.id.btnPatternClear).setOnClickListener {
            firstPattern = null
            applyStep(1)
            tvHint.text = ""
            patternView.reset()
        }

        findViewById<android.view.View>(R.id.btnPatternCancel).setOnClickListener {
            finish()
        }
    }

    private fun applyStep(step: Int) {
        when (step) {
            1 -> {
                tvTitle.text    = "Set check-in pattern"
                tvSubtitle.text = "Draw a pattern (connect 4+ dots)"
                stepDot1.setBackgroundResource(R.drawable.bg_step_active)
                stepDot1.setTextColor(0xFFFFFFFF.toInt())
                stepDot2.setBackgroundResource(R.drawable.bg_step_inactive)
                stepDot2.setTextColor(0xFF94A3B8.toInt())
            }
            2 -> {
                tvTitle.text    = "Confirm your pattern"
                tvSubtitle.text = "Draw the same pattern again"
                tvHint.text     = ""
                stepDot1.setBackgroundResource(R.drawable.bg_step_done)
                stepDot1.setTextColor(0xFF6C3CE1.toInt())
                stepDot2.setBackgroundResource(R.drawable.bg_step_active)
                stepDot2.setTextColor(0xFFFFFFFF.toInt())
            }
        }
    }

    private fun startHomeWithTimer() {
        startActivity(Intent(this, HomeActivity::class.java).apply {
            putExtra("activate_timer", true)
            putExtra("interval_minutes", intervalMinutes)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }
}