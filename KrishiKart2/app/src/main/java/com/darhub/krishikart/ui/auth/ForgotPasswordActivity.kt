package com.darhub.krishikart.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.viewModels
import com.darhub.krishikart.databinding.ActivityForgotPasswordBinding
import com.darhub.krishikart.ui.viewmodel.AuthViewModel

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize ViewBinding
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        observeViewModel()
    }

    private fun setupClickListeners() {
        // Back Navigation Arrow
        binding.btnBackForgotPassword.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Send Reset Link Button (Solid Green)
        binding.btnSendResetLink.setOnClickListener {
            val input = binding.etResetEmail.text.toString().trim()

            if (input.isEmpty()) {
                Toast.makeText(this, "Please enter your email or mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!isValidEmailOrPhone(input)) {
                Toast.makeText(this, "Please enter a valid email or mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Prevent double clicks
            binding.btnSendResetLink.isEnabled = false

            // Using sendOtp as a generic "send code" method for simplicity in this demo
            if (Patterns.EMAIL_ADDRESS.matcher(input).matches()) {
                viewModel.sendOtp(input, "")
            } else {
                viewModel.sendOtp("", input)
            }
        }

        // Reset via SMS Button (Outlined Green)
        binding.btnResetViaSms.setOnClickListener {
            val intent = Intent(this, ResetSmsActivity::class.java)

            // UX TRICK: If they already typed something, pass it to the next screen!
            val currentInput = binding.etResetEmail.text.toString().trim()
            if (currentInput.isNotEmpty()) {
                intent.putExtra("PREFILLED_PHONE", currentInput)
            }

            startActivity(intent)
        }

        // Bottom "Log In" redirect text
        binding.tvResetToLogin.setOnClickListener {
            // Just close this activity to return to the existing LoginActivity
            finish()
        }
    }

    private fun observeViewModel() {
        viewModel.otpSendResponse.observe(this) { response ->
            binding.btnSendResetLink.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                Toast.makeText(this, "Reset code sent successfully!", Toast.LENGTH_SHORT).show()

                // If it was phone, go to VerifyOtpActivity
                val input = binding.etResetEmail.text.toString().trim()
                if (!Patterns.EMAIL_ADDRESS.matcher(input).matches()) {
                    val intent = Intent(this, VerifyOtpActivity::class.java)
                    intent.putExtra("MOBILE_NUMBER", "+91 $input")
                    startActivity(intent)
                }
            } else {
                val errorMsg = response.body()?.error ?: "Failed to send reset code"
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
        }
    }

    // --- HELPER FUNCTION ---
    private fun isValidEmailOrPhone(input: String): Boolean {
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(input).matches()
        val isPhone = Patterns.PHONE.matcher(input).matches() && input.length >= 10
        return isEmail || isPhone
    }
}