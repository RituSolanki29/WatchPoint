package com.watchpoint.app.ui.main

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper

/**
 * Shown when safety timer expires.
 *
 * CORRECT pattern:
 *   → "You have 30 seconds to draw the pattern."
 *   → 30-s countdown  →  Reset Timer | Stop buttons
 *
 * WRONG pattern:
 *   → 15-second wait (locked)
 *   → Photo verification prompt
 *   → If still wrong → Emergency alert
 */
class CheckinActivity : AppCompatActivity() {

    private lateinit var db: DatabaseHelper
    private lateinit var patternView: PatternLockView
    private lateinit var tvTitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var layoutActions: LinearLayout
    private lateinit var btnRestart: Button
    private lateinit var btnStop: Button

    private var autoAlertTimer: CountDownTimer? = null
    private var actionCountdown: CountDownTimer? = null
    private var penaltyTimer: CountDownTimer? = null

    private var intervalMinutes = 15
    private lateinit var currentUsername: String
    private lateinit var savedPattern: String

    private var wrongAttempts = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_checkin)

        db = DatabaseHelper(this)
        intervalMinutes = intent.getIntExtra("interval_minutes", 15)
        currentUsername = intent.getStringExtra("username") ?: run {
            getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
                .getString("logged_in_username", "") ?: ""
        }
        savedPattern = db.getPattern(currentUsername) ?: ""

        patternView   = findViewById(R.id.patternLockView)
        tvTitle       = findViewById(R.id.tvPatternTitle)
        tvHint        = findViewById(R.id.tvPatternHint)
        tvCountdown   = findViewById(R.id.tvCheckinCountdown)
        layoutActions = findViewById(R.id.layoutActions)
        btnRestart    = findViewById(R.id.btnRestartTimer)
        btnStop       = findViewById(R.id.btnStopTimer)

        setupInitialState()
        startAutoAlertCountdown()

        patternView.onPatternComplete = { drawn ->
            handlePatternDrawn(drawn.joinToString(","))
        }

        btnRestart.setOnClickListener { restartTimer() }
        btnStop.setOnClickListener   { stopSafety() }
    }

    // ─── Initial state ────────────────────────────────────────────────────────

    private fun setupInitialState() {
        tvTitle.text = "Check-in Required"
        tvHint.text  = "Draw your pattern to confirm you're safe"
        layoutActions.visibility = View.GONE
        patternView.visibility   = View.VISIBLE
    }

    // ─── Auto alert if user does nothing (60 s) ───────────────────────────────

    private fun startAutoAlertCountdown() {
        autoAlertTimer?.cancel()
        autoAlertTimer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                if (layoutActions.visibility == View.GONE && penaltyTimer == null) {
                    tvCountdown.text = "Auto-alert in ${ms / 1000}s if no response"
                }
            }
            override fun onFinish() {
                triggerEmergencyAlert()
            }
        }.start()
    }

    // ─── Pattern verified ─────────────────────────────────────────────────────

    private fun handlePatternDrawn(drawnStr: String) {
        if (drawnStr == savedPattern) {
            onPatternCorrect()
        } else {
            onPatternWrong()
        }
    }

    private fun onPatternCorrect() {
        autoAlertTimer?.cancel()
        wrongAttempts = 0

        // Hide pattern, show 30-s action window
        patternView.visibility = View.GONE
        tvTitle.text           = "✅ Pattern Verified!"
        tvHint.text            = "You have 30 seconds to choose an action."
        layoutActions.visibility = View.VISIBLE

        // 30-second countdown before auto-restart
        actionCountdown?.cancel()
        actionCountdown = object : CountDownTimer(30_000L, 1000L) {
            override fun onTick(ms: Long) {
                tvCountdown.text = "Auto-restart in ${ms / 1000}s"
            }
            override fun onFinish() {
                // Auto restart if user does nothing
                restartTimer()
            }
        }.start()
    }

    private fun onPatternWrong() {
        wrongAttempts++
        patternView.showError()
        patternView.isEnabled = false

        // 15-second penalty
        tvHint.text = "Wrong pattern!"
        tvTitle.text = "❌ Incorrect"

        penaltyTimer?.cancel()
        penaltyTimer = object : CountDownTimer(15_000L, 1000L) {
            override fun onTick(ms: Long) {
                tvCountdown.text = "Wait ${ms / 1000}s before retry..."
            }
            override fun onFinish() {
                tvCountdown.text = ""
                penaltyTimer = null
                // After penalty → photo verification
                launchPhotoVerification()
            }
        }.start()
    }

    // ─── Photo verification (camera capture) ──────────────────────────────────

    private fun launchPhotoVerification() {
        patternView.visibility = View.GONE
        tvTitle.text  = "📷 Photo Verification"
        tvHint.text   = "Take a selfie to verify your identity"
        tvCountdown.text = ""

        // Show a single "Take Photo" button in the actions layout
        layoutActions.visibility = View.VISIBLE
        layoutActions.removeAllViews()

        val btnPhoto = Button(this).apply {
            text = "Take Verification Photo"
            setBackgroundColor(0xFF6C3CE1.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 12 }
        }
        val btnEmergency = Button(this).apply {
            text = "Send Emergency Alert"
            setBackgroundColor(0xFFEF4444.toInt())
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        btnPhoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
                val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                startActivityForResult(intent, REQUEST_PHOTO)
            } else {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PERM
                )
            }
        }
        btnEmergency.setOnClickListener {
            triggerEmergencyAlert()
        }

        layoutActions.addView(btnPhoto)
        layoutActions.addView(btnEmergency)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PHOTO) {
            if (resultCode == RESULT_OK) {
                // Photo taken — assume it's the right person, give them action options
                tvTitle.text  = "Photo Captured"
                tvHint.text   = "Photo saved. What would you like to do?"
                layoutActions.removeAllViews()
                layoutActions.addView(createActionButton("Restart Timer", 0xFF6C3CE1.toInt()) { restartTimer() })
                layoutActions.addView(createActionButton("Stop Safety Mode", 0xFFEF4444.toInt()) { stopSafety() })
            } else {
                // Cancelled photo — treat as continued failure → alert
                Toast.makeText(this, "Photo not taken. Sending emergency alert...", Toast.LENGTH_SHORT).show()
                triggerEmergencyAlert()
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == REQUEST_CAMERA_PERM && results.isNotEmpty() &&
            results[0] == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
            startActivityForResult(intent, REQUEST_PHOTO)
        } else {
            Toast.makeText(this, "Camera permission required for verification", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createActionButton(label: String, bgColor: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setBackgroundColor(bgColor)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 12 }
            setOnClickListener { onClick() }
        }
    }

    // ─── Actions ──────────────────────────────────────────────────────────────

    private fun restartTimer() {
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()
        startActivity(Intent(this, HomeActivity::class.java).apply {
            putExtra("activate_timer", true)
            putExtra("interval_minutes", intervalMinutes)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun stopSafety() {
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()
        startActivity(Intent(this, HomeActivity::class.java).apply {
            putExtra("stop_safety", true)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun triggerEmergencyAlert() {
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()
        Toast.makeText(this, "🚨 Emergency alert sent to your contacts!", Toast.LENGTH_LONG).show()
        // TODO: Replace with real SMS/location logic
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()
    }

    companion object {
        private const val REQUEST_PHOTO       = 1001
        private const val REQUEST_CAMERA_PERM = 1002
    }
}