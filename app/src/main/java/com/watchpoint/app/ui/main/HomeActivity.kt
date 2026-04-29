package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper

    private var countDownTimer: CountDownTimer? = null
    private var isSafetyModeActive = false
    private var intervalMinutes = 15
    private var totalMs = 0L

    private lateinit var currentUsername: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)

        currentUsername = prefs.getString("logged_in_username", "") ?: ""
        if (currentUsername.isEmpty()) {
            logout()
            return
        }

        setupUI()
        handleIncomingIntents()
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
    }

    // ─── UI SETUP ─────────────────────────────────────────────────────────────

    private fun setupUI() {
        binding.tvLogout.setOnClickListener { logout() }
        binding.navHome.setOnClickListener { /* already on home */ }
        binding.navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        // Timer nav taps the safety mode button
        binding.navTimer.setOnClickListener {
            if (isSafetyModeActive) promptDeactivate()
            else showTimerSetup()
        }

        // Centre FAB — Emergency
        binding.btnEmergency.setOnClickListener { triggerEmergency() }

        // Safety mode toggle button
        binding.btnSafetyMode.setOnClickListener {
            if (isSafetyModeActive) promptDeactivate()
            else showTimerSetup()
        }
    }

    private fun refreshUI() {
        val profile = db.getProfile(currentUsername)
        val displayName = if (profile.name.isNotBlank()) profile.name else currentUsername
        binding.tvWelcome.text = "Hello, $displayName 👋"
        val contactCount = db.getContactCount(currentUsername)
        binding.tvContactCount.text = contactCount.toString()
    }

    // ─── TIMER ────────────────────────────────────────────────────────────────

    private fun showTimerSetup() {
        TimerSetupBottomSheet { minutes ->
            intervalMinutes = minutes
            val hasPattern = !db.getPattern(currentUsername).isNullOrBlank()
            if (hasPattern) {
                activateSafetyMode(minutes)
            } else {
                startActivity(Intent(this, PatternSetupActivity::class.java).apply {
                    putExtra("interval_minutes", minutes)
                    putExtra("username", currentUsername)
                })
            }
        }.show(supportFragmentManager, "TimerSetup")
    }

    private fun handleIncomingIntents() {
        if (intent.getBooleanExtra("activate_timer", false)) {
            intervalMinutes = intent.getIntExtra("interval_minutes", 15)
            activateSafetyMode(intervalMinutes)
        }
        if (intent.getBooleanExtra("stop_safety", false)) {
            deactivateSafetyMode()
        }
    }

    // ─── DEACTIVATION CONFIRMATION ────────────────────────────────────────────

    private fun promptDeactivate() {
        AlertDialog.Builder(this)
            .setTitle("Deactivate Safety Mode?")
            .setMessage("Are you sure you want to stop safety monitoring? Your pattern will be cleared.")
            .setPositiveButton("Yes, Deactivate") { _, _ -> deactivateSafetyMode() }
            .setNegativeButton("Keep Active", null)
            .show()
    }

    // ─── ACTIVATE / DEACTIVATE ────────────────────────────────────────────────

    private fun activateSafetyMode(minutes: Int) {
        isSafetyModeActive = true
        totalMs = minutes * 60 * 1000L

        binding.btnSafetyMode.text = "Deactivate Safety Mode"
        binding.btnSafetyMode.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFFEF4444.toInt())
        binding.tvStatus.text = "Safety monitoring active"
        binding.tvStatus.setTextColor(0xFF10B981.toInt())
        binding.tvRingStatus.text = "ACTIVE"
        binding.tvRingStatus.setTextColor(0xFF6C3CE1.toInt())
        binding.tvSafetyLabel.text = "Safety ON"
        binding.tvSafetyLabel.setTextColor(0xFF6C3CE1.toInt())
        binding.tvIntervalStat.text = "${minutes}m"
        binding.countdownRing.isActive = true

        startCountdown(totalMs)
        Toast.makeText(this, "Safety Mode ON (${minutes}m)", Toast.LENGTH_SHORT).show()
    }

    private fun deactivateSafetyMode() {
        isSafetyModeActive = false
        countDownTimer?.cancel()

        // Clear the saved pattern when timer is deactivated
        db.savePattern(currentUsername, "")

        binding.btnSafetyMode.text = "Activate Safety Mode"
        binding.btnSafetyMode.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFF6C3CE1.toInt())
        binding.tvStatus.text = "You're Secure"
        binding.tvStatus.setTextColor(0xFF10B981.toInt())
        binding.tvRingStatus.text = "INACTIVE"
        binding.tvRingStatus.setTextColor(0xFF94A3B8.toInt())
        binding.tvSafetyLabel.text = "Safety OFF"
        binding.tvSafetyLabel.setTextColor(0xFF1A1A2E.toInt())
        binding.tvTimer.text = "--:--"
        binding.tvIntervalStat.text = "--m"
        binding.tvCheckinInfo.text = "Tap button below to activate"
        binding.countdownRing.setProgress(1f)
        binding.countdownRing.isActive = false

        Toast.makeText(this, "Safety Mode OFF", Toast.LENGTH_SHORT).show()
    }

    // ─── COUNTDOWN ────────────────────────────────────────────────────────────

    private fun startCountdown(durationMs: Long) {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(ms: Long) {
                val m = (ms / 60000).toInt()
                val s = ((ms % 60000) / 1000).toInt()
                binding.tvTimer.text = "%02d:%02d".format(m, s)
                binding.tvCheckinInfo.text = "Next check-in in %02d:%02d".format(m, s)
                binding.countdownRing.setProgress(ms.toFloat() / totalMs)
                binding.countdownRing.isActive = true
            }

            override fun onFinish() {
                binding.countdownRing.setProgress(0f)
                binding.countdownRing.isActive = false
                if (isSafetyModeActive) launchCheckin()
            }
        }.start()
    }

    private fun launchCheckin() {
        startActivity(Intent(this, CheckinActivity::class.java).apply {
            putExtra("interval_minutes", intervalMinutes)
            putExtra("username", currentUsername)
        })
    }

    // ─── EMERGENCY ────────────────────────────────────────────────────────────

    private fun triggerEmergency() {
        AlertDialog.Builder(this)
            .setTitle("🚨 Send Emergency Alert?")
            .setMessage("This will notify your emergency contacts with your location. Continue?")
            .setPositiveButton("Send Alert") { _, _ ->
                Toast.makeText(this, "🚨 Emergency alert sent!", Toast.LENGTH_LONG).show()
                // TODO: SMS + GPS
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ─── LOGOUT ───────────────────────────────────────────────────────────────

    private fun logout() {
        countDownTimer?.cancel()
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("logged_in_username")
            .apply()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}