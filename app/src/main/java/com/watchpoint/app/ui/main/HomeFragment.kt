package com.watchpoint.app.ui.main

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentHomeBinding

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

    // ─── Keys used to persist timer across tab switches ───────────────────────
    companion object {
        private const val KEY_ACTIVE       = "safety_active"
        private const val KEY_MINUTES      = "safety_minutes"
        private const val KEY_END_MS       = "safety_end_ms"   // SystemClock.elapsedRealtime() + remaining
    }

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
            (activity as? HomeActivity)?.switchTab(1)
        }
        binding.cardAlerts.setOnClickListener {
            Toast.makeText(requireContext(), "No new alerts", Toast.LENGTH_SHORT).show()
        }
        binding.cardDevices.setOnClickListener {
            showIntervalPicker()
        }
        binding.btnLogout.setOnClickListener {
            (activity as? HomeActivity)?.requestLogout()
        }

        refreshUI()
        restoreTimerIfActive()
    }

    override fun onResume() {
        super.onResume()
        refreshUI()
        // If safety was active but timer got cancelled (e.g. process restart), restore it
        if (!isSafetyModeActive) restoreTimerIfActive()
    }

    // ─── Persist & restore timer across tab switches ──────────────────────────

    private fun saveTimerState(remainingMs: Long) {
        val endAt = SystemClock.elapsedRealtime() + remainingMs
        prefs.edit()
            .putBoolean(KEY_ACTIVE, true)
            .putInt(KEY_MINUTES, intervalMinutes)
            .putLong(KEY_END_MS, endAt)
            .apply()
    }

    private fun clearTimerState() {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, false)
            .remove(KEY_MINUTES)
            .remove(KEY_END_MS)
            .apply()
    }

    private fun restoreTimerIfActive() {
        if (!prefs.getBoolean(KEY_ACTIVE, false)) return
        val endAt = prefs.getLong(KEY_END_MS, 0L)
        val remaining = endAt - SystemClock.elapsedRealtime()
        if (remaining <= 0) {
            // Timer already expired while we were away → launch checkin
            clearTimerState()
            launchCheckin()
            return
        }
        val minutes = prefs.getInt(KEY_MINUTES, 15)
        intervalMinutes = minutes
        totalMs = minutes * 60 * 1000L
        isSafetyModeActive = true
        applyActiveUI(minutes)
        startCountdown(remaining)
    }

    fun isSafetyActive(): Boolean = isSafetyModeActive

    // ─── Flow: Activate → bottom sheet → pattern setup ───────────────────────

    private fun startPatternSetupFlow() {
        TimerSetupBottomSheet { minutes ->
            intervalMinutes = minutes
            db.savePattern(currentUsername, "")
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
        applyActiveUI(minutes)
        startCountdown(totalMs)
    }

    private fun applyActiveUI(minutes: Int) {
        if (_binding == null) return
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
    }

    fun forceDeactivate() = deactivateSafetyMode()

    private fun promptDeactivate() {
        AlertDialog.Builder(requireContext())
            .setTitle("Deactivate Safety Mode?")
            .setMessage("Are you sure you want to stop safety monitoring?")
            .setPositiveButton("Yes, Deactivate") { _, _ -> deactivateSafetyMode() }
            .setNegativeButton("Keep Active", null)
            .show()
    }

    private fun deactivateSafetyMode() {
        if (_binding == null) return
        isSafetyModeActive = false
        countDownTimer?.cancel()
        clearTimerState()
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
                if (_binding == null) return
                val m = (ms / 60000).toInt()
                val s = ((ms % 60000) / 1000).toInt()
                binding.tvTimer.text = "%02d:%02d".format(m, s)
                binding.tvCheckinInfo.text = "Next check-in in %02d:%02d".format(m, s)
                binding.countdownRing.setProgress(ms.toFloat() / totalMs)
                // Save remaining time every tick so we can restore it
                saveTimerState(ms)
            }
            override fun onFinish() {
                if (_binding == null) return
                binding.countdownRing.setProgress(0f)
                binding.countdownRing.isActive = false
                clearTimerState()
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

    private fun refreshUI() {
        if (!isAdded || _binding == null) return
        val profile = db.getProfile(currentUsername)
        val displayName = if (profile.name.isNotBlank()) profile.name else currentUsername
        binding.tvWelcome.text = "Hello, $displayName! 👋"
        val contactCount = db.getContactCount(currentUsername)
        binding.tvContactCount.text = "$contactCount Contacts"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}