package com.watchpoint.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 3) { // ← version bumped to 3

    override fun onCreate(db: SQLiteDatabase) {
        // Users table — email column added
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT UNIQUE,
                email TEXT UNIQUE,
                password TEXT
            )"""
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS profiles (
                username TEXT PRIMARY KEY,
                name TEXT,
                phone TEXT,
                address TEXT,
                photo TEXT,
                pattern TEXT,
                contact_count INTEGER DEFAULT 0
            )"""
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS contacts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT,
                position INTEGER,
                contact_name TEXT,
                contact_phone TEXT
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            // Safely add email column if upgrading from v1 or v2
            try {
                db.execSQL("ALTER TABLE users ADD COLUMN email TEXT")
            } catch (e: Exception) {
                // Column may already exist; safe to ignore
            }
        }
    }

    // ─── AUTH ─────────────────────────────────────────────────────────────────

    /** Register with username + email + password. Returns false if username or email already taken. */
    fun registerUser(username: String, email: String, password: String): Boolean {
        return try {
            val db = writableDatabase
            val cv = ContentValues().apply {
                put("username", username)
                put("email", email.lowercase().trim())
                put("password", password)
            }
            db.insertOrThrow("users", null, cv)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Legacy overload — keeps existing callers that don't pass email working. */
    fun registerUser(username: String, password: String): Boolean {
        return try {
            val db = writableDatabase
            val cv = ContentValues().apply {
                put("username", username)
                put("password", password)
            }
            db.insertOrThrow("users", null, cv)
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Login by username. Returns the username on success, null on failure.
     * (Changed return type from Boolean → String? to support both username & email login.)
     */
    fun loginUser(username: String, password: String): String? {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT username FROM users WHERE username = ? AND password = ?",
            arrayOf(username, password)
        )
        val result = if (c.moveToFirst()) c.getString(0) else null
        c.close()
        return result
    }

    /**
     * Login by email. Returns the username on success, null on failure.
     * Email comparison is case-insensitive.
     */
    fun loginUserByEmail(email: String, password: String): String? {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT username FROM users WHERE LOWER(email) = LOWER(?) AND password = ?",
            arrayOf(email.trim(), password)
        )
        val result = if (c.moveToFirst()) c.getString(0) else null
        c.close()
        return result
    }

    /** Check if a username exists in the DB. */
    fun userExists(username: String): Boolean {
        val db = readableDatabase
        val c = db.rawQuery("SELECT 1 FROM users WHERE username = ?", arrayOf(username))
        val ok = c.count > 0
        c.close()
        return ok
    }

    /** Check if an email exists in the DB. */
    fun emailExists(email: String): Boolean {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?)",
            arrayOf(email.trim())
        )
        val ok = c.count > 0
        c.close()
        return ok
    }

    // ─── PROFILE ──────────────────────────────────────────────────────────────

    data class Profile(
        val name: String,
        val phone: String,
        val address: String,
        val photo: String?,
        val pattern: String?
    )

    fun saveProfile(username: String, name: String, phone: String, address: String) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("username", username)
            put("name", name)
            put("phone", phone)
            put("address", address)
        }
        db.insertWithOnConflict("profiles", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun savePhoto(username: String, base64: String) {
        val db = writableDatabase
        db.execSQL("INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username))
        db.execSQL("UPDATE profiles SET photo=? WHERE username=?", arrayOf(base64, username))
    }

    fun savePattern(username: String, pattern: String) {
        val db = writableDatabase
        db.execSQL("INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username))
        db.execSQL("UPDATE profiles SET pattern=? WHERE username=?", arrayOf(pattern, username))
    }

    fun getPattern(username: String): String? {
        val db = readableDatabase
        val c = db.rawQuery("SELECT pattern FROM profiles WHERE username=?", arrayOf(username))
        var result: String? = null
        if (c.moveToFirst()) result = c.getString(0)
        c.close()
        return result?.takeIf { it.isNotBlank() }
    }

    fun getProfile(username: String): Profile {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT name, phone, address, photo, pattern FROM profiles WHERE username=?",
            arrayOf(username)
        )
        return if (c.moveToFirst()) {
            Profile(
                name    = c.getString(0) ?: "",
                phone   = c.getString(1) ?: "",
                address = c.getString(2) ?: "",
                photo   = c.getString(3),
                pattern = c.getString(4)
            ).also { c.close() }
        } else {
            c.close()
            Profile("", "", "", null, null)
        }
    }

    // ─── CONTACTS ─────────────────────────────────────────────────────────────

    data class Contact(val name: String, val phone: String)

    fun saveContacts(username: String, contacts: List<Contact>) {
        val db = writableDatabase
        db.execSQL("DELETE FROM contacts WHERE username=?", arrayOf(username))
        contacts.forEachIndexed { i, c ->
            val cv = ContentValues().apply {
                put("username", username)
                put("position", i)
                put("contact_name", c.name)
                put("contact_phone", c.phone)
            }
            db.insert("contacts", null, cv)
        }
        db.execSQL("INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username))
        db.execSQL(
            "UPDATE profiles SET contact_count=? WHERE username=?",
            arrayOf(contacts.size, username)
        )
    }

    fun getContacts(username: String): List<Contact> {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT contact_name, contact_phone FROM contacts WHERE username=? ORDER BY position",
            arrayOf(username)
        )
        val list = mutableListOf<Contact>()
        while (c.moveToNext()) {
            list.add(Contact(c.getString(0) ?: "", c.getString(1) ?: ""))
        }
        c.close()
        return list
    }

    fun getContactCount(username: String): Int {
        val db = readableDatabase
        val c = db.rawQuery(
            "SELECT COUNT(*) FROM contacts WHERE username=? AND contact_name != ''",
            arrayOf(username)
        )
        val count = if (c.moveToFirst()) c.getInt(0) else 0
        c.close()
        return count
    }

    fun deleteAccount(username: String) {
        val db = writableDatabase
        db.delete("users",    "username=?", arrayOf(username))
        db.delete("profiles", "username=?", arrayOf(username))
        db.delete("contacts", "username=?", arrayOf(username))
        db.close()
    }
}