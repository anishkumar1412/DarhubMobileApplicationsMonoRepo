package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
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

class CreateNewPasswordActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_new_password)

        val tilNewPassword = findViewById<TextInputLayout>(R.id.tilNewPassword)
        val etNewPassword = findViewById<TextInputEditText>(R.id.etNewPassword)
        val tilConfirmPassword = findViewById<TextInputLayout>(R.id.tilConfirmPassword)
        val etConfirmPassword = findViewById<TextInputEditText>(R.id.etConfirmPassword)
        val btnResetPassword = findViewById<AppCompatButton>(R.id.btnResetPassword)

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

                Toast.makeText(this@CreateNewPasswordActivity, getString(R.string.msg_password_reset_success), Toast.LENGTH_LONG).show()

                // Return to Login Screen securely, clearing the backstack so they can't hit "back" to return here
                val intent = Intent(this@CreateNewPasswordActivity, LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                finish()
            }
        }
    }
}