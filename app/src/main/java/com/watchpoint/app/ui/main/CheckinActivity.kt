package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R

/**
 * Full-screen activity shown when the safety timer expires.
 * User must draw their saved pattern to confirm safety.
 * After correct pattern: shows Restart / Stop buttons.
 * If 60 s elapse → auto emergency alert.
 */
class CheckinActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var patternView: PatternLockView
    private lateinit var tvHint: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var layoutActions: LinearLayout

    private var autoAlertTimer: CountDownTimer? = null
    private var intervalMinutes = 15

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Layout file
        setContentView(R.layout.dialog_checkin)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        intervalMinutes = intent.getIntExtra("interval_minutes", 15)

        patternView = findViewById(R.id.patternLockView)
        tvHint = findViewById(R.id.tvPatternHint)
        tvCountdown = findViewById(R.id.tvCheckinCountdown)
        layoutActions = findViewById(R.id.layoutActions)

        val savedPattern = prefs.getString("pattern_lock", "") ?: ""

        patternView.onPatternComplete = { drawn ->
            val drawnStr = drawn.joinToString(",")

            if (drawnStr == savedPattern) {
                // Correct pattern
                autoAlertTimer?.cancel()

                patternView.visibility = View.GONE
                tvHint.text = ""
                tvCountdown.text = "Pattern verified"
                tvCountdown.setTextColor(0xFFC8F24A.toInt())

                layoutActions.visibility = View.VISIBLE

            } else {
                // Wrong pattern
                tvHint.text = "Wrong pattern. Try again."
                patternView.showError()
            }
        }

        // Restart timer
        findViewById<View>(R.id.btnRestartTimer).setOnClickListener {
            val intent = Intent(this, HomeActivity::class.java).apply {
                putExtra("activate_timer", true)
                putExtra("interval_minutes", intervalMinutes)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            startActivity(intent)
            finish()
        }

        // Stop safety mode
        findViewById<View>(R.id.btnStopTimer).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java).apply {
                putExtra("stop_safety", true)
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            })
            finish()
        }

        // 60-sec auto alert timer
        autoAlertTimer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                tvCountdown.text = "Alert sends in ${ms / 1000}s"
            }

            override fun onFinish() {
                triggerEmergencyAlert()
                finish()
            }
        }.start()
    }

    private fun triggerEmergencyAlert() {
        // TODO: Replace with real SMS / location logic
        Toast.makeText(
            this,
            "Emergency alert sent to your contacts!",
            Toast.LENGTH_LONG
        ).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        autoAlertTimer?.cancel()
    }
}