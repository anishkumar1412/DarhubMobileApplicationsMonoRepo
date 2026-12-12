package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.ActivityVerifyOtpBinding
import com.darhub.darhubfarmer.ui.viewmodels.AuthViewModel
import java.util.Locale

class VerifyOtpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVerifyOtpBinding
    private var countDownTimer: CountDownTimer? = null
    private val viewModel: AuthViewModel by viewModels()
    private var targetMobile: String = ""

    companion object {
        private const val TIMER_DURATION_MS = 30000L
        private const val TIMER_INTERVAL_MS = 1000L
        private const val OTP_LENGTH = 6
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVerifyOtpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        initializeUI()
        setupOtpInputLogic()
        setupClickListeners()
        startResendTimer()
        observeViewModel()
    }

    /**
     * Initializes dynamic UI elements, such as the target mobile number.
     */
    private fun initializeUI() {
        val rawMobile = intent.getStringExtra("MOBILE_NUMBER") ?: getString(R.string.unknown_number)
        // Clean mobile number (remove prefix/spaces for API call if needed)
        targetMobile = rawMobile.replace("+91 ", "").trim()
        binding.tvCodeSentTo.text = getString(R.string.code_sent_to, rawMobile)
    }

    private fun setupClickListeners() {
        binding.btnBackOtp.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.btnChangeMobileNumber.setOnClickListener {
            finish()
        }

        binding.tvResendCode.setOnClickListener {
            if (!binding.tvResendCode.isEnabled) return@setOnClickListener

            // Call API to resend OTP
            viewModel.sendOtp("", targetMobile)
            binding.tvResendCode.isEnabled = false
        }

        binding.btnVerifyContinue.setOnClickListener {
            verifyOtp()
        }
    }

    private fun observeViewModel() {
        viewModel.otpSendResponse.observe(this) { response ->
            if (response.isSuccessful && response.body()?.success == true) {
                Toast.makeText(this, "New OTP Sent!", Toast.LENGTH_SHORT).show()
                startResendTimer()
                
                // Show Dev OTP if available
                response.body()?.devOtps?.mobileOtp?.let {
                    Toast.makeText(this, "Dev Hint (Mobile OTP): $it", Toast.LENGTH_LONG).show()
                }
            } else {
                binding.tvResendCode.isEnabled = true
                Toast.makeText(this, "Failed to send OTP", Toast.LENGTH_SHORT).show()
            }
        }

        viewModel.otpVerifyResponse.observe(this) { response ->
            binding.btnVerifyContinue.isEnabled = true
            if (response.isSuccessful && response.body()?.success == true) {
                Toast.makeText(this, "Verification Successful!", Toast.LENGTH_SHORT).show()
                navigateToPasswordCreation()
            } else {
                val errorMsg = response.body()?.error ?: "Invalid OTP. Please try again."
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                clearOtpBoxes()
            }
        }
    }

    /**
     * Aggregates input from the OTP fields and validates against the expected code.
     * Handles navigation on success or UI reset on failure.
     */
    private fun verifyOtp() {
        val enteredOtp = buildString {
            append(binding.etOtp1.text)
            append(binding.etOtp2.text)
            append(binding.etOtp3.text)
            append(binding.etOtp4.text)
            append(binding.etOtp5.text)
            append(binding.etOtp6.text)
        }

        if (enteredOtp.length < OTP_LENGTH) {
            Toast.makeText(this, "Please enter all 6 digits", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnVerifyContinue.isEnabled = false
        
        // Pass empty strings for email parts as this is a mobile-only reset flow
        viewModel.verifyOtp("", targetMobile, "", enteredOtp)
    }

    /**
     * Clears the Activity stack and routes the user to the password creation screen.
     */
    private fun navigateToPasswordCreation() {
        val intent = Intent(this, CreateNewPasswordActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    /**
     * Resets OTP input fields and returns focus to the initial box.
     */
    private fun clearOtpBoxes() {
        val editTexts = arrayOf(
            binding.etOtp1, binding.etOtp2, binding.etOtp3,
            binding.etOtp4, binding.etOtp5, binding.etOtp6
        )

        editTexts.forEach { it.text.clear() }
        binding.etOtp1.requestFocus()
    }

    /**
     * Initializes and manages the state of the 30-second resend countdown timer.
     */
    private fun startResendTimer() {
        binding.tvResendCode.apply {
            isEnabled = false
            setTextColor(ContextCompat.getColor(this@VerifyOtpActivity, R.color.colorTextSecondary))
        }

        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(TIMER_DURATION_MS, TIMER_INTERVAL_MS) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                val timeString = String.Companion.format(Locale.getDefault(), "00:%02d", seconds)
                binding.tvResendCode.text = getString(R.string.resend_code_timer, timeString)
            }

            override fun onFinish() {
                binding.tvResendCode.apply {
                    text = getString(R.string.resend_code)
                    isEnabled = true
                    setTextColor(ContextCompat.getColor(this@VerifyOtpActivity, R.color.colorPrimary))
                }
            }
        }.start()
    }

    /**
     * Configures auto-advance and backspace navigation logic across the OTP input fields.
     */
    private fun setupOtpInputLogic() {
        val editTexts = arrayOf(
            binding.etOtp1, binding.etOtp2, binding.etOtp3,
            binding.etOtp4, binding.etOtp5, binding.etOtp6
        )

        for (i in editTexts.indices) {
            editTexts[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1) {
                        if (i < editTexts.size - 1) {
                            editTexts[i + 1].requestFocus()
                        } else {
                            // Don't auto-verify, let the user click the button or verify if we want
                            // verifyOtp() 
                        }
                    }
                }
            })

            editTexts[i].setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_DEL && event.action == KeyEvent.ACTION_DOWN) {
                    if (editTexts[i].text.isEmpty() && i > 0) {
                        editTexts[i - 1].apply {
                            requestFocus()
                            text.clear()
                        }
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}
