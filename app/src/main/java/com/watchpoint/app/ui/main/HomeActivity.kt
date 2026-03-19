package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private var isSafetyModeOn = false  // Track toggle state

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // Show username
        val username = prefs.getString("name", "User") ?: "User"
        binding.tvWelcome.text = getString(R.string.welcome_text, username)

        // Profile Icon — disabled until ProfileActivity is created
        binding.ivProfileIcon.setOnClickListener {
            Toast.makeText(this, "Profile coming soon!", Toast.LENGTH_SHORT).show()
        }

        // Safety Mode Toggle — FIXED
        binding.btnSafetyMode.setOnClickListener {
            isSafetyModeOn = !isSafetyModeOn  // flip the state
            if (isSafetyModeOn) {
                binding.btnSafetyMode.text = "Safety Mode: ON"
                binding.btnSafetyMode.setBackgroundColor(0xFF1B5E20.toInt()) // dark green
                binding.tvStatus.text = "Safety monitoring active"
                Toast.makeText(this, "Safety Mode Activated", Toast.LENGTH_SHORT).show()
            } else {
                binding.btnSafetyMode.text = "Safety Mode: OFF"
                binding.btnSafetyMode.setBackgroundColor(0xFF1F2A44.toInt()) // original dark
                binding.tvStatus.text = "Safety monitoring inactive"
                Toast.makeText(this, "Safety Mode Deactivated", Toast.LENGTH_SHORT).show()
            }
        }

        // Emergency Button
        binding.btnEmergency.setOnClickListener {
            Toast.makeText(this, "Emergency Alert Triggered!", Toast.LENGTH_SHORT).show()
        }

        // Logout — FIXED
        binding.tvLogout.setOnClickListener {
            prefs.edit()
                .putBoolean("is_logged_in", false)
                .apply()  // this was missing before!

            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }
}