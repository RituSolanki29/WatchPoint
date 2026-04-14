package com.watchpoint.app.ui.main

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.watchpoint.app.R

class TimerSetupBottomSheet(
    private val onActivate: (Int) -> Unit
) : BottomSheetDialogFragment() {

    private val presetMap = mapOf(
        R.id.chip5 to 5,
        R.id.chip15 to 15,
        R.id.chip30 to 30,
        R.id.chip45 to 45,
        R.id.chip60 to 60,
        R.id.chip90 to 90
    )

    private var selectedMinutes = 15
    private var customMinutes = 15

    private val chipViews = mutableMapOf<Int, LinearLayout>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.dialog_timer_setup, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Preset chips
        presetMap.forEach { (id, minutes) ->
            val chip = view.findViewById<LinearLayout>(id)
            chipViews[minutes] = chip

            chip.setOnClickListener {
                selectedMinutes = minutes
                customMinutes = minutes
                updateSelections()

                view.findViewById<TextView>(R.id.tvCustomValue).text = "${minutes}m"
            }
        }

        val tvCustom = view.findViewById<TextView>(R.id.tvCustomValue)

        // Decrease button
        view.findViewById<TextView>(R.id.btnDecrease).setOnClickListener {
            if (customMinutes > 1) {
                customMinutes--
                selectedMinutes = customMinutes
                clearAllChips()
                tvCustom.text = "${customMinutes}m"
            }
        }

        // Increase button
        view.findViewById<TextView>(R.id.btnIncrease).setOnClickListener {
            if (customMinutes < 180) {
                customMinutes++
                selectedMinutes = customMinutes
                clearAllChips()
                tvCustom.text = "${customMinutes}m"
            }
        }

        // Activate button
        view.findViewById<View>(R.id.btnActivate).setOnClickListener {
            dismiss()
            onActivate(selectedMinutes)
        }

        updateSelections()
    }

    private fun updateSelections() {
        chipViews.forEach { (minutes, chip) ->
            chip.setBackgroundResource(
                if (minutes == selectedMinutes)
                    R.drawable.bg_preset_chip_selected
                else
                    R.drawable.bg_preset_chip
            )
        }
    }

    private fun clearAllChips() {
        chipViews.values.forEach {
            it.setBackgroundResource(R.drawable.bg_preset_chip)
        }
    }

    override fun getTheme(): Int {
        return R.style.TimerBottomSheet
    }
}