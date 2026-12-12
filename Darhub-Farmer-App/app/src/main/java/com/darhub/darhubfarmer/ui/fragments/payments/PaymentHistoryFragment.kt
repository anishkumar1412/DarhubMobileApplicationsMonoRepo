package com.darhub.darhubfarmer.ui.fragments.payments

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.TransactionModel
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator

/**
 * PaymentHistoryFragment: A unified dashboard managing all transaction states.
 * Uses a State Machine to toggle UI components and a Smart Adapter to handle varying card designs.
 * Now connected to the Shared AppViewModel (The Central Brain).
 */
class PaymentHistoryFragment : Fragment(R.layout.fragment_payment_history) {

    // --- State Management ---
    enum class PaymentState { ALL, SUCCESSFUL, PENDING, REFUNDED, CANCELLED }
    enum class SortOrder { NONE, A_Z, Z_A }

    private var currentState = PaymentState.ALL
    private var currentSortOrder = SortOrder.NONE
    private var currentSearchQuery = ""
    private var allTransactions: List<TransactionModel> = emptyList()

    // --- The Brain Connection ---
    private lateinit var appViewModel: AppViewModel

    // --- UI References ---
    private lateinit var rvTransactions: RecyclerView
    private lateinit var etSearchTransactions: EditText
    private lateinit var transactionAdapter: SmartTransactionAdapter

    private lateinit var tvNavTitle: TextView
    private lateinit var tvNavSubtitle: TextView
    private lateinit var ivNavIcon: ImageView
    private lateinit var layoutSummaryAll: LinearLayout
    private lateinit var layoutSummarySpecific: LinearLayout
    private lateinit var layoutBottomSummary: LinearLayout

    private lateinit var cardPendingAlert: MaterialCardView
    private lateinit var cardCancelledAlert: MaterialCardView
    private lateinit var cardTrustBanner: MaterialCardView
    private lateinit var cardNeedHelp: MaterialCardView
    private lateinit var cardNeedHelpPending: MaterialCardView
    private lateinit var cardNeedHelpCancelled: MaterialCardView
    private lateinit var tvNeedHelpDesc: TextView

    private lateinit var ivSpecificCountIcon: ImageView
    private lateinit var tvSpecificCountLabel: TextView
    private lateinit var tvSpecificCountValue: TextView
    private lateinit var tvSpecificCountSubLabel: TextView
    private lateinit var ivSpecificAmountIcon: ImageView
    private lateinit var tvSpecificAmountLabel: TextView
    private lateinit var tvSpecificAmountValue: TextView
    private lateinit var tvSpecificAmountSubLabel: TextView

    private lateinit var chipAll: LinearLayout
    private lateinit var chipSuccessful: LinearLayout
    private lateinit var chipPending: LinearLayout
    private lateinit var chipRefunded: LinearLayout
    private lateinit var chipCancelled: LinearLayout

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Connect to the Shared Central Brain (Activity Scope)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        
        initViews(view)
        setupRecyclerView()
        setupClickListeners(view)
        setupSearchListener()
        setupObservers()

        // Initialize with default state
        updateUIForState(PaymentState.ALL)
    }

    private fun setupObservers() {
        // Automatically refresh UI when the brain's data changes
        appViewModel.transactions.observe(viewLifecycleOwner) { transactions ->
            allTransactions = transactions
            applySearchAndFilter()
        }
        
        appViewModel.walletBalance.observe(viewLifecycleOwner) { balance ->
            view?.findViewById<TextView>(R.id.tvWalletBalance)?.text = balance
        }
    }

    private fun initViews(view: View) {
        rvTransactions = view.findViewById(R.id.rvTransactions)
        etSearchTransactions = view.findViewById(R.id.etSearchTransactions)

        tvNavTitle = view.findViewById(R.id.tvNavTitle)
        tvNavSubtitle = view.findViewById(R.id.tvNavSubtitle)
        ivNavIcon = view.findViewById(R.id.ivNavIcon)

        layoutSummaryAll = view.findViewById(R.id.layoutSummaryAll)
        layoutSummarySpecific = view.findViewById(R.id.layoutSummarySpecific)
        layoutBottomSummary = view.findViewById(R.id.layoutBottomSummary)

        cardPendingAlert = view.findViewById(R.id.cardPendingAlert)
        cardCancelledAlert = view.findViewById(R.id.cardCancelledAlert)
        cardTrustBanner = view.findViewById(R.id.cardTrustBanner)
        cardNeedHelp = view.findViewById(R.id.cardNeedHelp)
        cardNeedHelpPending = view.findViewById(R.id.cardNeedHelpPending)
        cardNeedHelpCancelled = view.findViewById(R.id.cardNeedHelpCancelled)
        tvNeedHelpDesc = view.findViewById(R.id.tvNeedHelpDesc)

        ivSpecificCountIcon = view.findViewById(R.id.ivSpecificCountIcon)
        tvSpecificCountLabel = view.findViewById(R.id.tvSpecificCountLabel)
        tvSpecificCountValue = view.findViewById(R.id.tvSpecificCountValue)
        tvSpecificCountSubLabel = view.findViewById(R.id.tvSpecificCountSubLabel)

        ivSpecificAmountIcon = view.findViewById(R.id.ivSpecificAmountIcon)
        tvSpecificAmountLabel = view.findViewById(R.id.tvSpecificAmountLabel)
        tvSpecificAmountValue = view.findViewById(R.id.tvSpecificAmountValue)
        tvSpecificAmountSubLabel = view.findViewById(R.id.tvSpecificAmountSubLabel)

        chipAll = view.findViewById(R.id.chipAll)
        chipSuccessful = view.findViewById(R.id.chipSuccessful)
        chipPending = view.findViewById(R.id.chipPending)
        chipRefunded = view.findViewById(R.id.chipRefunded)
        chipCancelled = view.findViewById(R.id.chipCancelled)
    }

    private fun setupRecyclerView() {
        // Data now flows from the Central Brain
        allTransactions = appViewModel.transactions.value ?: emptyList()

        transactionAdapter = SmartTransactionAdapter(allTransactions, currentState) { clickedItem ->
            val bundle = Bundle()
            val extractedId = clickedItem.idText.replace("Booking ID: ", "").replace("Transaction ID: ", "")
            bundle.putString("TRANSACTION_ID", extractedId)

            when {
                (clickedItem.status == "Paid" || clickedItem.status == "Success") && !clickedItem.isWallet -> {
                    val detailsFragment = TransactionDetailsFragment()
                    detailsFragment.arguments = bundle
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, detailsFragment)
                        .addToBackStack(null).commit()
                }
                (clickedItem.status == "Pending" || clickedItem.status == "Payment Pending") && !clickedItem.isWallet -> {
                    val pendingFragment = PendingTransactionDetailsFragment()
                    pendingFragment.arguments = bundle
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, pendingFragment)
                        .addToBackStack(null).commit()
                }
                clickedItem.status == "Refunded" && !clickedItem.isWallet -> {
                    val refundFragment = RefundDetailsFragment()
                    refundFragment.arguments = bundle
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, refundFragment)
                        .addToBackStack(null).commit()
                }
                clickedItem.status == "Cancelled" && !clickedItem.isWallet -> {
                    val cancelledFragment = CancelledTransactionDetailsFragment()
                    cancelledFragment.arguments = bundle
                    requireActivity().supportFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, cancelledFragment)
                        .addToBackStack(null).commit()
                }
                else -> {
                    Toast.makeText(requireContext(), "Viewing: ${clickedItem.title}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        rvTransactions.layoutManager = LinearLayoutManager(requireContext())
        rvTransactions.adapter = transactionAdapter
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnFilter)?.setOnClickListener { showFilterMenu(it) }

        chipAll.setOnClickListener { updateUIForState(PaymentState.ALL) }
        chipSuccessful.setOnClickListener { updateUIForState(PaymentState.SUCCESSFUL) }
        chipPending.setOnClickListener { updateUIForState(PaymentState.PENDING) }
        chipRefunded.setOnClickListener { updateUIForState(PaymentState.REFUNDED) }
        chipCancelled.setOnClickListener { updateUIForState(PaymentState.CANCELLED) }
    }

    private fun setupSearchListener() {
        etSearchTransactions.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentSearchQuery = s.toString().trim()
                applySearchAndFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showFilterMenu(anchorView: View) {
        val popup = PopupMenu(requireContext(), anchorView)
        popup.menu.add(0, 1, 0, "Sort A to Z")
        popup.menu.add(0, 2, 1, "Sort Z to A")
        popup.menu.add(0, 3, 2, "Clear Filter")

        popup.setOnMenuItemClickListener { item ->
            currentSortOrder = when (item.itemId) {
                1 -> SortOrder.A_Z
                2 -> SortOrder.Z_A
                else -> SortOrder.NONE
            }
            applySearchAndFilter()
            true
        }
        popup.show()
    }

    // ==========================================
    // UI STATE MACHINE
    // ==========================================

    @SuppressLint("SetTextI18n")
    private fun updateUIForState(newState: PaymentState) {
        currentState = newState

        resetChipStyles()

        // Reset visibility
        cardPendingAlert.visibility = View.GONE
        cardCancelledAlert.visibility = View.GONE
        cardTrustBanner.visibility = View.GONE
        cardNeedHelp.visibility = View.GONE
        cardNeedHelpPending.visibility = View.GONE
        cardNeedHelpCancelled.visibility = View.GONE
        tvNavSubtitle.text = getString(R.string.subtitle_payment_history)
        tvNeedHelpDesc.text = getString(R.string.desc_need_help)

        when (currentState) {
            PaymentState.ALL -> {
                setChipActive(chipAll, R.color.brand_green)
                tvNavTitle.text = getString(R.string.title_payment_history)
                ivNavIcon.setImageResource(R.drawable.ic_leaf)

                layoutSummaryAll.visibility = View.VISIBLE
                layoutBottomSummary.visibility = View.VISIBLE
                layoutSummarySpecific.visibility = View.GONE
                cardNeedHelp.visibility = View.VISIBLE
            }
            PaymentState.SUCCESSFUL -> {
                setChipActive(chipSuccessful, R.color.brand_green)
                tvNavTitle.text = "Successful Payments"
                ivNavIcon.setImageResource(R.drawable.ic_check_circle_green)

                configureSpecificSummary("Total Successful", "18", "Transactions", "Total Amount Paid", "₹8,600", "Amount", R.drawable.ic_check_circle_green, R.drawable.ic_calendar)
                cardTrustBanner.visibility = View.VISIBLE
            }
            PaymentState.PENDING -> {
                setChipActive(chipPending, R.color.brand_orange)
                tvNavTitle.text = "Pending Payments"
                ivNavIcon.setImageResource(R.drawable.ic_clock)

                configureSpecificSummary("Pending Transactions", "3", "Transactions", "Pending Amount", "₹4,200", "Amount", R.drawable.ic_clock, R.drawable.ic_rupee)
                cardPendingAlert.visibility = View.VISIBLE
                cardNeedHelpPending.visibility = View.VISIBLE
            }
            PaymentState.REFUNDED -> {
                setChipActive(chipRefunded, R.color.brand_blue)
                tvNavTitle.text = "Refund History"
                ivNavIcon.setImageResource(R.drawable.ic_refresh)

                configureSpecificSummary("Total Refunded", "₹2,500", "Amount Refunded", "Refund Count", "4", "Transactions", R.drawable.ic_rupee, R.drawable.ic_clipboard)
                tvNeedHelpDesc.text = getString(R.string.footer_refund_help_desc)
                cardNeedHelp.visibility = View.VISIBLE
            }
            PaymentState.CANCELLED -> {
                setChipActive(chipCancelled, R.color.brand_red)
                tvNavTitle.text = "Cancelled Transactions"
                ivNavIcon.setImageResource(R.drawable.ic_close)

                configureSpecificSummary("Cancelled Orders", "5", "Orders", "Total Cancelled Value", "₹7,500", "Amount", R.drawable.ic_close, R.drawable.ic_rupee)
                cardCancelledAlert.visibility = View.VISIBLE
                cardNeedHelpCancelled.visibility = View.VISIBLE
            }
        }
        applySearchAndFilter()
    }

    private fun configureSpecificSummary(label1: String, val1: String, sub1: String, label2: String, val2: String, sub2: String, icon1: Int, icon2: Int) {
        layoutSummaryAll.visibility = View.GONE
        layoutBottomSummary.visibility = View.GONE
        layoutSummarySpecific.visibility = View.VISIBLE

        tvSpecificCountLabel.text = label1
        tvSpecificCountValue.text = val1
        tvSpecificCountSubLabel.text = sub1
        ivSpecificCountIcon.setImageResource(icon1)

        tvSpecificAmountLabel.text = label2
        tvSpecificAmountValue.text = val2
        tvSpecificAmountSubLabel.text = sub2
        ivSpecificAmountIcon.setImageResource(icon2)
    }

    private fun resetChipStyles() {
        val inactiveBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_searched_outlined)
        val inactiveTextColor = ContextCompat.getColor(requireContext(), R.color.black)
        val inactiveBadgeColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)

        val iconColors = mapOf(
            R.id.chipSuccessful to R.color.brand_green,
            R.id.chipPending to R.color.brand_orange,
            R.id.chipRefunded to R.color.brand_blue,
            R.id.chipCancelled to R.color.brand_red
        )

        listOf(chipAll, chipSuccessful, chipPending, chipRefunded, chipCancelled).forEach { chip ->
            chip.background = inactiveBg
            chip.backgroundTintList = null

            if (chip == chipAll) {
                (chip.getChildAt(0) as TextView).setTextColor(inactiveTextColor)
                (chip.getChildAt(1) as TextView).apply {
                    setTextColor(inactiveBadgeColor)
                    backgroundTintList = null
                }
            } else {
                val icon = chip.getChildAt(0) as ImageView
                val tvText = chip.getChildAt(1) as TextView
                val tvBadge = chip.getChildAt(2) as TextView

                icon.setColorFilter(ContextCompat.getColor(requireContext(), iconColors[chip.id] ?: R.color.text_secondary))
                tvText.setTextColor(inactiveTextColor)
                tvBadge.setTextColor(inactiveBadgeColor)
                tvBadge.backgroundTintList = null
            }
        }
    }

    private fun setChipActive(chip: LinearLayout, colorRes: Int) {
        val activeBg = ContextCompat.getDrawable(requireContext(), R.drawable.bg_dialog_rounded)
        val activeColor = ContextCompat.getColor(requireContext(), colorRes)
        val whiteColor = ContextCompat.getColor(requireContext(), R.color.white)

        chip.background = activeBg
        chip.backgroundTintList = android.content.res.ColorStateList.valueOf(activeColor)

        if (chip == chipAll) {
            (chip.getChildAt(0) as TextView).setTextColor(whiteColor)
            (chip.getChildAt(1) as TextView).apply {
                setTextColor(activeColor)
                backgroundTintList = android.content.res.ColorStateList.valueOf(whiteColor)
            }
        } else {
            (chip.getChildAt(0) as ImageView).setColorFilter(whiteColor)
            (chip.getChildAt(1) as TextView).setTextColor(whiteColor)
            (chip.getChildAt(2) as TextView).apply {
                setTextColor(activeColor)
                backgroundTintList = android.content.res.ColorStateList.valueOf(whiteColor)
            }
        }
    }

    private fun applySearchAndFilter() {
        var filteredList = when (currentState) {
            PaymentState.ALL -> allTransactions
            PaymentState.SUCCESSFUL -> allTransactions.filter { it.status == "Paid" || it.status == "Success" }
            PaymentState.PENDING -> allTransactions.filter { it.status == "Pending" || it.status == "Payment Pending" }
            PaymentState.REFUNDED -> allTransactions.filter { it.status == "Refunded" }
            PaymentState.CANCELLED -> allTransactions.filter { it.status == "Cancelled" }
        }

        if (currentSearchQuery.isNotEmpty()) {
            filteredList = filteredList.filter {
                it.title.contains(currentSearchQuery, ignoreCase = true) ||
                        it.idText.contains(currentSearchQuery, ignoreCase = true)
            }
        }

        filteredList = when (currentSortOrder) {
            SortOrder.A_Z -> filteredList.sortedBy { it.title }
            SortOrder.Z_A -> filteredList.sortedByDescending { it.title }
            SortOrder.NONE -> filteredList
        }

        transactionAdapter.updateList(filteredList, currentState)
    }

    // ==========================================
    // ADAPTER
    // ==========================================

    inner class SmartTransactionAdapter(
        private var transactions: List<TransactionModel>,
        private var activeState: PaymentState,
        private val onClick: (TransactionModel) -> Unit
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private val TYPE_NORMAL = 0
        private val TYPE_SUCCESS = 1
        private val TYPE_PENDING = 2
        private val TYPE_REFUNDED = 3
        private val TYPE_CANCELLED = 4

        override fun getItemViewType(position: Int): Int {
            return when (activeState) {
                PaymentState.SUCCESSFUL -> TYPE_SUCCESS
                PaymentState.PENDING -> TYPE_PENDING
                PaymentState.REFUNDED -> TYPE_REFUNDED
                PaymentState.CANCELLED -> TYPE_CANCELLED
                else -> TYPE_NORMAL
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            return when (viewType) {
                TYPE_SUCCESS -> SuccessfulViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction_successful, parent, false))
                TYPE_PENDING -> PendingViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction_pending, parent, false))
                TYPE_REFUNDED -> RefundedViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction_refunded, parent, false))
                TYPE_CANCELLED -> CancelledViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction_cancelled, parent, false))
                else -> NormalViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_transaction, parent, false))
            }
        }

        @SuppressLint("SetTextI18n")
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val item = transactions[position]

            when (holder) {
                is NormalViewHolder -> bindBase(holder.tvTitle, holder.tvId, holder.ivIdIcon, holder.tvDate, holder.tvAmount, holder.tvStatus, holder.ivStatusIcon, holder.ivThumb, item)
                is SuccessfulViewHolder -> {
                    bindBase(holder.tvTitle, holder.tvId, holder.ivIdIcon, holder.tvDate, holder.tvAmount, holder.tvStatus, null, holder.ivThumb, item)
                    holder.tvPaymentMethod.text = item.paymentMethod
                    holder.btnDownload.text = item.downloadText
                    holder.btnDownload.setOnClickListener {
                        val fragment = com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment()
                        val bundle = Bundle()
                        bundle.putString("TRANSACTION_ID", item.idText.replace("Booking ID: ", "").replace("Transaction ID: ", ""))
                        fragment.arguments = bundle
                        requireActivity().supportFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, fragment)
                            .addToBackStack(null).commit()
                    }
                }
                is PendingViewHolder -> {
                    bindBase(holder.tvTitle, holder.tvId, holder.ivIdIcon, holder.tvDate, holder.tvAmount, holder.tvStatus, null, holder.ivThumb, item)
                    holder.tvProgressPercent.text = "${item.progress}%"
                    holder.progressPayment.progress = item.progress
                    holder.btnCompletePayment.setOnClickListener { onClick(item) }
                }
                is RefundedViewHolder -> {
                    bindBase(holder.tvTitle, holder.tvId, holder.ivIdIcon, holder.tvDate, holder.tvAmount, holder.tvStatus, holder.ivStatusIcon, holder.ivThumb, item)
                    holder.tvOriginalAmount.text = item.originalAmount
                    holder.tvRefundDate.text = item.refundDate
                    holder.tvRefundMethod.text = item.paymentMethod
                    holder.tvTimelineRequestedDate.text = item.requestedDate
                    holder.tvTimelineApprovedDate.text = item.approvedDate
                    holder.tvTimelineRefundedDate.text = item.refundedDate
                    holder.btnDownloadReceipt.setOnClickListener {
                        val fragment = com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment()
                        val bundle = Bundle()
                        bundle.putString("TRANSACTION_ID", item.idText.replace("Booking ID: ", "").replace("Transaction ID: ", ""))
                        fragment.arguments = bundle
                        requireActivity().supportFragmentManager.beginTransaction()
                            .replace(R.id.fragmentContainer, fragment)
                            .addToBackStack(null).commit()
                    }

                    // Route to Refunded Details by passing the click directly back to the Fragment
                    holder.btnViewDetails.setOnClickListener { onClick(item) }
                }
                is CancelledViewHolder -> {
                    bindBase(holder.tvTitle, holder.tvId, holder.ivIdIcon, holder.tvDate, holder.tvAmount, holder.tvStatus, null, holder.ivThumb, item)
                    holder.tvCancellationFee.text = item.cancellationFee
                    holder.tvRefundAmount.text = item.refundAmount
                    holder.tvCancelReason.text = item.cancelReason
                    holder.tvCancelledOn.text = item.cancelledOn

                    // Route to Cancelled Details by passing the click directly back to the Fragment
                    holder.btnViewDetails.setOnClickListener { onClick(item) }

                    holder.btnRebookService.setOnClickListener { Toast.makeText(requireContext(), "Rebooking ${item.title}", Toast.LENGTH_SHORT).show() }
                }
            }

            // Clicking the card itself also triggers the routing
            holder.itemView.setOnClickListener { onClick(item) }
        }

        private fun bindBase(tvTitle: TextView, tvId: TextView, ivIdIcon: ImageView, tvDate: TextView, tvAmount: TextView, tvStatus: TextView, ivStatusIcon: ImageView?, ivThumb: ImageView, item: TransactionModel) {
            tvTitle.text = item.title
            tvId.text = item.idText
            ivIdIcon.setImageResource(item.idIcon)
            tvDate.text = item.date
            tvAmount.text = item.amount

            if (item.amount.contains("-")) tvAmount.setTextColor(Color.parseColor("#D32F2F"))
            else if (item.amount.contains("+")) tvAmount.setTextColor(Color.parseColor("#4CAF50"))
            else tvAmount.setTextColor(Color.BLACK)

            tvStatus.text = item.status
            val parsedColor = Color.parseColor(item.statusColor)
            tvStatus.setTextColor(parsedColor)

            ivStatusIcon?.setImageResource(item.statusIcon)
            ivStatusIcon?.setColorFilter(parsedColor)

            ivThumb.setImageResource(item.imageRes)
            if (item.isWallet) {
                ivThumb.scaleType = ImageView.ScaleType.CENTER_INSIDE
                ivThumb.setColorFilter(Color.parseColor("#4CAF50"))
            } else {
                ivThumb.scaleType = ImageView.ScaleType.CENTER_CROP
                ivThumb.clearColorFilter()
            }
        }

        override fun getItemCount() = transactions.size

        @SuppressLint("NotifyDataSetChanged")
        fun updateList(newList: List<TransactionModel>, newState: PaymentState) {
            transactions = newList
            activeState = newState
            notifyDataSetChanged()
        }

        inner class NormalViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivThumb: ImageView = view.findViewById(R.id.ivTransactionThumb)
            val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
            val ivIdIcon: ImageView = view.findViewById(R.id.ivIdIcon)
            val tvId: TextView = view.findViewById(R.id.tvTransactionId)
            val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
            val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
            val ivStatusIcon: ImageView = view.findViewById(R.id.ivStatusIcon)
            val tvStatus: TextView = view.findViewById(R.id.tvTransactionStatus)
        }

        inner class SuccessfulViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivThumb: ImageView = view.findViewById(R.id.ivTransactionThumb)
            val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
            val ivIdIcon: ImageView = view.findViewById(R.id.ivIdIcon)
            val tvId: TextView = view.findViewById(R.id.tvTransactionId)
            val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
            val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
            val tvStatus: TextView = view.findViewById(R.id.tvTransactionStatus)
            val tvPaymentMethod: TextView = view.findViewById(R.id.tvPaymentMethod)
            val btnDownload: MaterialButton = view.findViewById(R.id.btnDownload)
        }

        inner class PendingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivThumb: ImageView = view.findViewById(R.id.ivTransactionThumb)
            val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
            val ivIdIcon: ImageView = view.findViewById(R.id.ivIdIcon)
            val tvId: TextView = view.findViewById(R.id.tvTransactionId)
            val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
            val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
            val tvStatus: TextView = view.findViewById(R.id.tvTransactionStatus)
            val tvProgressPercent: TextView = view.findViewById(R.id.tvProgressPercent)
            val progressPayment: LinearProgressIndicator = view.findViewById(R.id.progressPayment)
            val btnCompletePayment: MaterialButton = view.findViewById(R.id.btnCompletePayment)
        }

        inner class RefundedViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivThumb: ImageView = view.findViewById(R.id.ivTransactionThumb)
            val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
            val ivIdIcon: ImageView = view.findViewById(R.id.ivIdIcon)
            val tvId: TextView = view.findViewById(R.id.tvTransactionId)
            val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
            val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
            val tvStatus: TextView = view.findViewById(R.id.tvTransactionStatus)
            val ivStatusIcon: ImageView = view.findViewById(R.id.ivStatusIcon)

            val tvOriginalAmount: TextView = view.findViewById(R.id.tvOriginalAmount)
            val tvRefundDate: TextView = view.findViewById(R.id.tvRefundDate)
            val tvRefundMethod: TextView = view.findViewById(R.id.tvRefundMethod)
            val tvTimelineRequestedDate: TextView = view.findViewById(R.id.tvTimelineRequestedDate)
            val tvTimelineApprovedDate: TextView = view.findViewById(R.id.tvTimelineApprovedDate)
            val tvTimelineRefundedDate: TextView = view.findViewById(R.id.tvTimelineRefundedDate)
            val btnViewDetails: MaterialButton = view.findViewById(R.id.btnViewDetails)
            val btnDownloadReceipt: MaterialButton = view.findViewById(R.id.btnDownloadReceipt)
        }

        inner class CancelledViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivThumb: ImageView = view.findViewById(R.id.ivTransactionThumb)
            val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
            val ivIdIcon: ImageView = view.findViewById(R.id.ivIdIcon)
            val tvId: TextView = view.findViewById(R.id.tvTransactionId)
            val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
            val tvAmount: TextView = view.findViewById(R.id.tvTransactionAmount)
            val tvStatus: TextView = view.findViewById(R.id.tvTransactionStatus)

            val tvCancellationFee: TextView = view.findViewById(R.id.tvCancellationFee)
            val tvRefundAmount: TextView = view.findViewById(R.id.tvRefundAmount)
            val tvCancelReason: TextView = view.findViewById(R.id.tvCancelReason)
            val tvCancelledOn: TextView = view.findViewById(R.id.tvCancelledOn)

            val btnViewDetails: MaterialButton = view.findViewById(R.id.btnViewDetails)
            val btnRebookService: MaterialButton = view.findViewById(R.id.btnRebookService)
        }
    }
}