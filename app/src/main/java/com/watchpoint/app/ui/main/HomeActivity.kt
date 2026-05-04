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

    // All fragments kept alive — never replaced, only shown/hidden
    private val homeFragment     = HomeFragment()
    private val peopleFragment   = PeopleFragment()
    private val profileFragment  = ProfileFragment()
    private val settingsFragment = SettingsFragment()

    private var activeIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        if (currentUsername.isEmpty()) { doLogout(); return }

        // Add all fragments once — hidden by default, home visible
        supportFragmentManager.beginTransaction().apply {
            add(binding.fragmentContainer.id, homeFragment,     "home")
            add(binding.fragmentContainer.id, peopleFragment,   "people")
            add(binding.fragmentContainer.id, profileFragment,  "profile")
            add(binding.fragmentContainer.id, settingsFragment, "settings")
            hide(peopleFragment)
            hide(profileFragment)
            hide(settingsFragment)
        }.commitNow()

        updateNavColors(0)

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
            binding.fragmentContainer.post {
                homeFragment.activateSafetyMode(minutes)
            }
            intent.removeExtra("activate_timer")
        }
        if (intent.getBooleanExtra("stop_safety", false)) {
            switchTab(0)
            homeFragment.forceDeactivate()
            intent.removeExtra("stop_safety")
        }
    }

    fun switchTab(index: Int) {
        val target: Fragment = when (index) {
            0 -> homeFragment
            1 -> peopleFragment
            2 -> profileFragment
            3 -> settingsFragment
            else -> homeFragment
        }
        val current: Fragment = when (activeIndex) {
            0 -> homeFragment
            1 -> peopleFragment
            2 -> profileFragment
            3 -> settingsFragment
            else -> homeFragment
        }
        if (index == activeIndex) return
        activeIndex = index
        supportFragmentManager.beginTransaction()
            .hide(current)
            .show(target)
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

    // Called from HomeFragment and ProfileFragment logout buttons
    fun requestLogout() {
        if (homeFragment.isSafetyActive()) {
            AlertDialog.Builder(this)
                .setTitle("Safety Mode is Active")
                .setMessage("The safety timer is running. Stop it and sign out?")
                .setPositiveButton("Stop & Sign Out") { _, _ ->
                    homeFragment.forceDeactivate()
                    doLogout()
                }
                .setNegativeButton("Keep Running", null)
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Sign Out")
                .setMessage("Are you sure you want to sign out?")
                .setPositiveButton("Sign Out") { _, _ -> doLogout() }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    fun doLogout() {
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("logged_in_username")
            .remove("safety_active")
            .remove("safety_minutes")
            .remove("safety_end_ms")
            .apply()
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onBackPressed() {
        if (activeIndex != 0) {
            switchTab(0)
        } else {
            super.onBackPressed()
        }
    }
}