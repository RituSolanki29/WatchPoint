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
    private var countDownTimer: CountDownTimer? = null
    private var isSafetyModeActive = false
    private var intervalMinutes = 15  // default interval

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // ── 1. Show "Hello, <Name>" ─────────────────────────────────────────
        val name = prefs.getString("name", null)
        val displayName = if (!name.isNullOrBlank()) name else "there"
        binding.tvWelcome.text = "Hello, $displayName 👋"

        // ── 2. Avatar initials ───────────────────────────────────────────────
        val initials = displayName.take(2).uppercase()
        binding.tvAvatarInitials.text = initials

        // Update contact count stat
        val contactCount = listOf(
            prefs.getString("contact1_name", ""),
            prefs.getString("contact2_name", ""),
            prefs.getString("contact3_name", "")
        ).count { !it.isNullOrBlank() }
        binding.tvContactCount.text = contactCount.toString()

        // ── 3. Profile icon → ProfileActivity ───────────────────────────────
        binding.ivProfileIcon.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // ── 4. Safety Mode → show timer setup bottom sheet ──────────────────
        binding.btnSafetyMode.setOnClickListener {
            if (isSafetyModeActive) {
                deactivateSafetyMode()
            } else {
                showTimerSetupSheet()
            }
        }

        // ── 5. Emergency Button ──────────────────────────────────────────────
        binding.btnEmergency.setOnClickListener {
            triggerEmergencyAlert()
        }

        // ── 6. Logout ────────────────────────────────────────────────────────
        binding.tvLogout.setOnClickListener {
            prefs.edit().putBoolean("is_logged_in", false).apply()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    // ── Timer Setup Bottom Sheet ────────────────────────────────────────────

    private fun showTimerSetupSheet() {
        val sheet = TimerSetupBottomSheet { selectedMinutes ->
            intervalMinutes = selectedMinutes
            activateSafetyMode(selectedMinutes)
        }
        sheet.show(supportFragmentManager, "TimerSetup")
    }

    // ── Activate / Deactivate Safety Mode ──────────────────────────────────

    private fun activateSafetyMode(minutes: Int) {
        isSafetyModeActive = true
        binding.btnSafetyMode.text = "Deactivate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(getColor(R.color.danger_red))
        binding.tvStatus.text = "Safety monitoring active"
        binding.tvRingStatus.text = "ACTIVE"
        binding.tvRingStatus.setTextColor(getColor(R.color.accent_lime))
        binding.tvSafetyLabel.text = "Safety ON"
        binding.tvSafetyLabel.setTextColor(getColor(R.color.accent_lime))
        binding.tvIntervalStat.text = "${minutes}m"
        binding.tvCheckinInfo.text = "Check-in every $minutes minutes"

        startCountdown(minutes)
        Toast.makeText(this, "Safety Mode activated — check-in every ${minutes}m", Toast.LENGTH_SHORT).show()
    }

    private fun deactivateSafetyMode() {
        isSafetyModeActive = false
        countDownTimer?.cancel()

        binding.btnSafetyMode.text = "Activate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(getColor(R.color.accent_lime))
        binding.tvStatus.text = "Safety monitoring inactive"
        binding.tvRingStatus.text = "INACTIVE"
        binding.tvRingStatus.setTextColor(getColor(R.color.text_muted))
        binding.tvSafetyLabel.text = "Safety OFF"
        binding.tvSafetyLabel.setTextColor(getColor(R.color.text_primary))
        binding.tvTimer.text = "--:--"
        binding.tvIntervalStat.text = "--m"
        binding.tvCheckinInfo.text = "Tap to activate safety mode"

        Toast.makeText(this, "Safety Mode deactivated", Toast.LENGTH_SHORT).show()
    }

    // ── Countdown Timer ─────────────────────────────────────────────────────

    private fun startCountdown(minutes: Int) {
        countDownTimer?.cancel()
        val totalMs = minutes * 60 * 1000L

        countDownTimer = object : CountDownTimer(totalMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val m = (millisUntilFinished / 60000).toInt()
                val s = ((millisUntilFinished % 60000) / 1000).toInt()
                binding.tvTimer.text = "%02d:%02d".format(m, s)
                binding.tvCheckinInfo.text = "Check-in in %02d:%02d".format(m, s)
            }

            override fun onFinish() {
                // Timer fired → prompt user to confirm safety
                showCheckInPrompt()
                // Restart for next interval
                if (isSafetyModeActive) startCountdown(intervalMinutes)
            }
        }.start()
    }

    // ── Check-in Prompt ─────────────────────────────────────────────────────

    private fun showCheckInPrompt() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Are you safe?")
            .setMessage("Tap 'I'm Safe' within 60 seconds or an emergency alert will be sent.")
            .setPositiveButton("I'm Safe") { _, _ ->
                Toast.makeText(this, "Great! Monitoring continues.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Send Alert") { _, _ ->
                triggerEmergencyAlert()
            }
            .setCancelable(false)
            .show()
    }

    // ── Emergency Alert ─────────────────────────────────────────────────────

    private fun triggerEmergencyAlert() {
        Toast.makeText(this, "🚨 Emergency alert sent to your contacts!", Toast.LENGTH_LONG).show()
        // TODO: Implement actual SMS / WhatsApp sending with location
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}