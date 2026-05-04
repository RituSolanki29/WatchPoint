package com.watchpoint.app.ui.main

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentSettingsBinding
import com.watchpoint.app.ui.auth.LoginActivity

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: SharedPreferences

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)

        binding.rowGeneral.setOnClickListener {
            Toast.makeText(requireContext(), "General settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowSecuritySettings.setOnClickListener {
            Toast.makeText(requireContext(), "Security settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowNotifSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Notification settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowCameraSettings.setOnClickListener {
            Toast.makeText(requireContext(), "Camera settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowAbout.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("About WatchPoint")
                .setMessage(
                    "WatchPoint v1.0\n\nSmart Security. Real-time Protection.\n\n" +
                    "WatchPoint keeps you and your loved ones safe by monitoring " +
                    "your surroundings and alerting your emergency contacts when you need help."
                )
                .setPositiveButton("OK", null)
                .show()
        }
        binding.rowHelp.setOnClickListener {
            Toast.makeText(requireContext(), "Help & Support coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowDeleteAccount.setOnClickListener { confirmDeleteAccount() }
    }

    private fun confirmDeleteAccount() {
        val homeActivity = activity as? HomeActivity
        val timerActive = homeActivity?.let {
            // Access homeFragment via reflection-free cast
            val frag = parentFragmentManager.findFragmentByTag("home") as? HomeFragment
            frag?.isSafetyActive() == true
        } ?: false

        val warningMsg = if (timerActive)
            "The safety timer is currently running and will be stopped.\n\nThis will permanently delete your account and all data. This cannot be undone."
        else
            "This will permanently delete your account and all data. This cannot be undone. Are you sure?"

        AlertDialog.Builder(requireContext())
            .setTitle("Delete Account")
            .setMessage(warningMsg)
            .setPositiveButton("Delete") { _, _ ->
                val username = prefs.getString("logged_in_username", "") ?: ""
                DatabaseHelper(requireContext()).deleteAccount(username)
                prefs.edit().clear().apply()
                startActivity(Intent(requireContext(), com.watchpoint.app.ui.auth.LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}