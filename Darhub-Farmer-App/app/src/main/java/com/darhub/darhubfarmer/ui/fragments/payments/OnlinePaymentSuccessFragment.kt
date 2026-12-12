package com.darhub.darhubfarmer.ui.fragments.payments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel.PaymentMode
import com.google.android.material.button.MaterialButton

class OnlinePaymentSuccessFragment : Fragment(R.layout.fragment_online_payment_success) {

    private lateinit var appViewModel: AppViewModel
    private var transactionId: String = ""

    // Views
    private lateinit var tvSuccessAmountDesc: TextView
    private lateinit var tvTransactionIdBox: TextView
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocation: TextView
    private lateinit var tvTopTotalPaid: TextView
    private lateinit var tvMidTotalPaid: TextView

    private lateinit var tvSummaryServiceAmount: TextView
    private lateinit var tvDiscountLabel: TextView
    private lateinit var tvSummaryDiscountAmount: TextView
    private lateinit var tvSummaryTotalPaid: TextView
    private lateinit var tvPaidViaText: TextView

    private lateinit var tvGridDate: TextView

    private lateinit var btnContinueToCash: MaterialButton
    private lateinit var btnDownloadInvoice: MaterialButton
    private lateinit var btnBackToHome: MaterialButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"

        initViews(view)
        setupClickListeners()

        // Hide back button on success screens to prevent going back to processing
        view.findViewById<View>(R.id.btnBack)?.visibility = View.INVISIBLE

        loadData()
    }

    private fun initViews(view: View) {
        tvSuccessAmountDesc = view.findViewById(R.id.tvSuccessAmountDesc)
        tvTransactionIdBox = view.findViewById(R.id.tvTransactionIdBox)

        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocation = view.findViewById(R.id.tvLocation)
        tvTopTotalPaid = view.findViewById(R.id.tvTopTotalPaid)
        tvMidTotalPaid = view.findViewById(R.id.tvMidTotalPaid)

        tvSummaryServiceAmount = view.findViewById(R.id.tvSummaryServiceAmount)
        tvDiscountLabel = view.findViewById(R.id.tvDiscountLabel)
        tvSummaryDiscountAmount = view.findViewById(R.id.tvSummaryDiscountAmount)
        tvSummaryTotalPaid = view.findViewById(R.id.tvSummaryTotalPaid)
        tvPaidViaText = view.findViewById(R.id.tvPaidViaText)

        tvGridDate = view.findViewById(R.id.tvGridDate)

        btnContinueToCash = view.findViewById(R.id.btnContinueToCash)
        btnDownloadInvoice = view.findViewById(R.id.btnDownloadInvoice)
        btnBackToHome = view.findViewById(R.id.btnBackToHome)
    }

    private fun setupClickListeners() {
        requireView().findViewById<View>(R.id.btnViewBookings)?.setOnClickListener {
            Toast.makeText(requireContext(), "Navigating to Orders Tab...", Toast.LENGTH_SHORT).show()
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
            requireActivity().supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, com.darhub.darhubfarmer.ui.fragments.HomeFragment())
                .commit()
        }

        btnContinueToCash.setOnClickListener {
            val cashFragment = PaymentInProgressCashFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", transactionId)
            cashFragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, cashFragment)
                .addToBackStack(null)
                .commit()
        }
    }

    private fun loadData() {
        val transaction = MainRepository.getTransactionById(transactionId)

        // Grab financial state from ViewModel
        val onlineAmt = appViewModel.customOnlineAmount.value ?: 0
        val cashAmt = appViewModel.calculatedCashAmount.value ?: 0
        val baseAmt = appViewModel.pendingBaseAmount.value ?: 0
        val discountAmt = appViewModel.pendingDiscountAmount.value ?: 0
        val paymentMode = appViewModel.paymentMode.value

        val formattedOnline = getString(R.string.dynamic_rupee_format, onlineAmt)
        val formattedBase = getString(R.string.dynamic_rupee_format, baseAmt)
        val formattedDiscount = getString(R.string.dynamic_discount_format, discountAmt)
        val formattedCash = getString(R.string.dynamic_rupee_format, cashAmt)

        // Populate Static Info
        tvServiceName.text = transaction?.title ?: "Rice Spraying Service"
        tvBookingId.text = "Booking ID: $transactionId"
        tvTransactionIdBox.text = getString(R.string.label_transaction_id_box, "TXN${System.currentTimeMillis()}")

        val displayDate = transaction?.date ?: "22 May 2026, 08:30 AM"
        tvDate.text = displayDate
        tvGridDate.text = displayDate
        tvLocation.text = getString(R.string.mock_field_area)
        transaction?.imageRes?.let { ivServiceThumb.setImageResource(it) }

        // Populate Financial Info (This screen specifically shows what was JUST paid ONLINE)
        tvSuccessAmountDesc.text = getString(R.string.desc_payment_success_main, formattedOnline)
        tvTopTotalPaid.text = formattedOnline
        tvMidTotalPaid.text = formattedOnline

        tvSummaryServiceAmount.text = formattedBase
        tvSummaryDiscountAmount.text = formattedDiscount
        tvSummaryTotalPaid.text = formattedOnline

        val coupon = appViewModel.appliedCoupon.value
        if (!coupon.isNullOrEmpty()) {
            tvDiscountLabel.text = getString(R.string.label_discount_applied, coupon)
        } else {
            tvDiscountLabel.text = "Discount"
        }

        tvPaidViaText.text = getString(R.string.label_paid_via, "Online Payment")

        // Dynamic Split Logic: Show Continue to Cash Button if applicable
        if (paymentMode == PaymentMode.SPLIT && cashAmt > 0) {
            btnContinueToCash.visibility = View.VISIBLE
            btnContinueToCash.text = getString(R.string.action_continue_to_cash, formattedCash)
        } else {
            btnContinueToCash.visibility = View.GONE
        }
    }
}