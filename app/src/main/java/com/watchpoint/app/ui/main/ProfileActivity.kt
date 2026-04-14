package com.watchpoint.app.ui.main

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.watchpoint.app.R
import com.watchpoint.app.databinding.ActivityProfileBinding
import java.io.ByteArrayOutputStream
import java.io.InputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var prefs: SharedPreferences

    // Dynamic contacts
    private val contactViews = mutableListOf<Pair<TextInputEditText, TextInputEditText>>()
    private var currentContactIndex = 0

    // Camera
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val photo = result.data?.extras?.get("data") as? Bitmap
            photo?.let {
                binding.ivProfile.setImageBitmap(it)
                savePhoto(it)
            }
        }
    }

    // Gallery
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            uri?.let {
                val inputStream: InputStream? = contentResolver.openInputStream(it)
                val bitmap = BitmapFactory.decodeStream(inputStream)
                binding.ivProfile.setImageBitmap(bitmap)
                savePhoto(bitmap)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        binding.tvBack.setOnClickListener { finish() }
        binding.tvSave.setOnClickListener { saveProfile() }
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.ivProfile.setOnClickListener { showPhotoOptions() }

        binding.tvAddContact.setOnClickListener { addContactRow() }

        loadSavedData()
    }

    // ───────── LOAD DATA ─────────

    private fun loadSavedData() {
        binding.etName.setText(prefs.getString("name", ""))
        binding.etPhone.setText(prefs.getString("phone", ""))
        binding.etAddress.setText(prefs.getString("address", ""))

        val username = prefs.getString("username", "username") ?: "username"
        binding.tvProfileName.text = prefs.getString("name", "Your Name")
        binding.tvProfileUsername.text = "@$username"

        // Load photo
        val b64 = prefs.getString("profile_photo", null)
        if (b64 != null) {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            binding.ivProfile.setImageBitmap(bitmap)
        }

        // Load dynamic contacts
        val count = prefs.getInt("contact_count", 0)

        if (count == 0) {
            addContactRow()
        } else {
            for (i in 0 until count) {
                val name = prefs.getString("contact${i}_name", "") ?: ""
                val phone = prefs.getString("contact${i}_phone", "") ?: ""
                addContactRow(name, phone)
            }
        }
    }

    // ───────── CONTACT ROW ─────────

    private fun addContactRow(name: String = "", phone: String = "") {

        val index = currentContactIndex++

        val row = LayoutInflater.from(this)
            .inflate(R.layout.item_contact_row, binding.contactsContainer, false)

        val etName = row.findViewById<TextInputEditText>(R.id.etContactName)
        val etPhone = row.findViewById<TextInputEditText>(R.id.etContactPhone)
        val tvLabel = row.findViewById<TextView>(R.id.tvContactLabel)
        val btnDelete = row.findViewById<ImageButton>(R.id.btnDeleteContact)

        tvLabel.text = if (index == 0)
            "Contact ${index + 1} • PRIMARY"
        else
            "Contact ${index + 1}"

        etName.setText(name)
        etPhone.setText(phone)

        contactViews.add(Pair(etName, etPhone))

        btnDelete.setOnClickListener {
            binding.contactsContainer.removeView(row)
            contactViews.remove(Pair(etName, etPhone))
        }

        binding.contactsContainer.addView(row)
    }

    // ───────── SAVE PROFILE ─────────

    private fun saveProfile() {

        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        if (name.isEmpty()) {
            binding.tilName.error = "Name required"
            return
        }

        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone required"
            return
        }

        binding.tilName.error = null
        binding.tilPhone.error = null

        prefs.edit().apply {
            putString("name", name)
            putString("phone", phone)
            putString("address", binding.etAddress.text.toString().trim())

            putInt("contact_count", contactViews.size)

            contactViews.forEachIndexed { i, pair ->
                putString("contact${i}_name", pair.first.text.toString())
                putString("contact${i}_phone", pair.second.text.toString())
            }

            apply()
        }

        Toast.makeText(this, "Profile saved ✅", Toast.LENGTH_SHORT).show()
        finish()
    }

    // ───────── PHOTO ─────────

    private fun showPhotoOptions() {
        AlertDialog.Builder(this)
            .setTitle("Change Profile Photo")
            .setItems(arrayOf("📷 Take Photo", "🖼️ Gallery")) { _, which ->
                when (which) {
                    0 -> cameraLauncher.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE))
                    1 -> galleryLauncher.launch(
                        Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    )
                }
            }
            .show()
    }

    private fun savePhoto(bitmap: Bitmap) {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 60, stream)

        val base64 = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
        prefs.edit().putString("profile_photo", base64).apply()
    }
}