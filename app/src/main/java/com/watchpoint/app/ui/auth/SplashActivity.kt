package com.watchpoint.app.ui.auth

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.R
import com.google.firebase.analytics.FirebaseAnalytics

class SplashActivity : AppCompatActivity() {

    private lateinit var prefs: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        FirebaseAnalytics.getInstance(this).logEvent("app_opened", null)
        super.onCreate(savedInstanceState)
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        setContentView(R.layout.activity_splash)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        // Always clear the logged-in session so user must sign in every launch
        prefs.edit().putBoolean("is_logged_in", false).apply()

        Handler(Looper.getMainLooper()).postDelayed({ navigateNext() }, 2500)
    }

    private fun navigateNext() {
        val destination = if (!prefs.getBoolean("onboarding_shown", false)) {
            // First ever launch — show onboarding
            Intent(this, OnboardingActivity::class.java)
        } else {
            // Every subsequent launch — go straight to login
            Intent(this, LoginActivity::class.java)
        }
        startActivity(destination)
        finish()
    }
}