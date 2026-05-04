package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentHomeBinding
import com.watchpoint.app.ui.auth.LoginActivity

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private var countDownTimer: CountDownTimer? = null
    private var isSafetyModeActive = false
    private var intervalMinutes = 15
    private var totalMs = 0L

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", android.content.Context.MODE_PRIVATE)
        db = DatabaseHelper(requireContext())
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        binding.btnSafetyMode.setOnClickListener {
            if (isSafetyModeActive) promptDeactivate() else startPatternSetupFlow()
        }
        binding.cardPeople.setOnClickListener {
            (activity as? HomeActivity)?.switchTab(2) // People is index 2 now
        }
        binding.cardAlerts.setOnClickListener {
            Toast.makeText(requireContext(), "No new alerts", Toast.LENGTH_SHORT).show()
        }
        binding.cardDevices.setOnClickListener {
            showIntervalPicker()
        }
        binding.btnLogout.setOnClickListener { confirmLogout() }

        refreshUI()
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
    }

    private fun refreshUI() {
        if (!isAdded || _binding == null) return
        val profile = db.getProfile(currentUsername)
        val displayName = if (profile.name.isNotBlank()) profile.name else currentUsername
        binding.tvWelcome.text = "Hello, $displayName! 👋"
        val contactCount = db.getContactCount(currentUsername)
        binding.tvContactCount.text = "$contactCount Contacts"
    }

    // ─── Activate → TimerSetupBottomSheet → PatternSetup ─────────────────────

    private fun startPatternSetupFlow() {
        TimerSetupBottomSheet { minutes ->
            intervalMinutes = minutes
            db.savePattern(currentUsername, "") // clear old pattern so setup always runs fresh
            startActivity(Intent(requireContext(), PatternSetupActivity::class.java).apply {
                putExtra("interval_minutes", intervalMinutes)
                putExtra("username", currentUsername)
            })
        }.show(parentFragmentManager, "TimerSetup")
    }

    private fun showIntervalPicker() {
        if (isSafetyModeActive) {
            Toast.makeText(requireContext(), "Deactivate safety mode first to change interval", Toast.LENGTH_SHORT).show()
            return
        }
        TimerSetupBottomSheet { minutes ->
            intervalMinutes = minutes
            binding.tvIntervalStat.text = "$minutes min"
        }.show(parentFragmentManager, "IntervalPicker")
    }

    // ─── Called by HomeActivity after PatternSetupActivity returns ────────────

    fun activateSafetyMode(minutes: Int) {
        if (!isAdded || _binding == null) return
        isSafetyModeActive = true
        totalMs = minutes * 60 * 1000L
        intervalMinutes = minutes

        binding.btnSafetyMode.text = "Deactivate Safety Mode"
        binding.btnSafetyMode.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFFEF4444.toInt())
        binding.tvStatus.text = "Safety monitoring active"
        binding.tvRingStatus.text = "ACTIVE"
        binding.tvRingStatus.setTextColor(0xFF6C3CE1.toInt())
        binding.tvSafetyLabel.text = "Safety ON"
        binding.tvSafetyLabel.setTextColor(0xFF6C3CE1.toInt())
        binding.tvIntervalStat.text = "$minutes min"
        binding.countdownRing.isActive = true
        startCountdown(totalMs)
    }

    fun forceDeactivate() {
        deactivateSafetyMode()
    }

    private fun promptDeactivate() {
        AlertDialog.Builder(requireContext())
            .setTitle("Deactivate Safety Mode?")
            .setMessage("Are you sure you want to stop safety monitoring?")
            .setPositiveButton("Yes, Deactivate") { _, _ -> deactivateSafetyMode() }
            .setNegativeButton("Keep Active", null)
            .show()
    }

    private fun deactivateSafetyMode() {
        if (!isAdded || _binding == null) return
        isSafetyModeActive = false
        countDownTimer?.cancel()
        db.savePattern(currentUsername, "")

        binding.btnSafetyMode.text = "Activate Safety Mode"
        binding.btnSafetyMode.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFF6C3CE1.toInt())
        binding.tvStatus.text = "You're Secure"
        binding.tvRingStatus.text = "INACTIVE"
        binding.tvRingStatus.setTextColor(0xFF94A3B8.toInt())
        binding.tvSafetyLabel.text = "Safety OFF"
        binding.tvSafetyLabel.setTextColor(0xFF1A1A2E.toInt())
        binding.tvTimer.text = "--:--"
        binding.tvIntervalStat.text = "-- min"
        binding.tvCheckinInfo.text = "Tap button below to activate"
        binding.countdownRing.setProgress(1f)
        binding.countdownRing.isActive = false
    }

    private fun startCountdown(durationMs: Long) {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(durationMs, 1000L) {
            override fun onTick(ms: Long) {
                if (!isAdded || _binding == null) return
                val m = (ms / 60000).toInt()
                val s = ((ms % 60000) / 1000).toInt()
                binding.tvTimer.text = "%02d:%02d".format(m, s)
                binding.tvCheckinInfo.text = "Next check-in in %02d:%02d".format(m, s)
                binding.countdownRing.setProgress(ms.toFloat() / totalMs)
                binding.countdownRing.isActive = true
            }
            override fun onFinish() {
                if (!isAdded || _binding == null) return
                binding.countdownRing.setProgress(0f)
                binding.countdownRing.isActive = false
                if (isSafetyModeActive) launchCheckin()
            }
        }.start()
    }

    private fun launchCheckin() {
        startActivity(Intent(requireContext(), CheckinActivity::class.java).apply {
            putExtra("interval_minutes", intervalMinutes)
            putExtra("username", currentUsername)
        })
    }

    private fun confirmLogout() {
        AlertDialog.Builder(requireContext())
            .setTitle("Log Out")
            .setMessage("Are you sure you want to log out?")
            .setPositiveButton("Log Out") { _, _ ->
                prefs.edit()
                    .putBoolean("is_logged_in", false)
                    .remove("logged_in_username")
                    .apply()
                countDownTimer?.cancel()
                startActivity(Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}