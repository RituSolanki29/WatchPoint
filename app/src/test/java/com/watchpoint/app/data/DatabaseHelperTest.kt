package com.watchpoint.app.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * DatabaseHelper Local Unit Tests (runs on JVM via Robolectric — no device needed)
 *
 * Place this file in:
 *   app/src/test/java/com/watchpoint/app/data/DatabaseHelperTest.kt
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
@Suppress("FunctionName")
class DatabaseHelperTest {

    private lateinit var db: DatabaseHelper

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = DatabaseHelper(context)
        db.writableDatabase // triggers onCreate and table creation
    }

    @After
    fun tearDown() {
        db.close()
    }

    // ── loginUser() ───────────────────────────────────────────────────────────

    @Test
    fun loginUser_userExists_returnsUsername() {
        db.registerUser("testUser", "test@example.com", "password123")
        val result = db.loginUser("testUser", "password123")
        assertNotNull(result)
        assertEquals("testUser", result)
    }

    @Test
    fun loginUser_userNotExists_returnsNull() {
        val result = db.loginUser("noSuchUser", "password123")
        assertNull(result)
    }

    @Test
    fun loginUser_wrongPassword_returnsNull() {
        db.registerUser("userTwo", "two@example.com", "correctPass")
        val result = db.loginUser("userTwo", "wrongPass")
        assertNull(result)
    }

    // ── loginUserByEmail() ────────────────────────────────────────────────────

    @Test
    fun loginUserByEmail_validCredentials_returnsUsername() {
        db.registerUser("emailUser", "hello@example.com", "password123")
        val result = db.loginUserByEmail("hello@example.com", "password123")
        assertNotNull(result)
        assertEquals("emailUser", result)
    }

    @Test
    fun loginUserByEmail_emailNotFound_returnsNull() {
        val result = db.loginUserByEmail("missing@example.com", "password123")
        assertNull(result)
    }

    // ── registerUser() ────────────────────────────────────────────────────────

    @Test
    fun registerUser_insertSuccessful_returnsTrue() {
        val result = db.registerUser("newUser", "new@example.com", "password123")
        assertTrue(result)
    }

    @Test
    fun registerUser_duplicateUsername_returnsFalse() {
        db.registerUser("dupeUser", "first@example.com", "password123")
        val result = db.registerUser("dupeUser", "other@example.com", "password123")
        assertFalse(result)
    }

    @Test
    fun registerUser_duplicateEmail_returnsFalse() {
        db.registerUser("userA", "shared@example.com", "password123")
        val result = db.registerUser("userB", "shared@example.com", "password123")
        assertFalse(result)
    }

    // ── userExists() / emailExists() ──────────────────────────────────────────

    @Test
    fun userExists_afterRegister_returnsTrue() {
        db.registerUser("checkUser", "check@example.com", "password123")
        assertTrue(db.userExists("checkUser"))
    }

    @Test
    fun userExists_notRegistered_returnsFalse() {
        assertFalse(db.userExists("phantomUser"))
    }

    @Test
    fun emailExists_afterRegister_returnsTrue() {
        db.registerUser("emailCheck", "verify@example.com", "password123")
        assertTrue(db.emailExists("verify@example.com"))
    }
}
