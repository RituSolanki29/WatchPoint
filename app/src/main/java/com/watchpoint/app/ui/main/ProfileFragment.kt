package com.watchpoint.app.ui.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.text.InputType
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentProfileBinding
import com.watchpoint.app.ui.auth.LoginActivity
import java.io.ByteArrayOutputStream

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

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
                val bmp = BitmapFactory.decodeStream(
                    requireContext().contentResolver.openInputStream(uri)
                )
                binding.ivProfilePhoto.setImageBitmap(bmp)
                savePhotoToDB(bmp)
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
        db = DatabaseHelper(requireContext())
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        loadProfile()

        binding.ivProfile.setOnClickListener { showPhotoOptions() }
        binding.rowPersonalInfo.setOnClickListener { showEditProfileDialog() }
        binding.rowSecurity.setOnClickListener {
            Toast.makeText(requireContext(), "Security settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowNotifications.setOnClickListener {
            Toast.makeText(requireContext(), "Notification settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowLogout.setOnClickListener { confirmLogout() }
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) loadProfile()
    }

    private fun loadProfile() {
        if (!isAdded || _binding == null) return
        val profile = db.getProfile(currentUsername)
        binding.tvProfileName.text = if (profile.name.isNotBlank()) profile.name else "Your Name"
        binding.tvProfileUsername.text = currentUsername

        profile.photo?.let {
            try {
                val bytes = Base64.decode(it, Base64.DEFAULT)
                binding.ivProfilePhoto.setImageBitmap(
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                )
            } catch (_: Exception) {}
        }
    }

    private fun showEditProfileDialog() {
        val profile = db.getProfile(currentUsername)
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 32, 64, 16)
        }
        val etName = EditText(requireContext()).apply {
            hint = "Full Name"
            inputType = InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            setText(profile.name)
        }
        val etPhone = EditText(requireContext()).apply {
            hint = "Phone Number"
            inputType = InputType.TYPE_CLASS_PHONE
            setText(profile.phone)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = 24 }
        }
        layout.addView(etName)
        layout.addView(etPhone)

        AlertDialog.Builder(requireContext())
            .setTitle("Personal Information")
            .setView(layout)
            .setPositiveButton("Save") { _, _ ->
                db.saveProfile(
                    currentUsername,
                    etName.text.toString().trim(),
                    etPhone.text.toString().trim(),
                    profile.address
                )
                loadProfile()
                Toast.makeText(requireContext(), "Profile updated!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPhotoOptions() {
        AlertDialog.Builder(requireContext())
            .setTitle("Change Photo")
            .setItems(arrayOf("Take Photo", "Choose from Gallery")) { _, which ->
                if (which == 0) {
                    cameraLauncher.launch(Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE))
                } else {
                    galleryLauncher.launch(
                        Intent(Intent.ACTION_PICK,
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                    )
                }
            }.show()
    }

    private fun savePhotoToDB(bitmap: Bitmap) {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
        db.savePhoto(currentUsername, Base64.encodeToString(out.toByteArray(), Base64.DEFAULT))
    }

    private fun confirmLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Log Out")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Log Out") { _, _ -> logout() }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun logout() {
        prefs.edit()
            .putBoolean("is_logged_in", false)
            .remove("logged_in_username")
            .apply()
        startActivity(Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}