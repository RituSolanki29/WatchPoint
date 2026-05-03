package com.watchpoint.app.ui.main

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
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

        contacts.forEachIndexed { index, contact ->
            // Build the row programmatically to avoid inflate+findViewById issues
            val rowContainer = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dpToPx(62)
                )
                setPadding(dpToPx(16), 0, dpToPx(16), 0)
                isClickable = true
                isFocusable = true
                setBackgroundResource(android.R.attr.selectableItemBackground.let {
                    val ta = requireContext().obtainStyledAttributes(intArrayOf(it))
                    val resId = ta.getResourceId(0, 0)
                    ta.recycle()
                    resId
                })
            }

            // Avatar circle with initial
            val avatarBg = FrameLayout(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(dpToPx(42), dpToPx(42)).also {
                    it.marginEnd = dpToPx(14)
                }
                setBackgroundResource(R.drawable.bg_avatar_large)
            }
            val tvInitial = TextView(requireContext()).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                gravity = android.view.Gravity.CENTER
                text = contact.name.firstOrNull()?.uppercase() ?: "?"
                setTextColor(0xFF6C3CE1.toInt())
                textSize = 16f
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
                text = contact.phone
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

            // Chevron
            val tvChevron = TextView(requireContext()).apply {
                text = "›"
                setTextColor(0xFF94A3B8.toInt())
                textSize = 20f
            }
            row.addView(tvChevron)

            // Long press to delete
            row.setOnLongClickListener {
                showDeleteDialog(contact, index)
                true
            }

            rowContainer.addView(row)

            // Divider
            val divider = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1
                ).also { it.marginStart = dpToPx(72) }
                setBackgroundColor(0xFFF0F0F0.toInt())
            }
            rowContainer.addView(divider)

            binding.contactsContainer.addView(rowContainer)
        }
    }

    private fun showAddContactDialog() {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpToPx(24), dpToPx(16), dpToPx(24), dpToPx(8))
        }
        val etName = EditText(requireContext()).apply {
            hint = "Full Name"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_PERSON_NAME
        }
        val etPhone = EditText(requireContext()).apply {
            hint = "Phone Number"
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).also { it.topMargin = dpToPx(12) }
        }
        layout.addView(etName)
        layout.addView(etPhone)

        AlertDialog.Builder(requireContext())
            .setTitle("Add Emergency Contact")
            .setView(layout)
            .setPositiveButton("Add") { _, _ ->
                val name = etName.text.toString().trim()
                val phone = etPhone.text.toString().trim()
                if (name.isEmpty() || phone.isEmpty()) {
                    Toast.makeText(requireContext(), "Please fill all fields", Toast.LENGTH_SHORT).show()
                } else {
                    val updated = allContacts.toMutableList()
                    updated.add(DatabaseHelper.Contact(name, phone))
                    db.saveContacts(currentUsername, updated)
                    loadContacts()
                    Toast.makeText(requireContext(), "$name added!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteDialog(contact: DatabaseHelper.Contact, index: Int) {
        AlertDialog.Builder(requireContext())
            .setTitle("Remove Contact")
            .setMessage("Remove ${contact.name} from emergency contacts?")
            .setPositiveButton("Remove") { _, _ ->
                val updated = allContacts.toMutableList()
                updated.removeAt(index)
                db.saveContacts(currentUsername, updated)
                loadContacts()
                Toast.makeText(requireContext(), "${contact.name} removed", Toast.LENGTH_SHORT).show()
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