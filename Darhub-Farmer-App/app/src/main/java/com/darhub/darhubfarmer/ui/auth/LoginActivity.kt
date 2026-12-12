package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import com.google.android.material.textfield.TextInputLayout
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.utils.showLoading
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.common.ServerDialogs
import com.darhub.darhubfarmer.databinding.ActivityLoginBinding
import com.darhub.darhubfarmer.ui.home.MainActivity
import com.darhub.darhubfarmer.ui.viewmodels.AuthViewModel
import com.darhub.darhubfarmer.utils.SessionManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/**
 * Handles the user login process for the Darhub Farmer application.
 * Supports dual validation for email/mobile formats and handles routing to registration and recovery flows.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)

        setupClickListeners()
        observeViewModel()

        if (intent.getBooleanExtra(EXTRA_SESSION_EXPIRED, false)) {
            Toast.makeText(this, R.string.msg_session_expired_login, Toast.LENGTH_LONG).show()
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val emailOrMobile = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            // Problems are shown under the field they belong to (and cleared as soon as the farmer types)
            val emailError = when {
                emailOrMobile.isEmpty() -> getString(R.string.error_login_identifier_required)
                !isValidEmailOrPhone(emailOrMobile) -> getString(R.string.error_login_identifier_invalid)
                else -> null
            }
            val passwordError = if (password.isEmpty()) getString(R.string.error_login_password_required) else null
            binding.tilEmail.error = emailError
            binding.tilPassword.error = passwordError
            when {
                emailError != null -> { binding.etEmail.requestFocus(); return@setOnClickListener }
                passwordError != null -> { binding.etPassword.requestFocus(); return@setOnClickListener }
            }

            hideKeyboard()
            setLoginLoading(true)
            viewModel.login(emailOrMobile, password)
        }

        // Clearing the error also removes the space it took under the field, so the form does not jump
        binding.etEmail.doAfterTextChanged { binding.tilEmail.clearError() }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.clearError() }
        // "Done" on the keyboard logs in, like tapping the button
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE && binding.btnLogin.isEnabled) {
                binding.btnLogin.performClick()
                true
            } else false
        }

        binding.tvForgotPassword.setOnClickListener {
            val intent = Intent(this, ForgotPasswordActivity::class.java)
            startActivity(intent)
        }

        binding.tvSignUp.setOnClickListener {
            val intent = Intent(this, SignupActivity::class.java)
            startActivity(intent)
        }

        binding.btnGoogle.setOnClickListener {
            Toast.makeText(this, "Google Login Clicked", Toast.LENGTH_SHORT).show()
        }

        binding.btnApple.setOnClickListener {
            Toast.makeText(this, "Apple Login Clicked", Toast.LENGTH_SHORT).show()
        }

        binding.btnMobileOtp.setOnClickListener {
            Toast.makeText(this, "Mobile OTP Clicked", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        // The request never got an answer (offline / server down): say so, and let the farmer try again
        viewModel.errorState.observe(this) {
            setLoginLoading(false)
            ServerDialogs.showUnreachable(this, onRetry = { binding.btnLogin.performClick() })
        }

        viewModel.loginResponse.observe(this) { response ->
            // The button keeps its spinner while the session is set up and the home screen opens (see below);
            // it only goes back to normal when the login failed.
            if (response.isSuccessful && response.body()?.success == true) {
                val loginData = response.body()
                val user = loginData?.user
                val displayName = user?.username ?: user?.email ?: "Farmer User"

                // Save session with Tokens
                sessionManager.createLoginSession(
                    id = user?.id ?: 0,
                    name = displayName,
                    email = user?.email ?: "",
                    phone = user?.mobileNumber ?: "",
                    location = "",
                    accessToken = loginData?.token,
                    refreshToken = loginData?.refreshToken
                )

                // Immediately fetch full profile via /me to populate name, phone, and avatar
                lifecycleScope.launch {
                    try {
                        val meResponse = com.darhub.darhubfarmer.data.network.RetrofitClient.apiService.getMe()
                        if (meResponse.isSuccessful && meResponse.body()?.user != null) {
                            val meUser = meResponse.body()!!.user!!
                            sessionManager.updateFromMeUser(meUser)
                            MainRepository.currentFarmerFirstName = meUser.profile?.firstName ?: meUser.firstName ?: ""
                            MainRepository.currentFarmerLastName = meUser.profile?.lastName ?: meUser.lastName ?: ""
                            MainRepository.currentFarmerPhone = meUser.mobileNumber ?: ""
                        }
                    } catch (_: Exception) {
                        // Ignore network hiccups on /me during login, fallback to stored basics
                    }

                    Toast.makeText(this@LoginActivity, "Login Successful!", Toast.LENGTH_SHORT).show()

                    val intent = Intent(this@LoginActivity, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
            } else {
                // A failed login is an HTTP error, so the message is in the error body, not in body()
                val errorMsg = response.body()?.error ?: response.body()?.message
                    ?: parseErrorMessage(response.errorBody()?.string())
                    ?: getString(R.string.msg_login_failed_generic)
                setLoginLoading(false)
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** Spinner in the Login button from the tap until the home screen opens (or the login fails). */
    private fun setLoginLoading(loading: Boolean) {
        binding.btnLogin.showLoading(
            loading, getString(R.string.msg_logging_in), getString(R.string.btn_login),
            slowText = getString(R.string.msg_waking_server)
        )
        binding.etEmail.isEnabled = !loading
        binding.etPassword.isEnabled = !loading
    }

    private fun TextInputLayout.clearError() {
        error = null
        isErrorEnabled = false
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.root.windowToken, 0)
    }

    private fun parseErrorMessage(raw: String?): String? = try {
        raw?.let { org.json.JSONObject(it) }?.let { it.optString("error").ifBlank { it.optString("message") } }?.takeIf { it.isNotBlank() }
    } catch (_: Exception) {
        null
    }

    companion object {
        /** Set by whoever sends the farmer back to login because the session ended. */
        const val EXTRA_SESSION_EXPIRED = "session_expired"
    }

    private fun isValidEmailOrPhone(input: String): Boolean {
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(input).matches()
        val isPhone = Patterns.PHONE.matcher(input).matches() && input.length >= 10
        return isEmail || isPhone
    }
}
