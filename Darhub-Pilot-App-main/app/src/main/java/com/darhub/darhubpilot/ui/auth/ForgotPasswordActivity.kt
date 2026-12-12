package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ForgotPasswordActivity : AppCompatActivity() {

    // Containers
    private lateinit var containerStep1: LinearLayout
    private lateinit var containerStep2: LinearLayout

    // Step 1 Views
    private lateinit var tilMobile: TextInputLayout
    private lateinit var etMobile: TextInputEditText
    private lateinit var btnSendOtp: AppCompatButton
    private lateinit var tvBackToLogin: TextView

    // Step 2 Views
    private lateinit var tilNewPassword: TextInputLayout
    private lateinit var etNewPassword: TextInputEditText
    private lateinit var tilConfirmPassword: TextInputLayout
    private lateinit var etConfirmPassword: TextInputEditText
    private lateinit var btnResetPassword: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        initViews()
        setupListeners()
    }

    private fun initViews() {
        containerStep1 = findViewById(R.id.containerStep1)
        containerStep2 = findViewById(R.id.containerStep2)

        tilMobile = findViewById(R.id.tilMobile)
        etMobile = findViewById(R.id.etMobile)
        btnSendOtp = findViewById(R.id.btnSendOtp)
        tvBackToLogin = findViewById(R.id.tvBackToLogin)

        tilNewPassword = findViewById(R.id.tilNewPassword)
        etNewPassword = findViewById(R.id.etNewPassword)
        tilConfirmPassword = findViewById(R.id.tilConfirmPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnResetPassword = findViewById(R.id.btnResetPassword)
    }

    private fun setupListeners() {
        // --- STEP 1: Send OTP ---
        btnSendOtp.setOnClickListener {
            val mobile = etMobile.text.toString().trim()
            tilMobile.error = null

            if (mobile.length != 10) {
                tilMobile.error = getString(R.string.error_invalid_mobile)
                return@setOnClickListener
            }

            // Simulate Network Request
            lifecycleScope.launch {
                btnSendOtp.showLoading(true, getString(R.string.msg_sending_otp), getString(R.string.btn_send_otp))

                delay(1500) // Mock API delay

                Toast.makeText(this@ForgotPasswordActivity, getString(R.string.msg_otp_sent), Toast.LENGTH_SHORT).show()


                val intent = Intent(this@ForgotPasswordActivity, OtpVerificationActivity::class.java)
                startActivity(intent)
                btnSendOtp.showLoading(false, getString(R.string.msg_sending_otp), getString(R.string.btn_send_otp))
            }
        }

        // --- STEP 2: Reset Password ---
        btnResetPassword.setOnClickListener {
            val newPass = etNewPassword.text.toString().trim()
            val confirmPass = etConfirmPassword.text.toString().trim()

            tilNewPassword.error = null
            tilConfirmPassword.error = null

            if (newPass.isEmpty() || newPass.length < 6) {
                tilNewPassword.error = getString(R.string.error_password_required)
                return@setOnClickListener
            }

            if (newPass != confirmPass) {
                tilConfirmPassword.error = getString(R.string.error_passwords_do_not_match)
                return@setOnClickListener
            }

            // Simulate Network Request
            lifecycleScope.launch {
                btnResetPassword.showLoading(true, getString(R.string.msg_resetting_password), btnResetPassword.text)

                delay(1500) // Mock API delay

                Toast.makeText(this@ForgotPasswordActivity, getString(R.string.msg_password_reset_success), Toast.LENGTH_LONG).show()

                // Return to Login Screen securely
                val intent = Intent(this@ForgotPasswordActivity, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }

        // Navigation
        tvBackToLogin.setOnClickListener {
            finish() // Closes this activity and returns to Login
        }
    }

    private fun switchToStep2() {
        // Hide Step 1 completely
        containerStep1.visibility = View.GONE

        // Show Step 2
        containerStep2.visibility = View.VISIBLE

        // Optional: Reset button text in case they go back (though we don't have a back button for step 2 right now)
        btnSendOtp.text = getString(R.string.btn_send_otp)
        btnSendOtp.isEnabled = true
    }
}