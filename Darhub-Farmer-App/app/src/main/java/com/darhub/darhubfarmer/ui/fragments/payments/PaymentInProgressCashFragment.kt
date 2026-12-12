package com.darhub.darhubfarmer.ui.fragments.payments

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.button.MaterialButton

/**
 * PaymentInProgressCashFragment: Connects to the Central Brain.
 * This screen shows the user that the online portion is successful and prompts them 
 * to pay the remaining balance to the pilot in cash.
 */
class PaymentInProgressCashFragment : Fragment(R.layout.fragment_payment_in_progress_cash) {

    private lateinit var appViewModel: AppViewModel
    private var transactionId: String = ""

    // UI - Success Banner
    private lateinit var tvOnlineSuccessDesc: TextView
    private lateinit var tvTransactionIdBox: TextView
    private lateinit var tvTransactionDate: TextView

    // UI - Header
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvHeaderTotalPayable: TextView

    // UI - Payment Status Card
    private lateinit var tvStatusPaidOnline: TextView
    private lateinit var tvStatusCashRemaining: TextView
    private lateinit var tvInstructionInfoBanner: TextView

    // UI - Cash Pilot Card
    private lateinit var tvCashInstructionDesc: TextView
    private lateinit var pin1: EditText
    private lateinit var pin2: EditText
    private lateinit var pin3: EditText
    private lateinit var pin4: EditText
    private lateinit var pin5: EditText
    private lateinit var pin6: EditText
    private lateinit var btnConfirmCashPayment: MaterialButton

    // UI - Summary Card
    private lateinit var tvSummaryTotalPayable: TextView
    private lateinit var tvSummaryPaidOnline: TextView
    private lateinit var tvSummaryToBePaidCash: TextView
    private lateinit var tvSummaryRemaining: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"

        initViews(view)
        setupClickListeners()
        setupPinInputs()

        loadCentralData()
    }

    private fun initViews(view: View) {
        tvOnlineSuccessDesc = view.findViewById(R.id.tvOnlineSuccessDesc)
        tvTransactionIdBox = view.findViewById(R.id.tvTransactionIdBox)
        tvTransactionDate = view.findViewById(R.id.tvTransactionDate)

        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocation = view.findViewById(R.id.tvLocation)
        tvHeaderTotalPayable = view.findViewById(R.id.tvHeaderTotalPayable)

        tvStatusPaidOnline = view.findViewById(R.id.tvStatusPaidOnline)
        tvStatusCashRemaining = view.findViewById(R.id.tvStatusCashRemaining)
        tvInstructionInfoBanner = view.findViewById(R.id.tvInstructionInfoBanner)

        tvCashInstructionDesc = view.findViewById(R.id.tvCashInstructionDesc)
        pin1 = view.findViewById(R.id.pin1)
        pin2 = view.findViewById(R.id.pin2)
        pin3 = view.findViewById(R.id.pin3)
        pin4 = view.findViewById(R.id.pin4)
        pin5 = view.findViewById(R.id.pin5)
        pin6 = view.findViewById(R.id.pin6)
        btnConfirmCashPayment = view.findViewById(R.id.btnConfirmCashPayment)

        tvSummaryTotalPayable = view.findViewById(R.id.tvSummaryTotalPayable)
        tvSummaryPaidOnline = view.findViewById(R.id.tvSummaryPaidOnline)
        tvSummaryToBePaidCash = view.findViewById(R.id.tvSummaryToBePaidCash)
        tvSummaryRemaining = view.findViewById(R.id.tvSummaryRemaining)
    }

    private fun setupClickListeners() {
        requireView().findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        requireView().findViewById<View>(R.id.btnNeedHelpTop)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Help Module...", Toast.LENGTH_SHORT).show()
        }

        requireView().findViewById<View>(R.id.btnScanQR)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Camera for QR...", Toast.LENGTH_SHORT).show()
        }

        btnConfirmCashPayment.setOnClickListener {
            val pinCode = "${pin1.text}${pin2.text}${pin3.text}${pin4.text}${pin5.text}${pin6.text}"
            Toast.makeText(requireContext(), "Payment Verified Successfully!", Toast.LENGTH_SHORT).show()

            val successFragment = CashPaymentSuccessFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", transactionId)
            bundle.putString("CONFIRMED_PIN", pinCode)
            successFragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, successFragment)
                .commit()
        }
    }

    private fun loadCentralData() {
        val transaction = MainRepository.getTransactionById(transactionId)

        // Grab numbers from Central Brain
        val totalAmt = appViewModel.pendingTotalPayable.value ?: 0
        val onlineAmt = appViewModel.customOnlineAmount.value ?: 0
        val cashAmt = appViewModel.calculatedCashAmount.value ?: 0

        val formattedTotal = getString(R.string.dynamic_rupee_format, totalAmt)
        val formattedOnline = getString(R.string.dynamic_rupee_format, onlineAmt)
        val formattedCash = getString(R.string.dynamic_rupee_format, cashAmt)

        // 1. Success Banner
        tvOnlineSuccessDesc.text = getString(R.string.desc_online_success_banner, formattedOnline)
        tvTransactionIdBox.text = "Transaction ID: TXN${System.currentTimeMillis()}"
        tvTransactionDate.text = transaction?.date ?: "22 May 2026, 09:15 AM"

        // 2. Header
        tvServiceName.text = transaction?.title ?: "Rice Spraying Service"
        tvBookingId.text = "Booking ID: $transactionId"
        tvDate.text = transaction?.date ?: "22 May 2026, 08:30 AM"
        tvLocation.text = getString(R.string.mock_field_area)
        tvHeaderTotalPayable.text = formattedTotal
        transaction?.imageRes?.let { ivServiceThumb.setImageResource(it) }

        // 3. Payment Status & Cash Instruction Cards
        tvStatusPaidOnline.text = formattedOnline
        tvStatusCashRemaining.text = formattedCash

        tvInstructionInfoBanner.text = getString(R.string.info_please_pay_cash, formattedCash)
        tvCashInstructionDesc.text = getString(R.string.info_after_paying_collect, formattedCash)

        // 4. Payment Summary
        tvSummaryTotalPayable.text = formattedTotal
        tvSummaryPaidOnline.text = getString(R.string.dynamic_discount_format, onlineAmt)
        tvSummaryToBePaidCash.text = getString(R.string.dynamic_discount_format, cashAmt)
        tvSummaryRemaining.text = formattedCash
    }

    private fun setupPinInputs() {
        val pins = arrayOf(pin1, pin2, pin3, pin4, pin5, pin6)

        for (i in pins.indices) {
            pins[i].addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (s != null && s.length == 1 && i < pins.size - 1) {
                        pins[i + 1].requestFocus()
                    } else if (s != null && s.isEmpty() && i > 0) {
                        pins[i - 1].requestFocus()
                    }

                    val isComplete = pin1.text.isNotEmpty() && pin2.text.isNotEmpty() &&
                            pin3.text.isNotEmpty() && pin4.text.isNotEmpty() &&
                            pin5.text.isNotEmpty() && pin6.text.isNotEmpty()

                    btnConfirmCashPayment.isEnabled = isComplete
                    if (isComplete) {
                        btnConfirmCashPayment.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#FF9800"))
                    } else {
                        btnConfirmCashPayment.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#D7CCC8"))
                    }
                }
            })
        }
    }
}