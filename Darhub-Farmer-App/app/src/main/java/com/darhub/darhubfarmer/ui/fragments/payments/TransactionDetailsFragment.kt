package com.darhub.darhubfarmer.ui.fragments.payments

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment

/**
 * TransactionDetailsFragment: Shows full receipt, summary, and telemetry details
 * for a successful transaction.
 * Now connected to the Central Brain (MainRepository).
 */
class TransactionDetailsFragment : Fragment(R.layout.fragment_transaction_details) {

    // Header Views
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvTransactionStatusTop: TextView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvLocationArea: TextView
    private lateinit var tvTotalAmountHeader: TextView
    private lateinit var tvPaidBadge: TextView

    // Payment Summary Views
    private lateinit var tvServiceAmount: TextView
    private lateinit var tvDiscountAmount: TextView
    private lateinit var tvTotalPaid: TextView
    private lateinit var ivPaymentMethodIcon: ImageView
    private lateinit var tvPaymentMethod: TextView
    private lateinit var tvPaidOnDate: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners(view)

        // Fetch transaction ID from arguments and load from the Central Brain
        val transactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"
        loadTransactionData(transactionId)
    }

    private fun initViews(view: View) {
        // Header
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvTransactionStatusTop = view.findViewById(R.id.tvTransactionStatusTop)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)
        tvLocationArea = view.findViewById(R.id.tvLocationArea)
        tvTotalAmountHeader = view.findViewById(R.id.tvTotalAmountHeader)
        tvPaidBadge = view.findViewById(R.id.tvPaidBadge)

        // Summary
        tvServiceAmount = view.findViewById(R.id.tvServiceAmount)
        tvDiscountAmount = view.findViewById(R.id.tvDiscountAmount)
        tvTotalPaid = view.findViewById(R.id.tvTotalPaid)
        ivPaymentMethodIcon = view.findViewById(R.id.ivPaymentMethodIcon)
        tvPaymentMethod = view.findViewById(R.id.tvPaymentMethod)
        tvPaidOnDate = view.findViewById(R.id.tvPaidOnDate)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnViewSprayingReport)?.setOnClickListener {
            val fragment = SprayingReportFragment()
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", tvBookingId.text.toString().removePrefix("Booking ID: "))
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnContactSupport)?.setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Support...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnDownloadInvoice)?.setOnClickListener {
            val fragment = InvoiceFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", tvBookingId.text.toString().replace("Booking ID: ", "").replace("Transaction ID: ", ""))
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }
    }

    private fun loadTransactionData(transactionId: String) {
        val transaction = MainRepository.getTransactionById(transactionId) ?: return
        
        // Bind Header
        ivServiceThumb.setImageResource(transaction.imageRes)
        tvTransactionStatusTop.text = transaction.status
        tvServiceName.text = transaction.title
        tvBookingId.text = transaction.idText
        tvDate.text = transaction.date
        tvLocationArea.text = "Field A • 12.5 Acres" // Mock detail
        tvTotalAmountHeader.text = transaction.amount
        tvPaidBadge.text = transaction.status

        // Bind Summary
        tvServiceAmount.text = transaction.amount
        tvDiscountAmount.text = "- ₹0"
        tvTotalPaid.text = transaction.amount
        tvPaymentMethod.text = transaction.paymentMethod
        tvPaidOnDate.text = transaction.date

        // Use generic icon (Wallet/Card/UPI)
        ivPaymentMethodIcon.setImageResource(R.drawable.ic_wallet)

        // Bind Service Details (Included Rows)
        requireView().findViewById<View>(R.id.rowService).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.ic_leaf)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_service)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "Aero Mark - Rice Spraying"
        }

        requireView().findViewById<View>(R.id.rowDroneType).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.ic_drone_active)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_drone_type)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "Aero Mark X100"
        }

        requireView().findViewById<View>(R.id.rowSpraySolution).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.ic_spray_coverage)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_spray_solution)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "Recommended Mix"
        }

        requireView().findViewById<View>(R.id.rowPilot).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.ic_person_filled)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_pilot)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "Ramesh Kumar"
        }

        requireView().findViewById<View>(R.id.rowDuration).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.ic_clock)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_duration)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "25 Minutes"
        }

        requireView().findViewById<View>(R.id.rowImages).let {
            it.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(R.drawable.img_slider_1)
            it.findViewById<TextView>(R.id.tvDetailLabel).text = getString(R.string.label_images_captured)
            it.findViewById<TextView>(R.id.tvDetailValue).text = "12 Photos"
        }
    }
}