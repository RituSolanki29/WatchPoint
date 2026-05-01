package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.watchpoint.app.ui.main.HomeActivity

class SplashActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full screen immersive
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )

        setContentView(R.layout.activity_splash)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // Delay 2.5 seconds then navigate
        Handler(Looper.getMainLooper()).postDelayed({
            navigateNext()
        }, 2500)
    }

    private fun navigateNext() {
        val destination = when {
            // Already logged in — skip onboarding and login
            prefs.getBoolean("is_logged_in", false) -> {
                Intent(this, HomeActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
            }
            // First time — show onboarding
            !prefs.getBoolean("onboarding_shown", false) -> {
                Intent(this, OnboardingActivity::class.java)
            }
            // Seen onboarding, not logged in — go to login
            else -> {
                Intent(this, LoginActivity::class.java)
            }
        }
        startActivity(destination)
        finish()
    }
}