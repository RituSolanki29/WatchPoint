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
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private var countDownTimer: CountDownTimer? = null

    private var isSafetyModeActive = false
    private var intervalMinutes = 15
    private var totalMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        setupUI()
        handleIncomingIntents()
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
    }

    // ───────────────── UI SETUP ─────────────────

    private fun setupUI() {

        // Logout
        binding.tvLogout.setOnClickListener {
            countDownTimer?.cancel()
            prefs.edit().putBoolean("is_logged_in", false).apply()

            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }

        // Profile
        binding.ivProfileIcon.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Safety button
        binding.btnSafetyMode.setOnClickListener {
            if (isSafetyModeActive) deactivateSafetyMode()
            else showTimerSetup()
        }

        // Emergency
        binding.btnEmergency.setOnClickListener {
            triggerEmergency()
        }
    }

    private fun refreshUI() {

        val name = prefs.getString("name", null)
        val displayName = if (!name.isNullOrBlank()) name else "there"

        binding.tvWelcome.text = "Hello, $displayName 👋"
        binding.tvAvatarInitials.text = displayName.take(2).uppercase()

        loadProfilePhoto()

        val contactCount = (0..9).count {
            !prefs.getString("contact${it}_name", "").isNullOrBlank()
        }
        binding.tvContactCount.text = contactCount.toString()
    }

    private fun loadProfilePhoto() {
        val b64 = prefs.getString("profile_photo", null)

        if (b64 != null) {
            try {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)

                binding.ivProfilePhoto.setImageBitmap(bmp)
                binding.ivProfilePhoto.visibility = View.VISIBLE
                binding.tvAvatarInitials.visibility = View.GONE

            } catch (e: Exception) {
                binding.ivProfilePhoto.visibility = View.GONE
                binding.tvAvatarInitials.visibility = View.VISIBLE
            }
        } else {
            binding.ivProfilePhoto.visibility = View.GONE
            binding.tvAvatarInitials.visibility = View.VISIBLE
        }
    }

    // ───────────────── TIMER SETUP ─────────────────

    private fun showTimerSetup() {
        TimerSetupBottomSheet { minutes ->
            intervalMinutes = minutes

            val hasPattern = !prefs.getString("pattern_lock", "").isNullOrBlank()

            if (hasPattern) {
                activateSafetyMode(minutes)
            } else {
                startActivity(Intent(this, PatternSetupActivity::class.java).apply {
                    putExtra("interval_minutes", minutes)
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

    // ───────────────── ACTIVATE / DEACTIVATE ─────────────────

    private fun activateSafetyMode(minutes: Int) {
        isSafetyModeActive = true
        totalMs = minutes * 60 * 1000L

        binding.btnSafetyMode.text = "Deactivate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(getColor(R.color.danger_red))
        binding.tvStatus.text = "Safety monitoring active"
        binding.tvRingStatus.text = "ACTIVE"
        binding.tvSafetyLabel.text = "Safety ON"
        binding.tvIntervalStat.text = "${minutes}m"
        binding.countdownRing.isActive = true

        startCountdown(totalMs)

        Toast.makeText(this, "Safety Mode ON (${minutes}m)", Toast.LENGTH_SHORT).show()
    }

    private fun deactivateSafetyMode() {
        isSafetyModeActive = false
        countDownTimer?.cancel()

        binding.btnSafetyMode.text = "Activate Safety Mode"
        binding.btnSafetyMode.setBackgroundColor(getColor(R.color.accent_lime))
        binding.tvStatus.text = "Safety monitoring inactive"
        binding.tvRingStatus.text = "INACTIVE"
        binding.tvSafetyLabel.text = "Safety OFF"
        binding.tvTimer.text = "--:--"
        binding.tvIntervalStat.text = "--m"
        binding.tvCheckinInfo.text = "Tap to activate safety mode"

        binding.countdownRing.setProgress(1f)
        binding.countdownRing.isActive = false

        Toast.makeText(this, "Safety Mode OFF", Toast.LENGTH_SHORT).show()
    }

    // ───────────────── COUNTDOWN ─────────────────

    private fun startCountdown(durationMs: Long) {
        countDownTimer?.cancel()

        countDownTimer = object : CountDownTimer(durationMs, 1000L) {

            override fun onTick(ms: Long) {

                val m = (ms / 60000).toInt()
                val s = ((ms % 60000) / 1000).toInt()

                binding.tvTimer.text = "%02d:%02d".format(m, s)
                binding.tvCheckinInfo.text = "Next check-in in %02d:%02d".format(m, s)

                val progress = ms.toFloat() / totalMs
                binding.countdownRing.setProgress(progress)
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
        })
    }

    // ───────────────── EMERGENCY ─────────────────

    private fun triggerEmergency() {
        Toast.makeText(this, "🚨 Emergency alert sent!", Toast.LENGTH_LONG).show()
        // TODO: SMS + Location
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}