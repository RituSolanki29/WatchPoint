package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private var isSafetyModeOn = false
    private var countDownTimer: CountDownTimer? = null

    companion object {
        const val TIMER_DURATION = 15 * 60 * 1000L // 15 minutes in milliseconds
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        val savedMinutes = prefs.getInt("timer_minutes", 15)
        val timerDuration = savedMinutes * 60 * 1000L

        val username = prefs.getString("name", "User") ?: "User"
        binding.tvWelcome.text = getString(R.string.welcome_text, username)

        // Profile Icon
        binding.ivProfileIcon.setOnClickListener {
            Toast.makeText(this, "Profile coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Safety Mode Toggle
        binding.btnSafetyMode.setOnClickListener {
            isSafetyModeOn = !isSafetyModeOn
            if (isSafetyModeOn) {
                startSafetyMode()
            } else {
                stopSafetyMode()
            }
        }

        // Verification Setup
        binding.btnVerificationSetup.setOnClickListener {
            startActivity(Intent(this, VerificationSetupActivity::class.java))
        }

        // Emergency Button
        binding.btnEmergency.setOnClickListener {
            Toast.makeText(this, "Emergency Alert Triggered!", Toast.LENGTH_SHORT).show()
        }

        // Logout
        binding.tvLogout.setOnClickListener {
            stopSafetyMode()
            prefs.edit()
                .putBoolean("is_logged_in", false)
                .apply()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    private fun startSafetyMode() {
        // Update UI
        binding.btnSafetyMode.text = "Safety Mode: ON"
        binding.btnSafetyMode.setBackgroundColor(0xFF1B5E20.toInt())
        binding.tvStatus.text = "Safety monitoring active"

        // Start countdown
        val savedMinutes = prefs.getInt("timer_minutes", 15)
        val timerDuration = savedMinutes * 60 * 1000L
        countDownTimer = object : CountDownTimer(timerDuration, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val minutes = millisUntilFinished / 1000 / 60
                val seconds = millisUntilFinished / 1000 % 60
                binding.tvTimer.text = "⏱ Next check-in: %02d:%02d".format(minutes, seconds)
            }

            override fun onFinish() {
                // Timer ended — launch pattern verification
                binding.tvTimer.text = "⏱ Next check-in: 00:00"
                launchPatternVerification()
            }
        }.start()

        Toast.makeText(this, "Safety Mode Activated", Toast.LENGTH_SHORT).show()
    }

    private fun stopSafetyMode() {
        // Cancel timer
        countDownTimer?.cancel()
        countDownTimer = null

        // Reset UI
        binding.btnSafetyMode.text = "Safety Mode: OFF"
        binding.btnSafetyMode.setBackgroundColor(0xFF1F2A44.toInt())
        binding.tvStatus.text = "Safety monitoring inactive"
        binding.tvTimer.text = "⏱ Next check-in: --:--"

        isSafetyModeOn = false
    }

    private fun launchPatternVerification() {
        Toast.makeText(this, "Time to verify you're safe!", Toast.LENGTH_SHORT).show()
        startActivity(Intent(this, PatternVerificationActivity::class.java))
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel() // Always clean up timer
    }
}