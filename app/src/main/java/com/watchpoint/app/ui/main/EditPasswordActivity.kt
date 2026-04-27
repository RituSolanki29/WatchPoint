package com.watchpoint.app.ui.main

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper

/**
 * Allows the user to change their pattern verification password.
 *
 * Step 1 — Draw CURRENT pattern (verify identity)
 * Step 2 — Draw NEW pattern
 * Step 3 — Confirm NEW pattern
 *
 * Layout: activity_edit_password.xml
 */
class EditPasswordActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private lateinit var patternView: PatternLockView
    private lateinit var tvTitle: TextView
    private lateinit var tvSubtitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var stepDot1: TextView
    private lateinit var stepDot2: TextView
    private lateinit var stepDot3: TextView

    /** Which step we're on: 1 = verify current, 2 = draw new, 3 = confirm new */
    private var step = 1
    private var newPattern: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_password)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        patternView = findViewById(R.id.patternLockView)
        tvTitle     = findViewById(R.id.tvPatternTitle)
        tvSubtitle  = findViewById(R.id.tvPatternSubtitle)
        tvHint      = findViewById(R.id.tvPatternHint)
        stepDot1    = findViewById(R.id.stepDot1)
        stepDot2    = findViewById(R.id.stepDot2)
        stepDot3    = findViewById(R.id.stepDot3)

        findViewById<android.view.View>(R.id.tvBack).setOnClickListener { finish() }
        findViewById<android.view.View>(R.id.btnClearPattern).setOnClickListener {
            patternView.reset()
            tvHint.text = ""
        }

        applyStepUI()

        patternView.onPatternComplete = { drawn ->
            val drawnStr = drawn.joinToString(",")
            handlePattern(drawnStr)
        }
    }

    private fun handlePattern(drawn: String) {
        when (step) {

            // ── Step 1: verify current password ──────────────────────────────
            1 -> {
                val savedPattern = db.getPattern(currentUsername)

                if (savedPattern.isNullOrBlank()) {
                    // No existing pattern — skip verification, go straight to step 2
                    step = 2
                    applyStepUI()
                    patternView.reset()
                    return
                }

                if (drawn == savedPattern) {
                    step = 2
                    applyStepUI()
                    patternView.reset()
                    tvHint.text = ""
                } else {
                    tvHint.text = "Wrong pattern. Try again."
                    patternView.showError()
                }
            }

            // ── Step 2: draw new password ─────────────────────────────────────
            2 -> {
                newPattern = drawn
                step = 3
                applyStepUI()
                patternView.reset()
                tvHint.text = ""
            }

            // ── Step 3: confirm new password ──────────────────────────────────
            3 -> {
                if (drawn == newPattern) {
                    // Save new pattern to DB under this user
                    db.savePattern(currentUsername, drawn)
                    Toast.makeText(this, "Verification password updated ✅", Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    tvHint.text = "Patterns don't match. Start new pattern over."
                    // Go back to step 2
                    newPattern = null
                    step = 2
                    applyStepUI()
                    patternView.showError()
                }
            }
        }
    }

    private fun applyStepUI() {
        when (step) {
            1 -> {
                tvTitle.text    = "Draw current pattern"
                tvSubtitle.text = "Verify your identity first"
                highlightStep(1)
            }
            2 -> {
                tvTitle.text    = "Draw new pattern"
                tvSubtitle.text = "Connect at least 4 dots"
                highlightStep(2)
            }
            3 -> {
                tvTitle.text    = "Confirm new pattern"
                tvSubtitle.text = "Draw the same pattern again"
                highlightStep(3)
            }
        }
    }

    private fun highlightStep(active: Int) {
        // Active = filled blue, done = outlined blue, pending = grey
        val bgActive   = R.drawable.bg_step_active
        val bgDone     = R.drawable.bg_step_done
        val bgInactive = R.drawable.bg_step_inactive

        stepDot1.setBackgroundResource(if (active == 1) bgActive else bgDone)
        stepDot1.setTextColor(if (active == 1) 0xFF0B0F1A.toInt() else 0xFF4A9EF2.toInt())

        stepDot2.setBackgroundResource(
            when {
                active == 2 -> bgActive
                active > 2  -> bgDone
                else        -> bgInactive
            }
        )
        stepDot2.setTextColor(
            when {
                active == 2 -> 0xFF0B0F1A.toInt()
                active > 2  -> 0xFF4A9EF2.toInt()
                else        -> 0xFF5A6480.toInt()
            }
        )

        stepDot3.setBackgroundResource(if (active == 3) bgActive else bgInactive)
        stepDot3.setTextColor(if (active == 3) 0xFF0B0F1A.toInt() else 0xFF5A6480.toInt())
    }
}