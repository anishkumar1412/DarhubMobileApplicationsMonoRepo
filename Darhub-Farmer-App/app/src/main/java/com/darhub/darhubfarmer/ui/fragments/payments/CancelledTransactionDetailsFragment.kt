package com.darhub.darhubfarmer.ui.fragments.payments

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.home.booking.BookFragment
import com.darhub.darhubfarmer.utils.SessionManager

/**
 * CancelledTransactionDetailsFragment: Displays full details of an aborted or cancelled service.
 * Now connected to the Central Brain (MainRepository).
 */
class CancelledTransactionDetailsFragment : Fragment(R.layout.fragment_cancelled_transaction_details) {

    private lateinit var sessionManager: SessionManager

    // Header Views
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocationArea: TextView
    private lateinit var tvTotalAmountHeader: TextView

    // Payment Summary Views
    private lateinit var tvServiceAmount: TextView
    private lateinit var tvDiscountAmount: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvAmountRefunded: TextView
    private lateinit var tvCancellationDateTime: TextView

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
        loadTransactionData(transactionId)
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
        tvServiceAmount = view.findViewById(R.id.tvServiceAmount)
        tvDiscountAmount = view.findViewById(R.id.tvDiscountAmount)
        tvTotalAmount = view.findViewById(R.id.tvTotalAmount)
        tvAmountRefunded = view.findViewById(R.id.tvAmountRefunded)
        tvCancellationDateTime = view.findViewById(R.id.tvCancellationDateTime)

        // Customer
        ivCustomer = view.findViewById(R.id.ivCustomer)
        tvCustomerName = view.findViewById(R.id.tvCustomerName)
        tvCustomerPhone = view.findViewById(R.id.tvCustomerPhone)
        tvCustomerLocation = view.findViewById(R.id.tvCustomerLocation)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        view.findViewById<View>(R.id.btnBookAgain)?.setOnClickListener {
            val fragment = BookFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnContactSupport)?.setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Support...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadTransactionData(transactionId: String) {
        val transaction = MainRepository.getTransactionById(transactionId) ?: return
        val user = sessionManager.getUserDetails()

        // Bind Header
        ivServiceThumb.setImageResource(transaction.imageRes)
        tvServiceName.text = transaction.title
        tvBookingId.text = transaction.idText
        tvDate.text = transaction.date
        tvLocationArea.text = "Field A • 12.5 Acres"
        tvTotalAmountHeader.text = transaction.amount

        // Bind Summary
        tvServiceAmount.text = transaction.amount
        tvDiscountAmount.text = "- ₹0"
        tvTotalAmount.text = transaction.amount
        tvAmountRefunded.text = transaction.refundAmount
        tvCancellationDateTime.text = transaction.cancelledOn

        // Bind Cancellation Details (Included Rows)
        bindRow(R.id.rowCancelledBy, R.drawable.ic_person_filled, getString(R.string.label_cancelled_by), user.name.ifEmpty { "Ramesh Yadav" })
        bindRow(R.id.rowCancelDate, R.drawable.ic_calendar, getString(R.string.label_cancellation_date_time), transaction.cancelledOn)
        bindRow(R.id.rowCancelReason, R.drawable.ic_info, getString(R.string.label_reason), transaction.cancelReason)

        // Custom Refund Status Text
        requireView().findViewById<TextView>(R.id.tvRefundStatus).text = "Refunded"

        // Bind Order & Service Details (Included Rows)
        bindRow(R.id.rowService, R.drawable.ic_leaf, getString(R.string.label_service), "Aero Mark - Rice Spraying")
        bindRow(R.id.rowDroneType, R.drawable.ic_drone_active, getString(R.string.label_drone_type), "Aero Mark X100")
        bindRow(R.id.rowSpraySolution, R.drawable.ic_spray_coverage, getString(R.string.label_spray_solution), "Recommended Mix")
        bindRow(R.id.rowAppRate, R.drawable.ic_refresh, getString(R.string.label_application_rate), "0.8 L/acre")
        bindRow(R.id.rowField, R.drawable.ic_location_pin, getString(R.string.label_field), "Field A • 12.5 Acres")
        bindRow(R.id.rowPilot, R.drawable.ic_person_filled, getString(R.string.label_pilot), "Ramesh Kumar")
        bindRow(R.id.rowScheduledDate, R.drawable.ic_calendar, getString(R.string.label_scheduled_date_time), transaction.date)
        bindRow(R.id.rowDuration, R.drawable.ic_clock, getString(R.string.label_duration), "25 Minutes")

        // Bind Refund Info Box
        requireView().findViewById<TextView>(R.id.tvRefundMethod).text = "Wallet Balance"
        requireView().findViewById<TextView>(R.id.tvRefundDateInfo).text = transaction.refundDate
        requireView().findViewById<TextView>(R.id.tvTransactionIdWidget).text = "RFN" + transaction.idText.takeLast(6)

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