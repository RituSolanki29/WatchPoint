package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityLoginBinding
import com.watchpoint.app.ui.main.HomeActivity

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)

        // Auto-login if session active
        if (prefs.getBoolean("is_logged_in", false)) {
            goToHome()
            return
        }

        binding.tvBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        binding.etUsername.setOnFocusChangeListener { _, _ -> binding.tilUsername.error = null }
        binding.etPassword.setOnFocusChangeListener { _, _ -> binding.tilPassword.error = null }

        binding.btnSignIn.setOnClickListener {
            val identifier = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            if (!validateInputs(identifier, password)) return@setOnClickListener
            showLoading(true)
            loginUser(identifier, password)
        }

        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        binding.tvForgotPassword.setOnClickListener {
            Toast.makeText(this, "Please contact support to reset your password.", Toast.LENGTH_LONG).show()
        }
    }

    private fun loginUser(identifier: String, password: String) {
        // Try login by username first, then by email
        val loginResult = db.loginUser(identifier, password)
            ?: db.loginUserByEmail(identifier, password)

        showLoading(false)

        if (loginResult != null) {
            prefs.edit()
                .putBoolean("is_logged_in", true)
                .putString("logged_in_username", loginResult) // resolved actual username
                .apply()

            Toast.makeText(this, "Welcome back, $loginResult 👋", Toast.LENGTH_SHORT).show()
            goToHome()
        } else {
            // Determine which field to highlight for error
            val identifierIsEmail = android.util.Patterns.EMAIL_ADDRESS.matcher(identifier).matches()
            if (identifierIsEmail) {
                if (!db.emailExists(identifier)) {
                    binding.tilUsername.error = "Email not found"
                } else {
                    binding.tilPassword.error = "Incorrect password"
                }
            } else {
                if (!db.userExists(identifier)) {
                    binding.tilUsername.error = "Username not found"
                } else {
                    binding.tilPassword.error = "Incorrect password"
                }
            }
        }
    }

    private fun validateInputs(identifier: String, password: String): Boolean {
        binding.tilUsername.error = null
        binding.tilPassword.error = null

        if (identifier.isEmpty()) { binding.tilUsername.error = "Username or Email is required"; return false }
        if (password.isEmpty()) { binding.tilPassword.error = "Password is required"; return false }
        if (password.length < 6) { binding.tilPassword.error = "Minimum 6 characters required"; return false }
        return true
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnSignIn.isEnabled = !show
    }

    private fun goToHome() {
        startActivity(Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}