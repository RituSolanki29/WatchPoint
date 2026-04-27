package com.watchpoint.app.ui.main

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.LayoutInflater
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityProfileBinding
import java.io.ByteArrayOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private val contactViews = mutableListOf<Pair<TextInputEditText, TextInputEditText>>()
    private var currentContactIndex = 0

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            (result.data?.extras?.get("data") as? Bitmap)?.let {
                binding.ivProfilePhoto.setImageBitmap(it)
                savePhotoToDB(it)
            }
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                val bmp = BitmapFactory.decodeStream(contentResolver.openInputStream(uri))
                binding.ivProfilePhoto.setImageBitmap(bmp)
                savePhotoToDB(bmp)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)
        db = DatabaseHelper(this)

        // ✅ Always scope to logged-in user
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        binding.tvBack.setOnClickListener { finish() }
        binding.tvSave.setOnClickListener { saveProfile() }
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
        binding.ivProfile.setOnClickListener { showPhotoOptions() }
        binding.tvAddContact.setOnClickListener { addContactRow() }

        loadSavedData()
    }

    // ─── LOAD ─────────────────────────────────────────────────────────────────

    private fun loadSavedData() {
        val profile = db.getProfile(currentUsername)

        binding.etName.setText(profile.name)
        binding.etPhone.setText(profile.phone)
        binding.etAddress.setText(profile.address)

        binding.tvProfileName.text = if (profile.name.isNotBlank()) profile.name else "Your Name"
        binding.tvProfileUsername.text = "@$currentUsername"

        // Load profile photo
        if (profile.photo != null) {
            try {
                val bytes = Base64.decode(profile.photo, Base64.DEFAULT)
                binding.ivProfilePhoto.setImageBitmap(
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                )
            } catch (_: Exception) {}
        }

        // Load contacts from DB
        val contacts = db.getContacts(currentUsername)
        if (contacts.isEmpty()) {
            addContactRow()
        } else {
            contacts.forEach { addContactRow(it.name, it.phone) }
        }
    }

    // ─── CONTACT ROW ──────────────────────────────────────────────────────────

    private fun addContactRow(name: String = "", phone: String = "") {
        val index = currentContactIndex++
        val row = LayoutInflater.from(this)
            .inflate(R.layout.item_contact_row, binding.contactsContainer, false)

        val etName  = row.findViewById<TextInputEditText>(R.id.etContactName)
        val etPhone = row.findViewById<TextInputEditText>(R.id.etContactPhone)
        val tvLabel = row.findViewById<TextView>(R.id.tvContactLabel)
        val btnDel  = row.findViewById<ImageButton>(R.id.btnDeleteContact)

        tvLabel.text = if (index == 0) "Contact ${index + 1} • PRIMARY" else "Contact ${index + 1}"
        etName.setText(name)
        etPhone.setText(phone)

        val pair = Pair(etName, etPhone)
        contactViews.add(pair)

        btnDel.setOnClickListener {
            binding.contactsContainer.removeView(row)
            contactViews.remove(pair)
        }

        binding.contactsContainer.addView(row)
    }

    // ─── SAVE ─────────────────────────────────────────────────────────────────

    private fun saveProfile() {
        val name  = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        if (name.isEmpty())  { binding.tilName.error  = "Name required";  return }
        if (phone.isEmpty()) { binding.tilPhone.error = "Phone required"; return }
        binding.tilName.error  = null
        binding.tilPhone.error = null

        // Save profile fields to DB under currentUsername
        db.saveProfile(currentUsername, name, phone, binding.etAddress.text.toString().trim())

        // Save contacts to DB under currentUsername
        val contacts = contactViews.map { (n, p) ->
            DatabaseHelper.Contact(n.text.toString().trim(), p.text.toString().trim())
        }
        db.saveContacts(currentUsername, contacts)

        Toast.makeText(this, "Profile saved ✅", Toast.LENGTH_SHORT).show()
        finish()
    }

    // ─── PHOTO ────────────────────────────────────────────────────────────────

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
            }.show()
    }

    private fun savePhotoToDB(bmp: Bitmap) {
        val stream = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 60, stream)
        val b64 = Base64.encodeToString(stream.toByteArray(), Base64.DEFAULT)
        db.savePhoto(currentUsername, b64)
    }
}