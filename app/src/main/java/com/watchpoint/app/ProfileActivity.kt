package com.watchpoint.app

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.watchpoint.app.databinding.ActivityProfileBinding
import java.io.ByteArrayOutputStream

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var prefs: SharedPreferences

    // Camera launcher
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val photo = result.data?.extras?.get("data") as? Bitmap
            photo?.let {
                binding.ivProfile.setImageBitmap(it)
                binding.ivProfile.setPadding(0, 0, 0, 0)
                savePhotoToPrefs(it)
            }
        }
    }

    // Gallery launcher
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri: Uri? = result.data?.data
            uri?.let {
                val bitmap = MediaStore.Images.Media.getBitmap(contentResolver, it)
                binding.ivProfile.setImageBitmap(bitmap)
                binding.ivProfile.setPadding(0, 0, 0, 0)
                savePhotoToPrefs(bitmap)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        prefs = getSharedPreferences("watchpoint_prefs", MODE_PRIVATE)

        loadSavedData()

        // Back button
        binding.tvBack.setOnClickListener { finish() }

        // Profile photo tap
        binding.ivProfile.setOnClickListener { showPhotoOptions() }
        binding.tvChangePhoto.setOnClickListener { showPhotoOptions() }

        // Save buttons (both top SAVE and bottom button)
        binding.tvSave.setOnClickListener { saveProfile() }
        binding.btnSaveProfile.setOnClickListener { saveProfile() }
    }

    private fun showPhotoOptions() {
        AlertDialog.Builder(this)
            .setTitle("Change Profile Photo")
            .setItems(arrayOf("📷 Take Photo", "🖼️ Choose from Gallery")) { _, which ->
                when (which) {
                    0 -> {
                        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                        cameraLauncher.launch(intent)
                    }
                    1 -> {
                        val intent = Intent(Intent.ACTION_PICK,
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                        galleryLauncher.launch(intent)
                    }
                }
            }
            .show()
    }

    private fun loadSavedData() {
        // Load basic info
        binding.etName.setText(prefs.getString("name", ""))
        binding.etPhone.setText(prefs.getString("phone", ""))
        binding.etAddress.setText(prefs.getString("address", ""))

        // Load emergency contacts
        binding.etContact1Name.setText(prefs.getString("contact1_name", ""))
        binding.etContact1Phone.setText(prefs.getString("contact1_phone", ""))
        binding.etContact2Name.setText(prefs.getString("contact2_name", ""))
        binding.etContact2Phone.setText(prefs.getString("contact2_phone", ""))
        binding.etContact3Name.setText(prefs.getString("contact3_name", ""))
        binding.etContact3Phone.setText(prefs.getString("contact3_phone", ""))

        // Load profile photo
        val photoBase64 = prefs.getString("profile_photo", null)
        if (photoBase64 != null) {
            val bytes = Base64.decode(photoBase64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            binding.ivProfile.setImageBitmap(bitmap)
            binding.ivProfile.setPadding(0, 0, 0, 0)
        }
    }

    private fun saveProfile() {
        val name = binding.etName.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        // Validate required fields
        if (name.isEmpty()) {
            binding.tilName.error = "Name is required"
            return
        }
        if (phone.isEmpty()) {
            binding.tilPhone.error = "Phone number is required"
            return
        }

        binding.tilName.error = null
        binding.tilPhone.error = null

        prefs.edit()
            .putString("name", name)
            .putString("phone", phone)
            .putString("address", binding.etAddress.text.toString().trim())
            .putString("contact1_name", binding.etContact1Name.text.toString().trim())
            .putString("contact1_phone", binding.etContact1Phone.text.toString().trim())
            .putString("contact2_name", binding.etContact2Name.text.toString().trim())
            .putString("contact2_phone", binding.etContact2Phone.text.toString().trim())
            .putString("contact3_name", binding.etContact3Name.text.toString().trim())
            .putString("contact3_phone", binding.etContact3Phone.text.toString().trim())
            .apply()

        Toast.makeText(this, "Profile saved ✅", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun savePhotoToPrefs(bitmap: Bitmap) {
        // Compress and save photo as Base64 string
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 50, stream)
        val bytes = stream.toByteArray()
        val base64 = Base64.encodeToString(bytes, Base64.DEFAULT)
        prefs.edit().putString("profile_photo", base64).apply()
    }
}