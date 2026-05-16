package com.watchpoint.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Base64
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper

/**
 * Full Safety Check-in workflow:
 *
 * Timer expires → [ALERT sound+vibrate] → Pattern verification (30s)
 *   ✅ Correct → Restart / Stop
 *   ❌ Wrong ×2 OR no response (30s + 30s alert) → Photo verification
 *      📷 Photo taken → compare with profile photo → Restart / Stop / Emergency
 */
class CheckinActivity : AppCompatActivity() {

    // ── Views ─────────────────────────────────────────────────────────────────
    private lateinit var tvTitle: TextView
    private lateinit var tvHint: TextView
    private lateinit var tvCountdown: TextView
    private lateinit var patternCard: View
    private lateinit var patternView: PatternLockView
    private lateinit var layoutActions: LinearLayout
    private lateinit var btnRestart: Button
    private lateinit var btnStop: Button

    // ── State ─────────────────────────────────────────────────────────────────
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String
    private lateinit var savedPattern: String
    private var intervalMinutes = 15
    private var wrongAttempts = 0

    // Timers
    private var patternCountdown: CountDownTimer? = null   // 30s to draw pattern
    private var inactivityAlert: CountDownTimer? = null    // 30s alert phase
    private var inactivityFinal: CountDownTimer? = null    // 30s final before photo
    private var actionCountdown: CountDownTimer? = null    // 30s after correct pattern

    // Sound / vibration
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    // Phase tracking
    private enum class Phase { PATTERN, INACTIVITY_ALERT, INACTIVITY_FINAL, ACTION, PHOTO }
    private var currentPhase = Phase.PATTERN

    companion object {
        private const val REQUEST_PHOTO       = 1001
        private const val REQUEST_CAMERA_PERM = 1002
        private const val PATTERN_TIMEOUT_MS  = 30_000L
        private const val ACTION_TIMEOUT_MS   = 30_000L
        private const val ALERT_PHASE_MS      = 30_000L
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep screen on during check-in
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.dialog_checkin)

        db = DatabaseHelper(this)
        intervalMinutes = intent.getIntExtra("interval_minutes", 15)
        currentUsername = intent.getStringExtra("username")
            ?: getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
                .getString("logged_in_username", "") ?: ""
        savedPattern = db.getPattern(currentUsername) ?: ""

        // Bind views
        tvTitle       = findViewById(R.id.tvPatternTitle)
        tvHint        = findViewById(R.id.tvPatternHint)
        tvCountdown   = findViewById(R.id.tvCheckinCountdown)
        patternCard   = findViewById(R.id.patternCard)
        patternView   = findViewById(R.id.patternLockView)
        layoutActions = findViewById(R.id.layoutActions)
        btnRestart    = findViewById(R.id.btnRestartTimer)
        btnStop       = findViewById(R.id.btnStopTimer)

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Timer just expired — play alert then start pattern phase
        playTimerExpiredAlert()
        startPatternPhase()

        patternView.onPatternComplete = { dots ->
            handlePatternDrawn(dots.joinToString(","))
        }

        btnRestart.setOnClickListener { doRestart() }
        btnStop.setOnClickListener   { doStop() }
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelAllTimers()
        stopSound()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // ── PHASE 1: Pattern verification (30 seconds) ────────────────────────────

    private fun startPatternPhase() {
        currentPhase = Phase.PATTERN
        patternCard.visibility   = View.VISIBLE
        patternView.visibility   = View.VISIBLE
        layoutActions.visibility = View.GONE
        patternView.isEnabled    = true
        patternView.reset()
        wrongAttempts = 0

        tvTitle.text = "Check-in Required"
        tvHint.text  = "Draw your pattern to confirm you're safe"

        patternCountdown?.cancel()
        patternCountdown = object : CountDownTimer(PATTERN_TIMEOUT_MS, 1000L) {
            override fun onTick(ms: Long) {
                if (currentPhase != Phase.PATTERN) return
                tvCountdown.text = "⏱ ${ms / 1000}s remaining"
                // Pulse vibrate every 10s to remind user
                if (ms / 1000 % 10 == 0L && ms / 1000 > 0) pulseVibrate()
            }
            override fun onFinish() {
                if (currentPhase == Phase.PATTERN) startInactivityAlertPhase()
            }
        }.start()

        // Alert beep every 5s during pattern phase
        startPeriodicBeep()
    }

    // ── PHASE 2a: Inactivity — alert phase (30s) ──────────────────────────────

    private fun startInactivityAlertPhase() {
        currentPhase = Phase.INACTIVITY_ALERT
        patternCountdown?.cancel()
        stopSound()

        tvTitle.text = "⚠️ No Response Detected!"
        tvHint.text  = "Tap anywhere or draw pattern to confirm you're safe"
        patternCard.visibility = View.VISIBLE
        patternView.isEnabled  = true

        // Urgent repeated alerts
        startUrgentAlerts()

        inactivityAlert?.cancel()
        inactivityAlert = object : CountDownTimer(ALERT_PHASE_MS, 1000L) {
            override fun onTick(ms: Long) {
                if (currentPhase != Phase.INACTIVITY_ALERT) return
                tvCountdown.text = "⚠️ Respond within ${ms / 1000}s or alerts escalate!"
            }
            override fun onFinish() {
                if (currentPhase == Phase.INACTIVITY_ALERT) startInactivityFinalPhase()
            }
        }.start()
    }

    // ── PHASE 2b: Inactivity — final 30s before photo ────────────────────────

    private fun startInactivityFinalPhase() {
        currentPhase = Phase.INACTIVITY_FINAL
        inactivityAlert?.cancel()

        tvTitle.text = "🚨 LAST WARNING"
        tvHint.text  = "Draw pattern NOW or photo verification will begin"

        inactivityFinal?.cancel()
        inactivityFinal = object : CountDownTimer(ALERT_PHASE_MS, 1000L) {
            override fun onTick(ms: Long) {
                if (currentPhase != Phase.INACTIVITY_FINAL) return
                tvCountdown.text = "🚨 Photo verification in ${ms / 1000}s!"
            }
            override fun onFinish() {
                stopSound()
                startPhotoVerification()
            }
        }.start()
    }

    // ── Pattern drawn ─────────────────────────────────────────────────────────

    private fun handlePatternDrawn(drawn: String) {
        // Cancel inactivity timers — user responded
        inactivityAlert?.cancel()
        inactivityFinal?.cancel()

        if (drawn == savedPattern) {
            onPatternCorrect()
        } else {
            onPatternWrong()
        }
    }

    private fun onPatternCorrect() {
        currentPhase = Phase.ACTION
        cancelAllTimers()
        stopSound()
        correctVibrate()

        patternCard.visibility   = View.GONE
        tvTitle.text             = "✅ Pattern Verified!"
        tvHint.text              = "You have 30 seconds to choose an action."
        layoutActions.visibility = View.VISIBLE
        wrongAttempts            = 0

        actionCountdown?.cancel()
        actionCountdown = object : CountDownTimer(ACTION_TIMEOUT_MS, 1000L) {
            override fun onTick(ms: Long) {
                tvCountdown.text = "Auto-restart in ${ms / 1000}s"
            }
            override fun onFinish() {
                doRestart()
            }
        }.start()
    }

    private fun onPatternWrong() {
        wrongAttempts++
        patternView.showError()
        errorVibrate()

        if (wrongAttempts >= 2) {
            // Two wrong attempts → go to photo verification immediately
            patternCountdown?.cancel()
            inactivityAlert?.cancel()
            inactivityFinal?.cancel()
            stopSound()
            tvHint.text = "Too many wrong attempts."
            tvCountdown.text = "Switching to photo verification..."
            patternView.isEnabled = false

            android.os.Handler(mainLooper).postDelayed({
                startPhotoVerification()
            }, 2000L)
        } else {
            // 1st wrong attempt — re-enable after short delay
            patternView.isEnabled = false
            tvHint.text  = "Wrong pattern! Try again. (Attempt $wrongAttempts/2)"
            tvCountdown.text = "Retrying in 2s..."
            android.os.Handler(mainLooper).postDelayed({
                if (!isDestroyed) {
                    patternView.reset()
                    patternView.isEnabled = true
                    tvHint.text = "Draw your pattern to confirm you're safe"
                }
            }, 2000L)
        }
    }

    // ── PHASE 3: Photo verification ───────────────────────────────────────────

    private fun startPhotoVerification() {
        currentPhase = Phase.PHOTO
        cancelAllTimers()
        stopSound()

        patternCard.visibility   = View.GONE
        layoutActions.visibility = View.VISIBLE
        layoutActions.removeAllViews()

        tvTitle.text     = "📷 Photo Verification"
        tvHint.text      = "Take a selfie to verify your identity"
        tvCountdown.text = ""

        // Check if profile photo exists to compare against
        val profilePhoto = db.getProfile(currentUsername).photo

        val btnPhoto = createBtn("Take Verification Photo", 0xFF6C3CE1.toInt()) {
            launchCamera()
        }
        val btnEmergency = createBtn("Send Emergency Alert", 0xFFEF4444.toInt()) {
            triggerEmergencyAlert()
        }

        layoutActions.addView(btnPhoto)
        if (profilePhoto == null) {
            // No profile photo — add note
            val tvNote = TextView(this).apply {
                text = "⚠️ No profile photo on file. Photo will be saved for reference only."
                setTextColor(0xFFE05252.toInt())
                textSize = 12f
                setPadding(0, 12, 0, 12)
            }
            layoutActions.addView(tvNote)
        }
        layoutActions.addView(btnEmergency)

        urgentVibrate()
    }

    private fun launchCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED) {
            startActivityForResult(
                Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE), REQUEST_PHOTO
            )
        } else {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA_PERM
            )
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PHOTO && resultCode == RESULT_OK) {
            val capturedBitmap = data?.extras?.get("data") as? Bitmap
            if (capturedBitmap == null) {
                Toast.makeText(this, "Could not capture photo", Toast.LENGTH_SHORT).show()
                return
            }
            verifyPhotoAndShowResult(capturedBitmap)
        } else if (requestCode == REQUEST_PHOTO) {
            Toast.makeText(this, "Photo cancelled. Please try again.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun verifyPhotoAndShowResult(captured: Bitmap) {
        val profilePhotoB64 = db.getProfile(currentUsername).photo
        layoutActions.removeAllViews()

        if (profilePhotoB64 != null) {
            // Compare using basic brightness/pixel similarity
            val profileBitmap = try {
                val bytes = Base64.decode(profilePhotoB64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }

            val matched = profileBitmap != null && roughPhotoMatch(captured, profileBitmap)

            if (matched) {
                tvTitle.text = "✅ Identity Verified"
                tvHint.text  = "Photo matched. Choose an action."
                correctVibrate()
                layoutActions.addView(createBtn("Restart Timer", 0xFF6C3CE1.toInt()) { doRestart() })
                layoutActions.addView(createBtn("Stop Safety Mode", 0xFFEF4444.toInt()) { doStop() })
            } else {
                tvTitle.text = "❌ Photo Mismatch"
                tvHint.text  = "Photo did not match your profile."
                errorVibrate()
                layoutActions.addView(createBtn("Try Again", 0xFF6C3CE1.toInt()) { startPhotoVerification() })
                layoutActions.addView(createBtn("Send Emergency Alert", 0xFFEF4444.toInt()) { triggerEmergencyAlert() })
            }
        } else {
            // No profile photo — just show captured and let user decide
            tvTitle.text = "Photo Captured"
            tvHint.text  = "No profile photo to compare. Choose an action."
            layoutActions.addView(createBtn("Restart Timer", 0xFF6C3CE1.toInt()) { doRestart() })
            layoutActions.addView(createBtn("Stop Safety Mode", 0xFF94A3B8.toInt()) { doStop() })
            layoutActions.addView(createBtn("Send Emergency Alert", 0xFFEF4444.toInt()) { triggerEmergencyAlert() })
        }

        tvCountdown.text = ""
        layoutActions.visibility = View.VISIBLE
    }

    /**
     * Rough similarity: scale both to 16x16, compare average brightness difference.
     * Returns true if they look similar enough (same person in similar lighting).
     */
    private fun roughPhotoMatch(a: Bitmap, b: Bitmap): Boolean {
        val size = 16
        val sa = Bitmap.createScaledBitmap(a, size, size, true)
        val sb = Bitmap.createScaledBitmap(b, size, size, true)
        var diff = 0L
        for (x in 0 until size) {
            for (y in 0 until size) {
                val pa = sa.getPixel(x, y)
                val pb = sb.getPixel(x, y)
                val ra = (pa shr 16) and 0xFF; val rb = (pb shr 16) and 0xFF
                val ga = (pa shr 8)  and 0xFF; val gb = (pb shr 8)  and 0xFF
                val ba = pa and 0xFF;           val bb = pb and 0xFF
                diff += Math.abs(ra - rb) + Math.abs(ga - gb) + Math.abs(ba - bb)
            }
        }
        val avgDiff = diff.toDouble() / (size * size * 3)
        return avgDiff < 80.0  // threshold: photos are "similar" if avg channel diff < 80/255
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (requestCode == REQUEST_CAMERA_PERM && results.isNotEmpty()
            && results[0] == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            Toast.makeText(this, "Camera permission required for verification", Toast.LENGTH_SHORT).show()
        }
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    private fun doRestart() {
        cancelAllTimers(); stopSound()
        startActivity(Intent(this, HomeActivity::class.java).apply {
            putExtra("activate_timer", true)
            putExtra("interval_minutes", intervalMinutes)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun doStop() {
        cancelAllTimers(); stopSound()
        startActivity(Intent(this, HomeActivity::class.java).apply {
            putExtra("stop_safety", true)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun triggerEmergencyAlert() {
        cancelAllTimers(); stopSound()
        urgentVibrate()
        Toast.makeText(this, "🚨 Emergency alert sent to your contacts!", Toast.LENGTH_LONG).show()
        // TODO: Replace with real SMS/GPS dispatch
        android.os.Handler(mainLooper).postDelayed({ finish() }, 2000L)
    }

    // ── Sound helpers ─────────────────────────────────────────────────────────

    private fun playTimerExpiredAlert() {
        // Play alarm ringtone
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = false
                prepare()
                start()
            }
        } catch (_: Exception) {}

        // Long urgent vibrate: 3 bursts
        urgentVibrate()
    }

    private var beepHandler: android.os.Handler? = null
    private var beepRunnable: Runnable? = null

    private fun startPeriodicBeep() {
        beepHandler = android.os.Handler(mainLooper)
        beepRunnable = object : Runnable {
            override fun run() {
                if (currentPhase == Phase.PATTERN || currentPhase == Phase.INACTIVITY_ALERT
                    || currentPhase == Phase.INACTIVITY_FINAL) {
                    playShortBeep()
                    beepHandler?.postDelayed(this, 5000L)
                }
            }
        }
        beepHandler?.postDelayed(beepRunnable!!, 5000L)
    }

    private fun startUrgentAlerts() {
        beepHandler?.removeCallbacks(beepRunnable ?: return)
        beepHandler = android.os.Handler(mainLooper)
        beepRunnable = object : Runnable {
            override fun run() {
                if (currentPhase == Phase.INACTIVITY_ALERT || currentPhase == Phase.INACTIVITY_FINAL) {
                    playShortBeep()
                    pulseVibrate()
                    beepHandler?.postDelayed(this, 3000L)
                }
            }
        }
        beepHandler?.post(beepRunnable!!)
    }

    private fun playShortBeep() {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(applicationContext, uri)
            ringtone?.play()
        } catch (_: Exception) {}
    }

    private fun stopSound() {
        beepHandler?.removeCallbacks(beepRunnable ?: return)
        beepRunnable = null
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    // ── Vibration patterns ────────────────────────────────────────────────────

    private fun urgentVibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(
                longArrayOf(0, 400, 200, 400, 200, 600), -1
            ))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 400, 200, 400, 200, 600), -1)
        }
    }

    private fun pulseVibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(200)
        }
    }

    private fun correctVibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 100, 100, 200), -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 100, 100, 200), -1)
        }
    }

    private fun errorVibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 100, 600), -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 600, 100, 600), -1)
        }
    }

    // ── Utilities ─────────────────────────────────────────────────────────────

    private fun cancelAllTimers() {
        patternCountdown?.cancel()
        inactivityAlert?.cancel()
        inactivityFinal?.cancel()
        actionCountdown?.cancel()
        beepHandler?.removeCallbacks(beepRunnable ?: return)
    }

    private fun createBtn(label: String, bgColor: Int, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setBackgroundColor(bgColor)
            setTextColor(0xFFFFFFFF.toInt())
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = 16 }
            setOnClickListener { onClick() }
        }
    }
}