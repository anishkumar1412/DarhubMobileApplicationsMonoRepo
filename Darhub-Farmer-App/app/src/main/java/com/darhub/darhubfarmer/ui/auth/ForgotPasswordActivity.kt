package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.darhub.darhubfarmer.databinding.ActivityForgotPasswordBinding
import com.darhub.darhubfarmer.ui.auth.ResetSmsActivity

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize ViewBinding
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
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

            // TODO: Handle link sending logic via your authentication repository
            Toast.makeText(this, "Reset link sent successfully!", Toast.LENGTH_SHORT).show()

            // Re-enable after network call completes
            // binding.btnSendResetLink.isEnabled = true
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

    // --- HELPER FUNCTION ---
    private fun isValidEmailOrPhone(input: String): Boolean {
        val isEmail = Patterns.EMAIL_ADDRESS.matcher(input).matches()
        val isPhone = Patterns.PHONE.matcher(input).matches() && input.length >= 10
        return isEmail || isPhone
    }
}