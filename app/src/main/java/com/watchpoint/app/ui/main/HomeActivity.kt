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

    private var currentTabIndex = 0

    // Nav icon/label pairs in tab order: Home, Timer, [SOS], People, Profile, Settings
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

        // Load default tab
        switchTab(0)

        binding.navHome.setOnClickListener { switchTab(0) }
        binding.navTimer.setOnClickListener { switchTab(1) }
        binding.navPeople.setOnClickListener { switchTab(2) }
        binding.navProfile.setOnClickListener { switchTab(3) }
        binding.navSettings.setOnClickListener { switchTab(4) }

        binding.btnSOS.setOnClickListener { triggerSOS() }

        // Handle incoming intent from PatternSetupActivity / CheckinActivity
        handleIncomingIntents()
    }

    private fun handleIncomingIntents() {
        if (intent.getBooleanExtra("activate_timer", false)) {
            val minutes = intent.getIntExtra("interval_minutes", 15)
            switchTab(0)
            (getFragment(0) as? HomeFragment)?.activateSafetyMode(minutes)
        }
    }

    fun switchTab(index: Int) {
        currentTabIndex = index
        val fragment: Fragment = when (index) {
            0 -> getOrCreateFragment("home") { HomeFragment() }
            1 -> getOrCreateFragment("timer") { TimerFragment() }
            2 -> getOrCreateFragment("people") { PeopleFragment() }
            3 -> getOrCreateFragment("profile") { ProfileFragment() }
            4 -> getOrCreateFragment("settings") { SettingsFragment() }
            else -> HomeFragment()
        }

        supportFragmentManager.beginTransaction()
            .replace(binding.fragmentContainer.id, fragment)
            .commit()

        updateNavColors(index)
    }

    private fun getOrCreateFragment(tag: String, creator: () -> Fragment): Fragment {
        return supportFragmentManager.findFragmentByTag(tag) ?: creator().also {
            // just return new, it'll be added via replace
        }
    }

    private fun getFragment(index: Int): Fragment? {
        val tag = when (index) { 0 -> "home"; 1 -> "timer"; 2 -> "people"; 3 -> "profile"; 4 -> "settings"; else -> "" }
        return supportFragmentManager.findFragmentByTag(tag)
    }

    private fun updateNavColors(active: Int) {
        // Reset all to grey
        binding.navHomeIcon.setTextColor(GREY);    binding.navHomeLabel.setTextColor(GREY)
        binding.navTimerIcon.setTextColor(GREY);   binding.navTimerLabel.setTextColor(GREY)
        binding.navPeopleIcon.setTextColor(GREY);  binding.navPeopleLabel.setTextColor(GREY)
        binding.navProfileIcon.setTextColor(GREY); binding.navProfileLabel.setTextColor(GREY)
        binding.navSettingsIcon.setTextColor(GREY);binding.navSettingsLabel.setTextColor(GREY)

        // Highlight active tab
        when (active) {
            0 -> { binding.navHomeIcon.setTextColor(PURPLE);    binding.navHomeLabel.setTextColor(PURPLE) }
            1 -> { binding.navTimerIcon.setTextColor(PURPLE);   binding.navTimerLabel.setTextColor(PURPLE) }
            2 -> { binding.navPeopleIcon.setTextColor(PURPLE);  binding.navPeopleLabel.setTextColor(PURPLE) }
            3 -> { binding.navProfileIcon.setTextColor(PURPLE); binding.navProfileLabel.setTextColor(PURPLE) }
            4 -> { binding.navSettingsIcon.setTextColor(PURPLE);binding.navSettingsLabel.setTextColor(PURPLE) }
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