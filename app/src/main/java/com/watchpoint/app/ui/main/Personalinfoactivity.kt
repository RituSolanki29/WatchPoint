package com.watchpoint.app.ui.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.ActivityPersonalInfoBinding
import java.io.ByteArrayOutputStream

class PersonalInfoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPersonalInfoBinding
    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private var editingName    = false
    private var editingPhone   = false
    private var editingAddress = false

    // ── Photo launchers ───────────────────────────────────────────────────────

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            (result.data?.extras?.get("data") as? Bitmap)?.let {
                binding.ivProfilePhoto.setImageBitmap(it)
                savePhotoToDB(it)
                Toast.makeText(this, "Photo updated!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                val bmp = BitmapFactory.decodeStream(
                    contentResolver.openInputStream(uri)
                )
                binding.ivProfilePhoto.setImageBitmap(bmp)
                savePhotoToDB(bmp)
                Toast.makeText(this, "Photo updated!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ── Lifecycle ─────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPersonalInfoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
        db    = DatabaseHelper(this)
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        loadProfile()
        setupListeners()
    }

    // ── Load ──────────────────────────────────────────────────────────────────

    private fun loadProfile() {
        val profile = db.getProfile(currentUsername)
        binding.etName.setText(profile.name)
        binding.etPhone.setText(profile.phone)
        binding.etAddress.setText(profile.address)
        binding.tvUsername.text = "@$currentUsername"

        profile.photo?.let {
            try {
                val bytes = Base64.decode(it, Base64.DEFAULT)
                binding.ivProfilePhoto.setImageBitmap(
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                )
            } catch (_: Exception) {}
        }
        setFieldEditable(false)
    }

    // ── Listeners ─────────────────────────────────────────────────────────────

    private fun setupListeners() {
        binding.tvBack.setOnClickListener { finish() }

        binding.ivEditPhoto.setOnClickListener { showPhotoOptions() }
        binding.ivProfilePhoto.setOnClickListener { showPhotoOptions() }

        binding.ivEditName.setOnClickListener {
            if (!editingName) startEdit(Field.NAME) else saveName()
        }
        binding.ivEditPhone.setOnClickListener {
            if (!editingPhone) startEdit(Field.PHONE) else savePhone()
        }
        binding.ivEditAddress.setOnClickListener {
            if (!editingAddress) startEdit(Field.ADDRESS) else saveAddress()
        }

        binding.btnSaveAll.setOnClickListener { saveAll() }
    }

    // ── Edit / Save per field ─────────────────────────────────────────────────

    enum class Field { NAME, PHONE, ADDRESS }

    private fun startEdit(field: Field) {
        when (field) {
            Field.NAME -> {
                editingName = true
                binding.etName.isEnabled = true
                binding.etName.requestFocus()
                binding.etName.setSelection(binding.etName.text?.length ?: 0) // cursor at end
                binding.ivEditName.setImageResource(android.R.drawable.ic_menu_save)
            }
            Field.PHONE -> {
                editingPhone = true
                binding.etPhone.isEnabled = true
                binding.etPhone.requestFocus()
                binding.etPhone.setSelection(binding.etPhone.text?.length ?: 0) // cursor at end
                binding.ivEditPhone.setImageResource(android.R.drawable.ic_menu_save)
            }
            Field.ADDRESS -> {
                editingAddress = true
                binding.etAddress.isEnabled = true
                binding.etAddress.requestFocus()
                binding.etAddress.setSelection(binding.etAddress.text?.length ?: 0) // cursor at end
                binding.ivEditAddress.setImageResource(android.R.drawable.ic_menu_save)
            }
        }
    }

    private fun saveName() {
        val name = binding.etName.text.toString().trim()
        if (name.isEmpty()) { binding.etName.error = "Name cannot be empty"; return }
        val p = db.getProfile(currentUsername)
        db.saveProfile(currentUsername, name, p.phone, p.address)
        editingName = false
        binding.etName.isEnabled = false
        binding.ivEditName.setImageResource(android.R.drawable.ic_menu_edit)
        Toast.makeText(this, "Name saved!", Toast.LENGTH_SHORT).show()
    }

    private fun savePhone() {
        val phone = binding.etPhone.text.toString().trim()

        if (!phone.matches(Regex("^[0-9]{10}$"))) {
            binding.etPhone.error = "Phone number must be exactly 10 digits"
            return
        }

        val p = db.getProfile(currentUsername)
        db.saveProfile(currentUsername, p.name, phone, p.address)

        editingPhone = false
        binding.etPhone.isEnabled = false
        binding.ivEditPhone.setImageResource(android.R.drawable.ic_menu_edit)

        Toast.makeText(this, "Phone saved!", Toast.LENGTH_SHORT).show()
    }
    private fun saveAddress() {
        val address = binding.etAddress.text.toString().trim()
        val p = db.getProfile(currentUsername)
        db.saveProfile(currentUsername, p.name, p.phone, address)
        editingAddress = false
        binding.etAddress.isEnabled = false
        binding.ivEditAddress.setImageResource(android.R.drawable.ic_menu_edit)
        Toast.makeText(this, "Address saved!", Toast.LENGTH_SHORT).show()
    }

    private fun saveAll() {
        val name    = binding.etName.text.toString().trim()
        val phone   = binding.etPhone.text.toString().trim()
        val address = binding.etAddress.text.toString().trim()

        if (name.isEmpty()) { binding.etName.error = "Name cannot be empty"; return }

        if (!phone.matches(Regex("^[0-9]{10}$"))) {
            binding.etPhone.error = "Phone number must be exactly 10 digits"
            return
        }

        db.saveProfile(currentUsername, name, phone, address)

        editingName    = false
        editingPhone   = false
        editingAddress = false
        setFieldEditable(false)
        binding.ivEditName.setImageResource(android.R.drawable.ic_menu_edit)
        binding.ivEditPhone.setImageResource(android.R.drawable.ic_menu_edit)
        binding.ivEditAddress.setImageResource(android.R.drawable.ic_menu_edit)

        Toast.makeText(this, "All changes saved! ✅", Toast.LENGTH_SHORT).show()
    }

    private fun setFieldEditable(editable: Boolean) {
        binding.etName.isEnabled    = editable
        binding.etPhone.isEnabled   = editable
        binding.etAddress.isEnabled = editable
    }

    // ── Photo ─────────────────────────────────────────────────────────────────

    private fun showPhotoOptions() {
        AlertDialog.Builder(this)
            .setTitle("Update Profile Photo")
            .setItems(arrayOf("📷  Take Photo", "🖼️  Choose from Gallery")) { _, which ->
                if (which == 0) {
                    cameraLauncher.launch(
                        Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
                    )
                } else {
                    galleryLauncher.launch(
                        Intent(
                            Intent.ACTION_PICK,
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                        )
                    )
                }
            }.show()
    }

    private fun savePhotoToDB(bitmap: Bitmap) {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
        db.savePhoto(currentUsername, Base64.encodeToString(out.toByteArray(), Base64.DEFAULT))
    }
}