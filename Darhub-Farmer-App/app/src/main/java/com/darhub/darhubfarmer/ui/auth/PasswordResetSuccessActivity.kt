package com.darhub.darhubfarmer.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.databinding.ActivityPasswordResetSuccessBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class PasswordResetSuccessActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPasswordResetSuccessBinding

    // Flag to prevent double-navigation if the user clicks the button before the timer finishes
    private var hasNavigated = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPasswordResetSuccessBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        enforceSecureBackNavigation()
        startAutoRedirectTimer()
    }

    private fun setupClickListeners() {
        // Primary Action: Return to Login Screen securely
        binding.btnGoToLogin.setOnClickListener {
            navigateToLogin()
        }

        // Secondary Action: Help Support
        binding.btnNeedHelp.setOnClickListener {
            Toast.makeText(this, "Connecting to support...", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Prevents the user from using the hardware back button to return to the
     * password creation screen, maintaining security state. Forces them to the Login screen instead.
     */
    private fun enforceSecureBackNavigation() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                navigateToLogin()
            }
        })
    }

    /**
     * Automatically transitions to the login screen after a short delay.
     */
    private fun startAutoRedirectTimer() {
        // lifecycleScope ensures the coroutine cancels automatically if the Activity is destroyed
        lifecycleScope.launch {
            delay(3500) // 3.5 seconds
            navigateToLogin()
        }
    }

    /**
     * Clears the entire authentication backstack and launches a fresh Login instance.
     */
    private fun navigateToLogin() {
        if (hasNavigated) return
        hasNavigated = true

        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}