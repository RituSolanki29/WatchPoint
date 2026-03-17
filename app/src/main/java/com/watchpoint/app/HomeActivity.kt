package com.watchpoint.app

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private var isSafetyModeOn = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // ✅ Use username instead of name
        val name = prefs.getString("name", "User")
        binding.tvWelcome.text = "Hello, $name 👋"

        // Load profile photo on dashboard icon
        val photoBase64 = prefs.getString("profile_photo", null)
        if (photoBase64 != null) {
            val bytes = android.util.Base64.decode(photoBase64, android.util.Base64.DEFAULT)
            val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            binding.ivProfileIcon.setImageBitmap(bitmap)
            binding.ivProfileIcon.setPadding(0, 0, 0, 0)
        }

        // Profile icon click
        binding.ivProfileIcon.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        // Safety Mode Toggle
        binding.btnSafetyMode.setOnClickListener {
            toggleSafetyMode()
        }

        // Emergency Button
        binding.btnEmergency.setOnClickListener {
            triggerEmergency()
        }

        // Logout
        binding.tvLogout.setOnClickListener {
            logout()
        }
    }

    private fun toggleSafetyMode() {
        isSafetyModeOn = !isSafetyModeOn

        if (isSafetyModeOn) {
            binding.btnSafetyMode.text = "Safety Mode: ON"
            binding.tvStatus.text = "Status: Monitoring active"
            Toast.makeText(this, "Safety Mode activated!", Toast.LENGTH_SHORT).show()
        } else {
            binding.btnSafetyMode.text = "Safety Mode: OFF"
            binding.tvStatus.text = "Status: Not monitoring"
            Toast.makeText(this, "Safety Mode deactivated.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun triggerEmergency() {
        Toast.makeText(this, "Emergency Alert Triggered!", Toast.LENGTH_LONG).show()
        // Future: Send location, SMS, call emergency contact
    }

    private fun logout() {
        prefs.edit().putBoolean("is_logged_in", false).apply()

        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}