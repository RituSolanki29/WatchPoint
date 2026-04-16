package com.watchpoint.app.ui.main

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityVerificationSetupBinding

class VerificationSetupActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVerificationSetupBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVerificationSetupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)

        val username = prefs.getString("username", "") ?: ""

        // Load existing timer value
        val savedMinutes = db.getTimerMinutes(username)
        binding.etTimerMinutes.setText(savedMinutes.toString())

        // Show pattern status
        val existingPattern = db.getPattern(username)
        if (existingPattern != null) {
            binding.tvPatternStatus.text = "✅ Pattern is set"
            binding.tvPatternStatus.setTextColor(0xFF4CAF50.toInt())
            binding.btnSetPattern.text = "Update Pattern"
        } else {
            binding.tvPatternStatus.text = "❌ No pattern set"
            binding.tvPatternStatus.setTextColor(0xFFFF6B6B.toInt())
            binding.btnSetPattern.text = "Set Pattern"
        }

        // Back button
        binding.tvBack.setOnClickListener { finish() }

        // Set/Update Pattern
        binding.btnSetPattern.setOnClickListener {
            // TODO: Launch pattern draw screen in next step
            Toast.makeText(this, "Pattern drawing coming next!", Toast.LENGTH_SHORT).show()
        }

        // Save Settings
        binding.btnSaveSettings.setOnClickListener {
            val minutesInput = binding.etTimerMinutes.text.toString().trim()

            if (minutesInput.isEmpty()) {
                Toast.makeText(this, "Please enter timer duration", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val minutes = minutesInput.toIntOrNull()
            if (minutes == null || minutes < 1 || minutes > 120) {
                Toast.makeText(this, "Please enter a value between 1 and 120 minutes", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Temporary fix: save to prefs only, skip DB
            prefs.edit().putInt("timer_minutes", minutes).apply()
            Toast.makeText(this, "Settings saved!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}