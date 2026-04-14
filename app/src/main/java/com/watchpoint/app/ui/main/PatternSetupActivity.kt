package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R

/**
 * Full-screen activity shown once after the user sets a timer.
 * Step 1: draw pattern (set)
 * Step 2: confirm pattern (verify)
 * On success → saves pattern and launches HomeActivity with timer running.
 *
 * Extras expected:
 *   "interval_minutes" (Int)
 */
class PatternSetupActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var patternView: PatternLockView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvHint: TextView

    private var firstPattern: String? = null
    private var intervalMinutes = 15

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 📌 Layout file
        setContentView(R.layout.dialog_pattern_lock)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        intervalMinutes = intent.getIntExtra("interval_minutes", 15)

        patternView = findViewById(R.id.patternLockView)
        tvTitle = findViewById(R.id.tvPatternTitle)
        tvSubtitle = findViewById(R.id.tvPatternSubtitle)
        tvHint = findViewById(R.id.tvPatternHint)

        // Initial UI
        tvTitle.text = "Set check-in pattern"
        tvSubtitle.text = "Draw a pattern (connect 4+ dots)"

        patternView.onPatternComplete = { pattern ->
            val patStr = pattern.joinToString(",")

            if (firstPattern == null) {
                // Step 1: Save pattern
                firstPattern = patStr
                tvTitle.text = "Confirm your pattern"
                tvSubtitle.text = "Draw the same pattern again"
                tvHint.text = ""
                patternView.reset()

            } else {
                // Step 2: Confirm pattern
                if (patStr == firstPattern) {

                    // Save pattern
                    prefs.edit().putString("pattern_lock", patStr).apply()

                    startHomeWithTimer()

                } else {
                    // Error case
                    tvHint.text = "Patterns don't match. Start over."
                    firstPattern = null

                    tvTitle.text = "Set check-in pattern"
                    tvSubtitle.text = "Draw a pattern (connect 4+ dots)"

                    patternView.showError()
                }
            }
        }

        // Clear button
        findViewById<android.view.View>(R.id.btnPatternClear).setOnClickListener {
            firstPattern = null
            tvTitle.text = "Set check-in pattern"
            tvSubtitle.text = "Draw a pattern (connect 4+ dots)"
            tvHint.text = ""
            patternView.reset()
        }
    }

    private fun startHomeWithTimer() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            putExtra("activate_timer", true)
            putExtra("interval_minutes", intervalMinutes)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
        finish()
    }
}