package com.watchpoint.app.ui.auth

// ─── stdlib only — available before Gradle sync ──────────────────────────────
import org.junit.After
import org.junit.Before
import org.junit.Test

/**
 * ════════════════════════════════════════════════════════════════════════════
 *  BEFORE RUNNING — do these 4 steps ONCE:
 *
 *  STEP 1 — Move this file to the correct folder:
 *    app/src/androidTest/java/com/watchpoint/app/ui/auth/LoginActivityTest.kt
 *    (Right-click file → Refactor → Move   OR   drag it in the Project panel)
 *
 *  STEP 2 — Add to app/build.gradle.kts inside dependencies { }:
 *    androidTestImplementation("androidx.test:core:1.5.0")
 *    androidTestImplementation("androidx.test:core-ktx:1.5.0")
 *    androidTestImplementation("androidx.test:runner:1.5.2")
 *    androidTestImplementation("androidx.test.ext:junit:1.1.5")
 *    androidTestImplementation("androidx.test.ext:junit-ktx:1.1.5")
 *    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
 *
 *  STEP 3 — Inside android { defaultConfig { } } add:
 *    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
 *
 *  STEP 4 — File → Sync Project with Gradle Files
 *
 *  HOW TO RUN:
 *    Start an emulator (or plug in a device) first, then:
 *    Right-click this file → Run 'LoginActivityTest'
 *    OR in terminal: ./gradlew connectedAndroidTest
 * ════════════════════════════════════════════════════════════════════════════
 */

// These imports become available AFTER Step 2 + 4 above
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.watchpoint.app.R
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
@Suppress("FunctionName")
class LoginActivityTest {

    private lateinit var scenario: ActivityScenario<LoginActivity>

    @Before
    fun setUp() {
        scenario = ActivityScenario.launch(LoginActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
    }

    // P1 – Username empty → error on username field
    @Test
    fun validateInputs_usernameEmpty_showsError() {
        onView(withId(R.id.etUsername)).perform(clearText())
        onView(withId(R.id.etPassword)).perform(typeText("pass123"), closeSoftKeyboard())
        onView(withId(R.id.btnSignIn)).perform(click())
        onView(withId(R.id.tilUsername))
            .check(matches(hasDescendant(withText("Username or Email is required"))))
    }

    // P2 – Password empty → error on password field
    @Test
    fun validateInputs_passwordEmpty_showsError() {
        onView(withId(R.id.etUsername)).perform(typeText("userAlpha"), closeSoftKeyboard())
        onView(withId(R.id.etPassword)).perform(clearText())
        onView(withId(R.id.btnSignIn)).perform(click())
        onView(withId(R.id.tilPassword))
            .check(matches(hasDescendant(withText("Password is required"))))
    }

    // P3 – Password < 6 chars → minimum length error
    @Test
    fun validateInputs_passwordTooShort_showsError() {
        onView(withId(R.id.etUsername)).perform(typeText("userAlpha"), closeSoftKeyboard())
        onView(withId(R.id.etPassword)).perform(typeText("123"), closeSoftKeyboard())
        onView(withId(R.id.btnSignIn)).perform(click())
        onView(withId(R.id.tilPassword))
            .check(matches(hasDescendant(withText("Minimum 6 characters required"))))
    }

    // P4 – Valid inputs → no validation errors shown
    @Test
    fun validateInputs_validInputs_noValidationErrors() {
        onView(withId(R.id.etUsername)).perform(typeText("userAlpha"), closeSoftKeyboard())
        onView(withId(R.id.etPassword)).perform(typeText("pass123"), closeSoftKeyboard())
        onView(withId(R.id.btnSignIn)).perform(click())
        onView(withId(R.id.tilUsername))
            .check(matches(hasDescendant(withText(""))))
        onView(withId(R.id.tilPassword))
            .check(matches(hasDescendant(withText(""))))
    }
}