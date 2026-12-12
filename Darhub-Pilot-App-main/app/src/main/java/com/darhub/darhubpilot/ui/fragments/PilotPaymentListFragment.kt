package com.darhub.darhubpilot.ui.fragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.repository.MissionRepository
import java.text.NumberFormat
import java.util.Locale

class PilotPaymentListFragment : Fragment(R.layout.fragment_payment_list) {

    private lateinit var adapter: PilotPaymentAdapter
    private var allOrders: List<PaymentListItem> = listOf()
    private lateinit var filterType: String

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        filterType = arguments?.getString("FILTER_TYPE") ?: "SETTLED"
        val tvTitle = view.findViewById<TextView>(R.id.tvListTitle)

        // Set the UI Title
        when (filterType) {
            "SETTLED" -> tvTitle.text = getString(R.string.title_settled_payments)
            "PENDING" -> tvTitle.text = getString(R.string.title_pending_payments)
            "CANCELLED" -> tvTitle.text = getString(R.string.title_cancelled_payments)
        }

        // Fetch and map data from the Central Brain
        allOrders = fetchAndFilterPaymentsFromBrain(filterType)

        setupRecyclerView(view)
        setupSearch(view)
    }

    /**
     * Ensures the list stays fresh if the pilot navigates back from a detail screen
     */
    override fun onResume() {
        super.onResume()
        if (::filterType.isInitialized && ::adapter.isInitialized) {
            allOrders = fetchAndFilterPaymentsFromBrain(filterType)

            // Re-apply search filter if there's text in the search bar
            val etSearch = view?.findViewById<EditText>(R.id.etSearchOrder)
            val currentQuery = etSearch?.text?.toString()?.trim()?.lowercase() ?: ""

            if (currentQuery.isNotEmpty()) {
                val filtered = allOrders.filter { it.orderId.lowercase().contains(currentQuery) }
                adapter.updateList(filtered)
            } else {
                adapter.updateList(allOrders)
            }
        }
    }

    // ==========================================
    // REGION: THE AUTO-MAPPER
    // ==========================================
    private fun fetchAndFilterPaymentsFromBrain(filter: String): List<PaymentListItem> {
        val allRepositoryOrders = MissionRepository.getAllOrders()

        // 1. Filter the raw orders based on the tab clicked
        val filteredOrders = when (filter) {
            "SETTLED" -> allRepositoryOrders.filter { it.cardType == OrderType.COMPLETED }
            "CANCELLED" -> allRepositoryOrders.filter { it.cardType == OrderType.CANCELLED }
            else -> allRepositoryOrders.filter {
                it.cardType == OrderType.PENDING || it.cardType == OrderType.ACTIVE || it.cardType == OrderType.UPCOMING
            }
        }

        // Helper to extract the price safely
        fun extractPrice(order: MissionOrder): Double {
            if (!order.payoutAmount.isNullOrEmpty()) {
                return order.payoutAmount.replace("[^\\d]".toRegex(), "").toDoubleOrNull() ?: 0.0
            }
            if (order.cropDetails.contains("₹")) {
                val parts = order.cropDetails.split("₹")
                if (parts.size > 1) {
                    return parts[1].replace("[^\\d]".toRegex(), "").toDoubleOrNull() ?: 0.0
                }
            }
            return 0.0
        }

        // 2. Map the rich MissionOrders into lightweight PaymentListItems for the UI
        return filteredOrders.map { order ->
            val statusString = when (order.cardType) {
                OrderType.COMPLETED -> "Completed"
                OrderType.ACTIVE -> "Ongoing"
                OrderType.CANCELLED -> "Cancelled"
                else -> "Pending"
            }

            PaymentListItem(
                orderId = order.orderId,
                drone = order.droneStatus ?: "Pending Assign",
                crop = order.cropDetails.split("•")[0].trim(), // Cleans up "Corn Spraying • ₹6000" to just "Corn Spraying"
                amount = extractPrice(order),
                status = statusString
            )
        }
    }

    // ==========================================
    // REGION: UI SETUP
    // ==========================================
    private fun setupRecyclerView(view: View) {
        val rv = view.findViewById<RecyclerView>(R.id.recyclerFilteredOrders)
        adapter = PilotPaymentAdapter(allOrders) { clickedOrder ->
            val fragment = PilotPaymentDetailFragment()
            fragment.arguments = Bundle().apply { putString("ORDER_ID", clickedOrder.orderId) }
            parentFragmentManager.beginTransaction()
                .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right, android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                .replace(R.id.fragment_container, fragment).addToBackStack(null).commit()
        }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter
    }

    private fun setupSearch(view: View) {
        val etSearch = view.findViewById<EditText>(R.id.etSearchOrder)
        val btnClear = view.findViewById<ImageView>(R.id.btnClearSearch)
        val btnFilter = view.findViewById<ImageView>(R.id.btnFilter)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim().lowercase()
                btnClear.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                val filtered = allOrders.filter { it.orderId.lowercase().contains(query) }
                adapter.updateList(filtered)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        btnClear.setOnClickListener {
            etSearch.text.clear()
            etSearch.clearFocus()
        }

        btnFilter.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Filter Menu...", Toast.LENGTH_SHORT).show()
        }
    }

    // ==========================================
    // REGION: ADAPTER & DATA MODEL
    // ==========================================
    data class PaymentListItem(val orderId: String, val drone: String, val crop: String, val amount: Double, val status: String)

    inner class PilotPaymentAdapter(private var list: List<PaymentListItem>, private val onClick: (PaymentListItem) -> Unit) : RecyclerView.Adapter<PilotPaymentAdapter.VH>() {
        inner class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvId: TextView = v.findViewById(R.id.tvListOrderId)
            val tvDetails: TextView = v.findViewById(R.id.tvListDetails)
            val tvAmount: TextView = v.findViewById(R.id.tvListAmount)
            val tvPill: TextView = v.findViewById(R.id.tvListStatusPill)
            val btnLedger: TextView = v.findViewById(R.id.btnViewLedger)
        }
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_pilot_payment, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))

            holder.tvId.text = item.orderId
            holder.tvDetails.text = "${item.drone} • ${item.crop}"
            holder.tvAmount.text = "₹${format.format(item.amount)} • ${if (item.status == "Completed") "Paid" else "Due"}"
            holder.tvPill.text = item.status

            val pillColor = when (item.status) {
                "Completed" -> R.color.brand_green
                "Cancelled" -> R.color.status_cancelled
                else -> R.color.status_pending
            }
            holder.tvPill.setTextColor(ContextCompat.getColor(holder.itemView.context, pillColor))
            holder.tvPill.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(holder.itemView.context, pillColor)).withAlpha(30)

            holder.itemView.setOnClickListener { onClick(item) }
            holder.btnLedger.setOnClickListener { onClick(item) }
        }
        override fun getItemCount() = list.size
        fun updateList(newList: List<PaymentListItem>) { list = newList; notifyDataSetChanged() }
    }
}