package com.darhub.darhubfarmer.ui.home.booking

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.common.LocationSelection
import com.darhub.darhubfarmer.utils.makeFreeText
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.FarmStorageManager
import com.darhub.darhubfarmer.data.repository.SavedFarm
import com.darhub.darhubfarmer.databinding.LayoutBottomSheetAddFarmBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Bottom sheet for adding a new farm or editing an existing one.
 * Handles input validation, dynamic UI preview, persistence routing, and cancellation flows.
 */
class AddFarmBottomSheet(
    private val existingFarm: SavedFarm? = null, // OPTIONAL: Used for Editing
    private val onFarmSaved: (SavedFarm) -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: LayoutBottomSheetAddFarmBinding? = null
    private val binding get() = _binding!!


    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = LayoutBottomSheetAddFarmBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupDropdowns()
        setupRealTimePreview()
        setupLocationOptions()

        if (existingFarm != null) {
            prefillExistingData(existingFarm)
        }

        setupClickListeners()
    }

    private fun prefillExistingData(farm: SavedFarm) {
        binding.etNewFarmName.setText(farm.name)
        binding.spinNewVillage.setText(farm.village, false)

        // The saved location: by ids when the farm has them, otherwise match the saved names against the real lists
        if (farm.hasLocationIds) {
            binding.locationPicker.setSelection(LocationSelection(
                farm.stateId, farm.state, farm.districtId, farm.district,
                farm.blockId, farm.block, farm.panchayatId, farm.panchayat
            ))
        } else {
            binding.locationPicker.setSelectionByNames(farm.state, farm.district, farm.block, farm.panchayat)
        }

        val areaParts = farm.area.split(" ")
        if (areaParts.isNotEmpty()) {
            binding.etNewAreaValue.setText(areaParts[0])
        }
        if (areaParts.size > 1) {
            binding.spinNewAreaUnit.setText(areaParts[1], false)
        }

        binding.btnSaveFarm.text = getString(R.string.action_save_farm)
        binding.cbSaveFuture.visibility = View.GONE
    }

    private fun setupDropdowns() {
        val context = requireContext()
        val layout = android.R.layout.simple_dropdown_item_1line

        // The location is the shared LocationPickerView (lists load from the server); the village is typed in.
        binding.spinNewVillage.makeFreeText()
        binding.locationPicker.showGpsButton = false            // this sheet has its own "Use current location" card
        binding.locationPicker.onGpsPlaceFound = { gps ->
            if (binding.spinNewVillage.text.isNullOrBlank()) gps.places.firstOrNull()?.let { binding.spinNewVillage.setText(it, false) }
        }
        binding.locationPicker.onSelectionChanged = { updatePreviewCard() }

        val units = resources.getStringArray(R.array.array_area_units)
        binding.spinNewAreaUnit.setAdapter(ArrayAdapter(context, layout, units))

        if (existingFarm == null) {
            binding.spinNewAreaUnit.setText(units[0], false)
        }
    }

    private fun setupRealTimePreview() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                updatePreviewCard()
            }
        }

        binding.etNewFarmName.addTextChangedListener(watcher)
        binding.spinNewVillage.addTextChangedListener(watcher)
        binding.etNewAreaValue.addTextChangedListener(watcher)
        binding.spinNewAreaUnit.addTextChangedListener(watcher)
    }

    private fun updatePreviewCard() {
        val name = binding.etNewFarmName.text.toString().trim()
        val village = binding.spinNewVillage.text.toString().trim()
        val place = binding.locationPicker.selection
        val district = place.districtName
        val state = place.stateName
        val areaVal = binding.etNewAreaValue.text.toString().trim()
        val areaUnit = binding.spinNewAreaUnit.text.toString().trim()

        binding.tvPreviewName.text = name.ifEmpty { "- Unnamed -" }

        val locList = listOf(village, district, state).filter { it.isNotEmpty() }
        binding.tvPreviewLocation.text = if (locList.isNotEmpty()) locList.joinToString(", ") else "-"

        binding.tvPreviewArea.text = if (areaVal.isNotEmpty()) "$areaVal $areaUnit" else "-"
    }

    private fun setupLocationOptions() {
        binding.btnOptCurrentLoc.setOnClickListener { binding.locationPicker.useCurrentLocation() }
        binding.btnOptMap.setOnClickListener {
            Toast.makeText(requireContext(), "Map selection is not available yet", Toast.LENGTH_SHORT).show()
        }
        binding.btnOptMic.setOnClickListener {
            Toast.makeText(requireContext(), "Voice input is not available yet", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupClickListeners() {
        // Trigger cancellation flow on close/cancel
        binding.btnClose.setOnClickListener { triggerCancellationFlow() }
        binding.btnCancel.setOnClickListener { triggerCancellationFlow() }

        // Restored full save logic
        binding.btnSaveFarm.setOnClickListener {
            val place = binding.locationPicker.selection
            val village = binding.spinNewVillage.text.toString().trim()

            val areaVal = binding.etNewAreaValue.text.toString().trim()
            val areaUnit = binding.spinNewAreaUnit.text.toString().trim()
            val finalAreaString = "$areaVal $areaUnit".trim()

            val name = binding.etNewFarmName.text.toString().trim().ifEmpty { "$village Farm" }

            // Panchayat is optional (many blocks have none); state, district and block must be picked from the lists
            if (!binding.locationPicker.validateWithToast()) return@setOnClickListener
            if (village.isEmpty() || areaVal.isEmpty()) {
                Toast.makeText(requireContext(), "Please enter the village and area.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (areaVal.toDoubleOrNull()?.let { it > 0 } != true) {
                Toast.makeText(requireContext(), "Enter a valid farm area.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Create the new Farm object
            val newFarm = SavedFarm(
                id = existingFarm?.id ?: UUID.randomUUID().toString(),
                name = name, state = place.stateName, district = place.districtName,
                block = place.blockName, panchayat = place.panchayatName, village = village, area = finalAreaString,
                stateId = place.stateId, districtId = place.districtId, blockId = place.blockId,
                panchayatId = place.panchayatId
            )

            // Route: Edit Mode
            if (existingFarm != null) {
                onFarmSaved(newFarm)
                dismiss()
                return@setOnClickListener
            }

            // Route: Creation Mode
            if (binding.cbSaveFuture.isChecked) {
                MainRepository.savedFarmsList.add(newFarm)
                FarmStorageManager.saveFarmsToDisk(requireContext(), MainRepository.savedFarmsList)
            }

            // Capture stable references prior to fragment destruction
            val safeFragmentManager = parentFragmentManager
            val safeCallback = onFarmSaved

            val successSheet = FarmSuccessBottomSheet(
                farm = newFarm,
                onContinue = { confirmedFarm -> safeCallback(confirmedFarm) },
                onAddAnother = {
                    AddFarmBottomSheet(existingFarm = null, onFarmSaved = safeCallback)
                        .show(safeFragmentManager, "AddFarmBottomSheet")
                }
            )

            successSheet.show(safeFragmentManager, "FarmSuccessBottomSheet")
            dismiss()
        }
    }

    /**
     * Executes the sequence of dialogs to confirm and process form cancellation.
     */
    private fun triggerCancellationFlow() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_discard_changes, null)
        val discardDialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()

        discardDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val btnStay = dialogView.findViewById<View>(R.id.btnStayHere)
        val btnYesCancel = dialogView.findViewById<View>(R.id.btnYesCancel)

        btnStay.setOnClickListener {
            discardDialog.dismiss()
        }

        btnYesCancel.setOnClickListener {
            discardDialog.dismiss()
            showCancellingSpinner()
        }

        discardDialog.show()
    }

    /**
     * Shows a simulated loading spinner, then routes to the final Cancelled state.
     */
    private fun showCancellingSpinner() {
        val spinnerView = layoutInflater.inflate(R.layout.dialog_cancelling, null)
        val spinnerDialog = com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setView(spinnerView)
            .setCancelable(false)
            .create()

        spinnerDialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        spinnerDialog.show()

        val safeFragmentManager = parentFragmentManager

        viewLifecycleOwner.lifecycleScope.launch {
            delay(2000)

            spinnerDialog.dismiss()

            FarmCancelledBottomSheet().show(safeFragmentManager, "FarmCancelledBottomSheet")

            dismiss()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}