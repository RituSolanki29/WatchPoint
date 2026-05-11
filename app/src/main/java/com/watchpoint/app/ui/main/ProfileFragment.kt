package com.watchpoint.app.ui.main

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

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

        binding.rowPersonalInfo.setOnClickListener {
            startActivity(Intent(requireContext(), PersonalInfoActivity::class.java))
        }

        binding.rowSecurity.setOnClickListener {
            Toast.makeText(requireContext(), "Security settings coming soon", Toast.LENGTH_SHORT).show()
        }

        binding.rowNotifications.setOnClickListener {
            Toast.makeText(requireContext(), "Notification settings coming soon", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) loadProfile()
    }

    private fun loadProfile() {
        if (!isAdded || _binding == null) return
        val profile = db.getProfile(currentUsername)
        binding.tvProfileName.text =
            if (profile.name.isNotBlank()) profile.name else "Your Name"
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}