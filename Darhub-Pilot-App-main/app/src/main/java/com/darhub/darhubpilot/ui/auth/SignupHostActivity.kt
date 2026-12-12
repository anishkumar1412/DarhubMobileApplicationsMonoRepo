package com.darhub.darhubpilot.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R

/**
 * Host Activity managing the multi-step pilot onboarding flow.
 * Handles dynamic navigation and stepper progress tracking.
 */
class SignupHostActivity : AppCompatActivity() {

    private lateinit var viewModel: SignupViewModel
    private lateinit var tvTitle: TextView
    private lateinit var layoutStepper: LinearLayout
    private lateinit var btnSupport: ImageView

    // Stepper UI Components
    private lateinit var step2Circle: ImageView
    private lateinit var step3Circle: ImageView
    private lateinit var step4Circle: ImageView
    private lateinit var stepLine1: View
    private lateinit var stepLine2: View
    private lateinit var stepLine3: View
    private lateinit var tvStep2Label: TextView
    private lateinit var tvStep3Label: TextView
    private lateinit var tvStep4Label: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // BUG-FREE STATUS BAR FIX: White background with dark icons
        window.statusBarColor = ContextCompat.getColor(this, R.color.white)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        setContentView(R.layout.activity_signup_host)

        viewModel = ViewModelProvider(this)[SignupViewModel::class.java]

        initViews()
        observeNavigationState()

        // Load the initial screen (Step 0: Create Account Form)
        if (savedInstanceState == null) {
            navigateToFragment(CreateAccountFragment(), addToBackStack = false)
        }
    }

    private fun initViews() {
        tvTitle = findViewById(R.id.tvSignupTitle)
        layoutStepper = findViewById(R.id.layoutStepper)
        btnSupport = findViewById(R.id.btnSupportSignup)

        // Initialize Stepper Views
        step2Circle = findViewById(R.id.step2Circle)
        step3Circle = findViewById(R.id.step3Circle)
        step4Circle = findViewById(R.id.step4Circle)
        stepLine1 = findViewById(R.id.stepLine1)
        stepLine2 = findViewById(R.id.stepLine2)
        stepLine3 = findViewById(R.id.stepLine3)
        tvStep2Label = findViewById(R.id.tvStep2Label)
        tvStep3Label = findViewById(R.id.tvStep3Label)
        tvStep4Label = findViewById(R.id.tvStep4Label)

        findViewById<ImageView>(R.id.btnBackSignup).setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun observeNavigationState() {
        viewModel.currentStep.observe(this) { step ->
            when (step) {
                0 -> { // Create Account
                    tvTitle.text = ""
                    btnSupport.visibility = View.GONE
                    layoutStepper.visibility = View.GONE
                }
                1 -> { // Documents
                    tvTitle.text = getString(R.string.title_my_documents)
                    btnSupport.visibility = View.VISIBLE
                    layoutStepper.visibility = View.VISIBLE
                    updateStepperUI(step)
                }
                2 -> { // Bank
                    tvTitle.text = getString(R.string.title_bank_verification)
                    btnSupport.visibility = View.VISIBLE
                    layoutStepper.visibility = View.VISIBLE
                    updateStepperUI(step)
                }
                3 -> { // Emergency Contacts
                    tvTitle.text = getString(R.string.title_emergency_contact)
                    btnSupport.visibility = View.VISIBLE
                    layoutStepper.visibility = View.VISIBLE
                    updateStepperUI(step)
                }
                4 -> { // Success
                    tvTitle.text = getString(R.string.title_verification_submitted)
                    btnSupport.visibility = View.GONE
                    layoutStepper.visibility = View.GONE
                }
            }
        }
    }

    /**
     * Dynamically colors the progress circles and lines based on the active step.
     */
    private fun updateStepperUI(currentStep: Int) {
        val colorActive = ContextCompat.getColor(this, R.color.stepper_active_green)
        val colorInactive = ContextCompat.getColor(this, R.color.stepper_inactive_gray)
        val colorTextPrimary = ContextCompat.getColor(this, R.color.text_primary)
        val colorTextSecondary = ContextCompat.getColor(this, R.color.text_secondary)

        // 1. Reset all future steps to inactive base state
        step2Circle.setBackgroundResource(R.drawable.bg_step_pending)
        step2Circle.setImageDrawable(null)
        step3Circle.setBackgroundResource(R.drawable.bg_step_pending)
        step3Circle.setImageDrawable(null)
        step4Circle.setBackgroundResource(R.drawable.bg_step_pending)
        step4Circle.setImageDrawable(null)

        stepLine1.setBackgroundColor(colorInactive)
        stepLine2.setBackgroundColor(colorInactive)
        stepLine3.setBackgroundColor(colorInactive)

        tvStep2Label.setTextColor(colorTextSecondary)
        tvStep2Label.typeface = android.graphics.Typeface.DEFAULT
        tvStep3Label.setTextColor(colorTextSecondary)
        tvStep3Label.typeface = android.graphics.Typeface.DEFAULT
        tvStep4Label.setTextColor(colorTextSecondary)
        tvStep4Label.typeface = android.graphics.Typeface.DEFAULT

        // 2. Apply progressive active states
        if (currentStep >= 1) { // Documents Upload Active
            step2Circle.setBackgroundResource(R.drawable.bg_step_completed)
            step2Circle.setImageResource(R.drawable.ic_check)
            stepLine1.setBackgroundColor(colorActive)
            tvStep2Label.setTextColor(colorTextPrimary)
            tvStep2Label.typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        if (currentStep >= 2) { // Bank Verification & Emergency Active
            step3Circle.setBackgroundResource(R.drawable.bg_step_completed)
            step3Circle.setImageResource(R.drawable.ic_check)
            stepLine2.setBackgroundColor(colorActive)
            tvStep3Label.setTextColor(colorTextPrimary)
            tvStep3Label.typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        // (Note: Step 4 hides the stepper, so we don't need to paint it)
    }

    /**
     * Standard fragment transaction method.
     */
    fun navigateToFragment(fragment: Fragment, addToBackStack: Boolean = true) {
        val transaction = supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainerSignup, fragment)

        if (addToBackStack) {
            transaction.addToBackStack(null)
        }
        transaction.commit()
    }
}