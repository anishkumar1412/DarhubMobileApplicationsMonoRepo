package com.darhub.darhubpilot.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.WorkingArea
import com.darhub.darhubpilot.ui.adapter.WorkingAreaAdapter
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.google.android.material.button.MaterialButton

class WorkingAreasFragment : Fragment(R.layout.fragment_working_areas) {

    private lateinit var appViewModel: AppViewModel
    private lateinit var adapter: WorkingAreaAdapter
    private lateinit var rvWorkingAreas: RecyclerView
    private lateinit var tvNoAreas: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderWorkingAreas)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        initViews(view)
        setupRecyclerView()
        setupObservers()

        view.findViewById<ImageView>(R.id.btnBackWorkingAreas).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<MaterialButton>(R.id.btnAddArea).setOnClickListener {
            showAddAreaDialog()
        }
    }

    private fun initViews(view: View) {
        rvWorkingAreas = view.findViewById(R.id.rvWorkingAreas)
        tvNoAreas = view.findViewById(R.id.tvNoAreas)
    }

    private fun setupRecyclerView() {
        adapter = WorkingAreaAdapter(emptyList()) { area ->
            showDeleteConfirmation(area)
        }
        rvWorkingAreas.layoutManager = LinearLayoutManager(requireContext())
        rvWorkingAreas.adapter = adapter
    }

    private fun setupObservers() {
        appViewModel.workingAreas.observe(viewLifecycleOwner) { list ->
            adapter.updateList(list)
            tvNoAreas.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        }
    }

    private fun showAddAreaDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_add_working_area, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        val dropdownState = dialogView.findViewById<AutoCompleteTextView>(R.id.dialogDropdownState)
        val dropdownDistrict = dialogView.findViewById<AutoCompleteTextView>(R.id.dialogDropdownDistrict)
        val dropdownTaluka = dialogView.findViewById<AutoCompleteTextView>(R.id.dialogDropdownTaluka)
        val etVillage = dialogView.findViewById<EditText>(R.id.dialogEtVillage)
        val etPincode = dialogView.findViewById<EditText>(R.id.dialogEtPincode)

        // Mock data for dropdowns
        val states = arrayOf("Odisha", "Maharashtra", "Punjab", "Gujarat")
        dropdownState.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, states))

        val districts = arrayOf("Khordha", "Cuttack", "Ganjam", "Pune", "Nashik")
        dropdownDistrict.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, districts))

        val talukas = arrayOf("Bhubaneswar", "Jatni", "Khurda", "Haveli")
        dropdownTaluka.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, talukas))

        dialogView.findViewById<View>(R.id.btnDialogCancel).setOnClickListener {
            dialog.dismiss()
        }

        dialogView.findViewById<View>(R.id.btnDialogAdd).setOnClickListener {
            val state = dropdownState.text.toString().trim()
            val district = dropdownDistrict.text.toString().trim()
            val taluka = dropdownTaluka.text.toString().trim()
            val village = etVillage.text.toString().trim()
            val pincode = etPincode.text.toString().trim()

            if (state.isEmpty() || district.isEmpty() || taluka.isEmpty() || village.isEmpty() || pincode.isEmpty()) {
                Toast.makeText(requireContext(), getString(R.string.error_fill_all), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val newArea = WorkingArea(
                state = state,
                district = district,
                taluka = taluka,
                village = village,
                pincode = pincode
            )

            appViewModel.addWorkingArea(newArea)
            Toast.makeText(requireContext(), getString(R.string.msg_area_added), Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun showDeleteConfirmation(area: WorkingArea) {
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.action_remove))
            .setMessage(getString(R.string.dialog_confirm_delete))
            .setPositiveButton(getString(R.string.btn_delete)) { _, _ ->
                appViewModel.removeWorkingArea(area.id)
                Toast.makeText(requireContext(), getString(R.string.msg_area_removed), Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton(getString(R.string.btn_cancel), null)
            .show()
    }
}
