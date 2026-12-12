package com.darhub.darhubfarmer.ui.fragments.payments

import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.utils.SessionManager

/**
 * RefundDetailsFragment: Displays full details of a successful refund.
 * Now connected to the Central Brain (MainRepository).
 */
class RefundDetailsFragment : Fragment(R.layout.fragment_refund_details) {

    private lateinit var sessionManager: SessionManager

    // Header Views
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocationArea: TextView
    private lateinit var tvTotalAmountHeader: TextView

    // Refund Summary Views
    private lateinit var tvPaidAmount: TextView
    private lateinit var tvDiscountAmount: TextView
    private lateinit var tvRefundedAmount: TextView
    private lateinit var tvRefundedTo: TextView
    private lateinit var tvRefundDateInfo: TextView
    private lateinit var tvTransactionId: TextView

    // Right Column Info Widget Views
    private lateinit var tvRightAmountRefunded: TextView
    private lateinit var tvRightRefundMethod: TextView
    private lateinit var tvRightWalletBalance: TextView

    // Customer Detail Views
    private lateinit var ivCustomer: ImageView
    private lateinit var tvCustomerName: TextView
    private lateinit var tvCustomerPhone: TextView
    private lateinit var tvCustomerLocation: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        initViews(view)
        setupClickListeners(view)

        // Fetch transaction ID from arguments and load from the Central Brain
        val transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"
        loadRefundData(transactionId)
    }

    private fun initViews(view: View) {
        // Header
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocationArea = view.findViewById(R.id.tvLocationArea)
        tvTotalAmountHeader = view.findViewById(R.id.tvTotalAmountHeader)

        // Summary
        tvPaidAmount = view.findViewById(R.id.tvPaidAmount)
        tvDiscountAmount = view.findViewById(R.id.tvDiscountAmount)
        tvRefundedAmount = view.findViewById(R.id.tvRefundedAmount)
        tvRefundedTo = view.findViewById(R.id.tvRefundedTo)
        tvRefundDateInfo = view.findViewById(R.id.tvRefundDateInfo)
        tvTransactionId = view.findViewById(R.id.tvTransactionId)

        // Right Column Info Widget
        tvRightAmountRefunded = view.findViewById(R.id.tvRightAmountRefunded)
        tvRightRefundMethod = view.findViewById(R.id.tvRightRefundMethod)
        tvRightWalletBalance = view.findViewById(R.id.tvRightWalletBalance)

        // Customer
        ivCustomer = view.findViewById(R.id.ivCustomer)
        tvCustomerName = view.findViewById(R.id.tvCustomerName)
        tvCustomerPhone = view.findViewById(R.id.tvCustomerPhone)
        tvCustomerLocation = view.findViewById(R.id.tvCustomerLocation)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        view.findViewById<View>(R.id.btnBookAgain)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Booking Flow...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnContactSupport)?.setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Support...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadRefundData(transactionId: String) {
        val transaction = MainRepository.getTransactionById(transactionId) ?: return
        val user = sessionManager.getUserDetails()

        // Bind Header
        ivServiceThumb.setImageResource(transaction.imageRes)
        tvServiceName.text = transaction.title
        tvBookingId.text = transaction.idText
        tvDate.text = transaction.date
        tvLocationArea.text = "Field A • 12.5 Acres"
        tvTotalAmountHeader.text = transaction.originalAmount

        // Bind Summary
        tvPaidAmount.text = transaction.originalAmount
        tvDiscountAmount.text = "- ₹0"
        tvRefundedAmount.text = transaction.amount
        tvRefundedTo.text = transaction.paymentMethod
        tvRefundDateInfo.text = transaction.refundDate
        tvTransactionId.text = "RFN" + transaction.idText.takeLast(6)

        // Bind Refund Information Details (Included Rows)
        bindRow(R.id.rowInitiatedBy, R.drawable.ic_person_filled, getString(R.string.label_refund_initiated_by), "System")
        bindRow(R.id.rowRefundReason, R.drawable.ic_info, getString(R.string.label_refund_reason), "Service cancelled by user")
        bindRow(R.id.rowRefundStatusInfo, R.drawable.ic_refresh, getString(R.string.label_refund_status_info), transaction.status)
        bindRow(R.id.rowRefundCompletedOn, R.drawable.ic_clock, getString(R.string.label_refund_completed_on), transaction.refundDate)
        bindRow(R.id.rowRefundMode, R.drawable.ic_wallet, getString(R.string.label_refund_mode), "Full Refund")

        // Specifically highlight the "Refund Status" value to green
        requireView().findViewById<View>(R.id.rowRefundStatusInfo).findViewById<TextView>(R.id.tvDetailValue).setTextColor(Color.parseColor("#4CAF50"))

        // Bind Order & Service Details (Included Rows)
        bindRow(R.id.rowService, R.drawable.ic_leaf, getString(R.string.label_service), "Aero Mark - Rice Spraying")
        bindRow(R.id.rowDroneType, R.drawable.ic_drone_active, getString(R.string.label_drone_type), "Aero Mark X100")
        bindRow(R.id.rowSpraySolution, R.drawable.ic_spray_coverage, getString(R.string.label_spray_solution), "Recommended Mix")
        bindRow(R.id.rowAppRate, R.drawable.ic_clipboard, getString(R.string.label_application_rate), "0.8 L/acre")
        bindRow(R.id.rowField, R.drawable.ic_location_pin, getString(R.string.label_field), "Field A • 12.5 Acres")
        bindRow(R.id.rowPilot, R.drawable.ic_person_filled, getString(R.string.label_pilot), "Ramesh Kumar")
        bindRow(R.id.rowDuration, R.drawable.ic_clock, getString(R.string.label_duration), "25 Minutes")
        bindRow(R.id.rowScheduledDate, R.drawable.ic_calendar, getString(R.string.label_scheduled_date_time), transaction.date)

        // Bind Right Column Blue Box
        tvRightAmountRefunded.text = transaction.amount
        tvRightRefundMethod.text = transaction.paymentMethod
        tvRightWalletBalance.text = "₹5,250"

        // Bind Customer Details
        user.profileImage?.let {
            try {
                ivCustomer.setImageURI(Uri.parse(it))
            } catch (e: Exception) {
                ivCustomer.setImageResource(R.drawable.person_1)
            }
        } ?: run {
            ivCustomer.setImageResource(R.drawable.person_1)
        }
        tvCustomerName.text = user.name.ifEmpty { "Ramesh Yadav" }
        tvCustomerPhone.text = user.phone.ifEmpty { "+91 98765 43210" }
        tvCustomerLocation.text = user.location.ifEmpty { "Gondal, Rajkot, Gujarat" }
    }

    private fun bindRow(rowId: Int, iconRes: Int, label: String, value: String) {
        requireView().findViewById<View>(rowId).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(iconRes)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = label
            it.findViewById<TextView>(R.id.tvDetailValue).text = value
        }
    }
}