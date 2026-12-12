package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.util.WindowInsetsHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class OrderFilterBottomSheetFragment : BottomSheetDialogFragment() {

    private lateinit var viewModel: MainViewModel

    private var selectedStatus: String? = "To Pay"
    private var selectedDateRange: String? = "Last 30 Days"
    private var selectedPaymentStatus: String? = "Pending"
    private var selectedSortBy: String? = "Newest First"

    var onFilterAppliedListener: ((status: String?, dateRange: String?, paymentStatus: String?, sortBy: String?) -> Unit)? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.bottom_sheet_order_filter, container, false)
        val factory = ViewModelFactory(MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupSelectionClickListeners(view)
        setupActionClickListeners(view)
    }

    private fun setupSelectionClickListeners(view: View) {
        val optToPay = view.findViewById<LinearLayout>(R.id.optToPay)
        val optProcessing = view.findViewById<LinearLayout>(R.id.optProcessing)
        val optShipped = view.findViewById<LinearLayout>(R.id.optShipped)
        val optDelivered = view.findViewById<LinearLayout>(R.id.optDelivered)
        val optCancelled = view.findViewById<LinearLayout>(R.id.optCancelled)

        val chkToPay = view.findViewById<ImageView>(R.id.chkToPay)
        val chkProcessing = view.findViewById<ImageView>(R.id.chkProcessing)
        val chkShipped = view.findViewById<ImageView>(R.id.chkShipped)
        val chkDelivered = view.findViewById<ImageView>(R.id.chkDelivered)
        val chkCancelled = view.findViewById<ImageView>(R.id.chkCancelled)

        val statusOptions = listOf(
            Triple(optToPay, chkToPay, "To Pay"),
            Triple(optProcessing, chkProcessing, "Processing"),
            Triple(optShipped, chkShipped, "Shipped"),
            Triple(optDelivered, chkDelivered, "Delivered"),
            Triple(optCancelled, chkCancelled, "Cancelled")
        )

        fun selectStatus(targetStatus: String) {
            selectedStatus = if (selectedStatus == targetStatus) null else targetStatus
            statusOptions.forEach { (optionLayout, checkIcon, statusName) ->
                val isSelected = selectedStatus == statusName
                optionLayout.setBackgroundResource(
                    if (isSelected) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected
                )
                checkIcon.setImageResource(
                    if (isSelected) R.drawable.ic_check_circle_green else R.drawable.bg_circle_gray
                )
            }
        }

        optToPay?.setOnClickListener { selectStatus("To Pay") }
        optProcessing?.setOnClickListener { selectStatus("Processing") }
        optShipped?.setOnClickListener { selectStatus("Shipped") }
        optDelivered?.setOnClickListener { selectStatus("Delivered") }
        optCancelled?.setOnClickListener { selectStatus("Cancelled") }

        // Date Range Options
        val optLast7Days = view.findViewById<LinearLayout>(R.id.optLast7Days)
        val optLast30Days = view.findViewById<LinearLayout>(R.id.optLast30Days)
        val optLast3Months = view.findViewById<LinearLayout>(R.id.optLast3Months)
        val optCustomDate = view.findViewById<LinearLayout>(R.id.optCustomDate)

        val chkLast7Days = view.findViewById<ImageView>(R.id.chkLast7Days)
        val chkLast30Days = view.findViewById<ImageView>(R.id.chkLast30Days)
        val chkLast3Months = view.findViewById<ImageView>(R.id.chkLast3Months)
        val chkCustomDate = view.findViewById<ImageView>(R.id.chkCustomDate)

        val dateOptions = listOf(
            Triple(optLast7Days, chkLast7Days, "Last 7 Days"),
            Triple(optLast30Days, chkLast30Days, "Last 30 Days"),
            Triple(optLast3Months, chkLast3Months, "Last 3 Months"),
            Triple(optCustomDate, chkCustomDate, "Custom Date")
        )

        fun selectDateRange(targetRange: String) {
            selectedDateRange = if (selectedDateRange == targetRange) null else targetRange
            dateOptions.forEach { (optionLayout, checkIcon, rangeName) ->
                val isSelected = selectedDateRange == rangeName
                optionLayout.setBackgroundResource(
                    if (isSelected) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected
                )
                checkIcon.setImageResource(
                    if (isSelected) R.drawable.ic_check_circle_green else R.drawable.bg_circle_gray
                )
            }
        }

        optLast7Days?.setOnClickListener { selectDateRange("Last 7 Days") }
        optLast30Days?.setOnClickListener { selectDateRange("Last 30 Days") }
        optLast3Months?.setOnClickListener { selectDateRange("Last 3 Months") }
        optCustomDate?.setOnClickListener { selectDateRange("Custom Date") }

        // Payment Status Options
        val optPaid = view.findViewById<LinearLayout>(R.id.optPaid)
        val optPending = view.findViewById<LinearLayout>(R.id.optPending)

        val chkPaid = view.findViewById<ImageView>(R.id.chkPaid)
        val chkPending = view.findViewById<ImageView>(R.id.chkPending)

        fun selectPaymentStatus(targetStatus: String) {
            selectedPaymentStatus = if (selectedPaymentStatus == targetStatus) null else targetStatus
            val isPaid = selectedPaymentStatus == "Paid"
            optPaid?.setBackgroundResource(if (isPaid) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected)
            chkPaid?.setImageResource(if (isPaid) R.drawable.ic_check_circle_green else R.drawable.bg_circle_gray)

            val isPending = selectedPaymentStatus == "Pending"
            optPending?.setBackgroundResource(if (isPending) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected)
            chkPending?.setImageResource(if (isPending) R.drawable.ic_check_circle_green else R.drawable.bg_circle_gray)
        }

        optPaid?.setOnClickListener { selectPaymentStatus("Paid") }
        optPending?.setOnClickListener { selectPaymentStatus("Pending") }

        // Sort By Options
        val optNewestFirst = view.findViewById<LinearLayout>(R.id.optNewestFirst)
        val optOldestFirst = view.findViewById<LinearLayout>(R.id.optOldestFirst)
        val optHighestAmount = view.findViewById<LinearLayout>(R.id.optHighestAmount)
        val optLowestAmount = view.findViewById<LinearLayout>(R.id.optLowestAmount)

        val chkNewestFirst = view.findViewById<ImageView>(R.id.chkNewestFirst)
        val chkOldestFirst = view.findViewById<ImageView>(R.id.chkOldestFirst)
        val chkHighestAmount = view.findViewById<ImageView>(R.id.chkHighestAmount)
        val chkLowestAmount = view.findViewById<ImageView>(R.id.chkLowestAmount)

        val sortOptions = listOf(
            Triple(optNewestFirst, chkNewestFirst, "Newest First"),
            Triple(optOldestFirst, chkOldestFirst, "Oldest First"),
            Triple(optHighestAmount, chkHighestAmount, "Highest Amount"),
            Triple(optLowestAmount, chkLowestAmount, "Lowest Amount")
        )

        fun selectSortBy(targetSort: String) {
            selectedSortBy = if (selectedSortBy == targetSort) null else targetSort
            sortOptions.forEach { (optionLayout, checkIcon, sortName) ->
                val isSelected = selectedSortBy == sortName
                optionLayout.setBackgroundResource(
                    if (isSelected) R.drawable.bg_filter_option_selected else R.drawable.bg_filter_option_unselected
                )
                checkIcon.setImageResource(
                    if (isSelected) R.drawable.ic_check_circle_green else R.drawable.bg_circle_gray
                )
            }
        }

        optNewestFirst?.setOnClickListener { selectSortBy("Newest First") }
        optOldestFirst?.setOnClickListener { selectSortBy("Oldest First") }
        optHighestAmount?.setOnClickListener { selectSortBy("Highest Amount") }
        optLowestAmount?.setOnClickListener { selectSortBy("Lowest Amount") }
    }

    private fun setupActionClickListeners(view: View) {
        view.findViewById<View>(R.id.btnCloseFilter)?.setOnClickListener {
            dismiss()
        }

        view.findViewById<View>(R.id.btnClearAllFilter)?.setOnClickListener {
            selectedStatus = null
            selectedDateRange = null
            selectedPaymentStatus = null
            selectedSortBy = null

            // Refresh UI
            setupSelectionClickListeners(view)
            Toast.makeText(requireContext(), "All filters cleared", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnApplyFilter)?.setOnClickListener {
            onFilterAppliedListener?.invoke(
                selectedStatus,
                selectedDateRange,
                selectedPaymentStatus,
                selectedSortBy
            )
            dismiss()
        }
    }
}
