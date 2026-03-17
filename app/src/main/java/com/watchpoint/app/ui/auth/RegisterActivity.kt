package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        binding.tvBack.setOnClickListener { finish() }
        binding.tvSignIn.setOnClickListener { finish() }

        binding.btnRegister.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirm  = binding.etConfirmPassword.text.toString().trim()

            if (!validateInputs(username, password, confirm)) return@setOnClickListener

            showLoading(true)
            registerUser(username, password)
        }
    }

    private fun registerUser(username: String, password: String) {
        val existingUsername = prefs.getString("username", null)

        if (existingUsername != null) {
            showLoading(false)
            Toast.makeText(
                this,
                "An account already exists. Please sign in.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        // Save locally
        prefs.edit()
            .putString("username", username)
            .putString("password", password)
            .putBoolean("is_logged_in", false)
            .apply()

        showLoading(false)
        Toast.makeText(this, "Account created! Please sign in 🎉", Toast.LENGTH_SHORT).show()

        // Go back to Login
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
        })
        finish()
    }

    private fun validateInputs(
        username: String,
        password: String,
        confirm: String
    ): Boolean {

        binding.tilUsername.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        if (username.isEmpty()) {
            binding.tilUsername.error = "Username is required"
            return false
        }

        if (username.length < 3) {
            binding.tilUsername.error = "At least 3 characters"
            return false
        }

        if (!username.matches(Regex("^[a-zA-Z0-9._]+$"))) {
            binding.tilUsername.error = "Only letters, numbers, . and _ allowed"
            return false
        }

        if (password.length < 6) {
            binding.tilPassword.error = "Minimum 6 characters"
            return false
        }

        if (password != confirm) {
            binding.tilConfirmPassword.error = "Passwords do not match"
            return false
        }

        return true
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !show
    }
}