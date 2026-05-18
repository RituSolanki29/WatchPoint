package com.watchpoint.app.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.telephony.SmsManager
import android.util.Base64
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper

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
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var currentUsername: String
    private lateinit var savedPattern: String
    private var intervalMinutes = 15
    private var wrongAttempts = 0

    // Timers
    private var patternCountdown: CountDownTimer? = null
    private var inactivityAlert: CountDownTimer? = null
    private var inactivityFinal: CountDownTimer? = null
    private var actionCountdown: CountDownTimer? = null
    private var photoCountdown: CountDownTimer? = null

    // Sound / vibration
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var beepHandler: android.os.Handler? = null
    private var beepRunnable: Runnable? = null

    // Phase tracking
    private enum class Phase { PATTERN, INACTIVITY_ALERT, INACTIVITY_FINAL, ACTION, PHOTO }
    private var currentPhase = Phase.PATTERN

    companion object {
        private const val REQUEST_PHOTO       = 1001
        private const val REQUEST_CAMERA_PERM = 1002
        private const val REQUEST_SMS_PERM    = 1003
        private const val REQUEST_LOC_PERM    = 1004
        private const val PATTERN_TIMEOUT_MS  = 30_000L
        private const val ACTION_TIMEOUT_MS   = 30_000L
        private const val ALERT_PHASE_MS      = 30_000L
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.dialog_checkin)

        db = DatabaseHelper(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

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

    // ── PHASE 1: Pattern verification ─────────────────────────────────────────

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
                if (ms / 1000 % 10 == 0L && ms / 1000 > 0) pulseVibrate()
            }
            override fun onFinish() {
                if (currentPhase == Phase.PATTERN) startInactivityAlertPhase()
            }
        }.start()

        startPeriodicBeep()
    }

    // ── PHASE 2a: Inactivity alert phase ──────────────────────────────────────

    private fun startInactivityAlertPhase() {
        currentPhase = Phase.INACTIVITY_ALERT
        patternCountdown?.cancel()
        stopSound()

        tvTitle.text = "⚠️ No Response Detected!"
        tvHint.text  = "Draw pattern to confirm you're safe"
        patternCard.visibility = View.VISIBLE
        patternView.isEnabled  = true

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

    // ── PHASE 2b: Final warning ───────────────────────────────────────────────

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
        inactivityAlert?.cancel()
        inactivityFinal?.cancel()

        if (drawn == savedPattern) onPatternCorrect() else onPatternWrong()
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
        btnRestart.visibility    = View.VISIBLE
        btnStop.visibility       = View.VISIBLE
        wrongAttempts            = 0

        actionCountdown?.cancel()
        actionCountdown = object : CountDownTimer(ACTION_TIMEOUT_MS, 1000L) {
            override fun onTick(ms: Long) {
                tvCountdown.text = "Auto-restart in ${ms / 1000}s"
            }
            override fun onFinish() { doRestart() }
        }.start()
    }

    private fun onPatternWrong() {
        wrongAttempts++
        patternView.showError()
        errorVibrate()

        if (wrongAttempts >= 2) {
            patternCountdown?.cancel()
            inactivityAlert?.cancel()
            inactivityFinal?.cancel()
            stopSound()
            tvHint.text      = "Too many wrong attempts."
            tvCountdown.text = "Switching to photo verification..."
            patternView.isEnabled = false

            android.os.Handler(mainLooper).postDelayed({
                startPhotoVerification()
            }, 2000L)
        } else {
            patternView.isEnabled = false
            tvHint.text      = "Wrong pattern! Try again. (Attempt $wrongAttempts/2)"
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
        tvCountdown.text = "⏱ 30s to complete or alert is sent"

        val profilePhoto = db.getProfile(currentUsername).photo

        val btnPhoto = createBtn("Take Verification Photo", 0xFF6C3CE1.toInt()) {
            // Cancel countdown while camera is open
            photoCountdown?.cancel()
            launchCamera()
        }
        val btnEmergency = createBtn("Send Emergency Alert", 0xFFEF4444.toInt()) {
            triggerEmergencyAlert()
        }

        layoutActions.addView(btnPhoto)

        if (profilePhoto == null) {
            val tvNote = TextView(this).apply {
                text = "⚠️ No profile photo on file. Photo saved for reference only."
                setTextColor(0xFFE05252.toInt())
                textSize = 12f
                setPadding(0, 12, 0, 12)
            }
            layoutActions.addView(tvNote)
        }

        layoutActions.addView(btnEmergency)
        urgentVibrate()

        // 30 second countdown — auto trigger emergency if no response
        photoCountdown?.cancel()
        photoCountdown = object : CountDownTimer(30_000L, 1000L) {
            override fun onTick(ms: Long) {
                if (currentPhase != Phase.PHOTO) return
                tvCountdown.text = "⏱ ${ms / 1000}s to take photo or alert is sent"
                // Urgent pulse every 10s
                if (ms / 1000 % 10 == 0L && ms / 1000 > 0) urgentVibrate()
            }
            override fun onFinish() {
                if (currentPhase == Phase.PHOTO) {
                    tvCountdown.text = "⏱ Time's up!"
                    triggerEmergencyAlert()
                }
            }
        }.start()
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
        if (requestCode == REQUEST_PHOTO) {
            if (resultCode == RESULT_OK) {
                val photo = data?.extras?.get("data") as? Bitmap
                if (photo == null) {
                    Toast.makeText(this, "Could not capture photo. Try again.",
                        Toast.LENGTH_SHORT).show()
                    return
                }
                verifyPhotoAndShowResult(photo)
            } else {
                // Photo cancelled → emergency
                Toast.makeText(this,
                    "Photo cancelled. Sending emergency alert.",
                    Toast.LENGTH_SHORT).show()
                triggerEmergencyAlert()
            }
        }
    }

    private fun verifyPhotoAndShowResult(captured: Bitmap) {
        val profilePhotoB64 = db.getProfile(currentUsername).photo
        layoutActions.removeAllViews()

        if (profilePhotoB64 != null) {
            val profileBitmap = try {
                val bytes = Base64.decode(profilePhotoB64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) { null }

            val matched = profileBitmap != null && roughPhotoMatch(captured, profileBitmap)

            if (matched) {
                tvTitle.text = "✅ Identity Verified"
                tvHint.text  = "Photo matched. Choose an action."
                tvCountdown.text = ""
                correctVibrate()
                layoutActions.addView(createBtn("Restart Timer",      0xFF6C3CE1.toInt()) { doRestart() })
                layoutActions.addView(createBtn("Stop Safety Mode",   0xFFEF4444.toInt()) { doStop() })
            } else {
                tvTitle.text     = "❌ Photo Mismatch"
                tvHint.text      = "Photo did not match your profile. Sending emergency alert."
                tvCountdown.text = ""
                errorVibrate()
                // Auto trigger after short delay so user can read the message
                android.os.Handler(mainLooper).postDelayed({
                    triggerEmergencyAlert()
                }, 2000L)
            }
        } else {
            // No profile photo — give benefit of doubt
            tvTitle.text     = "Photo Captured"
            tvHint.text      = "No profile photo to compare. Choose an action."
            tvCountdown.text = ""
            layoutActions.addView(createBtn("Restart Timer",    0xFF6C3CE1.toInt()) { doRestart() })
            layoutActions.addView(createBtn("Stop Safety Mode", 0xFF94A3B8.toInt()) { doStop() })
            layoutActions.addView(createBtn("Send Emergency Alert", 0xFFEF4444.toInt()) { triggerEmergencyAlert() })
        }

        layoutActions.visibility = View.VISIBLE
    }

    private fun roughPhotoMatch(a: Bitmap, b: Bitmap): Boolean {
        val size = 16
        val sa = Bitmap.createScaledBitmap(a, size, size, true)
        val sb = Bitmap.createScaledBitmap(b, size, size, true)
        var diff = 0L
        for (x in 0 until size) {
            for (y in 0 until size) {
                val pa = sa.getPixel(x, y); val pb = sb.getPixel(x, y)
                val ra = (pa shr 16) and 0xFF; val rb = (pb shr 16) and 0xFF
                val ga = (pa shr 8)  and 0xFF; val gb = (pb shr 8)  and 0xFF
                val ba = pa and 0xFF;           val bb = pb and 0xFF
                diff += Math.abs(ra - rb) + Math.abs(ga - gb) + Math.abs(ba - bb)
            }
        }
        val avgDiff = diff.toDouble() / (size * size * 3)
        android.util.Log.d("FACE_COMPARE", "Avg pixel diff: $avgDiff (threshold: 80)")
        return avgDiff < 80.0
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, results: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        when (requestCode) {
            REQUEST_CAMERA_PERM -> {
                if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                    launchCamera()
                } else {
                    Toast.makeText(this,
                        "Camera permission required for verification",
                        Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_SMS_PERM -> {
                if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                    getLocationAndSendSms()
                } else {
                    Toast.makeText(this,
                        "SMS permission denied. Alert not sent.",
                        Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            REQUEST_LOC_PERM -> {
                if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                    getLocationAndSendSms()
                } else {
                    sendEmergencySms(null)
                }
            }
        }
    }

    // ── Emergency alert — real SMS + GPS ─────────────────────────────────────

    private fun triggerEmergencyAlert() {
        cancelAllTimers()
        stopSound()
        urgentVibrate()

        tvTitle.text     = "🚨 Sending Alert..."
        tvHint.text      = "Notifying your emergency contacts"
        tvCountdown.text = ""
        layoutActions.visibility   = View.GONE
        patternCard.visibility     = View.GONE

        // Check SMS permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.SEND_SMS), REQUEST_SMS_PERM
            )
            return
        }

        // Check location permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION),
                REQUEST_LOC_PERM
            )
            return
        }

        getLocationAndSendSms()
    }

    @SuppressLint("MissingPermission")
    private fun getLocationAndSendSms() {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location -> sendEmergencySms(location) }
            .addOnFailureListener { sendEmergencySms(null) }
    }

    private fun sendEmergencySms(location: Location?) {
        val contacts = db.getContacts(currentUsername)

        if (contacts.isEmpty()) {
            Toast.makeText(this,
                "No emergency contacts found! Please add contacts first.",
                Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val profile     = db.getProfile(currentUsername)
        val displayName = profile.name.ifBlank { currentUsername }

        val message = if (location != null) {
            val lat      = location.latitude
            val lng      = location.longitude
            val mapsLink = "https://maps.google.com/?q=$lat,$lng"
            "🚨 EMERGENCY ALERT - WatchPoint\n" +
                    "User: $displayName (@$currentUsername)\n" +
                    "did not respond to safety check-in.\n\n" +
                    "📍 Location:\nLat: $lat\nLng: $lng\n" +
                    "Maps: $mapsLink\n\n" +
                    "Please check on them immediately."
        } else {
            "🚨 EMERGENCY ALERT - WatchPoint\n" +
                    "User: $displayName (@$currentUsername)\n" +
                    "did not respond to safety check-in.\n\n" +
                    "📍 Location unavailable.\n\n" +
                    "Please check on them immediately."
        }

        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            requireNotNull(getSystemService(SmsManager::class.java))
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        }

        var sentCount = 0
        contacts.forEach { contact ->
            try {
                if (contact.phone.isNotBlank()) {
                    val parts = smsManager.divideMessage(message)
                    smsManager.sendMultipartTextMessage(
                        contact.phone, null, parts, null, null
                    )
                    sentCount++
                    android.util.Log.d("SMS_SEND", "Sent to ${contact.name} at ${contact.phone}")
                }
            } catch (e: Exception) {
                android.util.Log.e("SMS_SEND", "Failed for ${contact.name}: ${e.message}")
            }
        }

        val resultMsg = if (sentCount > 0)
            "🚨 Alert sent to $sentCount contact(s)!"
        else
            "⚠️ No valid contacts to alert."

        Toast.makeText(this, resultMsg, Toast.LENGTH_LONG).show()
        finish()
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

    // ── Sound helpers ─────────────────────────────────────────────────────────

    private fun playTimerExpiredAlert() {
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
        urgentVibrate()
    }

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
                if (currentPhase == Phase.INACTIVITY_ALERT
                    || currentPhase == Phase.INACTIVITY_FINAL) {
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
            RingtoneManager.getRingtone(applicationContext, uri)?.play()
        } catch (_: Exception) {}
    }

    private fun stopSound() {
        beepHandler?.removeCallbacks(beepRunnable ?: return)
        beepRunnable = null
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
    }

    // ── Vibration ─────────────────────────────────────────────────────────────

    private fun urgentVibrate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(
                longArrayOf(0, 400, 200, 400, 200, 600), -1))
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
        photoCountdown?.cancel()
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