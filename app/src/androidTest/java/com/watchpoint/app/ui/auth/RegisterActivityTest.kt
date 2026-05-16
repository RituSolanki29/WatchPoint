package com.watchpoint.app.ui.auth

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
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
 *   app/src/androidTest/java/com/watchpoint/app/ui/auth/RegisterActivityTest.kt
 *
 * Run with: ./gradlew connectedAndroidTest  (requires emulator or device)
 */
@RunWith(AndroidJUnit4::class)
@Suppress("FunctionName")
class RegisterActivityTest {

    private lateinit var scenario: ActivityScenario<RegisterActivity>

    @Before
    fun setUp() {
        scenario = ActivityScenario.launch(RegisterActivity::class.java)
    }

    @After
    fun tearDown() {
        scenario.close()
    }

    private fun fillForm(
        username: String = "",
        email: String = "",
        password: String = "",
        confirm: String = ""
    ) {
        onView(withId(R.id.etUsername)).perform(clearText(), typeText(username), closeSoftKeyboard())
        onView(withId(R.id.etEmail)).perform(clearText(), typeText(email), closeSoftKeyboard())
        onView(withId(R.id.etPassword)).perform(clearText(), typeText(password), closeSoftKeyboard())
        onView(withId(R.id.etConfirmPassword)).perform(clearText(), typeText(confirm), closeSoftKeyboard())
        onView(withId(R.id.btnRegister)).perform(click())
    }

    // P1 – Empty username
    @Test
    fun validateInputs_usernameEmpty_showsError() {
        fillForm(email = "user@example.com", password = "pass123", confirm = "pass123")
        onView(withId(R.id.tilUsername))
            .check(matches(hasDescendant(withText("Name is required"))))
    }

    // P2 – Username too short (< 3 chars)
    @Test
    fun validateInputs_usernameTooShort_showsError() {
        fillForm(username = "ab", email = "user@example.com", password = "pass123", confirm = "pass123")
        onView(withId(R.id.tilUsername))
            .check(matches(hasDescendant(withText("At least 3 characters required"))))
    }

    // P3 – Empty email
    @Test
    fun validateInputs_emailEmpty_showsError() {
        fillForm(username = "UserAlpha", password = "pass123", confirm = "pass123")
        onView(withId(R.id.tilEmail))
            .check(matches(hasDescendant(withText("Email is required"))))
    }

    // P4 – Invalid email format
    @Test
    fun validateInputs_invalidEmailFormat_showsError() {
        fillForm(username = "UserAlpha", email = "invalidemail", password = "pass123", confirm = "pass123")
        onView(withId(R.id.tilEmail))
            .check(matches(hasDescendant(withText("Enter a valid email address"))))
    }

    // P5 – Empty password
    @Test
    fun validateInputs_passwordEmpty_showsError() {
        fillForm(username = "UserAlpha", email = "user@example.com")
        onView(withId(R.id.tilPassword))
            .check(matches(hasDescendant(withText("Password is required"))))
    }

    // P6 – Password too short (< 6 chars)
    @Test
    fun validateInputs_passwordTooShort_showsError() {
        fillForm(username = "UserAlpha", email = "user@example.com", password = "123", confirm = "123")
        onView(withId(R.id.tilPassword))
            .check(matches(hasDescendant(withText("Minimum 6 characters required"))))
    }

    // P7 – Confirm password empty
    @Test
    fun validateInputs_confirmPasswordEmpty_showsError() {
        fillForm(username = "UserAlpha", email = "user@example.com", password = "pass123")
        onView(withId(R.id.tilConfirmPassword))
            .check(matches(hasDescendant(withText("Confirm your password"))))
    }

    // P8 – Passwords do not match
    @Test
    fun validateInputs_passwordMismatch_showsError() {
        fillForm(username = "UserAlpha", email = "user@example.com", password = "pass123", confirm = "pass456")
        onView(withId(R.id.tilConfirmPassword))
            .check(matches(hasDescendant(withText("Passwords do not match"))))
    }

    // P9 – All fields valid → no errors
    @Test
    fun validateInputs_allFieldsValid_noValidationErrors() {
        fillForm(
            username = "UserAlpha",
            email    = "alpha@example.com",
            password = "pass123",
            confirm  = "pass123"
        )
        onView(withId(R.id.tilUsername)).check(matches(hasDescendant(withText(""))))
        onView(withId(R.id.tilEmail)).check(matches(hasDescendant(withText(""))))
        onView(withId(R.id.tilPassword)).check(matches(hasDescendant(withText(""))))
        onView(withId(R.id.tilConfirmPassword)).check(matches(hasDescendant(withText(""))))
    }
}