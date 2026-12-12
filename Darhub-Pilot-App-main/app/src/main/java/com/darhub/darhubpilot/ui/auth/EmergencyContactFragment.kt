package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.auth.AuthErrorKind
import com.google.android.material.button.MaterialButton

/**
 * Manages the collection of primary and optional secondary emergency contact data.
 * Validates strict 10-digit mobile number requirements.
 */
class EmergencyContactFragment : Fragment() {

    private lateinit var viewModel: SignupViewModel
    private lateinit var btnSubmit: MaterialButton
    private var submitLabel: CharSequence = ""

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_emergency_contact, container, false)
        viewModel = ViewModelProvider(requireActivity())[SignupViewModel::class.java]

        viewModel.setStep(3)

        setupDropdown(view)
        setupInteractions(view)
        observeSubmission()

        return view
    }

    /**
     * The final step: creates the account on the backend, signs the pilot in, then shows the success screen.
     * (Emergency contacts are collected by this form, but the backend registration has no field for them.)
     */
    private fun observeSubmission() {
        viewModel.submit.observe(viewLifecycleOwner) { event ->
            when (val state = event.consume() ?: return@observe) {
                SubmitUi.Submitting -> {
                    btnSubmit.isEnabled = false
                    btnSubmit.text = getString(R.string.msg_submitting_registration)
                }
                SubmitUi.Done -> {
                    viewModel.setStep(4)
                    (activity as? SignupHostActivity)?.navigateToFragment(VerificationSubmittedFragment())
                }
                is SubmitUi.Failed -> {
                    btnSubmit.isEnabled = true
                    btnSubmit.text = submitLabel
                    Toast.makeText(context, state.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()

                    // The account exists but the automatic sign-in failed: the pilot just needs to log in
                    if (state.error.kind == AuthErrorKind.PostRegistrationLogin) {
                        startActivity(
                            Intent(requireActivity(), LoginActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                    }
                }
            }
        }
    }

    private fun setupDropdown(view: View) {
        val relationships = arrayOf("Parent", "Spouse", "Sibling", "Friend", "Other")
        val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, relationships)

        // Apply to both Primary and Secondary dropdowns
        view.findViewById<AutoCompleteTextView>(R.id.spinRelationship).setAdapter(adapter)
        view.findViewById<AutoCompleteTextView>(R.id.spinRelationship2).setAdapter(adapter)
    }

    private fun setupInteractions(view: View) {
        val layoutSecondary = view.findViewById<View>(R.id.layoutSecondaryContact)
        val btnAddAnother = view.findViewById<View>(R.id.btnAddAnotherContact)
        val layoutAddHeader = view.findViewById<View>(R.id.layoutAddOtherHeader)
        val btnRemoveSecondary = view.findViewById<View>(R.id.btnRemoveSecondary)

        // Show Secondary Form
        btnAddAnother.setOnClickListener {
            layoutSecondary.visibility = View.VISIBLE
            btnAddAnother.visibility = View.GONE
            layoutAddHeader.visibility = View.GONE
        }

        // Hide Secondary Form and Clear Data
        btnRemoveSecondary.setOnClickListener {
            layoutSecondary.visibility = View.GONE
            btnAddAnother.visibility = View.VISIBLE
            layoutAddHeader.visibility = View.VISIBLE

            // Clear inputs if they decide to remove it
            view.findViewById<EditText>(R.id.etEmergencyName2).text.clear()
            view.findViewById<EditText>(R.id.etEmergencyPhone2).text.clear()
            view.findViewById<AutoCompleteTextView>(R.id.spinRelationship2).text.clear()
        }

        // Final Save & Submit -> Validation, then register on the backend
        btnSubmit = view.findViewById(R.id.btnSubmitEmergency)
        submitLabel = btnSubmit.text
        btnSubmit.setOnClickListener {
            val phone1 = view.findViewById<EditText>(R.id.etEmergencyPhone).text.toString().trim()
            val phone2 = view.findViewById<EditText>(R.id.etEmergencyPhone2).text.toString().trim()

            // 1. Validate Primary Phone
            if (phone1.isEmpty() || phone1.length < 10) {
                Toast.makeText(context, "Please enter a valid 10-digit primary mobile number.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Validate Secondary Phone (Only if the layout is currently visible)
            if (layoutSecondary.visibility == View.VISIBLE) {
                if (phone2.isEmpty() || phone2.length < 10) {
                    Toast.makeText(context, "Please enter a valid 10-digit secondary mobile number, or remove the contact.", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
            }

            viewModel.submitRegistration()
        }
    }
}