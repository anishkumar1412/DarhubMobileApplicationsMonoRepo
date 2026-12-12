package com.darhub.darhubfarmer.ui.fragments.profile

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.common.LocationPickerView
import com.darhub.darhubfarmer.ui.common.LocationSelection
import com.darhub.darhubfarmer.data.network.models.PersonalInfoUpdate
import com.darhub.darhubfarmer.data.network.models.ProfileAddress
import com.darhub.darhubfarmer.data.network.models.ProfileAddressUpdate
import com.darhub.darhubfarmer.data.network.models.UpdatePersonalProfileRequest
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.viewmodels.ProfileViewModel
import com.darhub.darhubfarmer.ui.home.booking.BookingViewModel
import com.darhub.darhubfarmer.utils.SessionManager
import com.darhub.darhubfarmer.utils.ProfileDataUtils
import com.google.android.material.button.MaterialButton
import java.util.Calendar

class PersonalInformationFragment : Fragment(R.layout.fragment_personal_information) {

    private lateinit var sessionManager: SessionManager
    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()

    private lateinit var tvProfileNameDisplay: TextView
    private lateinit var ivProfileAvatar: ImageView

    private lateinit var etFullName: EditText
    private lateinit var tvDob: TextView
    private lateinit var etMobileNumber: EditText
    private lateinit var etEmail: EditText

    private lateinit var etAddress: EditText
    private lateinit var etPincode: EditText
    private lateinit var etVillageCity: EditText

    private lateinit var dropdownGender: AutoCompleteTextView
    private lateinit var dropdownMarital: AutoCompleteTextView
    private lateinit var dropdownEducation: AutoCompleteTextView
    private lateinit var dropdownOccupation: AutoCompleteTextView
    private lateinit var locationPicker: LocationPickerView

    private lateinit var btnSaveChanges: MaterialButton
    private lateinit var progressBar: ProgressBar

    private var savedProfileImage: String? = null
    private var savedDob: String? = null
    private var hasPrimaryAddress = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupDropdowns()
        setupClickListeners(view)
        setupObservers()
        loadUserData()
    }

    private fun setupObservers() {
        profileViewModel.personalProfileData.observe(viewLifecycleOwner) { data ->
            val info = data.personalInfo
            val address = data.addressDetails ?: ProfileAddress()

            hasPrimaryAddress = data.addressDetails != null
            savedProfileImage = info.profileImage
            savedDob = info.dob

            val fullName = listOfNotNull(info.firstName, info.lastName).joinToString(" ")
            tvProfileNameDisplay.text = fullName
            etFullName.setText(fullName)
            etMobileNumber.setText(info.mobileNumber.orEmpty())
            etEmail.setText(info.email.orEmpty())
            tvDob.text = ProfileDataUtils.formatBackendDate(info.dob)

            dropdownGender.setText(info.gender, false)
            dropdownMarital.setText(info.maritalStatus, false)
            dropdownEducation.setText(info.education, false)
            dropdownOccupation.setText(info.occupation, false)

            etAddress.setText("${address.lane1}, ${address.lane2}".trim().removeSuffix(","))
            etPincode.setText(address.pincode)
            etVillageCity.setText(address.village)

            // The saved place shows at once; with no saved address nothing is selected (the lists still load, so
            // the farmer can add one here)
            if (hasPrimaryAddress) {
                locationPicker.setSelection(LocationSelection(
                    address.state, address.stateName.orEmpty(),
                    address.district, address.districtName.orEmpty(),
                    address.block, address.blockName.orEmpty()
                ))
            } else {
                locationPicker.clear()
            }
        }

        profileViewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            progressBar?.visibility = if (isLoading) View.VISIBLE else View.GONE
            btnSaveChanges.isEnabled = !isLoading
        }

        profileViewModel.error.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_SHORT).show()
            }
        }

        profileViewModel.updateSuccess.observe(viewLifecycleOwner) { success ->
            if (success) {
                val fullName = etFullName.text.toString().trim()
                val updatedEmail = etEmail.text.toString().trim()
                val updatedAddress = etAddress.text.toString().trim()

                sessionManager.updateProfile(
                    name = fullName,
                    email = updatedEmail,
                    location = updatedAddress
                )

                val user = sessionManager.getUserDetails()
                appViewModel.syncProfile(
                    name = user.name,
                    location = user.location,
                    phone = user.phone,
                    email = user.email,
                    profileImage = user.profileImage
                )

                Toast.makeText(requireContext(), getString(R.string.msg_profile_saved), Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
        }
    }

    private fun initViews(view: View) {
        tvProfileNameDisplay = view.findViewById(R.id.tvProfileNameDisplay)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar)

        etFullName = view.findViewById(R.id.etFullName)
        tvDob = view.findViewById(R.id.tvDob)
        etMobileNumber = view.findViewById(R.id.etMobileNumber)
        etEmail = view.findViewById(R.id.etEmail)

        etAddress = view.findViewById(R.id.etAddress)
        etPincode = view.findViewById(R.id.etPincode)
        etVillageCity = view.findViewById(R.id.etVillageCity)

        dropdownGender = view.findViewById(R.id.dropdownGender)
        dropdownMarital = view.findViewById(R.id.dropdownMarital)
        dropdownEducation = view.findViewById(R.id.dropdownEducation)
        dropdownOccupation = view.findViewById(R.id.dropdownOccupation)

        locationPicker = view.findViewById(R.id.locationPicker)

        btnSaveChanges = view.findViewById(R.id.btnSaveChanges)

        progressBar = view.findViewById(R.id.progressBar)
    }

    private fun setupDropdowns() {
        val genders = arrayOf("Male", "Female", "Other")
        dropdownGender.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, genders))

        val maritalStatus = arrayOf("Single", "Married", "Divorced")
        dropdownMarital.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, maritalStatus))

        val education = arrayOf("High School", "Undergraduate", "Graduate", "Post Graduate")
        dropdownEducation.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, education))

        val occupation = arrayOf("Farmer", "Agri-Business", "Other")
        dropdownOccupation.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, occupation))

    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnChangePhoto).setOnClickListener {
            Toast.makeText(requireContext(), "Profile photo updates are not available yet", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnSelectDob).setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            val datePickerDialog = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = String.format("%02d/%02d/%d", selectedDay, selectedMonth + 1, selectedYear)
                tvDob.text = formattedDate
                savedDob = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
            }, year, month, day)

            datePickerDialog.datePicker.maxDate = System.currentTimeMillis()
            datePickerDialog.show()
        }

        btnSaveChanges.setOnClickListener {
            saveUserData()
        }
    }

    private fun loadUserData() {
        val token = sessionManager.getAccessToken() ?: ""
        profileViewModel.loadProfileData(token, "personal")
    }

    private fun saveUserData() {
        val fullName = etFullName.text.toString().trim()
        val updatedEmail = etEmail.text.toString().trim()
        val updatedAddress = etAddress.text.toString().trim()
        val updatedPincode = etPincode.text.toString().trim()
        val updatedVillage = etVillageCity.text.toString().trim()
        val updatedDob = tvDob.text.toString().trim()

        if (fullName.isEmpty()) {
            etFullName.error = "Name cannot be empty"
            return
        }

        if (updatedEmail.isEmpty()) {
            etEmail.error = "Email cannot be empty"
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(updatedEmail).matches()) {
            etEmail.error = "Enter a valid email address"
            return
        }

        val nameParts = fullName.split(Regex("\\s+"), limit = 2)
        val firstName = nameParts[0]
        val lastName = if (nameParts.size > 1) nameParts[1] else ""

        val personalInfo = PersonalInfoUpdate(
            firstName = firstName,
            lastName = lastName,
            email = updatedEmail,
            dob = savedDob?.takeIf { it.isNotBlank() },
            profileImage = savedProfileImage?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        )

        val addressFilledIn = updatedAddress.isNotBlank() && updatedVillage.isNotBlank() &&
            updatedPincode.isNotBlank() && locationPicker.selection.isComplete

        val addressDetails = if (hasPrimaryAddress || addressFilledIn) {
            ProfileAddressUpdate(
                lane1 = updatedAddress,
                state = locationPicker.selection.stateId,
                district = locationPicker.selection.districtId,
                block = locationPicker.selection.blockId,
                village = updatedVillage,
                pincode = updatedPincode
            )
        } else {
            null
        }

        val request = UpdatePersonalProfileRequest(
            personalInfo = personalInfo,
            addressDetails = addressDetails
        )

        profileViewModel.updatePersonalProfile(request)
    }
}
