package com.watchpoint.app.ui.main

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.watchpoint.app.R
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * FILE LOCATION:
 *   app/src/androidTest/java/com/watchpoint/app/ui/main/HomeActivityTest.kt
 *
 * Run with: ./gradlew connectedAndroidTest  (requires emulator or device)
 *
 * NOTE: Timer/countdown logic lives in HomeFragment, not HomeActivity.
 * These tests cover what HomeActivity itself owns: session guard,
 * navigation, SOS button, and intent routing.
 */
@RunWith(AndroidJUnit4::class)
@Suppress("FunctionName")
class HomeActivityTest {

    private lateinit var scenario: ActivityScenario<HomeActivity>

    @Before
    fun setUp() {
        // Inject a valid session so the activity doesn't redirect to Login
        ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("is_logged_in", true)
            .putString("logged_in_username", "userAlpha")
            .apply()

        scenario = ActivityScenario.launch(HomeActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
        ApplicationProvider.getApplicationContext<Context>()
            .getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    // P1 – Home screen loads with fragment container visible
    @Test
    fun onLaunch_fragmentContainerIsVisible() {
        onView(withId(R.id.fragmentContainer)).check(matches(isDisplayed()))
    }

    // P2 – SOS button is visible on launch
    @Test
    fun onLaunch_sosBtnIsVisible() {
        onView(withId(R.id.btnSOS)).check(matches(isDisplayed()))
    }

    // P3 – activate_timer intent is handled without crashing
    @Test
    fun incomingIntent_activateTimer_doesNotCrash() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(ctx, HomeActivity::class.java).apply {
            putExtra("activate_timer", true)
            putExtra("interval_minutes", 10)
        }
        ActivityScenario.launch<HomeActivity>(intent).use { s ->
            s.onActivity { /* verify no crash */ }
        }
    }
}