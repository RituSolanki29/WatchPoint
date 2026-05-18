package com.watchpoint.app.ui.auth

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.databinding.ActivityGuidelinesBinding

class GuidelinesActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGuidelinesBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGuidelinesBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)

        // Checkbox enables button only when checked
        binding.cbUnderstood.setOnCheckedChangeListener { _, isChecked ->
            binding.btnGetStarted.isEnabled = isChecked
            binding.btnGetStarted.alpha = if (isChecked) 1.0f else 0.5f
        }

        // Start disabled
        binding.btnGetStarted.isEnabled = false
        binding.btnGetStarted.alpha = 0.5f

        binding.btnGetStarted.setOnClickListener {
            if (!binding.cbUnderstood.isChecked) {
                Toast.makeText(this, "Please read and check the box to continue", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            // Mark guidelines as seen so we don't show again
            prefs.edit().putBoolean("guidelines_seen", true).apply()
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
        }

        binding.tvSignIn.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}