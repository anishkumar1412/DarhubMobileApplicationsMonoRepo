package com.darhub.krishikart.ui.auth

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.darhub.krishikart.MainActivity
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.*
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.ActivitySignupBinding
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AuthViewModel
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Orchestrates the farmer registration flow.
 * Captures user details, handles Dual-OTP Verification, enforces security policies,
 * dynamic location dropdowns, and establishes the initial device session with JWT tokens.
 */
class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var sessionManager: SessionManager
    private val viewModel: AuthViewModel by viewModels()

    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false

    // --- OTP Verification State ---
    private var isOtpVerified = false
    private var isMobileVerified = false
    private var isEmailVerified = false
    private var countDownTimer: CountDownTimer? = null

    // --- Location Master Lists & Selection ---
    private var statesList = listOf<StateItem>()
    private var districtsList = listOf<DistrictItem>()
    private var blocksList = listOf<BlockItem>()
    private var panchayatsList = listOf<PanchayatItem>()

    private var selectedState: StateItem? = null
    private var selectedDistrict: DistrictItem? = null
    private var selectedBlock: BlockItem? = null
    private var selectedPanchayat: PanchayatItem? = null

    companion object {
        private const val TIMER_DURATION_MS = 60000L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        setupPhoneMaxLength()
        setupDatePicker()
        setupAddressDropdowns()

        // Setup OTP & Password interactions
        setupOtpInputs()
        setupOtpActions()
        setupPasswordValidationListeners()
        setupPasswordToggles()

        setupClickActions()
        observeViewModel()

        // Fetch initial location master data (States)
        viewModel.fetchStates()
    }

    private fun parseError(errorBody: String?): String {
        return try {
            val parsed = JsonParser.parseString(errorBody).asJsonObject
            parsed.get("error")?.asString ?: parsed.get("message")?.asString ?: "Unknown Error"
        } catch (e: Exception) {
            "An error occurred"
        }
    }

    private fun setupPhoneMaxLength() {
        binding.etFormPhone.filters = arrayOf(InputFilter.LengthFilter(10))
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)

        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, day ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, day)
            binding.etFormDob.setText(format.format(calendar.time))
        }

        binding.etFormDob.setOnClickListener {
            DatePickerDialog(
                this, dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupAddressDropdowns() {
        val layout = android.R.layout.simple_dropdown_item_1line

        binding.spinFormCountry.setAdapter(ArrayAdapter(this, layout, resources.getStringArray(R.array.array_countries)))

        // State selection listener
        binding.spinFormState.setOnItemClickListener { _, _, position, _ ->
            if (position in statesList.indices) {
                selectedState = statesList[position]
                resetDistricts()
                selectedState?.id?.let { viewModel.fetchDistricts(it) }
            }
        }

        // District selection listener
        binding.spinFormDistrict.setOnItemClickListener { _, _, position, _ ->
            if (position in districtsList.indices) {
                selectedDistrict = districtsList[position]
                resetBlocks()
                selectedDistrict?.id?.let { viewModel.fetchBlocks(it) }
            }
        }

        // Block selection listener
        binding.spinFormBlock.setOnItemClickListener { _, _, position, _ ->
            if (position in blocksList.indices) {
                selectedBlock = blocksList[position]
                resetPanchayats()
                selectedBlock?.id?.let { viewModel.fetchPanchayats(it) }
            }
        }

        // Panchayat selection listener
        binding.spinFormPanchayat.setOnItemClickListener { _, _, position, _ ->
            if (position in panchayatsList.indices) {
                selectedPanchayat = panchayatsList[position]
            }
        }
    }

    private fun resetDistricts() {
        districtsList = emptyList()
        selectedDistrict = null
        binding.spinFormDistrict.setText("", false)
        binding.spinFormDistrict.setAdapter(null)
        resetBlocks()
    }

    private fun resetBlocks() {
        blocksList = emptyList()
        selectedBlock = null
        binding.spinFormBlock.setText("", false)
        binding.spinFormBlock.setAdapter(null)
        resetPanchayats()
    }

    private fun resetPanchayats() {
        panchayatsList = emptyList()
        selectedPanchayat = null
        binding.spinFormPanchayat.setText("", false)
        binding.spinFormPanchayat.setAdapter(null)
    }

    private fun setupOtpInputs() {
        bindOtpBoxSequence(
            binding.etEmailOtp1, binding.etEmailOtp2, binding.etEmailOtp3,
            binding.etEmailOtp4, binding.etEmailOtp5, binding.etEmailOtp6
        )
        bindOtpBoxSequence(
            binding.etMobileOtp1, binding.etMobileOtp2, binding.etMobileOtp3,
            binding.etMobileOtp4, binding.etMobileOtp5, binding.etMobileOtp6
        )
    }

    private fun bindOtpBoxSequence(vararg boxes: EditText) {
        for (i in boxes.indices) {
            boxes[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (s?.length == 1 && i < boxes.size - 1) {
                        boxes[i + 1].requestFocus()
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            boxes[i].setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (boxes[i].text.isEmpty() && i > 0) {
                        boxes[i - 1].requestFocus()
                        boxes[i - 1].text.clear()
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }
    }

    private fun getMobileOtp(): String {
        return binding.etMobileOtp1.text.toString().trim() +
                binding.etMobileOtp2.text.toString().trim() +
                binding.etMobileOtp3.text.toString().trim() +
                binding.etMobileOtp4.text.toString().trim() +
                binding.etMobileOtp5.text.toString().trim() +
                binding.etMobileOtp6.text.toString().trim()
    }

    private fun getEmailOtp(): String {
        return binding.etEmailOtp1.text.toString().trim() +
                binding.etEmailOtp2.text.toString().trim() +
                binding.etEmailOtp3.text.toString().trim() +
                binding.etEmailOtp4.text.toString().trim() +
                binding.etEmailOtp5.text.toString().trim() +
                binding.etEmailOtp6.text.toString().trim()
    }

    private fun autoFillMobileOtp(otp: String) {
        val cleanOtp = otp.trim()
        if (cleanOtp.length == 6) {
            binding.etMobileOtp1.setText(cleanOtp[0].toString())
            binding.etMobileOtp2.setText(cleanOtp[1].toString())
            binding.etMobileOtp3.setText(cleanOtp[2].toString())
            binding.etMobileOtp4.setText(cleanOtp[3].toString())
            binding.etMobileOtp5.setText(cleanOtp[4].toString())
            binding.etMobileOtp6.setText(cleanOtp[5].toString())
        }
    }

    private fun autoFillEmailOtp(otp: String) {
        val cleanOtp = otp.trim()
        if (cleanOtp.length == 6) {
            binding.etEmailOtp1.setText(cleanOtp[0].toString())
            binding.etEmailOtp2.setText(cleanOtp[1].toString())
            binding.etEmailOtp3.setText(cleanOtp[2].toString())
            binding.etEmailOtp4.setText(cleanOtp[3].toString())
            binding.etEmailOtp5.setText(cleanOtp[4].toString())
            binding.etEmailOtp6.setText(cleanOtp[5].toString())
        }
    }

    private fun setupOtpActions() {
        binding.btnSendOtp.setOnClickListener {
            val phone = binding.etFormPhone.text.toString().trim()
            val email = binding.etFormEmail.text.toString().trim()

            if (phone.isEmpty()) {
                Toast.makeText(this, "Please enter your mobile number first.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phone.length < 10) {
                Toast.makeText(this, "Please enter a valid 10-digit mobile number.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.pbSendOtp.visibility = View.VISIBLE
            binding.btnSendOtp.visibility = View.GONE

            viewModel.sendOtp(
                email = email.ifEmpty { null },
                mobileNumber = phone
            )
        }

        binding.btnVerifyOtp.setOnClickListener {
            val phone = binding.etFormPhone.text.toString().trim()
            val email = binding.etFormEmail.text.toString().trim()
            val mobileOtp = getMobileOtp()
            val emailOtp = getEmailOtp()

            if (phone.isEmpty()) {
                Toast.makeText(this, "Please enter your mobile number first.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (mobileOtp.length < 6) {
                Toast.makeText(this, "Please enter the complete 6-digit Mobile OTP.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnVerifyOtp.isEnabled = false

            viewModel.verifyOtp(
                email = email.ifEmpty { null },
                mobileNumber = phone,
                emailOtp = emailOtp.ifEmpty { null },
                mobileOtp = mobileOtp
            )
        }
    }

    private fun observeViewModel() {
        val layout = android.R.layout.simple_dropdown_item_1line

        viewModel.statesResponse.observe(this) { response ->
            if (response.isSuccessful && response.body() != null) {
                statesList = response.body()!!
                binding.spinFormState.setAdapter(ArrayAdapter(this, layout, statesList))
            }
        }

        viewModel.districtsResponse.observe(this) { response ->
            if (response.isSuccessful && response.body() != null) {
                districtsList = response.body()!!
                binding.spinFormDistrict.setAdapter(ArrayAdapter(this, layout, districtsList))
            }
        }

        viewModel.blocksResponse.observe(this) { response ->
            if (response.isSuccessful && response.body() != null) {
                blocksList = response.body()!!
                binding.spinFormBlock.setAdapter(ArrayAdapter(this, layout, blocksList))
            }
        }

        viewModel.panchayatsResponse.observe(this) { response ->
            if (response.isSuccessful && response.body() != null) {
                panchayatsList = response.body()!!
                binding.spinFormPanchayat.setAdapter(ArrayAdapter(this, layout, panchayatsList))
            }
        }

        viewModel.otpSendResponse.observe(this) { response ->
            binding.pbSendOtp.visibility = View.GONE
            binding.btnSendOtp.visibility = View.VISIBLE

            if (response.isSuccessful && response.body()?.success == true) {
                binding.btnSendOtp.text = "Resend OTP"
                startOtpResendTimer()

                Toast.makeText(this, "OTP sent successfully!", Toast.LENGTH_SHORT).show()
            } else {
                val error = parseError(response.errorBody()?.string())
                Toast.makeText(this, "Failed to send OTP: $error", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.otpVerifyResponse.observe(this) { response ->
            binding.btnVerifyOtp.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                isOtpVerified = true
                isMobileVerified = response.body()?.isMobileVerify ?: true
                isEmailVerified = response.body()?.isEmailVerify ?: true

                binding.btnVerifyOtp.text = "Verified Successfully"
                binding.btnVerifyOtp.isEnabled = false
                binding.btnVerifyOtp.setBackgroundColor(ContextCompat.getColor(this, R.color.success_green))
                countDownTimer?.cancel()
                binding.tvResendOtpTimer.text = "Verification Complete"

                binding.btnSendOtp.isEnabled = false
                binding.btnSendOtp.text = "Resend OTP"

                Toast.makeText(this, "OTP Verified!", Toast.LENGTH_SHORT).show()
            } else {
                val error = parseError(response.errorBody()?.string())
                Toast.makeText(this, "Invalid OTP: $error", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.signupResponse.observe(this) { response ->
            binding.btnFormCreateAccount.isEnabled = true
            binding.btnFormCreateAccount.text = "Create Account"
            binding.progressBarCreateAccount.visibility = View.GONE

            if (response.isSuccessful && response.body()?.success == true) {
                val loginData = response.body()
                val token = loginData?.accessToken
                val refreshToken = loginData?.refreshToken
                val user = loginData?.user

                sessionManager.saveAuthTokens(
                    token,
                    refreshToken,
                    loginData?.expiryTime,
                    loginData?.refreshExpiryTime
                )
                user?.let { sessionManager.saveUser(it) }

                completeRegistrationLocal(
                    binding.etFormFirstName.text.toString().trim(),
                    binding.etFormLastName.text.toString().trim(),
                    binding.etFormPhone.text.toString().trim(),
                    binding.spinFormState.text.toString().trim(),
                    token
                )
            } else {
                val errorBodyStr = try { response.errorBody()?.string() } catch (e: Exception) { null }
                val errorMsg = parseError(errorBodyStr)
                Toast.makeText(this, "Registration Failed: $errorMsg", Toast.LENGTH_LONG).show()
            }
        }

        viewModel.registrationResponse.observe(this) { response ->
            binding.btnFormCreateAccount.isEnabled = true
            binding.btnFormCreateAccount.text = "Create Account"
            binding.progressBarCreateAccount.visibility = View.GONE

            if (response.isSuccessful && response.body()?.success == true) {
                val token = response.body()?.token
                val userIdStr = response.body()?.userId?.toString()

                userIdStr?.let { sessionManager.saveUserId(it) }

                completeRegistrationLocal(
                    binding.etFormFirstName.text.toString().trim(),
                    binding.etFormLastName.text.toString().trim(),
                    binding.etFormPhone.text.toString().trim(),
                    binding.spinFormState.text.toString().trim(),
                    token
                )
            }
        }

        viewModel.errorState.observe(this) { errorMsg ->
            binding.pbSendOtp.visibility = View.GONE
            binding.btnSendOtp.visibility = View.VISIBLE
            binding.btnSendOtp.isEnabled = true
            binding.btnVerifyOtp.isEnabled = true
            binding.btnFormCreateAccount.isEnabled = true
            binding.btnFormCreateAccount.text = "Create Account"
            binding.progressBarCreateAccount.visibility = View.GONE
            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
        }
    }

    private fun startOtpResendTimer() {
        binding.btnSendOtp.isEnabled = false
        countDownTimer?.cancel()

        countDownTimer = object : CountDownTimer(TIMER_DURATION_MS, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                binding.tvResendOtpTimer.text = "Resend OTP in 00:${String.format(Locale.ENGLISH, "%02d", seconds)}"
            }

            override fun onFinish() {
                binding.tvResendOtpTimer.text = "You can now resend OTP"
                binding.btnSendOtp.isEnabled = true
                binding.btnSendOtp.text = "Resend OTP"
            }
        }.start()
    }

    private fun setupPasswordToggles() {
        binding.btnTogglePasswordVisibility.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            val cursorPos = binding.etFormPassword.selectionEnd

            if (isPasswordVisible) {
                binding.etFormPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                binding.btnTogglePasswordVisibility.setImageResource(R.drawable.ic_visibility)
            } else {
                binding.etFormPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                binding.btnTogglePasswordVisibility.setImageResource(R.drawable.ic_visibility_off)
            }
            binding.etFormPassword.setSelection(cursorPos.coerceAtMost(binding.etFormPassword.text?.length ?: 0))
        }

        binding.btnToggleConfirmPasswordVisibility.setOnClickListener {
            isConfirmPasswordVisible = !isConfirmPasswordVisible
            val cursorPos = binding.etFormConfirmPassword.selectionEnd

            if (isConfirmPasswordVisible) {
                binding.etFormConfirmPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                binding.btnToggleConfirmPasswordVisibility.setImageResource(R.drawable.ic_visibility)
            } else {
                binding.etFormConfirmPassword.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                binding.btnToggleConfirmPasswordVisibility.setImageResource(R.drawable.ic_visibility_off)
            }
            binding.etFormConfirmPassword.setSelection(cursorPos.coerceAtMost(binding.etFormConfirmPassword.text?.length ?: 0))
        }
    }

    private fun setupPasswordValidationListeners() {
        binding.etFormPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val p = s.toString()
                updateRuleUI(binding.tvRule8Chars, p.length >= 8)
                updateRuleUI(binding.tvRuleNumber, p.any { it.isDigit() })
                updateRuleUI(binding.tvRuleUpper, p.any { it.isUpperCase() })
                updateRuleUI(binding.tvRuleSpecial, p.any { !it.isLetterOrDigit() })
            }
        })
    }

    private fun updateRuleUI(tv: TextView, isValid: Boolean) {
        if (isValid) {
            tv.text = tv.text.toString().replace("○", "✓")
            tv.setTextColor(ContextCompat.getColor(this, R.color.success_green))
        } else {
            tv.text = tv.text.toString().replace("✓", "○")
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }
    }

    private fun setupClickActions() {
        binding.btnBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnFormLoginFooter.setOnClickListener {
            finish()
        }

        binding.btnFormCreateAccount.setOnClickListener {
            if (validateInputs()) {
                val firstName = binding.etFormFirstName.text.toString().trim()
                val lastName = binding.etFormLastName.text.toString().trim()
                val phone = binding.etFormPhone.text.toString().trim()
                val email = binding.etFormEmail.text.toString().trim()
                val password = binding.etFormPassword.text.toString()
                val dob = binding.etFormDob.text.toString()

                val village = selectedPanchayat?.panchayatName
                    ?: binding.spinFormPanchayat.text.toString().ifEmpty { null }
                val lane1 = binding.etFormAddressLine1.text.toString().ifEmpty { null }
                val lane2 = binding.etFormAddressLine2.text.toString().ifEmpty { null }

                val stateStr = selectedState?.stateName
                    ?: binding.spinFormState.text.toString().ifEmpty { "Odisha" }
                val districtStr = selectedDistrict?.districtName
                    ?: binding.spinFormDistrict.text.toString().ifEmpty { "Khordha" }
                val blockStr = selectedBlock?.blockName
                    ?: binding.spinFormBlock.text.toString().ifEmpty { null }

                binding.btnFormCreateAccount.isEnabled = false
                binding.btnFormCreateAccount.text = ""
                binding.progressBarCreateAccount.visibility = View.VISIBLE

                val signupReq = SignupRequest(
                    firstName = firstName,
                    lastName = lastName,
                    farmerIdKccNo = null,
                    countryCode = "+91",
                    mobileNumber = phone,
                    email = email.ifEmpty { null },
                    dateOfBirth = dob.ifEmpty { null },
                    country = "India",
                    state = stateStr,
                    district = districtStr,
                    blockOrTaluka = blockStr,
                    panchayatOrVillage = village,
                    addressLine1 = lane1 ?: "Main Road",
                    addressLine2 = lane2,
                    pincode = "752050",
                    password = password,
                    confirmPassword = binding.etFormConfirmPassword.text.toString(),
                    deviceType = "android"
                )

                viewModel.signup(signupReq)
            }
        }
    }

    private fun validateInputs(): Boolean {
        if (!isOtpVerified) {
            Toast.makeText(this, "Please verify your Email and Mobile OTP first.", Toast.LENGTH_SHORT).show()
            return false
        }

        val firstName = binding.etFormFirstName.text.toString().trim()
        val lastName = binding.etFormLastName.text.toString().trim()
        val phone = binding.etFormPhone.text.toString().trim()
        val password = binding.etFormPassword.text.toString()
        val confirmPassword = binding.etFormConfirmPassword.text.toString()

        if (firstName.isEmpty() || lastName.isEmpty() || phone.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Please complete all required fields.", Toast.LENGTH_SHORT).show()
            return false
        }

        val hasMinLen = password.length >= 8
        val hasDigit = password.any { it.isDigit() }
        val hasUpper = password.any { it.isUpperCase() }
        val hasSpecial = password.any { !it.isLetterOrDigit() }

        if (!hasMinLen || !hasDigit || !hasUpper || !hasSpecial) {
            Toast.makeText(this, "Please ensure your password meets all security requirements.", Toast.LENGTH_LONG).show()
            return false
        }

        if (password != confirmPassword) {
            Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show()
            return false
        }

        if (!binding.cbFormTerms.isChecked) {
            Toast.makeText(this, "You must agree to the Terms of Service.", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    private fun completeRegistrationLocal(
        firstName: String,
        lastName: String,
        phone: String,
        state: String,
        token: String?
    ) {
        MainRepository.apply {
            currentFarmerFirstName = firstName
            currentFarmerLastName = lastName
            currentFarmerPhone = phone
        }

        sessionManager.createLoginSession(
            name = "$firstName $lastName",
            email = binding.etFormEmail.text.toString().trim(),
            phone = phone,
            location = state.ifEmpty { "Unknown Location" },
            accessToken = token
        )

        Toast.makeText(this, "Account Created Successfully!", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}
