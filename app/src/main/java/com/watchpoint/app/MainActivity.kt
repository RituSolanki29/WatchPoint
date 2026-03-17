package com.watchpoint.app

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.ui.auth.LoginActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        if (prefs.getBoolean("is_logged_in", false)) {
            // Already logged in → go straight to Home
            startActivity(Intent(this, HomeActivity::class.java))
        } else {
            // Not logged in → go to Login
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish() // close MainActivity so user can't go back to it
    }
}