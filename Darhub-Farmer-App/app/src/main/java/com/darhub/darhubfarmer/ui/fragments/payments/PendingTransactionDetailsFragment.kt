package com.darhub.darhubfarmer.ui.fragments.payments

import android.graphics.Paint
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout // Added missing import
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel

/**
 * PendingTransactionDetailsFragment: Manages the detailed tracking view for incomplete payment items.
 * Connected to the Central Brain (AppViewModel) for real-time coupon calculations.
 */
class PendingTransactionDetailsFragment : Fragment(R.layout.fragment_pending_transaction_details) {

    private lateinit var appViewModel: AppViewModel
    private var currentTransactionId: String = ""

    // Header Views
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvBookingId: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvOriginalAmountHeader: TextView
    private lateinit var tvTotalAmountHeader: TextView

    // Coupon Views
    private lateinit var layoutCouponInput: LinearLayout
    private lateinit var etCouponCode: EditText
    private lateinit var btnApplyCoupon: TextView

    private lateinit var layoutCouponSuccess: LinearLayout
    private lateinit var tvAppliedCouponCode: TextView
    private lateinit var tvCouponSavingsText: TextView
    private lateinit var btnRemoveCoupon: TextView

    // Summary Views
    private lateinit var tvServiceAmount: TextView
    private lateinit var layoutDiscountRow: RelativeLayout
    private lateinit var tvDiscountLabel: TextView
    private lateinit var tvDiscountAmount: TextView
    private lateinit var tvTotalPayable: TextView
    private lateinit var tvAmountDue: TextView // Added missing view
    private lateinit var layoutSavingsBanner: LinearLayout
    private lateinit var tvSavingsGreenBanner: TextView

    // Customer Views
    private lateinit var ivCustomer: ImageView
    private lateinit var tvCustomerName: TextView
    private lateinit var tvCustomerPhone: TextView
    private lateinit var tvCustomerLocation: TextView

    // Bottom Action
    private lateinit var btnPayNowSticky: com.google.android.material.button.MaterialButton

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupClickListeners(view)

        currentTransactionId = arguments?.getString("TRANSACTION_ID") ?: "BK250522001"
        loadPendingTransactionData(currentTransactionId)
        observeViewModel()
    }

    private fun initViews(view: View) {
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvBookingId = view.findViewById(R.id.tvBookingId)
        tvDate = view.findViewById(R.id.tvDate)

        tvOriginalAmountHeader = view.findViewById(R.id.tvOriginalAmountHeader)
        tvOriginalAmountHeader.paintFlags = tvOriginalAmountHeader.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        tvTotalAmountHeader = view.findViewById(R.id.tvTotalAmountHeader)

        layoutCouponInput = view.findViewById(R.id.layoutCouponInput)
        etCouponCode = view.findViewById(R.id.etCouponCode)
        btnApplyCoupon = view.findViewById(R.id.btnApplyCoupon)

        layoutCouponSuccess = view.findViewById(R.id.layoutCouponSuccess)
        tvAppliedCouponCode = view.findViewById(R.id.tvAppliedCouponCode)
        tvCouponSavingsText = view.findViewById(R.id.tvCouponSavingsText)
        btnRemoveCoupon = view.findViewById(R.id.btnRemoveCoupon)

        tvServiceAmount = view.findViewById(R.id.tvServiceAmount)
        layoutDiscountRow = view.findViewById(R.id.layoutDiscountRow)
        tvDiscountLabel = view.findViewById(R.id.tvDiscountLabel)
        tvDiscountAmount = view.findViewById(R.id.tvDiscountAmount)
        tvTotalPayable = view.findViewById(R.id.tvTotalPayable)
        tvAmountDue = view.findViewById(R.id.tvAmountDue) // Initialized

        layoutSavingsBanner = view.findViewById(R.id.layoutSavingsBanner)
        tvSavingsGreenBanner = view.findViewById(R.id.tvSavingsGreenBanner)

        ivCustomer = view.findViewById(R.id.ivCustomer)
        tvCustomerName = view.findViewById(R.id.tvCustomerName)
        tvCustomerPhone = view.findViewById(R.id.tvCustomerPhone)
        tvCustomerLocation = view.findViewById(R.id.tvCustomerLocation)

        btnPayNowSticky = view.findViewById(R.id.btnPayNowSticky)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }

        btnApplyCoupon.setOnClickListener {
            val code = etCouponCode.text.toString().trim()
            if (code.isNotEmpty()) {
                val success = appViewModel.applyCouponToPending(code)
                if (!success) Toast.makeText(requireContext(), "Invalid Coupon Code", Toast.LENGTH_SHORT).show()
            }
        }

        btnRemoveCoupon.setOnClickListener {
            appViewModel.removeCouponFromPending()
            etCouponCode.text.clear()
        }

        view.findViewById<View>(R.id.btnCancelOrder)?.setOnClickListener {
            Toast.makeText(requireContext(), "Order cancellation workflow opened", Toast.LENGTH_SHORT).show()
        }

        val payAction = View.OnClickListener {
            val fragment = MakePaymentFragment()
            val bundle = Bundle()
            bundle.putString("TRANSACTION_ID", currentTransactionId)
            fragment.arguments = bundle

            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnPayNowBanner)?.setOnClickListener(payAction)
        btnPayNowSticky.setOnClickListener(payAction)
    }

    private fun loadPendingTransactionData(transactionId: String) {
        val transaction = MainRepository.getTransactionById(transactionId) ?: return

        appViewModel.initPendingTransaction(transaction.amount)

        ivServiceThumb.setImageResource(transaction.imageRes)
        tvServiceName.text = transaction.title
        tvBookingId.text = transaction.idText
        tvDate.text = transaction.date

        bindRow(R.id.rowService, R.drawable.ic_leaf, getString(R.string.label_service), "Aero Mark - Rice Spraying")
        bindRow(R.id.rowDroneType, R.drawable.ic_drone_active, getString(R.string.label_drone_type), getString(R.string.mock_drone_type))
        bindRow(R.id.rowSpraySolution, R.drawable.ic_spray_coverage, getString(R.string.label_spray_solution), getString(R.string.mock_spray_solution))
        bindRow(R.id.rowAppRate, R.drawable.ic_refresh, getString(R.string.label_application_rate), getString(R.string.mock_app_rate))
        bindRow(R.id.rowField, R.drawable.ic_location_pin, getString(R.string.label_field), getString(R.string.mock_field_area))
        bindRow(R.id.rowPilot, R.drawable.ic_person_filled, getString(R.string.label_pilot), getString(R.string.mock_pilot_name))
        bindRow(R.id.rowDuration, R.drawable.ic_clock, getString(R.string.label_duration), getString(R.string.mock_duration))
        bindRow(R.id.rowScheduledDate, R.drawable.ic_calendar, getString(R.string.label_scheduled_date_time), transaction.date)

        ivCustomer.setImageResource(R.drawable.person_1)
        tvCustomerName.text = getString(R.string.mock_customer_name)
        tvCustomerPhone.text = getString(R.string.mock_customer_phone)
        tvCustomerLocation.text = getString(R.string.mock_customer_loc)
    }

    private fun observeViewModel() {
        appViewModel.pendingBaseAmount.observe(viewLifecycleOwner) { amt ->
            val formatted = getString(R.string.dynamic_rupee_format, amt)
            tvServiceAmount.text = formatted
            tvOriginalAmountHeader.text = formatted
        }

        appViewModel.pendingDiscountAmount.observe(viewLifecycleOwner) { discount ->
            val formattedDiscount = getString(R.string.dynamic_discount_format, discount)
            tvDiscountAmount.text = formattedDiscount

            if (discount > 0) {
                layoutCouponInput.visibility = View.GONE
                layoutCouponSuccess.visibility = View.VISIBLE
                layoutDiscountRow.visibility = View.VISIBLE
                layoutSavingsBanner.visibility = View.VISIBLE
                tvOriginalAmountHeader.visibility = View.VISIBLE

                val code = appViewModel.appliedCoupon.value ?: "COUPON"
                tvAppliedCouponCode.text = code
                tvDiscountLabel.text = getString(R.string.label_discount_applied, code)

                val cleanDiscountStr = formattedDiscount.replace("- ", "")
                tvCouponSavingsText.text = getString(R.string.msg_coupon_saved, cleanDiscountStr)
                tvSavingsGreenBanner.text = getString(R.string.msg_saving_green_text, cleanDiscountStr)
            } else {
                layoutCouponInput.visibility = View.VISIBLE
                layoutCouponSuccess.visibility = View.GONE
                layoutDiscountRow.visibility = View.GONE
                layoutSavingsBanner.visibility = View.GONE
                tvOriginalAmountHeader.visibility = View.GONE
            }
        }

        appViewModel.pendingTotalPayable.observe(viewLifecycleOwner) { total ->
            val formattedTotal = getString(R.string.dynamic_rupee_format, total)
            tvTotalAmountHeader.text = formattedTotal
            tvTotalPayable.text = formattedTotal
            tvAmountDue.text = formattedTotal // Updated red text
            btnPayNowSticky.text = getString(R.string.action_pay_now_amount, formattedTotal)
        }
    }

    private fun bindRow(rowId: Int, iconRes: Int, label: String, value: String) {
        view?.findViewById<View>(rowId)?.let { row ->
            row.findViewById<ImageView>(R.id.ivDetailIcon).setImageResource(iconRes)
            row.findViewById<TextView>(R.id.tvDetailLabel).text = label
            row.findViewById<TextView>(R.id.tvDetailValue).text = value
        }
    }
}