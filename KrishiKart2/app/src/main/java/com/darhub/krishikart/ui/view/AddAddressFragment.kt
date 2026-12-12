package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.DistrictItem
import com.darhub.krishikart.data.network.models.StateItem
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.AuthViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.google.android.material.button.MaterialButton
import java.util.UUID

class AddAddressFragment : Fragment(R.layout.fragment_add_address) {

    companion object {
        private const val ARG_ADDRESS_ID = "address_id"
        fun newInstance(addressId: String? = null): AddAddressFragment {
            val fragment = AddAddressFragment()
            val args = Bundle()
            args.putString(ARG_ADDRESS_ID, addressId)
            fragment.arguments = args
            return fragment
        }
    }

    private lateinit var appViewModel: AppViewModel
    private lateinit var authViewModel: AuthViewModel
    private val profileViewModel: ProfileViewModel by viewModels()
    private lateinit var sessionManager: SessionManager
    private var editingAddressId: String? = null

    private lateinit var etFullName: EditText
    private lateinit var etPhoneNumber: EditText
    private lateinit var btnClearPhone: ImageView
    private lateinit var etPlotNo: EditText
    private lateinit var etAreaStreet: EditText
    private lateinit var tvSelectedState: TextView
    private lateinit var tvSelectedDistrict: TextView
    private lateinit var etPincode: EditText
    private lateinit var etLandmark: EditText
    private lateinit var btnSaveAddress: MaterialButton

    private lateinit var optTypeHome: LinearLayout
    private lateinit var optTypeWork: LinearLayout
    private lateinit var optTypeOther: LinearLayout
    private lateinit var chkTypeHome: ImageView
    private lateinit var chkTypeWork: ImageView
    private lateinit var chkTypeOther: ImageView

    private var selectedAddressType: String = "Home"
    private var statesList = listOf<StateItem>()
    private var districtsList = listOf<DistrictItem>()
    private var selectedStateId: Int? = null

    private var currentLatitude: Double? = null
    private var currentLongitude: Double? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        editingAddressId = arguments?.getString(ARG_ADDRESS_ID)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        authViewModel = ViewModelProvider(this)[AuthViewModel::class.java]

        initViews(view)
        setupAddressTypeSelection()
        setupClickListeners(view)
        observeLocationMaster()

        authViewModel.fetchStates()

        if (editingAddressId != null) {
            prefillExistingAddressData()
        } else {
            prefillUserData()
        }
    }

    private fun initViews(view: View) {
        etFullName = view.findViewById(R.id.etFullName)
        etPhoneNumber = view.findViewById(R.id.etPhoneNumber)
        btnClearPhone = view.findViewById(R.id.btnClearPhone)
        etPlotNo = view.findViewById(R.id.etPlotNo)
        etAreaStreet = view.findViewById(R.id.etAreaStreet)
        tvSelectedState = view.findViewById(R.id.tvSelectedState)
        tvSelectedDistrict = view.findViewById(R.id.tvSelectedDistrict)
        etPincode = view.findViewById(R.id.etPincode)
        etLandmark = view.findViewById(R.id.etLandmark)
        btnSaveAddress = view.findViewById(R.id.btnSaveAddress)

        optTypeHome = view.findViewById(R.id.optTypeHome)
        optTypeWork = view.findViewById(R.id.optTypeWork)
        optTypeOther = view.findViewById(R.id.optTypeOther)
        chkTypeHome = view.findViewById(R.id.chkTypeHome)
        chkTypeWork = view.findViewById(R.id.chkTypeWork)
        chkTypeOther = view.findViewById(R.id.chkTypeOther)
    }

    private fun prefillUserData() {
        val userDetails = sessionManager.getUserDetails()
        if (userDetails.name.isNotBlank() && userDetails.name != "Farmer User") {
            etFullName.setText(userDetails.name)
        }
        if (userDetails.phone.isNotBlank()) {
            etPhoneNumber.setText(userDetails.phone)
        }
    }

    private fun observeLocationMaster() {
        authViewModel.statesResponse.observe(viewLifecycleOwner) { response ->
            if (response.isSuccessful && response.body() != null) {
                statesList = response.body()!!
            }
        }

        authViewModel.districtsResponse.observe(viewLifecycleOwner) { response ->
            if (response.isSuccessful && response.body() != null) {
                districtsList = response.body()!!
            }
        }
    }

    private fun setupAddressTypeSelection() {
        fun selectType(type: String) {
            selectedAddressType = type

            val isHome = type == "Home"
            optTypeHome.setBackgroundResource(if (isHome) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected)
            chkTypeHome.visibility = if (isHome) View.VISIBLE else View.GONE

            val isWork = type == "Work"
            optTypeWork.setBackgroundResource(if (isWork) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected)
            chkTypeWork.visibility = if (isWork) View.VISIBLE else View.GONE

            val isOther = type == "Other"
            optTypeOther.setBackgroundResource(if (isOther) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected)
            chkTypeOther.visibility = if (isOther) View.VISIBLE else View.GONE
        }

        optTypeHome.setOnClickListener { selectType("Home") }
        optTypeWork.setOnClickListener { selectType("Work") }
        optTypeOther.setOnClickListener { selectType("Other") }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            findNavController().popBackStack()
        }

        btnClearPhone.setOnClickListener {
            etPhoneNumber.setText("")
        }

        view.findViewById<View>(R.id.btnStateSelect)?.setOnClickListener {
            if (statesList.isEmpty()) {
                Toast.makeText(requireContext(), "Loading states from server...", Toast.LENGTH_SHORT).show()
                authViewModel.fetchStates()
                return@setOnClickListener
            }
            val stateNames = statesList.map { it.stateName }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("Select State")
                .setItems(stateNames) { _, which ->
                    val state = statesList[which]
                    selectedStateId = state.id
                    tvSelectedState.text = state.stateName
                    tvSelectedDistrict.text = ""
                    tvSelectedDistrict.hint = "Select City / District"
                    districtsList = emptyList()
                    authViewModel.fetchDistricts(state.id)
                }
                .show()
        }

        view.findViewById<View>(R.id.btnDistrictSelect)?.setOnClickListener {
            if (selectedStateId == null) {
                Toast.makeText(requireContext(), "Please select a state first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (districtsList.isEmpty()) {
                Toast.makeText(requireContext(), "Loading districts from server...", Toast.LENGTH_SHORT).show()
                selectedStateId?.let { authViewModel.fetchDistricts(it) }
                return@setOnClickListener
            }
            val districtNames = districtsList.map { it.districtName }.toTypedArray()
            AlertDialog.Builder(requireContext())
                .setTitle("Select City / District")
                .setItems(districtNames) { _, which ->
                    val district = districtsList[which]
                    tvSelectedDistrict.text = district.districtName
                }
                .show()
        }

        view.findViewById<View>(R.id.btnDetectLocation)?.setOnClickListener {
            Toast.makeText(requireContext(), "Detecting current location via GPS...", Toast.LENGTH_SHORT).show()
            etPlotNo.setText("Plot No. 1234")
            etAreaStreet.setText("Near KIIT University, Patia")
            tvSelectedState.text = "Odisha"
            tvSelectedDistrict.text = "Bhubaneswar"
            etPincode.setText("751024")
            currentLatitude = 20.3539
            currentLongitude = 85.8176
        }

        btnSaveAddress.setOnClickListener {
            saveAddress()
        }
    }

    private fun prefillExistingAddressData() {
        val address = appViewModel.userAddresses.value?.find { it.id == editingAddressId } ?: return
        view?.findViewById<TextView>(R.id.tvTitle)?.text = "Edit Address"
        etPlotNo.setText(address.fullAddress)
        etAreaStreet.setText("${address.village}, ${address.taluka}".trim().removeSuffix(","))
        tvSelectedDistrict.text = address.district
        tvSelectedState.text = address.state
        etPincode.setText(address.pincode)
        btnSaveAddress.text = "Update Address"
    }

    private fun saveAddress() {
        val fullName = etFullName.text.toString().trim()
        val rawPhoneNumber = etPhoneNumber.text.toString().trim()
        val plotNo = etPlotNo.text.toString().trim()
        val areaStreet = etAreaStreet.text.toString().trim()
        val state = tvSelectedState.text.toString().trim()
        val district = tvSelectedDistrict.text.toString().trim()
        val pincode = etPincode.text.toString().trim()
        val landmark = etLandmark.text.toString().trim()

        if (fullName.isEmpty()) {
            etFullName.error = "Receiver name is required"
            return
        }

        if (rawPhoneNumber.isEmpty()) {
            etPhoneNumber.error = "Phone number is required"
            return
        }

        if (plotNo.isEmpty() || areaStreet.isEmpty() || pincode.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill in all required fields (*)", Toast.LENGTH_SHORT).show()
            return
        }

        val formattedPhone = if (rawPhoneNumber.startsWith("+")) rawPhoneNumber else "+91$rawPhoneNumber"
        val fullAddressFormatted = if (landmark.isNotEmpty()) {
            "$plotNo, $areaStreet, $landmark"
        } else {
            "$plotNo, $areaStreet"
        }

        val iconRes = when (selectedAddressType) {
            "Home" -> R.drawable.ic_home_filled
            "Work" -> R.drawable.ic_domain
            else -> R.drawable.ic_location_pin
        }

        val badgeTextRes = when (selectedAddressType) {
            "Home" -> R.string.badge_home_address
            "Work" -> R.string.badge_office_address
            else -> R.string.badge_warehouse_address
        }

        val userId = sessionManager.getUserId()
        val isFirst = appViewModel.userAddresses.value.isNullOrEmpty()

        if (editingAddressId != null) {
            // Update on Alkab Backend (PUT /api/user-profile/addresses/{id})
            profileViewModel.updateSavedAddress(
                id = editingAddressId!!,
                userId = userId,
                fullName = fullName,
                phoneNumber = formattedPhone,
                addressType = selectedAddressType,
                flatHouseNoPlotNo = plotNo,
                areaStreetLocality = areaStreet,
                state = state,
                cityDistrict = district,
                pincode = pincode,
                latitude = currentLatitude,
                longitude = currentLongitude
            )

            val updatedAddress = AppViewModel.UserAddress(
                id = editingAddressId!!,
                typeBadgeRes = iconRes,
                typeBadgeTextRes = badgeTextRes,
                title = selectedAddressType,
                fullAddress = fullAddressFormatted,
                village = areaStreet,
                taluka = district,
                district = district,
                state = state,
                pincode = pincode,
                name = fullName,
                phone = formattedPhone,
                isPrimary = isFirst
            )
            appViewModel.updateAddress(editingAddressId!!, updatedAddress)
        } else {
            // Create on Alkab Backend (POST /api/user-profile/addresses)
            profileViewModel.addSavedAddress(
                userId = userId,
                fullName = fullName,
                phoneNumber = formattedPhone,
                addressType = selectedAddressType,
                flatHouseNoPlotNo = plotNo,
                areaStreetLocality = areaStreet,
                state = state,
                cityDistrict = district,
                pincode = pincode,
                latitude = currentLatitude,
                longitude = currentLongitude,
                isDefault = isFirst
            )

            val newAddress = AppViewModel.UserAddress(
                id = UUID.randomUUID().toString(),
                typeBadgeRes = iconRes,
                typeBadgeTextRes = badgeTextRes,
                title = selectedAddressType,
                fullAddress = fullAddressFormatted,
                village = areaStreet,
                taluka = district,
                district = district,
                state = state,
                pincode = pincode,
                name = fullName,
                phone = formattedPhone,
                isPrimary = isFirst
            )
            appViewModel.addAddress(newAddress)
        }

        showAddressSavedSuccessDialog()
    }

    private fun showAddressSavedSuccessDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.layout_dialog_address_saved_success, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(false)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogView.findViewById<View>(R.id.btnCloseDialog)?.setOnClickListener {
            dialog.dismiss()
            findNavController().popBackStack()
        }

        dialogView.findViewById<View>(R.id.btnContinueShopping)?.setOnClickListener {
            dialog.dismiss()
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.addAddressFragment, true)
                .build()
            findNavController().navigate(R.id.categoriesFragment, null, navOptions)
        }

        dialogView.findViewById<View>(R.id.btnManageAddresses)?.setOnClickListener {
            dialog.dismiss()
            findNavController().navigate(R.id.addressManagementFragment)
        }

        dialog.show()
    }
}
