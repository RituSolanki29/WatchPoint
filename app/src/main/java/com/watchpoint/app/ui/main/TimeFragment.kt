package com.watchpoint.app.ui.main

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.os.CountDownTimer
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentTimerBinding

class TimerFragment : Fragment() {

    private var _binding: FragmentTimerBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String

    private var selectedMinutes = 15
    private var isRunning = false
    private var countDownTimer: CountDownTimer? = null
    private var totalMs = 0L

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentTimerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
        db = DatabaseHelper(requireContext())
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        updateDisplay(selectedMinutes)
        selectChip(binding.chip15)

        binding.chip5.setOnClickListener { selectMinutes(5, binding.chip5) }
        binding.chip15.setOnClickListener { selectMinutes(15, binding.chip15) }
        binding.chip30.setOnClickListener { selectMinutes(30, binding.chip30) }
        binding.chip60.setOnClickListener { selectMinutes(60, binding.chip60) }

        binding.btnStartTimer.setOnClickListener {
            if (isRunning) stopTimer() else startTimer()
        }
    }

    private fun selectMinutes(minutes: Int, chip: TextView) {
        if (isRunning) return
        selectedMinutes = minutes
        updateDisplay(minutes)
        listOf(binding.chip5, binding.chip15, binding.chip30, binding.chip60).forEach { resetChip(it) }
        selectChip(chip)
    }

    private fun selectChip(chip: TextView) {
        chip.setBackgroundResource(R.drawable.bg_preset_chip_selected)
        chip.setTextColor(0xFFFFFFFF.toInt())
    }

    private fun resetChip(chip: TextView) {
        chip.setBackgroundResource(R.drawable.bg_preset_chip)
        chip.setTextColor(0xFF6C3CE1.toInt())
    }

    private fun updateDisplay(minutes: Int) {
        binding.tvTimerDisplay.text = "%02d:00".format(minutes)
        binding.timerRing.setProgress(1f)
    }

    private fun startTimer() {
        isRunning = true
        totalMs = selectedMinutes * 60 * 1000L
        binding.btnStartTimer.text = "Stop"
        binding.btnStartTimer.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFFEF4444.toInt())
        binding.timerRing.isActive = true

        countDownTimer = object : CountDownTimer(totalMs, 1000L) {
            override fun onTick(ms: Long) {
                if (!isAdded) return
                val m = (ms / 60000).toInt()
                val s = ((ms % 60000) / 1000).toInt()
                binding.tvTimerDisplay.text = "%02d:%02d".format(m, s)
                binding.tvTimerLabel.text = "Safety Timer"
                binding.timerRing.setProgress(ms.toFloat() / totalMs)
            }
            override fun onFinish() {
                if (!isAdded) return
                binding.timerRing.setProgress(0f)
                binding.timerRing.isActive = false
                stopTimer()
                Toast.makeText(requireContext(), "⏰ Timer finished! Stay safe.", Toast.LENGTH_SHORT).show()
            }
        }.start()
    }

    private fun stopTimer() {
        isRunning = false
        countDownTimer?.cancel()
        binding.btnStartTimer.text = "Start"
        binding.btnStartTimer.backgroundTintList =
            android.content.res.ColorStateList.valueOf(0xFF6C3CE1.toInt())
        binding.timerRing.isActive = false
        updateDisplay(selectedMinutes)
        binding.tvTimerLabel.text = "Safety Timer"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        countDownTimer?.cancel()
        _binding = null
    }
}