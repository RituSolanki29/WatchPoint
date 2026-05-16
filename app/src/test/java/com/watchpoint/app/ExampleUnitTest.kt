package com.watchpoint.app

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    // Simulated stored data (like SharedPreferences)
    private val savedUsername = "rajesh"
    private val savedPassword = "123456"

    // ----------- VALIDATION TESTS -----------

    @Test
    fun emptyUsername_shouldFail() {
        val username = ""
        val password = "123456"

        val result = validateInputs(username, password)

        assertFalse(result)
    }

    @Test
    fun emptyPassword_shouldFail() {
        val username = "rajesh"
        val password = ""

        val result = validateInputs(username, password)

        assertFalse(result)
    }

    @Test
    fun shortPassword_shouldFail() {
        val username = "rajesh"
        val password = "123"

        val result = validateInputs(username, password)

        assertFalse(result)
    }

    @Test
    fun validInputs_shouldPass() {
        val username = "rajesh"
        val password = "123456"

        val result = validateInputs(username, password)

        assertTrue(result)
    }

    // ----------- LOGIN TESTS -----------

    @Test
    fun usernameNotFound_shouldFail() {
        val result = loginUser("wrongUser", "123456")

        assertEquals("Username not found", result)
    }

    @Test
    fun wrongPassword_shouldFail() {
        val result = loginUser("rajesh", "wrong123")

        assertEquals("Incorrect password", result)
    }

    @Test
    fun correctLogin_shouldPass() {
        val result = loginUser("rajesh", "123456")

        assertEquals("Login Success", result)
    }

    // ----------- HELPER FUNCTIONS (SIMULATION) -----------

    private fun validateInputs(username: String, password: String): Boolean {
        if (username.isEmpty()) return false
        if (password.isEmpty()) return false
        if (password.length < 6) return false
        return true
    }

    private fun loginUser(username: String, password: String): String {
        return when {
            username != savedUsername -> "Username not found"
            password != savedPassword -> "Incorrect password"
            else -> "Login Success"
        }
    }
}



