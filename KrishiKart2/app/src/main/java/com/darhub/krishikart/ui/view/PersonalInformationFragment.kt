package com.darhub.krishikart.ui.view

import android.app.DatePickerDialog
import android.graphics.Bitmap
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
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.ProfileViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

class PersonalInformationFragment : Fragment(R.layout.fragment_personal_information) {

    private lateinit var sessionManager: SessionManager
    private lateinit var appViewModel: AppViewModel
    private val profileViewModel: ProfileViewModel by viewModels()

    private val pickGalleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { handleSelectedImageUri(it) }
    }

    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        bitmap?.let {
            val uri = saveBitmapToCacheUri(it)
            uri?.let { imageUri -> handleSelectedImageUri(imageUri) }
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
    // dropdownOccupation removed
    private lateinit var dropdownState: AutoCompleteTextView
    private lateinit var dropdownDistrict: AutoCompleteTextView
    private lateinit var dropdownTaluka: AutoCompleteTextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        try {
            sessionManager = SessionManager(requireContext())
            appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

            initViews(view)
            setupDropdowns()
            setupClickListeners(view)
            setupObservers()
            loadUserData()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error loading personal information", Toast.LENGTH_SHORT).show()
        }
    }

    private fun initViews(view: View) {
        tvProfileNameDisplay = view.findViewById(R.id.tvProfileNameDisplay) ?: TextView(context)
        ivProfileAvatar = view.findViewById(R.id.ivProfileAvatar) ?: ImageView(context)

        etFullName = view.findViewById(R.id.etFullName) ?: EditText(context)
        tvDob = view.findViewById(R.id.tvDob) ?: TextView(context)
        etMobileNumber = view.findViewById(R.id.etMobileNumber) ?: EditText(context)
        etEmail = view.findViewById(R.id.etEmail) ?: EditText(context)

        etAddress = view.findViewById(R.id.etAddress) ?: EditText(context)
        etPincode = view.findViewById(R.id.etPincode) ?: EditText(context)
        etVillageCity = view.findViewById(R.id.etVillageCity) ?: EditText(context)

        dropdownGender = view.findViewById(R.id.dropdownGender) ?: AutoCompleteTextView(context)
        dropdownMarital = view.findViewById(R.id.dropdownMarital) ?: AutoCompleteTextView(context)
        dropdownEducation = view.findViewById(R.id.dropdownEducation) ?: AutoCompleteTextView(context)
        // dropdownOccupation removed

        dropdownState = view.findViewById(R.id.dropdownState) ?: AutoCompleteTextView(context)
        dropdownDistrict = view.findViewById(R.id.dropdownDistrict) ?: AutoCompleteTextView(context)
        dropdownTaluka = view.findViewById(R.id.dropdownTaluka) ?: AutoCompleteTextView(context)
    }

    private fun setupDropdowns() {
        val ctx = context ?: return
        try {
            val genders = arrayOf("Male", "Female", "Other")
            dropdownGender.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, genders))

            val maritalStatus = arrayOf("Single", "Married", "Divorced", "Widowed")
            dropdownMarital.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, maritalStatus))

            val education = arrayOf("High School", "Undergraduate", "Graduate", "Post Graduate", "B.Sc Agriculture")
            dropdownEducation.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, education))

            // dropdownOccupation removed

            val states = arrayOf("Gujarat", "Maharashtra", "Punjab", "Rajasthan", "Odisha")
            dropdownState.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, states))

            val districts = arrayOf("Rajkot", "Ahmedabad", "Surat", "Pune", "Bhubaneswar", "Khordha", "Puri")
            dropdownDistrict.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, districts))

            val talukas = arrayOf("Gondal", "Jetpur", "Morbi", "Patia", "Bhubaneswar", "Satyabadi")
            dropdownTaluka.setAdapter(ArrayAdapter(ctx, android.R.layout.simple_dropdown_item_1line, talukas))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun safelySetText(dropdown: AutoCompleteTextView, value: String?) {
        if (!value.isNullOrBlank()) {
            try {
                dropdown.setText(value, false)
            } catch (e: Exception) {
                try {
                    dropdown.setText(value)
                } catch (e2: Exception) {
                    e2.printStackTrace()
                }
            }
        }
    }

    private fun setupObservers() {
        appViewModel.farmerProfileImage.observe(viewLifecycleOwner) { uriStr ->
            if (!uriStr.isNullOrBlank()) {
                try {
                    ivProfileAvatar.setImageURI(Uri.parse(uriStr))
                } catch (e: Exception) {
                    // Ignore uri load failure
                }
            }
        }

        // Alkab Backend Observer: Personal Detail
        profileViewModel.apiPersonalDetail.observe(viewLifecycleOwner) { personal ->
            if (personal != null) {
                try {
                    // Update only if backend value is not empty, otherwise keep local value
                    if (!personal.fullName.isNullOrBlank()) {
                        tvProfileNameDisplay.text = personal.fullName
                        etFullName.setText(personal.fullName)
                    } else if (sessionManager.getUserDetails().name.isNotBlank()) {
                        val localName = sessionManager.getUserDetails().name
                        tvProfileNameDisplay.text = localName
                        etFullName.setText(localName)
                    }
                    
                    if (!personal.mobileNumber.isNullOrBlank()) {
                        etMobileNumber.setText(personal.mobileNumber)
                    } else if (sessionManager.getUserDetails().phone.isNotBlank()) {
                        etMobileNumber.setText(sessionManager.getUserDetails().phone)
                    }

                    if (!personal.emailAddress.isNullOrBlank()) {
                        etEmail.setText(personal.emailAddress)
                    } else if (sessionManager.getUserDetails().email.isNotBlank()) {
                        etEmail.setText(sessionManager.getUserDetails().email)
                    }
                    
                    if (!personal.dateOfBirth.isNullOrBlank()) {
                        val dobClean = if (personal.dateOfBirth.contains("T")) {
                            personal.dateOfBirth.substringBefore("T")
                        } else {
                            personal.dateOfBirth
                        }
                        tvDob.text = dobClean
                    }
                    
                    if (!personal.gender.isNullOrBlank()) safelySetText(dropdownGender, personal.gender)
                    if (!personal.maritalStatus.isNullOrBlank()) safelySetText(dropdownMarital, personal.maritalStatus)
                    if (!personal.education.isNullOrBlank()) safelySetText(dropdownEducation, personal.education)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        // Alkab Backend Observer: Address Detail
        profileViewModel.apiAddressDetail.observe(viewLifecycleOwner) { addressDetail ->
            if (addressDetail != null) {
                try {
                    addressDetail.address?.let { if (it.isNotBlank()) etAddress.setText(it) }
                    addressDetail.pincode?.let { if (it.isNotBlank()) etPincode.setText(it) }
                    addressDetail.villageCity?.let { if (it.isNotBlank()) etVillageCity.setText(it) }
                    safelySetText(dropdownState, addressDetail.state)
                    safelySetText(dropdownDistrict, addressDetail.district)
                    safelySetText(dropdownTaluka, addressDetail.taluka)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        profileViewModel.operationStatus.observe(viewLifecycleOwner) { statusMsg ->
            if (!statusMsg.isNullOrBlank()) {
                view?.findViewById<MaterialButton>(R.id.btnSaveChanges)?.isEnabled = true
                Toast.makeText(context, statusMsg, Toast.LENGTH_SHORT).show()
                findNavController().popBackStack()
            }
        }

        profileViewModel.error.observe(viewLifecycleOwner) { errorMsg ->
            if (!errorMsg.isNullOrBlank()) {
                view?.findViewById<MaterialButton>(R.id.btnSaveChanges)?.isEnabled = true
                Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        val photoClickListener = View.OnClickListener {
            showPhotoOptionsDialog()
        }
        view.findViewById<View>(R.id.btnChangePhoto)?.setOnClickListener(photoClickListener)
        view.findViewById<View>(R.id.layoutAvatar)?.setOnClickListener(photoClickListener)
        ivProfileAvatar.setOnClickListener(photoClickListener)

        view.findViewById<View>(R.id.btnSelectDob)?.setOnClickListener {
            try {
                val calendar = Calendar.getInstance()
                val year = calendar.get(Calendar.YEAR)
                val month = calendar.get(Calendar.MONTH)
                val day = calendar.get(Calendar.DAY_OF_MONTH)

                val datePickerDialog = DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
                    val formattedDate = String.format("%04d-%02d-%02d", selectedYear, selectedMonth + 1, selectedDay)
                    tvDob.text = formattedDate
                }, year, month, day)

                datePickerDialog.datePicker.maxDate = System.currentTimeMillis()
                datePickerDialog.show()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        view.findViewById<MaterialButton>(R.id.btnSaveChanges)?.setOnClickListener {
            saveUserData()
        }
    }

    private fun showPhotoOptionsDialog() {
        try {
            val options = arrayOf("🖼️ Choose from Gallery", "📷 Take Photo with Camera")
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Profile Photo")
                .setItems(options) { dialog, which ->
                    when (which) {
                        0 -> pickGalleryLauncher.launch("image/*")
                        1 -> takePhotoLauncher.launch(null)
                    }
                    dialog.dismiss()
                }
                .show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveBitmapToCacheUri(bitmap: Bitmap): Uri? {
        return try {
            val ctx = context ?: return null
            val imagesFolder = File(ctx.filesDir, "profile_images")
            if (!imagesFolder.exists()) {
                imagesFolder.mkdirs()
            }
            val imageFile = File(imagesFolder, "avatar_${System.currentTimeMillis()}.jpg")
            val stream = FileOutputStream(imageFile)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
            stream.flush()
            stream.close()
            Uri.fromFile(imageFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun handleSelectedImageUri(uri: Uri) {
        try {
            ivProfileAvatar.setImageURI(uri)
            sessionManager.saveProfileImage(uri.toString())
            
            val user = sessionManager.getUserDetails()
            appViewModel.syncProfile(user.name, user.location, user.phone, user.email, uri.toString())
            Toast.makeText(context, "Profile photo updated!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun loadUserData() {
        try {
            val user = sessionManager.getUserDetails()
            val extended = sessionManager.getExtendedProfile()
            val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary } ?: appViewModel.userAddresses.value?.firstOrNull()

            val displayName = user.name.ifBlank { "Farmer User" }
            tvProfileNameDisplay.text = displayName
            etFullName.setText(displayName)

            etMobileNumber.setText(user.phone)
            etEmail.setText(user.email)

            tvDob.text = extended.dob

            safelySetText(dropdownGender, extended.gender)
            safelySetText(dropdownMarital, extended.maritalStatus)
            safelySetText(dropdownEducation, extended.education)
            // safelySetText(dropdownOccupation, extended.occupation)

            if (savedAddr != null) {
                etAddress.setText(savedAddr.fullAddress)
                etPincode.setText(savedAddr.pincode)
                etVillageCity.setText(savedAddr.village)
                safelySetText(dropdownState, savedAddr.state)
                safelySetText(dropdownDistrict, savedAddr.district)
                safelySetText(dropdownTaluka, savedAddr.taluka)
            } else {
                etAddress.setText(extended.addressLine.ifBlank { user.location })
                etPincode.setText(extended.pincode)
                etVillageCity.setText(extended.villageCity)
                safelySetText(dropdownState, extended.state)
                safelySetText(dropdownDistrict, extended.district)
                safelySetText(dropdownTaluka, extended.taluka)
            }

            user.profileImage?.let { uriStr ->
                if (uriStr.isNotBlank()) {
                    try {
                        ivProfileAvatar.setImageURI(Uri.parse(uriStr))
                    } catch (e: Exception) {
                        ivProfileAvatar.setImageResource(R.drawable.person_1)
                    }
                }
            }

            val userId = sessionManager.getUserId()
            profileViewModel.fetchCombinedProfile(userId)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveUserData() {
        try {
            val updatedName = etFullName.text.toString().trim()
            val updatedPhone = etMobileNumber.text.toString().trim()
            val updatedEmail = etEmail.text.toString().trim()
            val updatedDob = tvDob.text.toString().trim()

            val updatedGender = dropdownGender.text.toString().trim()
            val updatedMarital = dropdownMarital.text.toString().trim()
            val updatedEducation = dropdownEducation.text.toString().trim()
            val updatedOccupation = "" // Occupation field removed

            val updatedAddress = etAddress.text.toString().trim()
            val updatedPincode = etPincode.text.toString().trim()
            val updatedVillage = etVillageCity.text.toString().trim()
            val updatedState = dropdownState.text.toString().trim()
            val updatedDistrict = dropdownDistrict.text.toString().trim()
            val updatedTaluka = dropdownTaluka.text.toString().trim()

            if (updatedName.isEmpty()) {
                etFullName.error = "Name cannot be empty"
                return
            }

            if (updatedEmail.isEmpty()) {
                etEmail.error = "Email cannot be empty"
                return
            }

            sessionManager.updateProfile(
                name = updatedName,
                email = updatedEmail,
                location = updatedAddress,
                phone = updatedPhone
            )

            sessionManager.saveExtendedProfile(
                dob = updatedDob,
                gender = updatedGender,
                maritalStatus = updatedMarital,
                education = updatedEducation,
                occupation = updatedOccupation,
                addressLine = updatedAddress,
                pincode = updatedPincode,
                villageCity = updatedVillage,
                state = updatedState,
                district = updatedDistrict,
                taluka = updatedTaluka
            )

            val userId = sessionManager.getUserId()
            profileViewModel.savePersonalDetail(
                userId = userId,
                fullName = updatedName,
                mobileNumber = updatedPhone.ifBlank { null },
                emailAddress = updatedEmail.ifBlank { null },
                dateOfBirth = updatedDob.ifBlank { null },
                gender = updatedGender.ifBlank { null },
                maritalStatus = updatedMarital.ifBlank { null },
                education = updatedEducation.ifBlank { null },
                occupation = updatedOccupation.ifBlank { null }
            )

            profileViewModel.saveAddressDetail(
                userId = userId,
                address = updatedAddress.ifBlank { null },
                state = updatedState.ifBlank { null },
                district = updatedDistrict.ifBlank { null },
                pincode = updatedPincode.ifBlank { null },
                villageCity = updatedVillage.ifBlank { null },
                taluka = updatedTaluka.ifBlank { null }
            )

            if (updatedAddress.isNotBlank() || updatedVillage.isNotBlank() || updatedState.isNotBlank()) {
                val fullFormattedAddr = listOfNotNull(
                    updatedAddress.ifBlank { null },
                    updatedVillage.ifBlank { null },
                    updatedTaluka.ifBlank { null },
                    updatedDistrict.ifBlank { null },
                    updatedState.ifBlank { null },
                    updatedPincode.ifBlank { null }
                ).joinToString(", ")

                val profileAddr = AppViewModel.UserAddress(
                    id = "profile_primary_addr",
                    title = "Home",
                    typeBadgeRes = R.drawable.ic_home_filled,
                    typeBadgeTextRes = R.string.badge_home_address,
                    name = updatedName,
                    phone = updatedPhone,
                    fullAddress = fullFormattedAddr,
                    village = updatedVillage,
                    taluka = updatedTaluka,
                    district = updatedDistrict,
                    state = updatedState,
                    pincode = updatedPincode,
                    isPrimary = true,
                    isSelected = true
                )

                val existingList = appViewModel.userAddresses.value ?: emptyList()
                if (existingList.any { it.id == "profile_primary_addr" }) {
                    appViewModel.updateAddress("profile_primary_addr", profileAddr)
                } else {
                    appViewModel.addAddress(profileAddr)
                }
            }

            val user = sessionManager.getUserDetails()
            appViewModel.syncProfile(
                name = user.name,
                location = user.location,
                phone = user.phone,
                email = user.email,
                profileImage = user.profileImage
            )

            // Disable button while saving on server
            view?.findViewById<MaterialButton>(R.id.btnSaveChanges)?.isEnabled = false
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Failed to save profile", Toast.LENGTH_SHORT).show()
        }
    }
}
