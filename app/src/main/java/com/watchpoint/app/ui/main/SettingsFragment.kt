package com.watchpoint.app.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentSettingsBinding
import com.watchpoint.app.ui.auth.LoginActivity

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: SharedPreferences

    companion object {
        private const val REQUEST_CAMERA   = 3001
        private const val REQUEST_LOCATION = 3002
        private const val REQUEST_SMS      = 3003
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)

        setupPermissionRows()
        setupSettingsRows()
    }

    override fun onResume() {
        super.onResume()
        // Refresh permission statuses when returning from system settings
        if (::prefs.isInitialized) refreshPermissionStatuses()
    }

    // ── Permissions ───────────────────────────────────────────────────────────

    private fun setupPermissionRows() {
        refreshPermissionStatuses()

        binding.rowPermCamera.setOnClickListener {
            if (!isGranted(Manifest.permission.CAMERA)) {
                requestOrOpenSettings(
                    Manifest.permission.CAMERA,
                    REQUEST_CAMERA,
                    "Camera permission is needed for face verification during check-in."
                )
            } else {
                Toast.makeText(requireContext(),
                    "Camera permission already granted ✅", Toast.LENGTH_SHORT).show()
            }
        }

        binding.rowPermLocation.setOnClickListener {
            if (!isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) {
                requestOrOpenSettings(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    REQUEST_LOCATION,
                    "Location permission is needed to include your GPS coordinates in emergency alerts."
                )
            } else {
                Toast.makeText(requireContext(),
                    "Location permission already granted ✅", Toast.LENGTH_SHORT).show()
            }
        }

        binding.rowPermSms.setOnClickListener {
            if (!isGranted(Manifest.permission.SEND_SMS)) {
                requestOrOpenSettings(
                    Manifest.permission.SEND_SMS,
                    REQUEST_SMS,
                    "SMS permission is needed to send emergency alerts to your contacts."
                )
            } else {
                Toast.makeText(requireContext(),
                    "SMS permission already granted ✅", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun refreshPermissionStatuses() {
        if (_binding == null) return

        updatePermissionRow(
            isGranted(Manifest.permission.CAMERA),
            binding.tvPermCameraStatus,
            binding.btnPermCamera
        )
        updatePermissionRow(
            isGranted(Manifest.permission.ACCESS_FINE_LOCATION),
            binding.tvPermLocationStatus,
            binding.btnPermLocation
        )
        updatePermissionRow(
            isGranted(Manifest.permission.SEND_SMS),
            binding.tvPermSmsStatus,
            binding.btnPermSms
        )

        // Vibration — always available, no runtime permission needed
        val hasVibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = requireContext().getSystemService(Context.VIBRATOR_MANAGER_SERVICE)
                    as? VibratorManager
            vm?.defaultVibrator?.hasVibrator() == true
        } else {
            @Suppress("DEPRECATION")
            (requireContext().getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                ?.hasVibrator() == true
        }

        binding.tvPermVibrationStatus.text =
            if (hasVibrator) "✅ Available" else "❌ Not available on this device"
        binding.tvPermVibrationStatus.setTextColor(
            if (hasVibrator) 0xFF4CAF50.toInt() else 0xFFEF4444.toInt()
        )
    }

    private fun updatePermissionRow(
        granted: Boolean,
        statusTv: android.widget.TextView,
        enableBtn: android.widget.TextView
    ) {
        if (granted) {
            statusTv.text = "✅ Granted"
            statusTv.setTextColor(0xFF4CAF50.toInt())
            enableBtn.visibility = View.GONE
        } else {
            statusTv.text = "❌ Not granted — tap to enable"
            statusTv.setTextColor(0xFFEF4444.toInt())
            enableBtn.visibility = View.VISIBLE
        }
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(requireContext(), permission) ==
                PackageManager.PERMISSION_GRANTED

    private fun requestOrOpenSettings(
        permission: String,
        requestCode: Int,
        rationale: String
    ) {
        if (shouldShowRequestPermissionRationale(permission)) {
            // User denied once — show rationale then request
            AlertDialog.Builder(requireContext())
                .setTitle("Permission Required")
                .setMessage(rationale)
                .setPositiveButton("Grant") { _, _ ->
                    requestPermissions(arrayOf(permission), requestCode)
                }
                .setNegativeButton("Cancel", null)
                .show()
        } else if (!isGranted(permission)) {
            // First request OR permanently denied
            // Try requesting first; if denied permanently, will need settings
            requestPermissions(arrayOf(permission), requestCode)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        results: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        val granted = results.isNotEmpty() &&
                results[0] == PackageManager.PERMISSION_GRANTED

        if (granted) {
            val name = when (requestCode) {
                REQUEST_CAMERA   -> "Camera"
                REQUEST_LOCATION -> "Location"
                REQUEST_SMS      -> "SMS"
                else             -> "Permission"
            }
            Toast.makeText(requireContext(),
                "$name permission granted ✅", Toast.LENGTH_SHORT).show()
        } else {
            // Permanently denied — send to app settings
            AlertDialog.Builder(requireContext())
                .setTitle("Permission Denied")
                .setMessage(
                    "This permission was denied. Please enable it manually in " +
                            "App Settings → Permissions."
                )
                .setPositiveButton("Open Settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", requireContext().packageName, null)
                    })
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        refreshPermissionStatuses()
    }

    // ── Settings rows ─────────────────────────────────────────────────────────

    private fun setupSettingsRows() {
        binding.rowGeneral.setOnClickListener {
            Toast.makeText(requireContext(),
                "General settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowSecuritySettings.setOnClickListener {
            Toast.makeText(requireContext(),
                "Security settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowNotifSettings.setOnClickListener {
            Toast.makeText(requireContext(),
                "Notification settings coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowCameraSettings.setOnClickListener {
            Toast.makeText(requireContext(),
                "Camera settings coming soon", Toast.LENGTH_SHORT).show()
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
            Toast.makeText(requireContext(),
                "Help & Support coming soon", Toast.LENGTH_SHORT).show()
        }
        binding.rowDeleteAccount.setOnClickListener { confirmDeleteAccount() }
    }

    private fun confirmDeleteAccount() {
        val frag = parentFragmentManager.findFragmentByTag("home") as? HomeFragment
        val timerActive = frag?.isSafetyActive() == true

        val warningMsg = if (timerActive)
            "The safety timer is currently running and will be stopped.\n\n" +
                    "This will permanently delete your account and all data. This cannot be undone."
        else
            "This will permanently delete your account and all data. " +
                    "This cannot be undone. Are you sure?"

        AlertDialog.Builder(requireContext())
            .setTitle("Delete Account")
            .setMessage(warningMsg)
            .setPositiveButton("Delete") { _, _ ->
                val username = prefs.getString("logged_in_username", "") ?: ""
                DatabaseHelper(requireContext()).deleteAccount(username)
                prefs.edit().clear().apply()
                startActivity(
                    Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}