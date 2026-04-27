package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityRegisterBinding

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var db: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = DatabaseHelper(this)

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
        // Check if username already taken
        if (db.userExists(username)) {
            showLoading(false)
            binding.tilUsername.error = "Username already taken"
            return
        }

        val ok = db.registerUser(username, password)
        showLoading(false)

        if (ok) {
            Toast.makeText(this, "Account created successfully 🎉", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
            })
            finish()
        } else {
            Toast.makeText(this, "Registration failed. Try again.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun validateInputs(username: String, password: String, confirm: String): Boolean {
        binding.tilUsername.error = null
        binding.tilPassword.error = null
        binding.tilConfirmPassword.error = null

        if (username.isEmpty()) { binding.tilUsername.error = "Username is required"; return false }
        if (username.length < 3) { binding.tilUsername.error = "At least 3 characters required"; return false }
        if (!username.matches(Regex("^[a-zA-Z0-9._]+$"))) {
            binding.tilUsername.error = "Only letters, numbers, . and _ allowed"; return false
        }
        if (password.isEmpty()) { binding.tilPassword.error = "Password is required"; return false }
        if (password.length < 6) { binding.tilPassword.error = "Minimum 6 characters required"; return false }
        if (confirm.isEmpty()) { binding.tilConfirmPassword.error = "Confirm your password"; return false }
        if (password != confirm) { binding.tilConfirmPassword.error = "Passwords do not match"; return false }
        return true
    }

    private fun showLoading(show: Boolean) {
        binding.progressBar.visibility = if (show) View.VISIBLE else View.GONE
        binding.btnRegister.isEnabled = !show
    }
}