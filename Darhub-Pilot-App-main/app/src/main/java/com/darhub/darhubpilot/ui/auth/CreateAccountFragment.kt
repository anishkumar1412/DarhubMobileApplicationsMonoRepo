package com.darhub.darhubpilot.ui.auth

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.util.Patterns
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.BuildConfig
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.darhub.darhubpilot.data.auth.DEFAULT_RESEND_SECONDS
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CreateAccountFragment : Fragment() {

    private lateinit var viewModel: SignupViewModel

    private lateinit var etFullName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etEmail: EditText
    private lateinit var etDob: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var cbTerms: CheckBox
    private lateinit var btnCreate: MaterialButton
    private var createLabel: CharSequence = ""
    private var otpDialog: androidx.appcompat.app.AlertDialog? = null

    // Rules feedback views
    private lateinit var tvRule8Chars: TextView
    private lateinit var tvRuleNumber: TextView
    private lateinit var tvRuleUpper: TextView
    private lateinit var tvRuleSpecial: TextView

    // Tracks visibility state of the password fields
    private var isPasswordVisible = false
    private var isConfirmPasswordVisible = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_create_account, container, false)

        viewModel = ViewModelProvider(requireActivity())[SignupViewModel::class.java]
        viewModel.setStep(0) // Notify Host that we are on initial account screen

        initViews(view)
        setupPhoneMaxLength()          // Hard-enforce 10-digit limit in code
        setupDatePicker()
        setupExperienceDropdown(view)
        setupPasswordValidationListeners()
        setupPasswordToggles(view)     // Eye-toggle for both password fields
        setupClickActions(view)
        observeOtp()

        return view
    }

    private fun initViews(v: View) {
        etFullName        = v.findViewById(R.id.etFormFullName)
        etPhone           = v.findViewById(R.id.etFormPhone)
        etEmail           = v.findViewById(R.id.etFormEmail)
        etDob             = v.findViewById(R.id.etFormDob)
        etPassword        = v.findViewById(R.id.etFormPassword)
        etConfirmPassword = v.findViewById(R.id.etFormConfirmPassword)
        cbTerms           = v.findViewById(R.id.cbFormTerms)
        btnCreate         = v.findViewById(R.id.btnFormCreateAccount)
        createLabel       = btnCreate.text
        tvRule8Chars      = v.findViewById(R.id.tvRule8Chars)
        tvRuleNumber      = v.findViewById(R.id.tvRuleNumber)
        tvRuleUpper       = v.findViewById(R.id.tvRuleUpper)
        tvRuleSpecial     = v.findViewById(R.id.tvRuleSpecial)
    }

    /**
     * Programmatically enforces a hard 10-digit cap on the phone field.
     * This complements the android:maxLength="10" XML attribute and
     * prevents edge-cases (e.g. paste) from bypassing the limit.
     */
    private fun setupPhoneMaxLength() {
        etPhone.filters = arrayOf(InputFilter.LengthFilter(10))
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()
        val format = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH)

        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, day ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, day)
            etDob.setText(format.format(calendar.time))
        }

        etDob.setOnClickListener {
            DatePickerDialog(
                requireContext(), dateSetListener,
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupExperienceDropdown(v: View) {
        val items = arrayOf("Beginner (< 1 Year)", "1-3 Years", "3-5 Years", "Expert (5+ Years)")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, items)
        v.findViewById<AutoCompleteTextView>(R.id.spinFormExperience).setAdapter(adapter)
    }

    /**
     * Wires up the eye-icon toggles on both Password & Confirm Password fields.
     * Tapping toggles between masked dots and visible text, preserving cursor position.
     * Mirrors the exact same pattern used in BankVerificationFragment for account number fields.
     */
    private fun setupPasswordToggles(v: View) {
        // 1. Password toggle
        val btnTogglePassword = v.findViewById<ImageView>(R.id.btnTogglePasswordVisibility)

        btnTogglePassword.setOnClickListener {
            isPasswordVisible = !isPasswordVisible
            val cursorPos = etPassword.selectionEnd

            if (isPasswordVisible) {
                etPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                btnTogglePassword.setImageResource(R.drawable.ic_visibility)
            } else {
                etPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                btnTogglePassword.setImageResource(R.drawable.ic_visibility_off)
            }
            // Restore cursor so it doesn't jump to the start
            etPassword.setSelection(cursorPos.coerceAtMost(etPassword.text?.length ?: 0))
        }

        // 2. Confirm Password toggle
        val btnToggleConfirmPassword = v.findViewById<ImageView>(R.id.btnToggleConfirmPasswordVisibility)

        btnToggleConfirmPassword.setOnClickListener {
            isConfirmPasswordVisible = !isConfirmPasswordVisible
            val cursorPos = etConfirmPassword.selectionEnd

            if (isConfirmPasswordVisible) {
                etConfirmPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                btnToggleConfirmPassword.setImageResource(R.drawable.ic_visibility)
            } else {
                etConfirmPassword.inputType =
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                btnToggleConfirmPassword.setImageResource(R.drawable.ic_visibility_off)
            }
            etConfirmPassword.setSelection(cursorPos.coerceAtMost(etConfirmPassword.text?.length ?: 0))
        }
    }

    private fun setupPasswordValidationListeners() {
        etPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val p = s.toString()
                updateRuleUI(tvRule8Chars, p.length >= 8)
                updateRuleUI(tvRuleNumber, p.any { it.isDigit() })
                updateRuleUI(tvRuleUpper, p.any { it.isUpperCase() })
                updateRuleUI(tvRuleSpecial, p.any { !it.isLetterOrDigit() })
            }
        })
    }

    private fun updateRuleUI(tv: TextView, isValid: Boolean) {
        if (isValid) {
            tv.text = tv.text.toString().replace("○", "✓")
            tv.setTextColor(Color.parseColor("#4CAF50"))
        } else {
            tv.text = tv.text.toString().replace("✓", "○")
            tv.setTextColor(Color.parseColor("#757575"))
        }
    }

    private fun setupClickActions(v: View) {
        v.findViewById<MaterialButton>(R.id.btnFormCreateAccount).setOnClickListener {
            val name            = etFullName.text.toString().trim()
            val email           = etEmail.text.toString().trim()
            val phone           = etPhone.text.toString().trim()
            val password        = etPassword.text.toString()
            val confirmPassword = etConfirmPassword.text.toString()

            // 1. Check for empty fields
            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() ||
                password.isEmpty() || confirmPassword.isEmpty()
            ) {
                Toast.makeText(context, "Please complete all fields.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Strictly enforce all password rules
            val hasMinLen  = password.length >= 8
            val hasDigit   = password.any { it.isDigit() }
            val hasUpper   = password.any { it.isUpperCase() }
            val hasSpecial = password.any { !it.isLetterOrDigit() }

            if (!hasMinLen || !hasDigit || !hasUpper || !hasSpecial) {
                Toast.makeText(
                    context,
                    "Please ensure your password meets all security requirements.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }

            // 3. Check if passwords match
            if (password != confirmPassword) {
                Toast.makeText(context, "Passwords do not match.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 4. Check Terms & Conditions
            if (!cbTerms.isChecked) {
                Toast.makeText(
                    context,
                    "You must agree to the privacy policy.",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            // The backend needs a first AND last name, a .com e-mail and a 10-digit mobile number
            if (name.split(Regex("\\s+")).size < 2) {
                etFullName.error = getString(R.string.error_full_name_two_parts)
                return@setOnClickListener
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                etEmail.error = getString(R.string.error_invalid_email)
                return@setOnClickListener
            }
            if (!Regex("^\\d{10}$").matches(phone)) {
                etPhone.error = getString(R.string.error_phone_ten_digits)
                return@setOnClickListener
            }

            // Save values to shared ViewModel cache
            viewModel.fullName = name
            viewModel.email    = email
            viewModel.phone    = phone
            viewModel.dob      = etDob.text.toString().trim().ifEmpty { null }
            viewModel.setPassword(password)

            // The e-mail must be verified before the account details are collected further
            if (viewModel.isEmailVerified()) goToDocuments() else viewModel.requestOtp()
        }
    }

    private fun goToDocuments() {
        viewModel.setStep(1)
        (activity as? SignupHostActivity)?.navigateToFragment(DocumentsUploadFragment())
    }

    // ---------- E-mail OTP ----------
    //
    // The code dialog works like any production sign-up: after a code is sent the Resend button is disabled and
    // counts down (the length comes from the server, OTP_RESEND_COOLDOWN_SECONDS); at zero it becomes "Resend code".
    // Asking too early, or too often, keeps the dialog open and shows how long to wait, never a dead end.

    private var resendTimer: CountDownTimer? = null

    /** Server reasons that mean "not yet / not for a while": the dialog shows a countdown for them. */
    private val waitCodes = setOf("OTP_COOLDOWN", "OTP_IP_LIMIT", "OTP_TARGET_LIMIT", "OTP_BLOCKED")

    private fun observeOtp() {
        viewModel.otp.observe(viewLifecycleOwner) { event ->
            when (val state = event.consume() ?: return@observe) {
                OtpUi.Sending -> {
                    if (otpDialog?.isShowing == true) {
                        resendTimer?.cancel()
                        otpDialog?.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL)?.apply {
                            isEnabled = false
                            setText(R.string.msg_sending_code)
                        }
                    } else {
                        setCreateLoading(true)
                    }
                }
                is OtpUi.CodeSent -> {
                    setCreateLoading(false)
                    if (otpDialog?.isShowing == true) refreshOtpDialog(state.devHint, state.resendAfterSeconds)
                    else showOtpDialog(state.devHint, state.resendAfterSeconds)
                }
                OtpUi.Verifying -> otpDialog?.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)?.isEnabled = false
                OtpUi.Verified -> {
                    otpDialog?.dismiss()
                    Toast.makeText(context, R.string.msg_email_verified, Toast.LENGTH_SHORT).show()
                    goToDocuments()
                }
                is OtpUi.Failed -> {
                    setCreateLoading(false)
                    val error = state.error
                    val message = error.toUserMessage(requireContext())
                    val dialog = otpDialog
                    if (dialog != null && dialog.isShowing) {
                        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
                        dialog.findViewById<TextInputLayout>(R.id.tilOtp)?.error = message
                        when {
                            error.code in waitCodes ->
                                startResendCountdown(error.retryAfterSeconds ?: DEFAULT_RESEND_SECONDS, tryAgain = error.code != "OTP_COOLDOWN")
                            // a wrong / expired code, or a failed resend: Resend must be usable again
                            else -> enableResend()
                        }
                    } else if (error.code == "OTP_COOLDOWN") {
                        // A code was sent a moment ago and is still valid: open the dialog for it, with the wait shown
                        showOtpDialog(null, error.retryAfterSeconds ?: DEFAULT_RESEND_SECONDS, notice = message)
                    } else {
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show() // e.g. "An account already exists with this email"
                    }
                }
            }
        }
    }

    private fun setCreateLoading(loading: Boolean) {
        btnCreate.showLoading(loading, getString(R.string.msg_sending_code), createLabel)
    }

    private fun mmss(totalSeconds: Long) = String.format(Locale.ENGLISH, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)

    /** Disables the dialog's Resend button and counts down; at zero it turns into the active "Resend code". */
    private fun startResendCountdown(seconds: Int, tryAgain: Boolean = false) {
        resendTimer?.cancel()
        val button = otpDialog?.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL) ?: return
        val label = { remaining: Long -> getString(if (tryAgain) R.string.otp_try_again_in else R.string.otp_resend_in, mmss(remaining)) }
        button.isEnabled = false
        button.text = label(seconds.toLong())
        resendTimer = object : CountDownTimer(seconds * 1000L, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                otpDialog?.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL)?.text = label((millisUntilFinished + 999) / 1000)
            }

            override fun onFinish() = enableResend()
        }.start()
    }

    private fun enableResend() {
        resendTimer?.cancel()
        otpDialog?.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL)?.apply {
            isEnabled = true
            setText(R.string.btn_resend_code)
        }
    }

    /** A new code was sent while the dialog is open: reset the field, show the new debug hint, restart the countdown. */
    private fun refreshOtpDialog(devHint: String?, resendAfterSeconds: Int) {
        val dialog = otpDialog ?: return
        dialog.findViewById<TextInputLayout>(R.id.tilOtp)?.error = null
        dialog.findViewById<TextInputEditText>(R.id.etOtp)?.text?.clear()
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)?.isEnabled = true
        showDevHint(dialog.findViewById(R.id.tvOtpDevHint), devHint)
        Toast.makeText(context, R.string.msg_new_code_sent, Toast.LENGTH_SHORT).show()
        startResendCountdown(resendAfterSeconds)
    }

    private fun showDevHint(view: TextView?, devHint: String?) {
        // Only non-production backends return the code; show it in debug builds as a testing aid
        if (view == null) return
        if (BuildConfig.DEBUG && !devHint.isNullOrBlank()) {
            view.text = getString(R.string.msg_otp_dev_hint, devHint)
            view.visibility = View.VISIBLE
        } else {
            view.visibility = View.GONE
        }
    }

    private fun showOtpDialog(devHint: String?, resendAfterSeconds: Int, notice: String? = null) {
        otpDialog?.dismiss()

        val content = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_email_otp, null)
        content.findViewById<TextView>(R.id.tvOtpMessage).text = getString(R.string.msg_otp_sent_to, viewModel.email)
        showDevHint(content.findViewById(R.id.tvOtpDevHint), devHint)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.title_verify_email)
            .setView(content)
            .setCancelable(false)
            .setPositiveButton(R.string.btn_verify, null)       // click handlers set below so the dialog stays open on errors
            .setNeutralButton(R.string.btn_resend_code, null)
            .setNegativeButton(R.string.btn_cancel) { d, _ -> d.dismiss() }
            .create()

        dialog.setOnShowListener {
            val til = content.findViewById<TextInputLayout>(R.id.tilOtp)
            val et = content.findViewById<TextInputEditText>(R.id.etOtp)
            if (notice != null) til.error = notice

            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                til.error = null
                val code = et.text.toString().trim()
                if (code.length != 6) {
                    til.error = getString(R.string.error_otp_length)
                } else {
                    viewModel.verifyOtp(code)
                }
            }
            // Resend keeps the dialog open: the countdown restarts when the new code is on its way
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                til.error = null
                et.text?.clear()
                viewModel.requestOtp()
            }
            startResendCountdown(resendAfterSeconds)
        }
        dialog.setOnDismissListener { resendTimer?.cancel() }

        otpDialog = dialog
        dialog.show()
    }

    override fun onDestroyView() {
        resendTimer?.cancel()
        otpDialog?.dismiss()
        otpDialog = null
        super.onDestroyView()
    }
}