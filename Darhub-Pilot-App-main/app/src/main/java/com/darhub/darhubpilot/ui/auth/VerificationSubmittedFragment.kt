package com.darhub.darhubpilot.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.home.MainActivity
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VerificationSubmittedFragment : Fragment() {

    private lateinit var viewModel: SignupViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_verification_submitted, container, false)

        viewModel = ViewModelProvider(requireActivity())[SignupViewModel::class.java]

        // Tells the Host Activity to hide the stepper timeline (Step 4 is the final completion index)
        viewModel.setStep(4)

        setupInteractions(view)

        return view
    }

    private fun setupInteractions(view: View) {
        // Set dynamic submission date (Today)
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        view.findViewById<TextView>(R.id.tvSubmittedDate).text = dateFormat.format(Date())

        // The account was created and the pilot is already signed in (see SignupViewModel.submitRegistration),
        // so Finish only has to open the app.
        view.findViewById<MaterialButton>(R.id.btnFinishSignup).setOnClickListener {
            val intent = Intent(requireActivity(), MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            requireActivity().finish() // Close the host activity
        }
    }
}