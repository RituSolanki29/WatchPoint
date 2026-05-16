package com.watchpoint.app.ui.main

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.watchpoint.app.R
import com.watchpoint.app.data.DatabaseHelper
import com.watchpoint.app.databinding.FragmentPeopleBinding

class PeopleFragment : Fragment() {

    private var _binding: FragmentPeopleBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefs: SharedPreferences
    private lateinit var db: DatabaseHelper
    private lateinit var currentUsername: String
    private var allContacts = listOf<DatabaseHelper.Contact>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPeopleBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = requireContext().getSharedPreferences("watchpoint_prefs", Context.MODE_PRIVATE)
        db = DatabaseHelper(requireContext())
        currentUsername = prefs.getString("logged_in_username", "") ?: ""

        binding.btnAddContact.setOnClickListener { showAddContactDialog() }
        binding.btnAddFirstContact.setOnClickListener { showAddContactDialog() }

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { filterContacts(s.toString()) }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        loadContacts()
    }

    override fun onResume() {
        super.onResume()
        if (::db.isInitialized) loadContacts()
    }

    private fun loadContacts() {
        allContacts = db.getContacts(currentUsername)
        renderContacts(allContacts)
    }

    private fun filterContacts(query: String) {
        val filtered = if (query.isBlank()) allContacts
        else allContacts.filter {
            it.name.contains(query, ignoreCase = true) || it.phone.contains(query)
        }
        renderContacts(filtered)
    }

    private fun renderContacts(contacts: List<DatabaseHelper.Contact>) {
        if (!isAdded || _binding == null) return
        binding.contactsContainer.removeAllViews()

        if (contacts.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            return
        }
        binding.emptyState.visibility = View.GONE

        // Split into primary and secondary
        val primary   = contacts.filter { it.type == "primary" }
        val secondary = contacts.filter { it.type == "secondary" }

        if (primary.isNotEmpty()) {
            addSectionHeader(" Primary Contact")
            primary.forEach { contact ->
                val realIndex = allContacts.indexOf(contact)
                addContactRow(contact, realIndex, isPrimary = true)
            }
        }

        if (secondary.isNotEmpty()) {
            addSectionHeader(" Secondary Contacts")
            secondary.forEachIndexed { _, contact ->
                val realIndex = allContacts.indexOf(contact)
                addContactRow(contact, realIndex, isPrimary = false)
            }
        }
    }

    private fun addSectionHeader(title: String) {
        val tv = TextView(requireContext()).apply {
            text = title
            setTextColor(0xFF6C3CE1.toInt())
            textSize = 12f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = dpToPx(6); it.topMargin = dpToPx(8) }
        }
        binding.contactsContainer.addView(tv)
    }

    private fun addContactRow(contact: DatabaseHelper.Contact, realIndex: Int, isPrimary: Boolean) {
        val rowContainer = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.bottomMargin = dpToPx(8) }
            setBackgroundResource(R.drawable.bg_rounded_card)
        }

        val row = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dpToPx(64)
            )
            setPadding(dpToPx(14), 0, dpToPx(14), 0)
        }

        // Avatar circle
        val avatarBg = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(44), dpToPx(44)).also {
                it.marginEnd = dpToPx(14)
            }
            setBackgroundResource(R.drawable.bg_avatar_large)
        }
        val tvInitial = TextView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT
            )
            gravity = android.view.Gravity.CENTER
            text = contact.name.firstOrNull()?.uppercase() ?: "?"
            setTextColor(0xFF6C3CE1.toInt())
            textSize = 17f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        avatarBg.addView(tvInitial)
        row.addView(avatarBg)

        // Name + phone column
        val textCol = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val tvName = TextView(requireContext()).apply {
            text = contact.name
            setTextColor(0xFF1A1A2E.toInt())
            textSize = 14f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val tvPhone = TextView(requireContext()).apply {
            text = "+91 ${contact.phone}"
            setTextColor(0xFF94A3B8.toInt())
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dpToPx(2) }
        }
        textCol.addView(tvName)
        textCol.addView(tvPhone)
        row.addView(textCol)

        // PRIMARY badge
        if (isPrimary) {
            val badge = TextView(requireContext()).apply {
                text = "PRIMARY"
                setTextColor(0xFF6C3CE1.toInt())
                textSize = 9f
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                setBackgroundResource(R.drawable.bg_edit_btn)
                setPadding(dpToPx(6), dpToPx(3), dpToPx(6), dpToPx(3))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).also { it.marginEnd = dpToPx(8) }
            }
            row.addView(badge)
        }

        // Delete button — red trash icon on the right
        val btnDelete = TextView(requireContext()).apply {
            text = "🗑"
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(
                dpToPx(36), dpToPx(36)
            ).also { it.marginStart = dpToPx(4) }
            gravity = android.view.Gravity.CENTER
            isClickable = true
            isFocusable = true
            setBackgroundResource(R.drawable.bg_danger_chip)
            setPadding(dpToPx(6), dpToPx(6), dpToPx(6), dpToPx(6))
            setOnClickListener {
                showDeleteDialog(contact, realIndex)
            }
        }
        row.addView(btnDelete)

        rowContainer.addView(row)
        binding.contactsContainer.addView(rowContainer)
    }

    // ── Add Contact Dialog ────────────────────────────────────────────────────

    private fun showAddContactDialog() {
        val existingPrimary = db.getPrimaryContact(currentUsername)

        // Outer container
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(24), dpToPx(20), dpToPx(24), dpToPx(8))
        }

        // Name field
        val etName = EditText(requireContext()).apply {
            hint = "Full Name"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Phone row with +91 prefix label
        val phoneRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dpToPx(14) }
        }
        val tvPrefix = TextView(requireContext()).apply {
            text = "+91"
            setTextColor(0xFF1A1A2E.toInt())
            textSize = 15f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.marginEnd = dpToPx(8) }
        }
        val etPhone = EditText(requireContext()).apply {
            hint = "Phone Number (10 digits)"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            filters = arrayOf(InputFilter.LengthFilter(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        phoneRow.addView(tvPrefix)
        phoneRow.addView(etPhone)

        // Toggle row: Primary / Secondary
        val toggleRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dpToPx(18) }
        }
        val tvToggleLabel = TextView(requireContext()).apply {
            text = "Set as Primary Contact"
            setTextColor(0xFF1A1A2E.toInt())
            textSize = 14f
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val switchPrimary = Switch(requireContext()).apply {
            isChecked = false
        }
        toggleRow.addView(tvToggleLabel)
        toggleRow.addView(switchPrimary)

        // Disclaimer text (shown when switch is ON and primary already exists)
        val tvDisclaimer = TextView(requireContext()).apply {
            text = "⚠️  A primary contact already exists. Saving will replace \"${existingPrimary?.name}\" as the primary contact."
            setTextColor(0xFFE05252.toInt())
            textSize = 12f
            visibility = if (existingPrimary != null) View.GONE else View.GONE // starts hidden
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dpToPx(8) }
        }

        switchPrimary.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked && existingPrimary != null) {
                tvDisclaimer.visibility = View.VISIBLE
            } else {
                tvDisclaimer.visibility = View.GONE
            }
        }

        layout.addView(etName)
        layout.addView(phoneRow)
        layout.addView(toggleRow)
        layout.addView(tvDisclaimer)

        AlertDialog.Builder(requireContext())
            .setTitle("Add Emergency Contact")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val name  = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                val isPrimary = switchPrimary.isChecked

                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Please enter a name", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (phone.length != 10) {
                    Toast.makeText(requireContext(), "Phone number must be exactly 10 digits", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val type = if (isPrimary) "primary" else "secondary"
                val updated = allContacts.toMutableList()

                if (isPrimary) {
                    // Demote existing primary to secondary
                    val demoted = updated.map {
                        if (it.type == "primary") it.copy(type = "secondary") else it
                    }.toMutableList()
                    demoted.add(DatabaseHelper.Contact(name, phone, "primary"))
                    db.saveContacts(currentUsername, demoted)
                } else {
                    updated.add(DatabaseHelper.Contact(name, phone, "secondary"))
                    db.saveContacts(currentUsername, updated)
                }

                loadContacts()
                val label = if (isPrimary) "primary" else "secondary"
                Toast.makeText(requireContext(), "$name added as $label contact!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ── Delete Dialog ─────────────────────────────────────────────────────────

    private fun showDeleteDialog(contact: DatabaseHelper.Contact, index: Int) {
        val typeLabel = if (contact.type == "primary") "primary" else "secondary"
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Contact")
            .setMessage(
                "Permanently delete ${contact.name} (+91 ${contact.phone}) " +
                        "from your $typeLabel emergency contacts?\n\nThis cannot be undone."
            )
            .setPositiveButton("Delete") { _, _ ->
                val updated = allContacts.toMutableList()
                updated.removeAt(index)
                db.saveContacts(currentUsername, updated)
                loadContacts()
                Toast.makeText(requireContext(), "${contact.name} deleted", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun dpToPx(dp: Int): Int =
        (dp * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}