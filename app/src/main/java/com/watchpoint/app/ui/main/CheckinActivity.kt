package com.watchpoint.app.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.CountDownTimer
import android.telephony.SmsManager
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.DialogCheckinBinding

class CheckinActivity : AppCompatActivity() {

    private lateinit var binding: DialogCheckinBinding
    private lateinit var db: DatabaseHelper
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var autoAlertTimer: CountDownTimer? = null
    private var actionCountdown: CountDownTimer? = null
    private var penaltyTimer: CountDownTimer? = null

    private var intervalMinutes = 15
    private lateinit var currentUsername: String
    private lateinit var savedPattern: String
    private var wrongAttempts = 0

    companion object {
        private const val REQUEST_PHOTO       = 1001
        private const val REQUEST_CAMERA_PERM = 1002
        private const val REQUEST_SMS_PERM    = 1003
        private const val REQUEST_LOC_PERM    = 1004
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = DialogCheckinBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = DatabaseHelper(this)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        intervalMinutes = intent.getIntExtra("interval_minutes", 15)
        currentUsername = intent.getStringExtra("username")
            ?: getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
                .getString("logged_in_username", "") ?: ""
        savedPattern = db.getPattern(currentUsername) ?: ""

        setupInitialState()
        startAutoAlertCountdown()

        binding.patternLockView.onPatternComplete = { drawn ->
            handlePatternDrawn(drawn.joinToString(","))
        }

        binding.btnRestartTimer.setOnClickListener { restartTimer() }
        binding.btnStopTimer.setOnClickListener { stopSafety() }
        binding.btnTakePhoto.setOnClickListener { launchCamera() }
        binding.btnSendEmergency.setOnClickListener { triggerEmergencyAlert() }
        binding.btnTestCamera.setOnClickListener {
            showPhotoVerification()
        }
    }

    // ─── Initial state ────────────────────────────────────────────────────────

    private fun setupInitialState() {
        binding.tvPatternTitle.text = "Check-in Required"
        binding.tvPatternHint.text  = "Draw your pattern to confirm you're safe"
        binding.layoutActions.visibility       = View.GONE
        binding.patternLockView.visibility     = View.VISIBLE
        binding.btnTakePhoto.visibility        = View.GONE
        binding.btnSendEmergency.visibility    = View.GONE
        binding.btnRestartTimer.visibility     = View.GONE
        binding.btnStopTimer.visibility        = View.GONE
    }

    // ─── Auto alert countdown (60s if no response) ───────────────────────────

    private fun startAutoAlertCountdown() {
        autoAlertTimer?.cancel()
        autoAlertTimer = object : CountDownTimer(60_000L, 1000L) {
            override fun onTick(ms: Long) {
                if (binding.layoutActions.visibility == View.GONE) {
                    binding.tvCheckinCountdown.text =
                        "Auto-alert in ${ms / 1000}s if no response"
                }
            }
            override fun onFinish() { triggerEmergencyAlert() }
        }.start()
    }

    // ─── Pattern handling ─────────────────────────────────────────────────────

    private fun handlePatternDrawn(drawnStr: String) {
        if (drawnStr == savedPattern) onPatternCorrect() else onPatternWrong()
    }

    private fun onPatternCorrect() {
        autoAlertTimer?.cancel()
        wrongAttempts = 0
        binding.patternLockView.visibility = View.GONE
        binding.tvPatternTitle.text        = "✅ Pattern Verified!"
        binding.tvPatternHint.text         = "You have 30 seconds to choose an action."
        binding.layoutActions.visibility   = View.VISIBLE
        binding.btnRestartTimer.visibility = View.VISIBLE
        binding.btnStopTimer.visibility    = View.VISIBLE
        binding.btnTakePhoto.visibility    = View.GONE
        binding.btnSendEmergency.visibility = View.GONE

        actionCountdown?.cancel()
        actionCountdown = object : CountDownTimer(30_000L, 1000L) {
            override fun onTick(ms: Long) {
                binding.tvCheckinCountdown.text = "Auto-restart in ${ms / 1000}s"
            }
            override fun onFinish() { restartTimer() }
        }.start()
    }

    private fun onPatternWrong() {
        wrongAttempts++
        binding.patternLockView.showError()
        binding.patternLockView.isEnabled = false

        binding.tvPatternTitle.text = "❌ Wrong Pattern"
        binding.tvPatternHint.text  = "Incorrect pattern. Please wait..."

        penaltyTimer?.cancel()
        penaltyTimer = object : CountDownTimer(15_000L, 1000L) {
            override fun onTick(ms: Long) {
                binding.tvCheckinCountdown.text = "Wait ${ms / 1000}s before photo verification..."
            }
            override fun onFinish() {
                penaltyTimer = null
                showPhotoVerification()
            }
        }.start()
    }

    // ─── Photo verification (second tier) ────────────────────────────────────

    private fun showPhotoVerification() {
        binding.patternLockView.visibility  = View.GONE
        binding.tvPatternTitle.text         = "📷 Face Verification"
        binding.tvPatternHint.text          =
            "Pattern failed. Take a selfie to verify your identity."
        binding.tvCheckinCountdown.text     = ""
        binding.layoutActions.visibility    = View.VISIBLE
        binding.btnRestartTimer.visibility  = View.GONE
        binding.btnStopTimer.visibility     = View.GONE
        binding.btnTakePhoto.visibility     = View.VISIBLE
        binding.btnSendEmergency.visibility = View.VISIBLE
    }

    private fun launchCamera() {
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

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PHOTO) {
            if (resultCode == RESULT_OK) {
                // Photo taken — show restart/stop options
                binding.tvPatternTitle.text        = "📷 Photo Captured"
                binding.tvPatternHint.text         = "Identity verified. What would you like to do?"
                binding.btnTakePhoto.visibility    = View.GONE
                binding.btnSendEmergency.visibility = View.GONE
                binding.btnRestartTimer.visibility = View.VISIBLE
                binding.btnStopTimer.visibility    = View.VISIBLE

                // Restart auto countdown
                actionCountdown?.cancel()
                actionCountdown = object : CountDownTimer(30_000L, 1000L) {
                    override fun onTick(ms: Long) {
                        binding.tvCheckinCountdown.text = "Auto-restart in ${ms / 1000}s"
                    }
                    override fun onFinish() { restartTimer() }
                }.start()
            } else {
                // Photo cancelled → trigger emergency
                Toast.makeText(this, "Photo cancelled. Sending emergency alert...",
                    Toast.LENGTH_SHORT).show()
                triggerEmergencyAlert()
            }
        }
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
                        "Camera permission required for verification", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_SMS_PERM -> {
                if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                    getLocationAndSendSms()
                } else {
                    Toast.makeText(this,
                        "SMS permission required for emergency alerts", Toast.LENGTH_SHORT).show()
                }
            }
            REQUEST_LOC_PERM -> {
                if (results.isNotEmpty() && results[0] == PackageManager.PERMISSION_GRANTED) {
                    getLocationAndSendSms()
                } else {
                    // Send SMS without location if permission denied
                    sendEmergencySms(null)
                }
            }
        }
    }

    // ─── Emergency alert ──────────────────────────────────────────────────────

    private fun triggerEmergencyAlert() {
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()

        binding.tvPatternTitle.text  = "🚨 Sending Alert..."
        binding.tvPatternHint.text   = "Notifying your emergency contacts"
        binding.layoutActions.visibility = View.GONE
        binding.patternLockView.visibility = View.GONE

        // Check SMS permission first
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
            .addOnSuccessListener { location: Location? ->
                sendEmergencySms(location)
            }
            .addOnFailureListener {
                sendEmergencySms(null)
            }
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

        val profile = db.getProfile(currentUsername)
        val displayName = profile.name.ifBlank { currentUsername }

        val message = if (location != null) {
            val lat = location.latitude
            val lng = location.longitude
            val mapsLink = "https://maps.google.com/?q=$lat,$lng"
            "🚨 EMERGENCY ALERT from WatchPoint\n" +
                    "User: $displayName (@$currentUsername)\n" +
                    "has not responded to their safety check-in.\n\n" +
                    "📍 Last known location:\n" +
                    "Lat: $lat, Lng: $lng\n" +
                    "Open in Maps: $mapsLink\n\n" +
                    "Please check on them immediately."
        } else {
            "🚨 EMERGENCY ALERT from WatchPoint\n" +
                    "User: $displayName (@$currentUsername)\n" +
                    "has not responded to their safety check-in.\n\n" +
                    "📍 Location unavailable.\n\n" +
                    "Please check on them immediately."
        }

        var sentCount = 0
        val smsManager = SmsManager.getDefault()

        contacts.forEach { contact ->
            try {
                if (contact.phone.isNotBlank()) {
                    // Use multipart for long messages
                    val parts = smsManager.divideMessage(message)
                    smsManager.sendMultipartTextMessage(
                        contact.phone, null, parts, null, null
                    )
                    sentCount++
                }
            } catch (e: Exception) {
                Toast.makeText(this,
                    "Failed to send to ${contact.name}: ${e.message}",
                    Toast.LENGTH_SHORT).show()
            }
        }

        val resultMsg = if (sentCount > 0)
            "🚨 Emergency alert sent to $sentCount contact(s)!"
        else
            "⚠️ No valid contacts to send alert to."

        Toast.makeText(this, resultMsg, Toast.LENGTH_LONG).show()
        finish()
    }

    // ─── Navigation ───────────────────────────────────────────────────────────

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

    override fun onDestroy() {
        super.onDestroy()
        autoAlertTimer?.cancel()
        actionCountdown?.cancel()
        penaltyTimer?.cancel()
    }
}