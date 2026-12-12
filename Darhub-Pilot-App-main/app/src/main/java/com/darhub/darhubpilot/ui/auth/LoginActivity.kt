package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.Auth
import com.darhub.darhubpilot.data.auth.AuthErrorKind
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.utils.showLoading
import com.google.android.material.button.MaterialButton
import com.darhub.darhubpilot.ui.home.MainActivity
import com.darhub.darhubpilot.utils.SessionManager
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

/**
 * Pilot login. Signs in with the backend (e-mail or mobile number + password) through
 * [com.darhub.darhubpilot.data.auth.AuthRepository]; this class only handles input and screen state.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager

    // UI Components
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPassword: TextInputEditText
    private lateinit var btnLogin: MaterialButton
    private lateinit var tilEmail: TextInputLayout
    private lateinit var tilPassword: TextInputLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        sessionManager = SessionManager(this)

        // A real session already exists (the splash screen normally handles this): skip the form
        if (sessionManager.isLoggedIn()) {
            navigateToMainActivity()
            return
        }

        setContentView(R.layout.activity_login)

        initializeViews()
        setupClickListeners()

        if (intent.getBooleanExtra(EXTRA_SESSION_EXPIRED, false)) {
            Toast.makeText(this, R.string.msg_session_expired_login, Toast.LENGTH_LONG).show()
        }
    }

    private fun initializeViews() {
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tilEmail = findViewById(R.id.tilEmail)
        tilPassword = findViewById(R.id.tilPassword)

        // The backend has no notion of a login "role" (pilot and co-pilot are both pilot accounts),
        // so the old role picker would only collect a value that is never used.
        findViewById<View>(R.id.tilRole).visibility = View.GONE
    }

    private fun setupClickListeners() {
        // Navigation: Sign Up Route (Footer)
        findViewById<TextView>(R.id.tvSignupFooter).setOnClickListener {
            startActivity(Intent(this, SignupHostActivity::class.java))
        }

        // Navigation: Sign Up Route (Header Toggle)
        findViewById<TextView>(R.id.tvToggleSignup).setOnClickListener {
            startActivity(Intent(this, SignupHostActivity::class.java))
        }

        // Navigation: Password Recovery
        findViewById<TextView>(R.id.tvForgotPassword).setOnClickListener {
            startActivity(Intent(this, ForgotPasswordActivity::class.java))
        }

        // Action: Authenticate User
        btnLogin.setOnClickListener {
            if (validateInputs()) {
                authenticateUser()
            }
        }
    }

    /** The backend accepts an e-mail address or a 10-digit mobile number as the identifier. */
    private fun validateInputs(): Boolean {
        val identifier = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        tilEmail.error = null
        tilPassword.error = null

        val validIdentifier = Patterns.EMAIL_ADDRESS.matcher(identifier).matches() ||
            Regex("^\\d{10}$").matches(identifier)
        if (!validIdentifier) {
            tilEmail.error = getString(R.string.error_invalid_login_id)
            return false
        }

        if (password.isEmpty()) {
            tilPassword.error = getString(R.string.error_password_required)
            return false
        }

        return true
    }

    private fun authenticateUser() {
        val identifier = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        setLoading(true)

        lifecycleScope.launch {
            when (val result = Auth.repository.login(identifier, password)) {
                is AuthResult.Success -> navigateToMainActivity()
                is AuthResult.Failure -> {
                    setLoading(false)
                    val error = result.error
                    val message = error.toUserMessage(this@LoginActivity)
                    when (error.kind) {
                        AuthErrorKind.InvalidCredentials -> tilPassword.error = message
                        AuthErrorKind.AccountNotFound -> tilEmail.error = message
                        else -> Toast.makeText(this@LoginActivity, message, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun setLoading(loading: Boolean) {
        // Spinner next to the text from the tap until the home screen opens (the button is only restored on failure)
        btnLogin.showLoading(
            loading, getString(R.string.msg_logging_in), getString(R.string.login_btn),
            slowText = getString(R.string.msg_waking_server)
        )
        etEmail.isEnabled = !loading
        etPassword.isEnabled = !loading
    }

    /** Clears the current activity stack and transitions the user to the core application. */
    private fun navigateToMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        /** Set by whoever sends the pilot back to login because the session ended. */
        const val EXTRA_SESSION_EXPIRED = "session_expired"
    }
}
