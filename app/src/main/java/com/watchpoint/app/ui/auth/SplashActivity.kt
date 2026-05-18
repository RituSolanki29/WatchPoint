package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.analytics.FirebaseAnalytics
import com.watchpoint.app.R

class SplashActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)  // ← MUST be first

        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        setContentView(R.layout.activity_splash)

        // Firebase — after super.onCreate
        FirebaseAnalytics.getInstance(this).logEvent("app_opened", null)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("is_logged_in", false).apply()

        Handler(Looper.getMainLooper()).postDelayed({ navigateNext() }, 2500)
    }

    private fun navigateNext() {
        val destination = if (!prefs.getBoolean("onboarding_shown", false)) {
            Intent(this, OnboardingActivity::class.java)
        } else {
            Intent(this, LoginActivity::class.java)
        }
        startActivity(destination)
        finish()
    }
}