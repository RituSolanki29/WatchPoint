package com.watchpoint.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "UserDB", null, 2) // version bumped to 2

{
    override fun onCreate(db: SQLiteDatabase) {
        val createTable = "CREATE TABLE users (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "username TEXT," +
                "password TEXT," +
                "pattern TEXT," +
                "timer_minutes INTEGER DEFAULT 15)"
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS users")
        onCreate(db)
    }

    fun registerUser(username: String, password: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put("username", username)
        values.put("password", password)
        val result = db.insert("users", null, values)
        return result != -1L
    }

    fun loginUser(username: String, password: String): Boolean {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM users WHERE username=? AND password=?",
            arrayOf(username, password)
        )
        val exists = cursor.count > 0
        cursor.close()
        return exists
    }

    fun savePattern(username: String, pattern: String): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put("pattern", pattern)
        val result = db.update("users", values, "username=?", arrayOf(username))
        return result > 0
    }

    fun getPattern(username: String): String? {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT pattern FROM users WHERE username=?",
            arrayOf(username)
        )
        var pattern: String? = null
        if (cursor.moveToFirst()) {
            pattern = cursor.getString(0)
        }
        cursor.close()
        return pattern
    }

    fun saveTimerMinutes(username: String, minutes: Int): Boolean {
        val db = this.writableDatabase
        val values = ContentValues()
        values.put("timer_minutes", minutes)
        val result = db.update("users", values, "username=?", arrayOf(username))
        return result > 0
    }

    fun getTimerMinutes(username: String): Int {
        val db = this.readableDatabase
        val cursor = db.rawQuery(
            "SELECT timer_minutes FROM users WHERE username=?",
            arrayOf(username)
        )
        var minutes = 15 // default
        if (cursor.moveToFirst()) {
            minutes = cursor.getInt(0)
        }
        cursor.close()
        return minutes
    }
}