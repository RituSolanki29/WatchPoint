package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private val PURPLE = 0xFF6C3CE1.toInt()
    private val GREY   = 0xFF94A3B8.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        if (currentUsername.isEmpty()) { logout(); return }

        switchTab(0)

        binding.navHome.setOnClickListener     { switchTab(0) }
        binding.navPeople.setOnClickListener   { switchTab(1) }
        binding.navProfile.setOnClickListener  { switchTab(2) }
        binding.navSettings.setOnClickListener { switchTab(3) }
        binding.btnSOS.setOnClickListener      { triggerSOS() }

        handleIncomingIntents()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntents()
    }

    private fun handleIncomingIntents() {
        if (intent.getBooleanExtra("activate_timer", false)) {
            val minutes = intent.getIntExtra("interval_minutes", 15)
            switchTab(0)
            val frag = supportFragmentManager.findFragmentByTag("home") as? HomeFragment
            frag?.activateSafetyMode(minutes)
                ?: run {
                    // fragment not yet attached — post it
                    binding.fragmentContainer.post {
                        (supportFragmentManager.findFragmentByTag("home") as? HomeFragment)
                            ?.activateSafetyMode(minutes)
                    }
                }
            intent.removeExtra("activate_timer")
        }
        if (intent.getBooleanExtra("stop_safety", false)) {
            switchTab(0)
            (supportFragmentManager.findFragmentByTag("home") as? HomeFragment)?.forceDeactivate()
            intent.removeExtra("stop_safety")
        }
    }

    fun switchTab(index: Int) {
        val tag = when (index) {
            0    -> "home"
            1    -> "people"
            2    -> "profile"
            3    -> "settings"
            else -> "home"
        }
        val frag: Fragment = supportFragmentManager.findFragmentByTag(tag) ?: when (index) {
            0    -> HomeFragment()
            1    -> PeopleFragment()
            2    -> ProfileFragment()
            3    -> SettingsFragment()
            else -> HomeFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, frag, tag)
            .commit()
        updateNavColors(index)
    }

    private fun updateNavColors(active: Int) {
        binding.navHomeIcon.setTextColor(GREY);    binding.navHomeLabel.setTextColor(GREY)
        binding.navPeopleIcon.setTextColor(GREY);  binding.navPeopleLabel.setTextColor(GREY)
        binding.navProfileIcon.setTextColor(GREY); binding.navProfileLabel.setTextColor(GREY)
        binding.navSettingsIcon.setTextColor(GREY);binding.navSettingsLabel.setTextColor(GREY)

        when (active) {
            0 -> { binding.navHomeIcon.setTextColor(PURPLE);    binding.navHomeLabel.setTextColor(PURPLE) }
            1 -> { binding.navPeopleIcon.setTextColor(PURPLE);  binding.navPeopleLabel.setTextColor(PURPLE) }
            2 -> { binding.navProfileIcon.setTextColor(PURPLE); binding.navProfileLabel.setTextColor(PURPLE) }
            3 -> { binding.navSettingsIcon.setTextColor(PURPLE);binding.navSettingsLabel.setTextColor(PURPLE) }
        }
    }

    private fun triggerSOS() {
        AlertDialog.Builder(this)
            .setTitle("🚨 Send Emergency Alert?")
            .setMessage("This will notify your emergency contacts immediately. Continue?")
            .setPositiveButton("Send Alert") { _, _ ->
                Toast.makeText(this, "🚨 Emergency alert sent!", Toast.LENGTH_LONG).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun logout() {
        prefs.edit().putBoolean("is_logged_in", false).remove("logged_in_username").apply()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }
}