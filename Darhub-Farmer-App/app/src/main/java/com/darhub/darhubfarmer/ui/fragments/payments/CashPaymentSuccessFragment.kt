package com.darhub.darhubfarmer.ui.fragments.payments

import android.os.Bundle
import android.text.SpannableString
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.button.MaterialButton

class CashPaymentSuccessFragment : Fragment(R.layout.fragment_cash_payment_success) {

    private lateinit var appViewModel: AppViewModel
    private var transactionId: String = ""
    private var confirmedPin: String = "" // Passed from previous screen

    // Views
    private lateinit var tvNavSubtitle: TextView
    private lateinit var tvSuccessAmountDesc: TextView
    private lateinit var tvTransactionIdBox: TextView
    private lateinit var tvTransactionDate: TextView

    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvTopTotalPaid: TextView

    private lateinit var layoutStatusOnline: LinearLayout
    private lateinit var tvStatusOnlineAmount: TextView
    private lateinit var statusDivider: View
    private lateinit var layoutStatusCash: LinearLayout
    private lateinit var tvStatusCashAmount: TextView
    private lateinit var tvCashConfirmedNote: TextView

    private lateinit var tvSummaryTotalPayable: TextView
    private lateinit var rowSummaryOnline: View
    private lateinit var tvSummaryOnlinePaid: TextView
    private lateinit var rowSummaryCash: View
    private lateinit var tvSummaryCashPaid: TextView
    private lateinit var tvSummaryTotalPaidFinal: TextView

    private lateinit var tvGridPilotName: TextView
    private lateinit var tvGridPilotPhone: TextView
    private lateinit var tvGridPinCode: TextView
    private lateinit var tvGridConfirmedTime: TextView

    private lateinit var btnDownloadInvoice: MaterialButton
    private lateinit var btnBackToHome: MaterialButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"
        confirmedPin = arguments?.getString("CONFIRMED_PIN") ?: "482751" // Default mock if missing

        initViews(view)
        setupClickListeners()
        loadCentralData()

        // Hide back button because flow is completed
        view.findViewById<View>(R.id.btnBack)?.visibility = View.INVISIBLE
    }

    private fun initViews(view: View) {
        tvNavSubtitle = view.findViewById(R.id.tvNavSubtitle)
        tvSuccessAmountDesc = view.findViewById(R.id.tvSuccessAmountDesc)
        tvTransactionIdBox = view.findViewById(R.id.tvTransactionIdBox)
        tvTransactionDate = view.findViewById(R.id.tvTransactionDate)

        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocation = view.findViewById(R.id.tvLocation)
        tvTopTotalPaid = view.findViewById(R.id.tvTopTotalPaid)

        layoutStatusOnline = view.findViewById(R.id.layoutStatusOnline)
        tvStatusOnlineAmount = view.findViewById(R.id.tvStatusOnlineAmount)
        statusDivider = view.findViewById(R.id.statusDivider)
        layoutStatusCash = view.findViewById(R.id.layoutStatusCash)
        tvStatusCashAmount = view.findViewById(R.id.tvStatusCashAmount)
        tvCashConfirmedNote = view.findViewById(R.id.tvCashConfirmedNote)

        tvSummaryTotalPayable = view.findViewById(R.id.tvSummaryTotalPayable)
        rowSummaryOnline = view.findViewById(R.id.rowSummaryOnline)
        tvSummaryOnlinePaid = view.findViewById(R.id.tvSummaryOnlinePaid)
        rowSummaryCash = view.findViewById(R.id.rowSummaryCash)
        tvSummaryCashPaid = view.findViewById(R.id.tvSummaryCashPaid)
        tvSummaryTotalPaidFinal = view.findViewById(R.id.tvSummaryTotalPaidFinal)

        tvGridPilotName = view.findViewById(R.id.tvGridPilotName)
        tvGridPilotPhone = view.findViewById(R.id.tvGridPilotPhone)
        tvGridPinCode = view.findViewById(R.id.tvGridPinCode)
        tvGridConfirmedTime = view.findViewById(R.id.tvGridConfirmedTime)

        btnDownloadInvoice = view.findViewById(R.id.btnDownloadInvoice)
        btnBackToHome = view.findViewById(R.id.btnBackToHome)
    }

    private fun setupClickListeners() {
        requireView().findViewById<View>(R.id.btnViewBookings)?.setOnClickListener {
            Toast.makeText(requireContext(), "Navigating to Orders...", Toast.LENGTH_SHORT).show()
        }

        btnDownloadInvoice.setOnClickListener {
            val fragment = InvoiceFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", transactionId)
            fragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        btnBackToHome.setOnClickListener {
            Toast.makeText(requireContext(), "Returning to Dashboard...", Toast.LENGTH_SHORT).show()
            // Clear backstack to home
        }
    }

    private fun loadCentralData() {
        val transaction = MainRepository.getTransactionById(transactionId)

        val totalAmt = appViewModel.pendingTotalPayable.value ?: 0
        val onlineAmt = appViewModel.customOnlineAmount.value ?: 0
        val cashAmt = appViewModel.calculatedCashAmount.value ?: 0

        val formattedTotal = getString(R.string.dynamic_rupee_format, totalAmt)
        val formattedOnline = getString(R.string.dynamic_rupee_format, onlineAmt)
        val formattedCash = getString(R.string.dynamic_rupee_format, cashAmt)

        // Date and Info Setup
        val displayDate = transaction?.date ?: "22 May 2026, 09:25 AM"
        tvTransactionIdBox.text = "Transaction ID: TXN${System.currentTimeMillis()}"
        tvTransactionDate.text = displayDate

        tvNavSubtitle.text = getString(R.string.subtitle_payment_completed, formattedTotal)
        tvSuccessAmountDesc.text = getString(R.string.desc_payment_completed_success, formattedTotal)

        // Header Card
        tvServiceName.text = transaction?.title ?: "Rice Spraying Service"
        tvBookingId.text = "Booking ID: $transactionId"
        tvDate.text = transaction?.date ?: "22 May 2026, 08:30 AM"
        tvLocation.text = getString(R.string.mock_field_area)
        tvTopTotalPaid.text = formattedTotal
        transaction?.imageRes?.let { ivServiceThumb.setImageResource(it) }

        // Payment Status Logic
        if (onlineAmt > 0) {
            layoutStatusOnline.visibility = View.VISIBLE
            tvStatusOnlineAmount.text = formattedOnline
        } else {
            layoutStatusOnline.visibility = View.GONE
            statusDivider.visibility = View.GONE
        }

        if (cashAmt > 0) {
            layoutStatusCash.visibility = View.VISIBLE
            tvStatusCashAmount.text = formattedCash

            // Format the PIN with bold black dynamically using Spannable
            val baseNote = getString(R.string.desc_cash_payment_confirmed, formattedCash, confirmedPin)
            val builder = SpannableStringBuilder(baseNote)
            val pinStartIndex = baseNote.indexOf(confirmedPin)
            if (pinStartIndex != -1) {
                builder.setSpan(
                    ForegroundColorSpan(ContextCompat.getColor(requireContext(), R.color.black)),
                    pinStartIndex,
                    pinStartIndex + confirmedPin.length,
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                // Add bold style if needed
                builder.setSpan(
                    android.text.style.StyleSpan(android.graphics.Typeface.BOLD),
                    pinStartIndex,
                    pinStartIndex + confirmedPin.length,
                    SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
            tvCashConfirmedNote.text = builder
        } else {
            layoutStatusCash.visibility = View.GONE
            tvCashConfirmedNote.visibility = View.GONE
        }

        // Summary Card
        tvSummaryTotalPayable.text = formattedTotal

        if (onlineAmt > 0) {
            rowSummaryOnline.visibility = View.VISIBLE
            tvSummaryOnlinePaid.text = getString(R.string.dynamic_discount_format, onlineAmt)
        } else {
            rowSummaryOnline.visibility = View.GONE
        }

        if (cashAmt > 0) {
            rowSummaryCash.visibility = View.VISIBLE
            tvSummaryCashPaid.text = getString(R.string.dynamic_discount_format, cashAmt)
        } else {
            rowSummaryCash.visibility = View.GONE
        }

        tvSummaryTotalPaidFinal.text = formattedTotal

        // Pilot Info Grid
        tvGridPilotName.text = getString(R.string.mock_pilot_name)
        tvGridPilotPhone.text = getString(R.string.mock_customer_phone)
        tvGridPinCode.text = confirmedPin
        tvGridConfirmedTime.text = displayDate
    }
}