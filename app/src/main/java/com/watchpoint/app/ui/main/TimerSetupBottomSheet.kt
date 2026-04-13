package com.watchpoint.app.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.watchpoint.app.R

/**
 * Bottom sheet that lets the user choose their safety-mode check-in interval.
 *
 * Usage:
 *   val sheet = TimerSetupBottomSheet { selectedMinutes ->
 *       activateSafetyMode(selectedMinutes)
 *   }
 *   sheet.show(supportFragmentManager, "TimerSetup")
 */
class TimerSetupBottomSheet(
    private val onActivate: (Int) -> Unit
) : BottomSheetDialogFragment() {

    private val presets = listOf(5, 15, 30, 45, 60, 90)
    private var selectedMinutes = 15   // default
    private var customMinutes = 15

    // Chip view references (set in onViewCreated)
    private val chipViews = mutableMapOf<Int, View>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.dialog_timer_setup, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Map preset minutes → chip view IDs
        val chipIds = mapOf(
            5 to R.id.chip5,
            15 to R.id.chip15,
            30 to R.id.chip30,
            45 to R.id.chip45,
            60 to R.id.chip60,
            90 to R.id.chip90
        )

        chipIds.forEach { (minutes, id) ->
            val chip = view.findViewById<View>(id)
            chipViews[minutes] = chip
            chip.setOnClickListener {
                selectedMinutes = minutes
                customMinutes = minutes
                updateChipSelections()
                view.findViewById<TextView>(R.id.tvCustomValue).text = "${minutes}m"
            }
        }

        // Custom stepper
        val tvCustomValue = view.findViewById<TextView>(R.id.tvCustomValue)
        view.findViewById<View>(R.id.btnDecrease).setOnClickListener {
            if (customMinutes > 1) {
                customMinutes -= 1
                selectedMinutes = customMinutes
                clearChipSelection()
                tvCustomValue.text = "${customMinutes}m"
            }
        }
        view.findViewById<View>(R.id.btnIncrease).setOnClickListener {
            if (customMinutes < 180) {
                customMinutes += 1
                selectedMinutes = customMinutes
                clearChipSelection()
                tvCustomValue.text = "${customMinutes}m"
            }
        }

        // Activate button
        view.findViewById<View>(R.id.btnActivate).setOnClickListener {
            dismiss()
            onActivate(selectedMinutes)
        }

        // Initialise selection on 15min chip
        updateChipSelections()
    }

    private fun updateChipSelections() {
        chipViews.forEach { (minutes, chip) ->
            if (minutes == selectedMinutes) {
                chip.setBackgroundResource(R.drawable.bg_preset_chip_selected)
                // Tint the number text green for selected chip
                chip.findViewWithTag<TextView?>("num")
                    ?.setTextColor(requireContext().getColor(R.color.accent_lime))
            } else {
                chip.setBackgroundResource(R.drawable.bg_preset_chip)
            }
        }
    }

    private fun clearChipSelection() {
        // Deselect all chips (custom value is active)
        chipViews.values.forEach { it.setBackgroundResource(R.drawable.bg_preset_chip) }
    }

    override fun getTheme(): Int = R.style.TimerBottomSheet
}