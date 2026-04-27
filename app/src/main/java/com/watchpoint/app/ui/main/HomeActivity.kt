package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Base64
import android.view.View
import android.widget.Toast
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

    /** The currently-logged-in username — all DB queries use this key. */
    private lateinit var currentUsername: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)

        //  Resolve current user — never fall back to shared/global data
        currentUsername = prefs.getString("logged_in_username", "") ?: ""
        if (currentUsername.isEmpty()) {
            // Safety: no user logged in → go to login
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
        // Sign Out (top-right)
        binding.tvLogout.setOnClickListener { logout() }

        // Bottom nav — Home (already here, no-op)
        binding.navHome.setOnClickListener { /* already on home */ }

        // Bottom nav — Profile
        binding.navProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Bottom nav — Edit Password
        binding.navEditPassword.setOnClickListener {
            startActivity(Intent(this, EditPasswordActivity::class.java))
        }

        // Centre FAB — Emergency
        binding.btnEmergency.setOnClickListener { triggerEmergency() }

        // Profile avatar (tapping avatar also goes to profile)
        // Note: ivProfileIcon is now the avatar in the top bar (removed in new layout)
        // Safety mode toggle
        binding.btnSafetyMode.setOnClickListener {
            if (isSafetyModeActive) deactivateSafetyMode()
            else showTimerSetup()
        }
    }

    private fun refreshUI() {
        // Load name from DB for this specific user
        val profile = db.getProfile(currentUsername)
        val displayName = if (profile.name.isNotBlank()) profile.name else currentUsername

        binding.tvWelcome.text = "Hello, $displayName 👋"

        // Contact count from DB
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

    // ─── ACTIVATE / DEACTIVATE ────────────────────────────────────────────────

    private fun activateSafetyMode(minutes: Int) {
        isSafetyModeActive = true
        totalMs = minutes * 60 * 1000L

        binding.btnSafetyMode.text = "Deactivate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(getColor(R.color.danger_red))
        binding.btnSafetyMode.setTextColor(getColor(R.color.white))
        binding.tvStatus.text = "Safety monitoring active"
        binding.tvRingStatus.text = "ACTIVE"
        binding.tvRingStatus.setTextColor(0xFF4A9EF2.toInt())
        binding.tvSafetyLabel.text = "Safety ON"
        binding.tvSafetyLabel.setTextColor(0xFF4A9EF2.toInt())
        binding.tvIntervalStat.text = "${minutes}m"
        binding.countdownRing.isActive = true

        startCountdown(totalMs)
        Toast.makeText(this, "Safety Mode ON (${minutes}m)", Toast.LENGTH_SHORT).show()
    }

    private fun deactivateSafetyMode() {
        isSafetyModeActive = false
        countDownTimer?.cancel()

        binding.btnSafetyMode.text = "Activate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(0xFF4A9EF2.toInt())
        binding.btnSafetyMode.setTextColor(getColor(R.color.bg_primary))
        binding.tvStatus.text = "Safety monitoring inactive"
        binding.tvRingStatus.text = "INACTIVE"
        binding.tvRingStatus.setTextColor(getColor(R.color.text_muted))
        binding.tvSafetyLabel.text = "Safety OFF"
        binding.tvSafetyLabel.setTextColor(getColor(R.color.text_primary))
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
        Toast.makeText(this, "🚨 Emergency alert sent!", Toast.LENGTH_LONG).show()
        // TODO: SMS + GPS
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