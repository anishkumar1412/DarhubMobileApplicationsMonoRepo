package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.ActivityCreateNewPasswordBinding
import com.darhub.darhubfarmer.ui.auth.PasswordResetSuccessActivity

class CreateNewPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateNewPasswordBinding

    // Tracks rule completion status to gate submission
    private var isLengthValid = false
    private var isUpperValid = false
    private var isNumberValid = false
    private var isSpecialValid = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCreateNewPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupLiveValidation()
        setupClickListeners()
    }

    /**
     * Attaches a TextWatcher to evaluate password complexity rules in real-time as the user types.
     */
    private fun setupLiveValidation() {
        binding.etNewPassword.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val password = s.toString()

                // Evaluate rules
                isLengthValid = password.length >= 8
                // Ensures at least one digit
                isNumberValid = password.any { it.isDigit() }
                // Ensures at least one uppercase letter
                isUpperValid = password.any { it.isUpperCase() }
                // Ensures at least one character that is NOT a letter or digit (special character)
                isSpecialValid = password.any { !it.isLetterOrDigit() }

                // Update UI indicators
                updateRuleUI(binding.tvRule8Chars, isLengthValid)
                updateRuleUI(binding.tvRuleNumber, isNumberValid)
                updateRuleUI(binding.tvRuleUpper, isUpperValid)
                updateRuleUI(binding.tvRuleSpecial, isSpecialValid)
            }
        })
    }

    /**
     * Dynamically swaps the rule indicator icon and updates text color.
     */
    private fun updateRuleUI(tv: TextView, isValid: Boolean) {
        if (isValid) {
            tv.text = tv.text.toString().replace("○", "✓")

            // BEST PRACTICE: Fetch color from colors.xml (e.g., R.color.success_green)
            // If you don't have it defined yet, you can fallback to the hardcoded parsed color like this:
            // val color = ContextCompat.getColor(this, R.color.success_green)
            tv.setTextColor(android.graphics.Color.parseColor("#4CAF50"))

            /* PRO-TIP FOR LATER: To use Compound Drawables instead of text replacement:
               tv.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check_green, 0, 0, 0) */
        } else {
            tv.text = tv.text.toString().replace("✓", "○")
            tv.setTextColor(android.graphics.Color.parseColor("#757575"))

            /* PRO-TIP FOR LATER:
               tv.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_circle_gray, 0, 0, 0) */
        }
    }

    private fun setupClickListeners() {
        // Back Navigation
        binding.btnBackCreatePassword.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        // Final Submission
        binding.btnSubmitResetPassword.setOnClickListener {
            val password = binding.etNewPassword.text.toString()
            val confirmPassword = binding.etConfirmNewPassword.text.toString()

            // 1. Verify all security rules are strictly met
            if (!isLengthValid || !isUpperValid || !isNumberValid || !isSpecialValid) {
                Toast.makeText(this, "Please ensure your password meets all security requirements.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // 2. Verify password match
            if (password != confirmPassword) {
                Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Prevent double clicks
            binding.btnSubmitResetPassword.isEnabled = false

            // TODO: Execute backend API call to commit the new password here

            // Navigate securely to the success screen, clearing the activity stack
            val intent = Intent(this, PasswordResetSuccessActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()

            // Note: If the API call fails, remember to re-enable the button!
            // binding.btnSubmitResetPassword.isEnabled = true
        }

        // Log In Routing (Fallback)
        binding.tvCreateToLogin.setOnClickListener {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}