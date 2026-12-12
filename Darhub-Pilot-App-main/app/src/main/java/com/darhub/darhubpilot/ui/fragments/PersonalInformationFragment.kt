package com.darhub.darhubpilot.ui.fragments

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.darhub.darhubpilot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import java.util.Calendar

class PersonalInformationFragment : Fragment(R.layout.fragment_personal_information) {

    private lateinit var sessionManager: SessionManager
    private lateinit var appViewModel: AppViewModel

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            ivProfileAvatar.setImageURI(it)
            sessionManager.saveProfileImage(it.toString())
            
            val user = sessionManager.getUserDetails()
            appViewModel.syncProfile(
                user[SessionManager.KEY_NAME] ?: "",
                user[SessionManager.KEY_LOCATION] ?: "",
                user[SessionManager.KEY_PHONE] ?: "",
                user[SessionManager.KEY_EMAIL] ?: "",
                it.toString()
            )
        }
    }

    // UI Fields
    private lateinit var tvProfileNameDisplay: TextView
    private lateinit var ivProfileAvatar: ImageView

    private lateinit var etFullName: EditText
    private lateinit var tvDob: TextView
    private lateinit var etMobileNumber: EditText
    private lateinit var etEmail: EditText

    private lateinit var etAddress: EditText
    private lateinit var etPincode: EditText
    private lateinit var etVillageCity: EditText

    // Dropdowns
    private lateinit var dropdownGender: AutoCompleteTextView
    private lateinit var dropdownMarital: AutoCompleteTextView
    private lateinit var dropdownEducation: AutoCompleteTextView
    private lateinit var dropdownOccupation: AutoCompleteTextView
    private lateinit var dropdownState: AutoCompleteTextView
    private lateinit var dropdownDistrict: AutoCompleteTextView
    private lateinit var dropdownTaluka: AutoCompleteTextView
    private lateinit var dropdownPanchayat: AutoCompleteTextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderPersonalInfo)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        initViews(view)
        setupDropdowns()
        setupClickListeners(view)
        loadUserData()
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

        dropdownState = view.findViewById(R.id.dropdownState)
        dropdownDistrict = view.findViewById(R.id.dropdownDistrict)
        dropdownTaluka = view.findViewById(R.id.dropdownTaluka)
        dropdownPanchayat = view.findViewById(R.id.dropdownPanchayat)
    }

    private fun setupDropdowns() {
        val genders = arrayOf("Male", "Female", "Other")
        dropdownGender.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, genders))

        val maritalStatus = arrayOf("Single", "Married", "Divorced")
        dropdownMarital.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, maritalStatus))

        val education = arrayOf("High School", "Undergraduate", "Graduate", "Post Graduate")
        dropdownEducation.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, education))

        val occupation = arrayOf("Drone Pilot", "Agri-Services", "Freelancer", "Other")
        dropdownOccupation.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, occupation))

        val states = arrayOf("Odisha", "Maharashtra", "Punjab", "Rajasthan", "Gujarat")
        dropdownState.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, states))

        val districts = arrayOf("Khordha", "Cuttack", "Ganjam", "Pune", "Nashik")
        dropdownDistrict.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, districts))

        val talukas = arrayOf("Bhubaneswar", "Jatni", "Khurda")
        dropdownTaluka.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, talukas))

        val panchayats = arrayOf("Gram Panchayat 1", "Gram Panchayat 2", "Other")
        dropdownPanchayat.setAdapter(ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, panchayats))
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnChangePhoto).setOnClickListener {
            pickImageLauncher.launch("image/*")
        }

        view.findViewById<View>(R.id.btnSelectDob).setOnClickListener {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR) - 25 // Default to 25 years ago
            val month = calendar.get(Calendar.MONTH)
            val day = calendar.get(Calendar.DAY_OF_MONTH)

            DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                val formattedDate = String.format("%02d/%02d/%d", selectedDay, selectedMonth + 1, selectedYear)
                tvDob.text = formattedDate
            }, year, month, day).apply {
                datePicker.maxDate = System.currentTimeMillis()
                show()
            }
        }

        view.findViewById<MaterialButton>(R.id.btnSaveChanges).setOnClickListener {
            saveUserData()
        }
    }

    private fun loadUserData() {
        val user = sessionManager.getUserDetails()

        val displayName = sessionManager.getUserName()
        tvProfileNameDisplay.text = displayName
        etFullName.setText(displayName)

        etMobileNumber.setText(user[SessionManager.KEY_PHONE] ?: "+91 98765 43210")
        etEmail.setText(user[SessionManager.KEY_EMAIL] ?: "")

        tvDob.text = "12/05/1995"
        dropdownGender.setText("Male", false)
        dropdownMarital.setText("Single", false)
        dropdownEducation.setText("Graduate", false)
        dropdownOccupation.setText("Drone Pilot", false)

        val location = user[SessionManager.KEY_LOCATION] ?: "Bhubaneswar, Odisha, India"
        etAddress.setText(location)

        dropdownState.setText("Odisha", false)
        dropdownDistrict.setText("Khordha", false)
        dropdownTaluka.setText("Bhubaneswar", false)
        dropdownPanchayat.setText("Gram Panchayat 1", false)
        etPincode.setText("751001")
        etVillageCity.setText("Bhubaneswar")

        user[SessionManager.KEY_PROFILE_IMAGE]?.let {
            try {
                val uri = Uri.parse(it)
                requireContext().contentResolver.openInputStream(uri)?.close()
                ivProfileAvatar.setImageURI(uri)
            } catch (e: Exception) {
                ivProfileAvatar.setImageResource(R.drawable.person_1)
            }
        } ?: run {
            ivProfileAvatar.setImageResource(R.drawable.person_1)
        }
    }

    private fun saveUserData() {
        val updatedName = etFullName.text.toString().trim()
        val updatedPhone = etMobileNumber.text.toString().trim()
        val updatedEmail = etEmail.text.toString().trim()
        val updatedAddress = etAddress.text.toString().trim()

        if (updatedName.isEmpty()) {
            etFullName.error = "Name cannot be empty"
            return
        }

        if (updatedPhone.length < 10) {
            etMobileNumber.error = "Enter a valid phone number"
            return
        }

        sessionManager.updateProfile(
            name = updatedName,
            location = updatedAddress,
            phone = updatedPhone,
            email = updatedEmail
        )

        appViewModel.syncProfile(
            name = updatedName,
            location = updatedAddress,
            phone = updatedPhone,
            email = updatedEmail,
            profileImage = sessionManager.getUserDetails()[SessionManager.KEY_PROFILE_IMAGE]
        )

        Toast.makeText(requireContext(), getString(R.string.msg_profile_saved), Toast.LENGTH_SHORT).show()
        parentFragmentManager.popBackStack()
    }
}
