package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OtpVerificationActivity : AppCompatActivity() {

    private lateinit var etOtp1: EditText
    private lateinit var etOtp2: EditText
    private lateinit var etOtp3: EditText
    private lateinit var etOtp4: EditText
    private lateinit var btnVerifyOtp: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp_verification)

        initViews()
        setupOtpInputLogic()
        setupListeners()
    }

    private fun initViews() {
        etOtp1 = findViewById(R.id.etOtp1)
        etOtp2 = findViewById(R.id.etOtp2)
        etOtp3 = findViewById(R.id.etOtp3)
        etOtp4 = findViewById(R.id.etOtp4)
        btnVerifyOtp = findViewById(R.id.btnVerifyOtp)
    }

    /**
     * This creates the premium "Auto-Advance" feel.
     * As soon as a user types a number, it jumps to the next box.
     * If they hit backspace, it jumps to the previous box.
     */
    private fun setupOtpInputLogic() {
        val otpInputs = arrayOf(etOtp1, etOtp2, etOtp3, etOtp4)

        for (i in otpInputs.indices) {
            // Handle typing forward
            otpInputs[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s != null && s.length == 1) {
                        // Move to next input box automatically
                        if (i < otpInputs.size - 1) {
                            otpInputs[i + 1].requestFocus()
                        }
                    }
                }
            })

            // Handle hitting backspace (delete)
            otpInputs[i].setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                    if (otpInputs[i].text.isEmpty() && i > 0) {
                        // Move to previous box and clear it
                        otpInputs[i - 1].requestFocus()
                        otpInputs[i - 1].text.clear()
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }
    }

    private fun setupListeners() {
        btnVerifyOtp.setOnClickListener {
            // Stitch the 4 boxes together into one code
            val code = "${etOtp1.text}${etOtp2.text}${etOtp3.text}${etOtp4.text}"

            if (code.length != 4) {
                Toast.makeText(this, "Please enter the complete 4-digit code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Simulate Network Verification
            lifecycleScope.launch {
                btnVerifyOtp.showLoading(true, getString(R.string.msg_verifying), btnVerifyOtp.text)

                delay(1500) // Mock API delay

                Toast.makeText(this@OtpVerificationActivity, "Verification Successful!", Toast.LENGTH_SHORT).show()

                // Launch the Create New Password Screen
                val intent = Intent(this@OtpVerificationActivity, CreateNewPasswordActivity::class.java)
                startActivity(intent)
                finish() // Close the OTP screen so they don't go back to it
                finish()
            }
        }
    }
}