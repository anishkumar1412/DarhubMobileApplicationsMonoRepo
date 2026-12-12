package com.darhub.krishikart.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.darhub.krishikart.MainActivity
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.ActivityLoginBinding
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AuthViewModel
import com.google.gson.JsonParser

/**
 * Handles the user login process for the Darhub Farmer application.
 * Connects to live JWT login API endpoints and stores tokens in SessionManager.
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
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val emailOrMobile = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (emailOrMobile.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter all fields", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // --- DIRECT LOGIN FOR DEMO ---
            if (emailOrMobile == "admin" && password == "123") {
                showLoadingState()
                binding.root.postDelayed({
                    sessionManager.createLoginSession(
                        name = "Darhub Demo Admin",
                        email = "admin@darhub.com",
                        phone = "9876543210",
                        location = "Gujarat",
                        accessToken = "demo_jwt_token_admin"
                    )
                    sessionManager.saveUserId("USR001")
                    MainRepository.currentFarmerFirstName = "Darhub"
                    MainRepository.currentFarmerLastName = "Admin"
                    MainRepository.currentFarmerPhone = "9876543210"

                    Toast.makeText(this, "Demo Login Successful!", Toast.LENGTH_SHORT).show()
                    val intent = Intent(this, MainActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }, 600)
                return@setOnClickListener
            }

            if (!isValidEmailOrPhone(emailOrMobile)) {
                Toast.makeText(this, "Please enter a valid email or mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            viewModel.login(emailOrMobile, password)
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
        viewModel.isLoading.observe(this) { isLoading ->
            if (isLoading) {
                showLoadingState()
            } else {
                hideLoadingState()
            }
        }

        viewModel.loginResponse.observe(this) { response ->
            if (response.isSuccessful && (response.body()?.accessToken != null || response.body()?.token != null)) {
                val loginData = response.body()
                val user = loginData?.user

                val rawName = listOfNotNull(user?.firstName, user?.lastName)
                    .joinToString(" ")
                    .ifBlank { user?.username ?: "Farmer" }
                val parts = rawName.split("_", " ").filter { it.isNotBlank() }
                val nameParts = parts.filter { part -> !part.all { it.isDigit() } }
                val displayName = if (nameParts.isNotEmpty()) nameParts.joinToString(" ") else "Farmer"

                // Save session with JWT Tokens and expiry times
                sessionManager.createLoginSession(
                    name = displayName,
                    email = user?.email ?: "",
                    phone = user?.mobileNumber ?: "",
                    location = "",
                    accessToken = loginData?.accessToken ?: loginData?.token,
                    refreshToken = loginData?.refreshToken,
                    expiryTime = loginData?.expiryTime,
                    refreshExpiryTime = loginData?.refreshExpiryTime
                )

                sessionManager.saveAuthTokens(
                    loginData?.accessToken ?: loginData?.token,
                    loginData?.refreshToken,
                    loginData?.expiryTime,
                    loginData?.refreshExpiryTime
                )
                user?.let { sessionManager.saveUser(it) }

                // Sync repository
                MainRepository.currentFarmerFirstName = user?.firstName ?: ""
                MainRepository.currentFarmerLastName = user?.lastName ?: ""
                MainRepository.currentFarmerPhone = user?.mobileNumber ?: ""

                Toast.makeText(this, loginData?.message ?: "Login Successful!", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, MainActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            } else {
                val errorBodyStr = try { response.errorBody()?.string() } catch (_: Exception) { null }
                val backendError = errorBodyStr?.let {
                    try {
                        val json = JsonParser.parseString(it).asJsonObject
                        json["error"]?.asString ?: json["message"]?.asString
                    } catch (_: Exception) { null }
                }
                val errorMsg = backendError
                    ?: response.body()?.error
                    ?: response.body()?.message
                    ?: "Login Failed. Please check your credentials."
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
        }

        viewModel.errorState.observe(this) { errorMsg ->
            Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
        }
    }

    private fun showLoadingState() {
        binding.btnLogin.isEnabled = false
        binding.btnLogin.text = ""
        binding.progressBarLogin.visibility = View.VISIBLE
        binding.etEmail.isEnabled = false
        binding.etPassword.isEnabled = false
    }

    private fun hideLoadingState() {
        binding.btnLogin.isEnabled = true
        binding.btnLogin.text = getString(R.string.btn_login)
        binding.progressBarLogin.visibility = View.GONE
        binding.etEmail.isEnabled = true
        binding.etPassword.isEnabled = true
    }

    private fun isValidEmailOrPhone(input: String): Boolean {
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(input).matches()
        val isPhone = Patterns.PHONE.matcher(input).matches() && input.length >= 10
        return isEmail || isPhone
    }
}
