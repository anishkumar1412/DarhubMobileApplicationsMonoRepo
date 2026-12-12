package com.darhub.darhubpilot.ui.auth

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.data.auth.AuthError
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.auth.BankDetailsInput
import com.darhub.darhubpilot.data.auth.DocumentType
import com.darhub.darhubpilot.data.auth.PilotRegistrationForm
import kotlinx.coroutines.launch

/** A one-shot value for LiveData: delivered to the first reader only, so it is not replayed on rotation/re-observe. */
class OneShot<out T>(private val value: T) {
    private var consumed = false
    fun consume(): T? = if (consumed) null else { consumed = true; value }
}

sealed class OtpUi {
    object Sending : OtpUi()
    data class CodeSent(val devHint: String?, val resendAfterSeconds: Int) : OtpUi()
    object Verifying : OtpUi()
    object Verified : OtpUi()
    data class Failed(val error: AuthError) : OtpUi()
}

sealed class SubmitUi {
    object Submitting : SubmitUi()
    object Done : SubmitUi()
    data class Failed(val error: AuthError) : SubmitUi()
}

/**
 * Holds everything the five signup steps collect, and talks to the backend through [Auth.repository].
 * The password lives in memory only for the duration of the signup and is wiped after submission.
 */
class SignupViewModel : ViewModel() {

    // Tracks which step the user is currently on (0 to 4)
    private val _currentStep = MutableLiveData<Int>(0)
    val currentStep: LiveData<Int> = _currentStep

    fun setStep(step: Int) {
        _currentStep.value = step
    }

    // --- Step 0: account ---
    var fullName: String = ""
    var email: String = ""
    var phone: String = ""
    var dob: String? = null          // dd/MM/yyyy
    private var password: String = ""

    /** The e-mail address that passed OTP verification; changing the e-mail requires verifying again. */
    var verifiedEmail: String? = null
        private set

    fun isEmailVerified(): Boolean = verifiedEmail != null && verifiedEmail.equals(email, ignoreCase = true)

    fun setPassword(value: String) { password = value }

    // --- Step 1: documents (content-URI strings) ---
    val documents = mutableMapOf<DocumentType, String>()

    // --- Step 2: bank ---
    var bank: BankDetailsInput? = null
    var upiIds: List<String> = emptyList()

    // Step 3 (emergency contacts) is collected by the UI but the backend registration has no field for it.

    // --- Step 0 -> OTP ---
    private val _otp = MutableLiveData<OneShot<OtpUi>>()
    val otp: LiveData<OneShot<OtpUi>> = _otp

    fun requestOtp() {
        val target = email
        _otp.value = OneShot(OtpUi.Sending)
        viewModelScope.launch {
            _otp.value = OneShot(
                when (val r = Auth.repository.sendRegistrationOtp(target)) {
                    is AuthResult.Success -> OtpUi.CodeSent(r.value.devHint, r.value.resendAfterSeconds)
                    is AuthResult.Failure -> OtpUi.Failed(r.error)
                }
            )
        }
    }

    fun verifyOtp(code: String) {
        val target = email
        _otp.value = OneShot(OtpUi.Verifying)
        viewModelScope.launch {
            _otp.value = OneShot(
                when (val r = Auth.repository.verifyRegistrationOtp(target, code)) {
                    is AuthResult.Success -> { verifiedEmail = target; OtpUi.Verified }
                    is AuthResult.Failure -> OtpUi.Failed(r.error)
                }
            )
        }
    }

    // --- Step 3 -> register, then sign in ---
    private val _submit = MutableLiveData<OneShot<SubmitUi>>()
    val submit: LiveData<OneShot<SubmitUi>> = _submit

    fun submitRegistration() {
        val parts = fullName.trim().split(Regex("\\s+"), limit = 2)
        val form = PilotRegistrationForm(
            firstName = parts[0],
            lastName = parts.getOrElse(1) { "" },
            email = email.trim(),
            mobile = phone.trim(),
            password = password,
            dob = dob,
            upiId = upiIds.firstOrNull(),   // the backend stores a single UPI id
            bank = bank,
            documents = documents.toMap()
        )

        _submit.value = OneShot(SubmitUi.Submitting)
        viewModelScope.launch {
            _submit.value = OneShot(
                when (val r = Auth.repository.registerAndLogin(form)) {
                    is AuthResult.Success -> { password = ""; SubmitUi.Done }
                    is AuthResult.Failure -> SubmitUi.Failed(r.error)
                }
            )
        }
    }

    override fun onCleared() {
        password = ""
    }
}
