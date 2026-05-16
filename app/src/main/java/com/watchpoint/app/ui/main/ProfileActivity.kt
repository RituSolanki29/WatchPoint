package com.watchpoint.app.ui.main

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

// No longer used — profile is handled by ProfileFragment inside HomeActivity
class ProfileActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
    }
}