package com.watchpoint.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 4) { // ← bumped to 4

    override fun onCreate(db: SQLiteDatabase) {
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
        // contact_type: 'primary' or 'secondary'
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS contacts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                username TEXT,
                position INTEGER,
                contact_name TEXT,
                contact_phone TEXT,
                contact_type TEXT DEFAULT 'secondary'
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 3) {
            try { db.execSQL("ALTER TABLE users ADD COLUMN email TEXT") } catch (_: Exception) {}
        }
        if (oldVersion < 4) {
            // Add contact_type column to existing contacts table
            try {
                db.execSQL("ALTER TABLE contacts ADD COLUMN contact_type TEXT DEFAULT 'secondary'")
            } catch (_: Exception) {}
        }
    }

    // ─── AUTH ─────────────────────────────────────────────────────────────────

    fun registerUser(username: String, email: String, password: String): Boolean {
        return try {
            val cv = ContentValues().apply {
                put("username", username)
                put("email", email.lowercase().trim())
                put("password", password)
            }
            writableDatabase.insertOrThrow("users", null, cv)
            true
        } catch (_: Exception) { false }
    }

    fun registerUser(username: String, password: String): Boolean {
        return try {
            val cv = ContentValues().apply {
                put("username", username)
                put("password", password)
            }
            writableDatabase.insertOrThrow("users", null, cv)
            true
        } catch (_: Exception) { false }
    }

    fun loginUser(username: String, password: String): String? {
        val c = readableDatabase.rawQuery(
            "SELECT username FROM users WHERE username = ? AND password = ?",
            arrayOf(username, password)
        )
        val result = if (c.moveToFirst()) c.getString(0) else null
        c.close()
        return result
    }

    fun loginUserByEmail(email: String, password: String): String? {
        val c = readableDatabase.rawQuery(
            "SELECT username FROM users WHERE LOWER(email) = LOWER(?) AND password = ?",
            arrayOf(email.trim(), password)
        )
        val result = if (c.moveToFirst()) c.getString(0) else null
        c.close()
        return result
    }

    fun userExists(username: String): Boolean {
        val c = readableDatabase.rawQuery("SELECT 1 FROM users WHERE username = ?", arrayOf(username))
        val ok = c.count > 0; c.close(); return ok
    }

    fun emailExists(email: String): Boolean {
        val c = readableDatabase.rawQuery(
            "SELECT 1 FROM users WHERE LOWER(email) = LOWER(?)", arrayOf(email.trim())
        )
        val ok = c.count > 0; c.close(); return ok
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
        // Ensure row exists first
        db.execSQL(
            "INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username)
        )
        // Update only name, phone, address — never touch photo or pattern
        db.execSQL(
            "UPDATE profiles SET name=?, phone=?, address=? WHERE username=?",
            arrayOf(name, phone, address, username)
        )
    }

    fun savePhoto(username: String, base64: String) {
        writableDatabase.execSQL("INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username))
        writableDatabase.execSQL("UPDATE profiles SET photo=? WHERE username=?", arrayOf(base64, username))
    }

    fun savePattern(username: String, pattern: String) {
        writableDatabase.execSQL("INSERT OR IGNORE INTO profiles (username) VALUES (?)", arrayOf(username))
        writableDatabase.execSQL("UPDATE profiles SET pattern=? WHERE username=?", arrayOf(pattern, username))
    }

    fun getPattern(username: String): String? {
        val c = readableDatabase.rawQuery("SELECT pattern FROM profiles WHERE username=?", arrayOf(username))
        var result: String? = null
        if (c.moveToFirst()) result = c.getString(0)
        c.close()
        return result?.takeIf { it.isNotBlank() }
    }

    fun getProfile(username: String): Profile {
        val c = readableDatabase.rawQuery(
            "SELECT name, phone, address, photo, pattern FROM profiles WHERE username=?",
            arrayOf(username)
        )
        return if (c.moveToFirst()) {
            Profile(
                c.getString(0) ?: "", c.getString(1) ?: "",
                c.getString(2) ?: "", c.getString(3), c.getString(4)
            ).also { c.close() }
        } else { c.close(); Profile("", "", "", null, null) }
    }

    // ─── CONTACTS ─────────────────────────────────────────────────────────────

    data class Contact(
        val name: String,
        val phone: String,
        val type: String = "secondary" // "primary" or "secondary"
    )

    /** Save full contact list (replaces all existing contacts for user). */
    fun saveContacts(username: String, contacts: List<Contact>) {
        val db = writableDatabase
        db.execSQL("DELETE FROM contacts WHERE username=?", arrayOf(username))
        contacts.forEachIndexed { i, c ->
            val cv = ContentValues().apply {
                put("username", username)
                put("position", i)
                put("contact_name", c.name)
                put("contact_phone", c.phone)
                put("contact_type", c.type)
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
        val c = readableDatabase.rawQuery(
            "SELECT contact_name, contact_phone, contact_type FROM contacts WHERE username=? ORDER BY position",
            arrayOf(username)
        )
        val list = mutableListOf<Contact>()
        while (c.moveToNext()) {
            list.add(Contact(c.getString(0) ?: "", c.getString(1) ?: "", c.getString(2) ?: "secondary"))
        }
        c.close()
        return list
    }

    fun getPrimaryContact(username: String): Contact? {
        val c = readableDatabase.rawQuery(
            "SELECT contact_name, contact_phone, contact_type FROM contacts WHERE username=? AND contact_type='primary' LIMIT 1",
            arrayOf(username)
        )
        val result = if (c.moveToFirst()) Contact(c.getString(0), c.getString(1), "primary") else null
        c.close()
        return result
    }

    fun getContactCount(username: String): Int {
        val c = readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM contacts WHERE username=? AND contact_name != ''",
            arrayOf(username)
        )
        val count = if (c.moveToFirst()) c.getInt(0) else 0
        c.close()
        return count
    }

    fun deleteAccount(username: String) {
        val db = writableDatabase
        db.delete("users", "username=?", arrayOf(username))
        db.delete("profiles", "username=?", arrayOf(username))
        db.delete("contacts", "username=?", arrayOf(username))
        db.close()
    }
}