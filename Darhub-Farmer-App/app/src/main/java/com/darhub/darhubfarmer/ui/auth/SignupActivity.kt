package com.darhub.darhubfarmer.ui.auth

import android.app.DatePickerDialog
import android.content.Intent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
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
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.databinding.ActivitySignupBinding
import com.darhub.darhubfarmer.ui.home.MainActivity
import com.darhub.darhubfarmer.ui.viewmodels.AuthViewModel
import com.darhub.darhubfarmer.utils.SessionManager
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Orchestrates the farmer registration flow.
 * Captures user details, handles Dual-OTP Verification, enforces security policies,
 * and establishes the initial device session.
 */
class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var sessionManager: SessionManager
    private val viewModel: AuthViewModel by viewModels()

    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false

    // --- OTP Verification State ---
    private var isOtpVerified = false
    private var countDownTimer: CountDownTimer? = null
    private var countdownRunning = false

    /** The exact details the last code was sent for: verify uses these, and changing them asks for a new code. */
    private var otpSentForPhone: String? = null
    private var otpSentForEmail: String? = null
    private var pendingPhone: String? = null
    private var pendingEmail: String? = null

    /**
     * The server decides which codes it issued: no email given -> no email code; no SMS gateway -> no mobile code.
     * Only the boxes for the issued codes are shown, and only those are required.
     */
    private var mobileOtpRequired = true
    private var emailOtpRequired = true

    companion object {
        /** Used only if a server does not say (older backend); the server's resend_after_seconds wins. */
        private const val FALLBACK_RESEND_SECONDS = 30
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
    }

    /** What the backend says about a refused request: its message, a machine-readable code and timing hints. */
    private data class ApiErrorInfo(val message: String, val code: String?, val retryAfterSeconds: Int?, val attemptsRemaining: Int?)

    private fun parseErrorInfo(errorBody: String?): ApiErrorInfo = try {
        val json = com.google.gson.JsonParser.parseString(errorBody).asJsonObject
        fun str(key: String) = json.get(key)?.takeIf { it.isJsonPrimitive }?.asString
        fun int(key: String) = json.get(key)?.takeIf { it.isJsonPrimitive }?.asInt
        ApiErrorInfo(str("error") ?: str("message") ?: "Something went wrong. Please try again.", str("code"), int("retry_after_seconds"), int("attempts_remaining"))
    } catch (e: Exception) {
        ApiErrorInfo("Something went wrong. Please try again.", null, null, null)
    }

    private fun parseError(errorBody: String?): String {
        return try {
            val json = com.google.gson.JsonObject()
            val parsed = com.google.gson.JsonParser.parseString(errorBody).asJsonObject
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
        val countries = resources.getStringArray(R.array.array_countries)
        binding.spinFormCountry.setAdapter(ArrayAdapter(this, R.layout.item_dropdown_option, countries))
        binding.spinFormCountry.setText(countries.first(), false) // the only country served: shown, not left blank

        // State / district / block / panchayat: the shared LocationPickerView loads the lists from the server and keeps
        // them consistent (see ui/common/LocationPickerView.kt). Registration requires the village too.
    }

    /** The address the farmer picked, with ids from the server lists; null when any part is missing. */
    private fun selectedAddress(): Map<String, Any>? {
        if (binding.locationPicker.validationMessage() != null) return null
        val place = binding.locationPicker.selection
        return mapOf(
            "state" to place.stateId,
            "district" to place.districtId,
            "block" to place.blockId,
            "village" to place.panchayatName,
            "lane1" to binding.etFormAddressLine1.text.toString().trim(),
            "lane2" to binding.etFormAddressLine2.text.toString().trim(),
            "pincode" to binding.etFormPincode.text.toString().trim(),
            "is_primary" to true
        )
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

    private fun setupOtpActions() {
        // Before any code is sent, the card follows the email field: no email -> mobile only
        updateOtpCopy(email = false, mobile = true)
        binding.tvResendOtpTimer.text = "" // the countdown appears only once a code has been sent
        val identityWatcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val phone = binding.etFormPhone.text.toString().trim()
                val email = binding.etFormEmail.text.toString().trim()
                // A code belongs to the details it was sent for: editing them (even after verifying) needs a new code
                if (otpSentForPhone != null && (phone != otpSentForPhone || email != otpSentForEmail.orEmpty())) {
                    resetOtpState()
                    Toast.makeText(this@SignupActivity, R.string.otp_details_changed, Toast.LENGTH_SHORT).show()
                }
                if (!isOtpVerified && otpSentForPhone == null) updateOtpCopy(email = email.isNotEmpty(), mobile = true)
            }
        }
        binding.etFormEmail.addTextChangedListener(identityWatcher)
        binding.etFormPhone.addTextChangedListener(identityWatcher)

        binding.btnSendOtp.setOnClickListener {
            val email = binding.etFormEmail.text.toString().trim()
            val phone = binding.etFormPhone.text.toString().trim()

            // The mobile number is the one required contact; the email is optional but must be valid when given
            if (!Regex("^\\d{10}$").matches(phone)) {
                Toast.makeText(this, R.string.msg_phone_required, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (email.isNotEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                Toast.makeText(this, R.string.msg_invalid_email, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Show Loader and hide button
            binding.pbSendOtp.visibility = View.VISIBLE
            binding.btnSendOtp.visibility = View.GONE

            pendingPhone = phone
            pendingEmail = email
            viewModel.sendOtp(email, phone)
        }

        binding.btnVerifyOtp.setOnClickListener {
            // Verify exactly the details the code was sent for (never what is typed now)
            val phone = otpSentForPhone
            val email = otpSentForEmail.orEmpty()
            if (phone == null) {
                Toast.makeText(this, R.string.otp_send_first, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val emailOtp = "${binding.etEmailOtp1.text}${binding.etEmailOtp2.text}${binding.etEmailOtp3.text}${binding.etEmailOtp4.text}${binding.etEmailOtp5.text}${binding.etEmailOtp6.text}"
            val mobileOtp = "${binding.etMobileOtp1.text}${binding.etMobileOtp2.text}${binding.etMobileOtp3.text}${binding.etMobileOtp4.text}${binding.etMobileOtp5.text}${binding.etMobileOtp6.text}"

            if ((emailOtpRequired && emailOtp.length < 6) || (mobileOtpRequired && mobileOtp.length < 6)) {
                val which = when {
                    emailOtpRequired && mobileOtpRequired -> "Please enter 6-digit OTP for both"
                    emailOtpRequired -> "Please enter the 6-digit email OTP"
                    else -> "Please enter the 6-digit mobile OTP"
                }
                Toast.makeText(this, which, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.verifyOtp(
                email, phone,
                if (emailOtpRequired) emailOtp else "",
                if (mobileOtpRequired) mobileOtp else ""
            )
            binding.btnVerifyOtp.isEnabled = false
        }
    }

    private fun observeViewModel() {
        viewModel.otpSendResponse.observe(this) { response ->
            binding.pbSendOtp.visibility = View.GONE
            binding.btnSendOtp.visibility = View.VISIBLE

            if (response.isSuccessful && response.body()?.success == true) {
                val body = response.body()
                otpSentForPhone = pendingPhone
                otpSentForEmail = pendingEmail
                emailOtpRequired = body?.emailOtpRequired ?: !pendingEmail.isNullOrEmpty()
                mobileOtpRequired = body?.mobileOtpRequired != false
                updateOtpCopy(emailOtpRequired, mobileOtpRequired)
                if (emailOtpRequired && !mobileOtpRequired) Toast.makeText(this, R.string.msg_email_otp_only, Toast.LENGTH_LONG).show()
                clearOtpBoxes()

                // The countdown length comes from the server (OTP_RESEND_COOLDOWN_SECONDS)
                startCountdown(body?.resendAfterSeconds ?: FALLBACK_RESEND_SECONDS, R.string.otp_resend_in)

                // A development server (NODE_ENV=development) returns the codes in the response: fill them in
                // so sign-up can be tried without a mailbox or SMS gateway. A production server never sends them.
                val dev = body?.devOtps
                if (dev != null) {
                    dev.emailOtp?.let { fillOtp(it, binding.etEmailOtp1, binding.etEmailOtp2, binding.etEmailOtp3, binding.etEmailOtp4, binding.etEmailOtp5, binding.etEmailOtp6) }
                    dev.mobileOtp?.let { fillOtp(it, binding.etMobileOtp1, binding.etMobileOtp2, binding.etMobileOtp3, binding.etMobileOtp4, binding.etMobileOtp5, binding.etMobileOtp6) }
                }
                val devMsg = dev?.let { "\n(Dev: Email ${it.emailOtp ?: "-"}, Mobile ${it.mobileOtp ?: "-"})" } ?: ""
                Toast.makeText(this, (body?.message ?: "OTP sent successfully!") + devMsg, Toast.LENGTH_LONG).show()
            } else {
                val error = parseErrorInfo(response.errorBody()?.string())
                when (error.code) {
                    // Too early: show exactly how long until "Resend" appears
                    "OTP_COOLDOWN" -> startCountdown(error.retryAfterSeconds ?: FALLBACK_RESEND_SECONDS, R.string.otp_resend_in)
                    // Limits / block: nothing can be requested until the server's window ends
                    "OTP_IP_LIMIT", "OTP_TARGET_LIMIT", "OTP_BLOCKED" ->
                        startCountdown(error.retryAfterSeconds ?: FALLBACK_RESEND_SECONDS, R.string.otp_try_again_in)
                }
                Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
            }
        }

        viewModel.otpVerifyResponse.observe(this) { response ->
            binding.btnVerifyOtp.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                isOtpVerified = true
                binding.btnVerifyOtp.setText(R.string.otp_verified)
                binding.btnVerifyOtp.isEnabled = false
                binding.btnVerifyOtp.backgroundTintList = ContextCompat.getColorStateList(this, R.color.success_green)
                stopCountdown()
                binding.tvResendOtpTimer.setText(R.string.otp_verification_complete)
                binding.btnSendOtp.visibility = View.INVISIBLE   // nothing to resend once verified
                Toast.makeText(this, response.body()?.message ?: "OTP Verified!", Toast.LENGTH_SHORT).show()
            } else {
                val error = parseErrorInfo(response.errorBody()?.string())
                when (error.code) {
                    "OTP_INVALID" -> clearOtpBoxes()                       // message says how many tries are left
                    "OTP_EXPIRED", "OTP_ATTEMPTS_EXCEEDED", "OTP_NOT_FOUND" -> {
                        clearOtpBoxes()
                        if (!countdownRunning) showResendNow()             // a new code is the only way forward
                    }
                    "OTP_BLOCKED" -> {
                        clearOtpBoxes()
                        startCountdown(error.retryAfterSeconds ?: FALLBACK_RESEND_SECONDS, R.string.otp_try_again_in)
                    }
                }
                Toast.makeText(this, error.message, Toast.LENGTH_LONG).show()
            }
        }

        viewModel.registrationResponse.observe(this) { response ->
            binding.btnFormCreateAccount.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                onRegistrationSucceeded(response.body())
            } else {
                val error = parseError(response.errorBody()?.string())
                Toast.makeText(this, "Registration Failed: $error", Toast.LENGTH_LONG).show()
            }
        }

        viewModel.errorState.observe(this) { errorMsg ->
            binding.pbSendOtp.visibility = View.GONE
            binding.btnSendOtp.visibility = View.VISIBLE
            binding.btnSendOtp.isEnabled = true
            binding.btnVerifyOtp.isEnabled = true
            binding.btnFormCreateAccount.isEnabled = true
            // errorState is only set when the request never got an answer
            com.darhub.darhubfarmer.ui.common.ServerDialogs.showUnreachable(this)
        }
    }

    /** The OTP card says exactly which codes will be / were sent (email optional, SMS may be unavailable). */
    private fun updateOtpCopy(email: Boolean, mobile: Boolean) {
        val (title, desc, instruction) = when {
            email && mobile -> Triple(R.string.action_send_otp_both, R.string.msg_send_otp_desc, R.string.msg_enter_6_digit_otp)
            email -> Triple(R.string.otp_title_email, R.string.otp_desc_email, R.string.otp_instruction_email)
            else -> Triple(R.string.otp_title_mobile, R.string.otp_desc_mobile, R.string.otp_instruction_mobile)
        }
        binding.tvOtpCardTitle.setText(title)
        binding.tvOtpCardDesc.setText(desc)
        binding.tvOtpInstruction.setText(instruction)
        binding.layoutEmailOtp.visibility = if (email) View.VISIBLE else View.GONE
        binding.layoutMobileOtp.visibility = if (mobile) View.VISIBLE else View.GONE
        binding.rowEmailVerifyNote.visibility = if (email) View.VISIBLE else View.GONE
        binding.rowMobileVerifyNote.visibility = if (mobile) View.VISIBLE else View.GONE
        binding.tvVerifySummary.setText(
            when {
                email && mobile -> R.string.msg_both_verified_success
                email -> R.string.msg_email_verified_success
                else -> R.string.msg_mobile_verified_success
            }
        )
    }

    private fun fillOtp(code: String, vararg boxes: EditText) {
        code.take(boxes.size).forEachIndexed { i, c -> boxes[i].setText(c.toString()) }
    }

    /**
     * Counts down [seconds] (given by the server) with the Send/Resend button hidden; when it reaches zero the
     * "Resend OTP" button appears. [label] is "Resend OTP in %s" or "Try again in %s".
     */
    private fun startCountdown(seconds: Int, label: Int) {
        countDownTimer?.cancel()
        countdownRunning = true
        binding.btnSendOtp.visibility = View.INVISIBLE
        binding.tvResendOtpTimer.text = getString(label, mmss(seconds.toLong()))

        countDownTimer = object : CountDownTimer(seconds * 1000L, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                binding.tvResendOtpTimer.text = getString(label, mmss((millisUntilFinished + 999) / 1000))
            }

            override fun onFinish() {
                countdownRunning = false
                if (!isOtpVerified) showResendNow()
            }
        }.start()
    }

    private fun stopCountdown() {
        countDownTimer?.cancel()
        countdownRunning = false
    }

    private fun showResendNow() {
        binding.btnSendOtp.visibility = View.VISIBLE
        binding.btnSendOtp.isEnabled = true
        binding.btnSendOtp.setText(if (otpSentForPhone != null) R.string.action_resend_otp else R.string.action_send_otp)
        binding.tvResendOtpTimer.setText(if (otpSentForPhone != null) R.string.otp_resend_ready else R.string.otp_empty)
    }

    private fun mmss(totalSeconds: Long) = String.format(Locale.ENGLISH, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

    private fun clearOtpBoxes() {
        listOf(binding.etEmailOtp1, binding.etEmailOtp2, binding.etEmailOtp3, binding.etEmailOtp4, binding.etEmailOtp5, binding.etEmailOtp6,
            binding.etMobileOtp1, binding.etMobileOtp2, binding.etMobileOtp3, binding.etMobileOtp4, binding.etMobileOtp5, binding.etMobileOtp6)
            .forEach { it.text.clear() }
    }

    /** Back to "nothing sent yet" (the phone or email was changed after a code was sent). */
    private fun resetOtpState() {
        stopCountdown()
        otpSentForPhone = null
        otpSentForEmail = null
        isOtpVerified = false
        clearOtpBoxes()
        binding.btnVerifyOtp.isEnabled = true
        binding.btnVerifyOtp.setText(R.string.action_verify_otp)
        binding.btnVerifyOtp.backgroundTintList = ContextCompat.getColorStateList(this, R.color.brand_green_dark)
        showResendNow()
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

                // Ids come from the server lists (validated in validateInputs), never from list positions
                val addressMap = listOf(selectedAddress() ?: return@setOnClickListener)
                val addressJson = Gson().toJson(addressMap)

                binding.btnFormCreateAccount.isEnabled = false
                viewModel.registerFarmer(
                    firstName, lastName, phone, email, password, dob, addressJson, null
                )
            }
        }
    }

    private fun validateInputs(): Boolean {
        if (!isOtpVerified) {
            Toast.makeText(this, R.string.msg_verify_to_continue, Toast.LENGTH_SHORT).show()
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

        if (!binding.locationPicker.validateWithToast()) return false
        if (!Regex("^[1-9]\\d{5}$").matches(binding.etFormPincode.text.toString().trim())) {
            Toast.makeText(this, R.string.msg_invalid_pincode, Toast.LENGTH_SHORT).show()
            return false
        }
        if (binding.etFormAddressLine1.text.toString().trim().isEmpty()) {
            Toast.makeText(this, R.string.msg_address_line_required, Toast.LENGTH_SHORT).show()
            return false
        }

        if (!binding.cbFormTerms.isChecked) {
            Toast.makeText(this, "You must agree to the Terms of Service.", Toast.LENGTH_SHORT).show()
            return false
        }

        return true
    }

    /** The account exists; send the farmer to sign in (login issues the device's full, renewable session). */
    /**
     * The server signs the new farmer in as part of registration (it returns the same token pair as login), so go
     * straight to the home screen. Only if the tokens are missing (an older server) fall back to the login screen.
     */
    private fun onRegistrationSucceeded(body: com.darhub.darhubfarmer.data.network.models.RegistrationResponse?) {
        val access = body?.token
        val refresh = body?.refreshToken
        if (access.isNullOrBlank() || refresh.isNullOrBlank()) {
            Toast.makeText(this, R.string.msg_account_created_sign_in, Toast.LENGTH_LONG).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        val firstName = binding.etFormFirstName.text.toString().trim()
        val lastName = binding.etFormLastName.text.toString().trim()
        sessionManager.createLoginSession(
            id = body.userId ?: 0,
            name = "$firstName $lastName".trim(),
            email = binding.etFormEmail.text.toString().trim(),
            phone = binding.etFormPhone.text.toString().trim(),
            location = "",
            accessToken = access,
            refreshToken = refresh
        )
        MainRepository.currentFarmerFirstName = firstName
        MainRepository.currentFarmerLastName = lastName
        MainRepository.currentFarmerPhone = binding.etFormPhone.text.toString().trim()

        lifecycleScope.launch {
            // Same as after login: load the full profile so the home screen shows the real name and photo
            try {
                val me = com.darhub.darhubfarmer.data.network.RetrofitClient.apiService.getMe()
                me.body()?.user?.let { sessionManager.updateFromMeUser(it) }
            } catch (_: Exception) {
                // the basics saved above are enough to show the home screen
            }
            Toast.makeText(this@SignupActivity, R.string.msg_account_created_welcome, Toast.LENGTH_LONG).show()
            startActivity(Intent(this@SignupActivity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}
