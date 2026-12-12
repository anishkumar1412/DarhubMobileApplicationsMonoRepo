package com.darhub.darhubfarmer.ui.home.booking

import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.SavedFarm
import com.darhub.darhubfarmer.data.repository.FarmStorageManager
import com.darhub.darhubfarmer.databinding.FragmentBookStep1Binding
import com.darhub.darhubfarmer.ui.common.LocationSelection
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.utils.makeFreeText
import java.util.Locale

/**
 * Fragment handling Step 1 of the Drone Booking Flow: Farm Location & Details.
 * Validates user input, features Reverse Geocoding for auto-filling addresses,
 * and persists the state to the centralized AppViewModel.
 */
class BookStep1Fragment : Fragment() {

    private var _binding: FragmentBookStep1Binding? = null
    private val binding get() = _binding!!

    private lateinit var appViewModel: AppViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBookStep1Binding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        setupDropdowns()
        setupLocationPicker()
        setupFarmNameCharacterCounter()
        setupClickActions()
    }

    /**
     * The state / district / block / panchayat dropdowns are the shared LocationPickerView. Whatever the farmer picks
     * is copied to the booking (ids for the order request, names for the later steps' summary).
     */
    private fun setupLocationPicker() {
        val picker = binding.locationPicker
        picker.showGpsButton = false            // this page has its own "Use current location" card
        picker.onGpsPlaceFound = { gps ->
            // the village is typed in here: suggest the town / locality the phone found, unless the farmer wrote one
            if (binding.spinBookingVillage.text.isNullOrBlank()) gps.places.firstOrNull()?.let { binding.spinBookingVillage.setText(it, false) }
        }
        picker.onSelectionChanged = { place ->
            appViewModel.bookingStateId.value = place.stateId
            appViewModel.bookingDistrictId.value = place.districtId
            appViewModel.bookingBlockId.value = place.blockId
            appViewModel.bookingPanchayatId.value = place.panchayatId
        }

        // Coming back from step 2: show what was chosen before
        val stateId = appViewModel.bookingStateId.value ?: 0
        if (stateId != 0) {
            picker.setSelection(LocationSelection(
                stateId, appViewModel.bookingState.value.orEmpty(),
                appViewModel.bookingDistrictId.value ?: 0, appViewModel.bookingDistrict.value.orEmpty(),
                appViewModel.bookingBlockId.value ?: 0, appViewModel.bookingBlock.value.orEmpty(),
                appViewModel.bookingPanchayatId.value ?: 0, appViewModel.bookingPanchayat.value.orEmpty()
            ))
        }
    }

    /**
     * Initializes structural address and configuration parameter input selectors.
     */
    private fun setupDropdowns() {
        val context = requireContext()
        val layout = android.R.layout.simple_dropdown_item_1line

        // The village is typed in (there is no village list to choose from)
        binding.spinBookingVillage.makeFreeText()

        // Load array values directly from localization properties strings XML
        val units = resources.getStringArray(R.array.array_area_units)
        binding.spinBookingAreaUnit.setAdapter(ArrayAdapter(context, layout, units))

        if (binding.spinBookingAreaUnit.text.isNullOrEmpty()) {
            binding.spinBookingAreaUnit.setText(units[0], false)
        }
    }

    private fun setupFarmNameCharacterCounter() {
        binding.etBookingFarmName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val length = s?.length ?: 0
                binding.tvFarmNameCount.text = getString(R.string.char_count_format, length, 50)
            }
        })
    }

    private fun setupClickActions() {
        // GPS: the shared picker does the permission, the position, the place names and the matching against our lists
        binding.cardUseLocation.setOnClickListener { binding.locationPicker.useCurrentLocation() }

        // Quick Action: Saved Farms
        binding.cardSavedFarms.setOnClickListener {
            // Force a fresh sync from permanent disk storage
            val permanentFarms = FarmStorageManager.loadFarmsFromDisk(requireContext())

            MainRepository.savedFarmsList.clear()
            MainRepository.savedFarmsList.addAll(permanentFarms)

            // Evaluate state based on the synchronized data
            if (MainRepository.savedFarmsList.isEmpty()) {
                AddFarmBottomSheet(existingFarm = null) { newFarm ->
                    autoFillFromSavedFarm(newFarm)
                }.show(childFragmentManager, "AddFarmBottomSheet")
            } else {
                SavedFarmsBottomSheet { selectedFarm ->
                    autoFillFromSavedFarm(selectedFarm)
                }.show(childFragmentManager, "SavedFarmsBottomSheet")
            }
        }

        binding.btnBookingStep1Next.setOnClickListener {
            if (validateInputs()) {
                saveDataToCentralBrain()
                navigateToNextStep()
            }
        }
    }

    /**
     * Maps a selected or newly created SavedFarm model directly into the Step 1 input fields.
     * Parses the compound area component string to update numeric and unit structures independently.
     */
    private fun autoFillFromSavedFarm(farm: SavedFarm) {
        binding.etBookingFarmName.setText(farm.name)
        binding.spinBookingVillage.setText(farm.village, false)

        // Location: ids when the farm has them, otherwise match the saved names against the real lists
        if (farm.hasLocationIds) {
            binding.locationPicker.setSelection(LocationSelection(
                farm.stateId, farm.state, farm.districtId, farm.district,
                farm.blockId, farm.block, farm.panchayatId, farm.panchayat
            ))
        } else {
            binding.locationPicker.setSelectionByNames(farm.state, farm.district, farm.block, farm.panchayat)
        }

        // Parse compound string components (e.g., "18 Acre") into distinct inputs
        val areaParts = farm.area.split(" ")
        if (areaParts.isNotEmpty()) {
            binding.etBookingArea.setText(areaParts[0])
        }
        if (areaParts.size > 1) {
            binding.spinBookingAreaUnit.setText(areaParts[1], false)
        }

        Toast.makeText(requireContext(), "Farm loaded successfully!", Toast.LENGTH_SHORT).show()
    }

    private fun validateInputs(): Boolean {
        val village = binding.spinBookingVillage.text.toString().trim()
        val area = binding.etBookingArea.text.toString().trim()

        // State, district and block must be picked from the lists (the order is created with their ids);
        // the panchayat is optional
        if (!binding.locationPicker.validateWithToast()) return false

        if (village.isEmpty() || area.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all mandatory fields (*)", Toast.LENGTH_SHORT).show()
            return false
        }

        if (area.toDoubleOrNull()?.let { it > 0 } != true) {
            Toast.makeText(requireContext(), "Enter a valid farm area", Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    private fun saveDataToCentralBrain() {
        appViewModel.apply {
            bookingFarmName.value = binding.etBookingFarmName.text.toString().trim()
            val place = binding.locationPicker.selection
            bookingState.value = place.stateName
            bookingDistrict.value = place.districtName
            bookingBlock.value = place.blockName
            bookingPanchayat.value = place.panchayatName
            bookingVillage.value = binding.spinBookingVillage.text.toString().trim()
            bookingFarmArea.value = binding.etBookingArea.text.toString().trim()
            bookingAreaUnit.value = binding.spinBookingAreaUnit.text.toString().trim().ifEmpty { getString(R.string.unit_acre) }
        }
    }

    private fun navigateToNextStep() {
        val parent = parentFragment as? BookFragment
        if (parent != null) {
            parent.loadStepFragment(BookStep2Fragment(), addToBackStack = true)
            parent.updateStepperUI(currentStep = 2)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}