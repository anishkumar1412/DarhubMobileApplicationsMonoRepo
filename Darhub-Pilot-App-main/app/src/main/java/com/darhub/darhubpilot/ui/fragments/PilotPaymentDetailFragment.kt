package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.repository.MissionRepository
import java.text.NumberFormat
import java.util.Locale

class PilotPaymentDetailFragment : Fragment(R.layout.fragment_payment_detail) {

    private lateinit var orderId: String
    private lateinit var currentLedger: MockLedger

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        orderId = arguments?.getString("ORDER_ID") ?: "UNKNOWN"
        currentLedger = fetchLedgerFromBrain(orderId)

        populateLedger(view, currentLedger)
    }

    override fun onResume() {
        super.onResume()
        if (::orderId.isInitialized) {
            currentLedger = fetchLedgerFromBrain(orderId)
            view?.let { populateLedger(it, currentLedger) }
        }
    }

    // ==========================================
    // REGION: THE AUTO-MAPPER
    // ==========================================
    private fun fetchLedgerFromBrain(id: String): MockLedger {
        val order = MissionRepository.getAllOrders().find { it.orderId == id }

        // Safe fallback if order is somehow missing
        if (order == null) return MockLedger(id, 0.0, 0.0, 0.0, "Unknown", 0.0, 0.0, emptyList())

        // 1. Extract Price
        var price = 0.0
        if (!order.payoutAmount.isNullOrEmpty()) {
            price = order.payoutAmount.replace("[^\\d]".toRegex(), "").toDoubleOrNull() ?: 0.0
        } else if (order.cropDetails.contains("₹")) {
            val parts = order.cropDetails.split("₹")
            if (parts.size > 1) {
                price = parts[1].replace("[^\\d]".toRegex(), "").toDoubleOrNull() ?: 0.0
            }
        }

        // 2. Map Status & Financials
        val statusString: String
        val amountPaid: Double
        val outstanding: Double
        val logs = mutableListOf<MockLog>()

        when (order.cardType) {
            OrderType.COMPLETED -> {
                statusString = "Completed"
                amountPaid = price
                outstanding = 0.0
                // Auto-generate a transaction log for the completed order
                logs.add(MockLog(order.date, "Cash/UPI", price, "Pilot", "Final Settlement"))
            }
            OrderType.CANCELLED -> {
                statusString = "Cancelled"
                amountPaid = 0.0
                outstanding = 0.0
            }
            else -> {
                statusString = if (order.cardType == OrderType.PENDING) "Pending" else "Ongoing"
                amountPaid = 0.0
                outstanding = price
            }
        }

        return MockLedger(
            orderId = id,
            totalCost = price,
            amountPaid = amountPaid,
            outstanding = outstanding,
            status = statusString,
            totalCash = amountPaid, // Assuming all paid amounts are cash for now
            totalOnline = 0.0,
            logs = logs
        )
    }

    // ==========================================
    // REGION: UI POPULATION
    // ==========================================
    private fun populateLedger(view: View, data: MockLedger) {
        val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))

        // --- 1. Toolbar & Master Summary Card ---
        view.findViewById<TextView>(R.id.tvPaymentToolbarTitle).text = getString(R.string.title_payment_summary, data.orderId)
        view.findViewById<TextView>(R.id.tvMasterTotalCost).text = getString(R.string.format_currency, format.format(data.totalCost))
        view.findViewById<TextView>(R.id.tvMasterReceived).text = getString(R.string.format_currency, format.format(data.amountPaid))
        view.findViewById<TextView>(R.id.tvMasterOutstanding).text = getString(R.string.format_currency, format.format(data.outstanding))

        val tvStatus = view.findViewById<TextView>(R.id.tvMasterStatus)
        tvStatus.text = getString(R.string.label_status_formatted, data.status)

        val statusColor = when (data.status) {
            "Completed" -> R.color.brand_green
            "Cancelled" -> R.color.status_cancelled
            else -> R.color.status_pending
        }
        tvStatus.backgroundTintList = ContextCompat.getColorStateList(requireContext(), statusColor)

        // --- 2. Totals by Method Card ---
        view.findViewById<TextView>(R.id.tvSummaryTotalCash).text = getString(R.string.format_currency, format.format(data.totalCash))
        view.findViewById<TextView>(R.id.tvSummaryTotalOnline).text = getString(R.string.format_currency, format.format(data.totalOnline))

        // --- 3. Dynamic Tabular Log Card ---
        val table = view.findViewById<TableLayout>(R.id.tablePaymentLogs)
        if (table.childCount > 1) table.removeViews(1, table.childCount - 1)

        if (data.logs.isEmpty()) {
            val emptyRow = TableRow(requireContext()).apply { setPadding(0, 32, 0, 32) }
            val emptyText = TextView(requireContext()).apply {
                text = "No payments recorded yet."
                gravity = Gravity.CENTER
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
            emptyRow.addView(emptyText)
            table.addView(emptyRow)
            return
        }

        for ((index, log) in data.logs.withIndex()) {
            val row = TableRow(requireContext()).apply {
                setPadding(0, 16, 0, 16)
                // FIXED: Using android.graphics.Color to resolve the warning
                setBackgroundColor(if (index % 2 == 0) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#F9F9F9"))
            }

            fun addCell(text: String, isBold: Boolean = false) {
                val tv = TextView(requireContext()).apply {
                    this.text = text
                    this.textSize = 11f
                    this.gravity = Gravity.CENTER
                    this.setPadding(8, 8, 8, 8)
                    this.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                    if (isBold) this.setTypeface(null, android.graphics.Typeface.BOLD)
                }
                row.addView(tv)
            }

            addCell(log.date)
            addCell(log.method)
            addCell(getString(R.string.format_currency, format.format(log.amount)), true)
            addCell(log.receivedBy)
            addCell(log.notes)
            table.addView(row)
        }
    }

    // ==========================================
    // REGION: DATA MODELS
    // ==========================================
    data class MockLog(
        val date: String,
        val method: String,
        val amount: Double,
        val receivedBy: String,
        val notes: String
    )

    data class MockLedger(
        val orderId: String,
        val totalCost: Double,
        val amountPaid: Double,
        val outstanding: Double,
        val status: String,
        val totalCash: Double,
        val totalOnline: Double,
        val logs: List<MockLog>
    )
}