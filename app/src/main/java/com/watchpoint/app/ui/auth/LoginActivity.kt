package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.HomeActivity
import com.watchpoint.app.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // If already logged in → Skip login screen
        if (prefs.getBoolean("is_logged_in", false)) {
            goToHome()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Sign In
        binding.btnSignIn.setOnClickListener {
            val username = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (!validateInputs(username, password)) return@setOnClickListener

            showLoading(true)
            loginUser(username, password)
        }

        // Go to Register
        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Forgot Password
        binding.tvForgotPassword.setOnClickListener {
            Toast.makeText(
                this,
                "Please contact support to reset your password.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun loginUser(username: String, password: String) {

        val savedUsername = prefs.getString("username", null)
        val savedPassword = prefs.getString("password", null)

        when {
            savedUsername == null -> {
                showLoading(false)
                binding.tilUsername.error = "No account found. Please register first."
            }

            username != savedUsername -> {
                showLoading(false)
                binding.tilUsername.error = "Username not found"
            }

            password != savedPassword -> {
                showLoading(false)
                binding.tilPassword.error = "Incorrect password"
            }

            else -> {
                // ✅ Success
                prefs.edit().putBoolean("is_logged_in", true).apply()

                showLoading(false)
                Toast.makeText(this, "Welcome back, $username! 👋", Toast.LENGTH_SHORT).show()
                goToHome()
            }
        }
    }

    private fun validateInputs(username: String, password: String): Boolean {

        binding.tilUsername.error = null
        binding.tilPassword.error = null

        if (username.isEmpty()) {
            binding.tilUsername.error = "Username is required"
            return false
        }

        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            return false
        }

        if (password.length < 6) {
            binding.tilPassword.error = "Minimum 6 characters"
            return false
        }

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