package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.databinding.ActivityPatternVerificationBinding
import com.watchpoint.app.ui.auth.LoginActivity

class PatternVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPatternVerificationBinding
    private lateinit var prefs: SharedPreferences
    private var verificationTimer: CountDownTimer? = null

    companion object {
        const val VERIFICATION_TIMEOUT = 60 * 1000L // 60 seconds to verify
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPatternVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        startVerificationCountdown()

        // I'm Safe button
        binding.btnImSafe.setOnClickListener {
            verificationTimer?.cancel()
            Toast.makeText(this, "Glad you're safe! Timer restarting.", Toast.LENGTH_SHORT).show()
            finish() // Goes back to HomeActivity
        }

        // I Need Help button
        binding.btnNeedHelp.setOnClickListener {
            verificationTimer?.cancel()
            triggerEmergency()
        }
    }

    private fun startVerificationCountdown() {
        verificationTimer = object : CountDownTimer(VERIFICATION_TIMEOUT, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                binding.tvCountdown.text = "⚠️ Alert in: 00:%02d".format(seconds)
            }

            override fun onFinish() {
                // User didn't respond — trigger emergency
                binding.tvCountdown.text = "⚠️ Alert in: 00:00"
                triggerEmergency()
            }
        }.start()
    }

    private fun triggerEmergency() {
        Toast.makeText(this, "🚨 Emergency Alert Triggered!", Toast.LENGTH_LONG).show()
        // TODO: Add SMS + GPS alert logic here in next step
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        verificationTimer?.cancel()
    }
}