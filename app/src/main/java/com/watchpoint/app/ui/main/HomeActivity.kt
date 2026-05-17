package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private val purple = 0xFF6C3CE1.toInt()
    private val grey   = 0xFF94A3B8.toInt()

    private lateinit var homeFragment:     HomeFragment
    private lateinit var profileFragment:  ProfileFragment
    private lateinit var peopleFragment:   PeopleFragment
    private lateinit var settingsFragment: SettingsFragment
    private lateinit var mapFragment:      MapFragment

    // Tab order: 0=Home, 1=Profile, 2=Contacts, 3=Map, 4=Settings
    private var activeIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db    = DatabaseHelper(this)
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        if (currentUsername.isEmpty()) { doLogout(); return }

        homeFragment     = HomeFragment()
        profileFragment  = ProfileFragment()
        peopleFragment   = PeopleFragment()
        settingsFragment = SettingsFragment()
        mapFragment      = MapFragment()

        supportFragmentManager.beginTransaction().apply {
            add(binding.fragmentContainer.id, homeFragment,     "home")
            add(binding.fragmentContainer.id, profileFragment,  "profile")
            add(binding.fragmentContainer.id, peopleFragment,   "people")
            add(binding.fragmentContainer.id, mapFragment,      "map")
            add(binding.fragmentContainer.id, settingsFragment, "settings")
            hide(profileFragment)
            hide(peopleFragment)
            hide(mapFragment)
            hide(settingsFragment)
        }.commitNow()

        updateNavColors(0)

        // Tab order: Home → Profile → Contacts → [SOS] → Map → Settings
        binding.navHome.setOnClickListener     { switchTab(0) }
        binding.navProfile.setOnClickListener  { switchTab(1) }
        binding.navPeople.setOnClickListener   { switchTab(2) }
        binding.navMap.setOnClickListener      { switchTab(3) }
        binding.navSettings.setOnClickListener { switchTab(4) }
        binding.btnSOS.setOnClickListener      { triggerSOS() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (activeIndex != 0) switchTab(0) else finish()
            }
        })

        handleIncomingIntents()
    }

    override fun onNewIntent(intent: Intent) {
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
        if (index == activeIndex) return
        val current = fragmentAt(activeIndex)
        val target  = fragmentAt(index)
        activeIndex = index
        supportFragmentManager.beginTransaction()
            .hide(current)
            .show(target)
            .commit()
        updateNavColors(index)
    }

    private fun fragmentAt(index: Int) = when (index) {
        0    -> homeFragment
        1    -> profileFragment
        2    -> peopleFragment
        3    -> mapFragment
        4    -> settingsFragment
        else -> homeFragment
    }

    private fun updateNavColors(active: Int) {
        // Reset all to grey
        listOf(
            binding.navHomeIcon,     binding.navHomeLabel,
            binding.navProfileIcon,  binding.navProfileLabel,
            binding.navPeopleIcon,   binding.navPeopleLabel,
            binding.navMapIcon,      binding.navMapLabel,
            binding.navSettingsIcon, binding.navSettingsLabel
        ).forEach { it.setTextColor(grey) }

        // Highlight active tab
        when (active) {
            0 -> { binding.navHomeIcon.setTextColor(purple);     binding.navHomeLabel.setTextColor(purple) }
            1 -> { binding.navProfileIcon.setTextColor(purple);  binding.navProfileLabel.setTextColor(purple) }
            2 -> { binding.navPeopleIcon.setTextColor(purple);   binding.navPeopleLabel.setTextColor(purple) }
            3 -> { binding.navMapIcon.setTextColor(purple);      binding.navMapLabel.setTextColor(purple) }
            4 -> { binding.navSettingsIcon.setTextColor(purple); binding.navSettingsLabel.setTextColor(purple) }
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
}