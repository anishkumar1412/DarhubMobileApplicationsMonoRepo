package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.StockHistoryAdapter
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StockHistoryFragment : Fragment(R.layout.activity_stock_history) {

    private var currentPage = 1
    private val totalPages = 2
    private var allTransactions = listOf<MissionRepository.StockTransaction>()
    private lateinit var rvHistory: RecyclerView
    private lateinit var tvTypeFilter: TextView
    private lateinit var tvTotalRecords: TextView
    private lateinit var tvDateRange: TextView
    private var selectedStartDate: Date? = null
    private var selectedEndDate: Date? = null
    private var itemId: String? = null

    companion object {
        private const val ARG_ITEM_ID = "EXTRA_ITEM_ID"
        fun newInstance(itemId: String): StockHistoryFragment {
            val fragment = StockHistoryFragment()
            val args = Bundle()
            args.putString(ARG_ITEM_ID, itemId)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        itemId = arguments?.getString(ARG_ITEM_ID)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupFilters(view)
        setupPagination(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackHistory).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val id = itemId ?: "INV-002"
        val item = MissionRepository.getInventoryItemById(id)
        allTransactions = MissionRepository.getStockHistory()

        if (item != null) {
            view.findViewById<TextView>(R.id.tvHistoryItemName).text = item.name
            view.findViewById<TextView>(R.id.tvHistoryItemSku).text = "SKU: ${item.sku}"
            view.findViewById<TextView>(R.id.tvHistoryItemLocation).text = "Storage Location: ${item.location}"
            view.findViewById<TextView>(R.id.tvHistoryCurrentStock).text = "${item.quantity} Units"

            val dateFormatter = SimpleDateFormat("MMM d, yyyy\nhh:mm a", Locale.ENGLISH)
            view.findViewById<TextView>(R.id.tvHistoryLastUpdated).text = dateFormatter.format(Date())

            tvTotalRecords = view.findViewById(R.id.tvTotalRecords)
            rvHistory = view.findViewById(R.id.rvStockHistory)
            tvDateRange = view.findViewById(R.id.tvDateRange)
            tvTypeFilter = view.findViewById(R.id.tvTypeFilter)

            applyFilters(view)
        } else {
            Toast.makeText(requireContext(), "Item Data Error", Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
        }
    }

    private fun setupFilters(view: View) {
        val layoutDateFilter = view.findViewById<LinearLayout>(R.id.layoutDateFilter)
        val layoutTypeFilter = view.findViewById<LinearLayout>(R.id.layoutTypeFilter)
        val format = SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH)

        layoutDateFilter.setOnClickListener {
            val calendar = Calendar.getInstance()
            calendar.set(2025, Calendar.MAY, 1)

            DatePickerDialog(requireContext(), { _, startYear, startMonth, startDay ->
                calendar.set(startYear, startMonth, startDay, 0, 0, 0)
                selectedStartDate = calendar.time
                val startDateStr = format.format(calendar.time)

                DatePickerDialog(requireContext(), { _, endYear, endMonth, endDay ->
                    calendar.set(endYear, endMonth, endDay, 23, 59, 59)
                    selectedEndDate = calendar.time
                    val endDateStr = format.format(calendar.time)

                    if (selectedStartDate!!.after(selectedEndDate)) {
                        val temp = selectedStartDate
                        selectedStartDate = selectedEndDate
                        selectedEndDate = temp
                        tvDateRange.text = "$endDateStr - $startDateStr"
                    } else {
                        tvDateRange.text = "$startDateStr - $endDateStr"
                    }
                    applyFilters(view)
                }, startYear, startMonth, startDay).apply { setTitle("Select End Date") }.show()
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).apply { setTitle("Select Start Date") }.show()
        }

        layoutTypeFilter.setOnClickListener {
            val popup = PopupMenu(requireContext(), layoutTypeFilter)
            popup.menu.add("All Transactions")
            popup.menu.add("Additions Only")
            popup.menu.add("Deductions Only")
            popup.menu.add("Damage Reports")

            popup.setOnMenuItemClickListener { menuItem ->
                tvTypeFilter.text = menuItem.title
                applyFilters(view)
                true
            }
            popup.show()
        }
    }

    private fun applyFilters(view: View) {
        val filterType = tvTypeFilter.text.toString()
        val format = SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH)

        var filteredList = when (filterType) {
            "Additions Only" -> allTransactions.filter { it.quantityChange > 0 }
            "Deductions Only" -> allTransactions.filter { it.quantityChange < 0 }
            "Damage Reports" -> allTransactions.filter { it.type == MissionRepository.TransactionType.DEDUCTION_DAMAGE }
            else -> allTransactions
        }

        if (selectedStartDate != null && selectedEndDate != null) {
            filteredList = filteredList.filter { tx ->
                try {
                    val txDate = format.parse(tx.date)
                    if (txDate != null) !txDate.before(selectedStartDate) && !txDate.after(selectedEndDate) else true
                } catch (e: Exception) { true }
            }
        }

        rvHistory.adapter = StockHistoryAdapter(filteredList)
        tvTotalRecords.text = getString(R.string.label_total_records, filteredList.size)
    }

    @SuppressLint("SetTextI18n")
    private fun setupPagination(view: View) {
        val btnPrev = view.findViewById<MaterialButton>(R.id.btnPreviousPage)
        val btnNext = view.findViewById<MaterialButton>(R.id.btnNextPage)
        val tvPage = view.findViewById<TextView>(R.id.tvPageNumber)

        tvPage.text = "Page $currentPage of $totalPages"
        updatePaginationButtonStates(btnPrev, btnNext)

        btnPrev.setOnClickListener {
            if (currentPage > 1) {
                currentPage--
                tvPage.text = "Page $currentPage of $totalPages"
                updatePaginationButtonStates(btnPrev, btnNext)
            }
        }

        btnNext.setOnClickListener {
            if (currentPage < totalPages) {
                currentPage++
                tvPage.text = "Page $currentPage of $totalPages"
                updatePaginationButtonStates(btnPrev, btnNext)
            }
        }
    }

    private fun updatePaginationButtonStates(btnPrev: MaterialButton, btnNext: MaterialButton) {
        val enabledColor = Color.parseColor("#1976D2")
        val disabledColor = Color.parseColor("#B0BEC5")
        val disabledStroke = Color.parseColor("#E0E0E0")

        if (currentPage == 1) {
            btnPrev.setTextColor(disabledColor)
            btnPrev.strokeColor = android.content.res.ColorStateList.valueOf(disabledStroke)
        } else {
            btnPrev.setTextColor(enabledColor)
            btnPrev.strokeColor = android.content.res.ColorStateList.valueOf(enabledColor)
        }

        if (currentPage == totalPages) {
            btnNext.setTextColor(disabledColor)
            btnNext.strokeColor = android.content.res.ColorStateList.valueOf(disabledStroke)
        } else {
            btnNext.setTextColor(enabledColor)
            btnNext.strokeColor = android.content.res.ColorStateList.valueOf(enabledColor)
        }
    }
}
