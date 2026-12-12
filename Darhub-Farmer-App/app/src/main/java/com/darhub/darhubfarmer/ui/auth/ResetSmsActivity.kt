package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.InputFilter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.darhub.darhubfarmer.databinding.ActivityResetSmsBinding
import com.darhub.darhubfarmer.ui.viewmodels.AuthViewModel

class ResetSmsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityResetSmsBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityResetSmsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etMobileNumber.filters = arrayOf(InputFilter.LengthFilter(10))

        val prefilledPhone = intent.getStringExtra("PREFILLED_PHONE")
        if (!prefilledPhone.isNullOrEmpty()) {
            binding.etMobileNumber.setText(prefilledPhone)
        }

        setupClickListeners()
        observeViewModel()
    }

    private fun setupClickListeners() {
        binding.btnBackResetSms.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnSendCode.setOnClickListener {
            val mobileNumber = binding.etMobileNumber.text.toString().trim()

            if (mobileNumber.isEmpty() || mobileNumber.length < 10) {
                Toast.makeText(this, "Please enter a valid 10-digit mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.btnSendCode.isEnabled = false
            // Send OTP via API
            viewModel.sendOtp("", mobileNumber)
        }

        binding.btnResetViaEmailInstead.setOnClickListener {
            finish()
        }

        binding.tvSmsToLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }

    private fun observeViewModel() {
        viewModel.otpSendResponse.observe(this) { response ->
            binding.btnSendCode.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                Toast.makeText(this, "Verification code sent via SMS!", Toast.LENGTH_SHORT).show()
                
                val mobileNumber = binding.etMobileNumber.text.toString().trim()
                val fullNumber = "+91 $mobileNumber"
                
                val intent = Intent(this, VerifyOtpActivity::class.java)
                intent.putExtra("MOBILE_NUMBER", fullNumber)
                startActivity(intent)
            } else {
                val errorMsg = response.body()?.error ?: "Failed to send code. Please try again."
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
