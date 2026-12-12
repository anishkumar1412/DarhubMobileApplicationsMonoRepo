package com.darhub.darhubfarmer.ui.fragments.payments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ProcessingPaymentFragment : Fragment(R.layout.fragment_processing_payment) {

    private lateinit var appViewModel: AppViewModel
    private var transactionId: String = ""

    // Layout Containers
    private lateinit var layoutQRMockup: LinearLayout
    private lateinit var layoutProcessing: LinearLayout

    // QR Variables
    private lateinit var tvQRDesc: TextView
    private lateinit var tvQRCountdown: TextView

    // Payment Details UI (FIXED: Bound missing fields)
    private lateinit var progressSpinner: ProgressBar
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvProcessingAmount: TextView

    // Summary UI
    private lateinit var tvTotalPayableBottom: TextView
    private lateinit var tvMethodAmount: TextView

    // Stepper Nodes
    private lateinit var ivStep2: ImageView
    private lateinit var tvStep2: TextView
    private lateinit var line2: View
    private lateinit var ivStep3: ImageView
    private lateinit var tvStep3: TextView
    private lateinit var line3: View
    private lateinit var ivStep4: ImageView
    private lateinit var tvStep4: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"

        initViews(view)
        view.findViewById<View>(R.id.btnBack)?.visibility = View.INVISIBLE

        loadCentralData()
        startDevelopmentSimulationFlow()
    }

    private fun initViews(view: View) {
        layoutQRMockup = view.findViewById(R.id.layoutQRMockup)
        layoutProcessing = view.findViewById(R.id.layoutProcessing)

        tvQRDesc = view.findViewById(R.id.tvQRDesc)
        tvQRCountdown = view.findViewById(R.id.tvQRCountdown)

        progressSpinner = view.findViewById(R.id.progressSpinner)

        // FIXED: Initialize missing views
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocation = view.findViewById(R.id.tvLocation)
        tvProcessingAmount = view.findViewById(R.id.tvProcessingAmount)
        tvTotalPayableBottom = view.findViewById(R.id.tvTotalPayableBottom)
        tvMethodAmount = view.findViewById(R.id.tvMethodAmount)

        // Stepper
        ivStep2 = view.findViewById(R.id.ivStep2)
        tvStep2 = view.findViewById(R.id.tvStep2)
        line2 = view.findViewById(R.id.line2)
        ivStep3 = view.findViewById(R.id.ivStep3)
        tvStep3 = view.findViewById(R.id.tvStep3)
        line3 = view.findViewById(R.id.line3)
        ivStep4 = view.findViewById(R.id.ivStep4)
        tvStep4 = view.findViewById(R.id.tvStep4)
    }

    private fun loadCentralData() {
        val transaction = MainRepository.getTransactionById(transactionId)
        val onlineAmt = appViewModel.customOnlineAmount.value ?: 0
        val formattedAmt = getString(R.string.dynamic_rupee_format, onlineAmt)

        // Set strings
        tvQRDesc.text = getString(R.string.desc_dev_qr_mock, formattedAmt)
        tvServiceName.text = transaction?.title ?: "Rice Spraying Service"
        tvBookingId.text = "Booking ID: $transactionId"

        // FIXED: Bind missing central data
        tvDate.text = transaction?.date ?: "Date unavailable"
        tvLocation.text = getString(R.string.mock_field_area)
        transaction?.imageRes?.let { ivServiceThumb.setImageResource(it) }

        tvProcessingAmount.text = formattedAmt
        tvTotalPayableBottom.text = formattedAmt
        tvMethodAmount.text = formattedAmt
    }

    private fun startDevelopmentSimulationFlow() {
        viewLifecycleOwner.lifecycleScope.launch {
            // QR Count Down
            for (i in 5 downTo 1) {
                tvQRCountdown.text = getString(R.string.timer_waiting_payment, i)
                delay(1000)
            }

            // Phase 2: Processing screen
            layoutQRMockup.visibility = View.GONE
            layoutProcessing.visibility = View.VISIBLE

            delay(1500)
            markStepActive(ivStep2, tvStep2, line2)
            markStepCurrent(ivStep3, tvStep3)

            delay(1500)
            markStepActive(ivStep3, tvStep3, line3)
            markStepActive(ivStep4, tvStep4, null)
            progressSpinner.visibility = View.GONE

            delay(10000)

            // Nav to Success
            val successFragment = OnlinePaymentSuccessFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", transactionId)
            successFragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, successFragment)
                .commit()
        }
    }

    private fun markStepActive(icon: ImageView, text: TextView, line: View?) {
        icon.setImageResource(R.drawable.ic_check_circle_green)
        icon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.brand_green))
        text.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
        line?.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
    }

    private fun markStepCurrent(icon: ImageView, text: TextView) {
        icon.setImageResource(R.drawable.bg_circle_gray)
        icon.setColorFilter(ContextCompat.getColor(requireContext(), R.color.brand_green))
        text.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
    }
}