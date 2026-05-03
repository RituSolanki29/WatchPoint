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

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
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
        loadContacts()
    }

    private fun loadContacts() {
        allContacts = db.getContacts(currentUsername)
        renderContacts(allContacts)
    }

    private fun filterContacts(query: String) {
        val filtered = if (query.isBlank()) allContacts
        else allContacts.filter { it.name.contains(query, ignoreCase = true) || it.phone.contains(query) }
        renderContacts(filtered)
    }

    private fun renderContacts(contacts: List<DatabaseHelper.Contact>) {
        if (!isAdded) return
        binding.contactsContainer.removeAllViews()
        if (contacts.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
        } else {
            binding.emptyState.visibility = View.GONE
            contacts.forEachIndexed { index, contact ->
                val row = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_contact_person, binding.contactsContainer, false)

                val initial = contact.name.firstOrNull()?.uppercase() ?: "?"
                row.findViewById<TextView>(R.id.tvInitial).text = initial
                row.findViewById<TextView>(R.id.tvContactName).text = contact.name
                row.findViewById<TextView>(R.id.tvContactPhone).text = contact.phone

                row.setOnLongClickListener {
                    showDeleteDialog(contact, index)
                    true
                }
                binding.contactsContainer.addView(row)
            }
        }
    }

    private fun showAddContactDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_contact, null, false)
        val etName = dialogView.findViewById<EditText>(R.id.etContactName)
        val etPhone = dialogView.findViewById<EditText>(R.id.etContactPhone)

        AlertDialog.Builder(requireContext())
            .setTitle("Add Emergency Contact")
            .setView(dialogView)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}