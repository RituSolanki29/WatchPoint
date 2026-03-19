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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // Show username (FIXED)
        val username = prefs.getString("name", "User") ?: "User"
        binding.tvWelcome.text = getString(R.string.welcome_text, username)

        // Open Profile Screen
        binding.ivProfileIcon.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Safety Mode
        binding.btnSafetyMode.setOnClickListener {
            Toast.makeText(this, "Safety Mode Activated", Toast.LENGTH_SHORT).show()
        }

        // Emergency Button
        binding.btnEmergency.setOnClickListener {
            Toast.makeText(this, "Emergency Alert Triggered!", Toast.LENGTH_SHORT).show()
        }

        // Logout
        binding.tvLogout.setOnClickListener {

            prefs.edit().putBoolean("is_logged_in", false).apply()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }
    }

    override fun onResume() {
        super.onResume()

        val username = prefs.getString("name", "User") ?: "User"
        binding.tvWelcome.text = getString(R.string.welcome_text, username)
    }


}