package com.darhub.darhubfarmer.ui.fragments.profile

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.common.LocationPickerView
import com.darhub.darhubfarmer.ui.common.LocationSelection
import android.widget.TextView
import com.darhub.darhubfarmer.data.network.models.AddressRequest
import com.darhub.darhubfarmer.data.network.models.ManagedAddress
import com.darhub.darhubfarmer.ui.home.booking.BookingViewModel
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.google.android.material.button.MaterialButton

/**
 * Adds a new address for the logged-in farmer (POST api/farmer/addresses),
 * or edits an existing one when opened with [newInstance] and an address (PATCH api/farmer/addresses/{id}).
 */
class AddAddressFragment : Fragment(R.layout.fragment_add_address) {

    companion object {
        private const val ARG_ID = "id"
        private const val ARG_LANE1 = "lane1"
        private const val ARG_LANE2 = "lane2"
        private const val ARG_STATE = "state"
        private const val ARG_DISTRICT = "district"
        private const val ARG_BLOCK = "block"
        private const val ARG_STATE_NAME = "state_name"
        private const val ARG_DISTRICT_NAME = "district_name"
        private const val ARG_BLOCK_NAME = "block_name"
        private const val ARG_VILLAGE = "village"
        private const val ARG_PINCODE = "pincode"

        /** No argument: add a new address. With an address: edit it. */
        fun newInstance(address: ManagedAddress? = null): AddAddressFragment {
            val fragment = AddAddressFragment()
            if (address != null) {
                fragment.arguments = Bundle().apply {
                    putInt(ARG_ID, address.id)
                    putString(ARG_LANE1, address.lane1)
                    putString(ARG_LANE2, address.lane2)
                    putInt(ARG_STATE, address.state)
                    putInt(ARG_DISTRICT, address.district)
                    putInt(ARG_BLOCK, address.block)
                    putString(ARG_STATE_NAME, address.stateName)
                    putString(ARG_DISTRICT_NAME, address.districtName)
                    putString(ARG_BLOCK_NAME, address.blockName)
                    putString(ARG_VILLAGE, address.village)
                    putString(ARG_PINCODE, address.pincode)
                }
            }
            return fragment
        }
    }

    private var editingId = 0
    private var lane2 = ""

    private val profileViewModel: ProfileViewModel by viewModels()

    private lateinit var etFullAddress: EditText
    private lateinit var etVillage: EditText
    private lateinit var etPincode: EditText
    private lateinit var locationPicker: LocationPickerView
    private lateinit var btnSave: MaterialButton
    private lateinit var progressBar: ProgressBar

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        etFullAddress = view.findViewById(R.id.etFullAddress)
        etVillage = view.findViewById(R.id.etVillage)
        etPincode = view.findViewById(R.id.etPincode)
        locationPicker = view.findViewById(R.id.locationPicker)
        btnSave = view.findViewById(R.id.btnSaveAddress)
        progressBar = view.findViewById(R.id.progressBar)

        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        btnSave.setOnClickListener { saveAddress() }

        setupObservers()

        arguments?.takeIf { it.containsKey(ARG_ID) }?.let { prefill(view, it) }
    }

    private fun prefill(view: View, args: Bundle) {
        editingId = args.getInt(ARG_ID)
        lane2 = args.getString(ARG_LANE2).orEmpty()

        view.findViewById<TextView>(R.id.tvTitle).text = "Edit Address"
        btnSave.text = "Update Address"

        etFullAddress.setText(args.getString(ARG_LANE1).orEmpty())
        etVillage.setText(args.getString(ARG_VILLAGE).orEmpty())
        etPincode.setText(args.getString(ARG_PINCODE).orEmpty())

        // The saved place shows at once; the lists load behind it so the farmer can still change it
        locationPicker.setSelection(LocationSelection(
            stateId = args.getInt(ARG_STATE), stateName = args.getString(ARG_STATE_NAME).orEmpty(),
            districtId = args.getInt(ARG_DISTRICT), districtName = args.getString(ARG_DISTRICT_NAME).orEmpty(),
            blockId = args.getInt(ARG_BLOCK), blockName = args.getString(ARG_BLOCK_NAME).orEmpty()
        ))
    }

    private fun setupObservers() {
        profileViewModel.isLoading.observe(viewLifecycleOwner) { loading ->
            progressBar.visibility = if (loading) View.VISIBLE else View.GONE
            btnSave.isEnabled = !loading
        }
        profileViewModel.error.observe(viewLifecycleOwner) { message ->
            if (!message.isNullOrEmpty()) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }
        profileViewModel.actionSuccess.observe(viewLifecycleOwner) { message ->
            if (message != null) {
                profileViewModel.consumeActionSuccess()
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun saveAddress() {
        val address = etFullAddress.text.toString().trim()
        val village = etVillage.text.toString().trim()
        val pincode = etPincode.text.toString().trim()

        when {
            address.isEmpty() -> etFullAddress.error = "Enter the address"
            village.isEmpty() -> etVillage.error = "Enter the village or city"
            !locationPicker.validateWithToast() -> Unit
            !Regex("^\\d{6}$").matches(pincode) -> etPincode.error = "Enter a 6-digit pincode"
            else -> {
                val request = AddressRequest(
                    lane1 = address,
                    lane2 = lane2.takeIf { editingId != 0 },
                    state = locationPicker.selection.stateId,
                    district = locationPicker.selection.districtId,
                    block = locationPicker.selection.blockId,
                    village = village,
                    pincode = pincode
                )
                if (editingId != 0) profileViewModel.updateAddress(editingId, request)
                else profileViewModel.addAddress(request)
            }
        }
    }
}
