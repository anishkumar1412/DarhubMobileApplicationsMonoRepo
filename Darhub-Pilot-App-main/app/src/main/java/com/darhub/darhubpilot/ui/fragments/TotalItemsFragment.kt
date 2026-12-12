package com.darhub.darhubpilot.ui.fragments

import android.app.AlertDialog
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.TotalInventoryAdapter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.tabs.TabLayout

class TotalItemsFragment : Fragment(R.layout.activity_total_items) {

    private lateinit var rvItems: RecyclerView
    private lateinit var tabLayout: TabLayout
    private lateinit var etSearchInput: EditText
    private lateinit var adapter: TotalInventoryAdapter
    private var fullInventoryList = listOf<MissionRepository.InventoryItem>()

    private var currentTabPosition = 0
    private var currentSearchQuery = ""
    private var currentSortOrder = 0

    companion object {
        private const val ARG_TARGET_TAB = "EXTRA_TARGET_TAB"
        fun newInstance(targetTab: Int = 0): TotalItemsFragment {
            val fragment = TotalItemsFragment()
            val args = Bundle()
            args.putInt(ARG_TARGET_TAB, targetTab)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupInteractions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackTotalItems).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun loadDataAndSetupUI(view: View) {
        fullInventoryList = MissionRepository.getAllInventory()
        val summary = MissionRepository.getInventorySummary()

        view.findViewById<TextView>(R.id.tvSumTotal).text = summary.totalItems.toString()
        view.findViewById<TextView>(R.id.tvSumInStock).text = summary.inStockCount.toString()
        view.findViewById<TextView>(R.id.tvSumLowStock).text = summary.lowStockCount.toString()
        view.findViewById<TextView>(R.id.tvSumOutStock).text = summary.outOfStockCount.toString()

        tabLayout = view.findViewById(R.id.tabLayoutInventory)
        tabLayout.removeAllTabs()
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_all_items, summary.totalItems)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_in_stock, summary.inStockCount)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_low_stock, summary.lowStockCount)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_out_of_stock, summary.outOfStockCount)))

        rvItems = view.findViewById(R.id.rvTotalItems)
        rvItems.layoutManager = LinearLayoutManager(requireContext())

        adapter = TotalInventoryAdapter(fullInventoryList) { selectedItem ->
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ItemDetailsFragment.newInstance(selectedItem.itemId)
            )
        }
        rvItems.adapter = adapter
    }

    private fun setupInteractions(view: View) {
        view.findViewById<View>(R.id.cardTotalItems).setOnClickListener { tabLayout.getTabAt(0)?.select() }
        view.findViewById<View>(R.id.cardInStock).setOnClickListener { tabLayout.getTabAt(1)?.select() }
        view.findViewById<View>(R.id.cardLowStock).setOnClickListener { tabLayout.getTabAt(2)?.select() }
        view.findViewById<View>(R.id.cardOutOfStock).setOnClickListener { tabLayout.getTabAt(3)?.select() }

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTabPosition = tab?.position ?: 0
                updateSelectedCardVisuals(view, currentTabPosition)
                applyFilters(view)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        etSearchInput = view.findViewById(R.id.etSearchInput)
        view.findViewById<ImageView>(R.id.btnSearchIcon).setOnClickListener {
            if (etSearchInput.visibility == View.GONE) {
                etSearchInput.visibility = View.VISIBLE
                etSearchInput.requestFocus()
            } else {
                etSearchInput.visibility = View.GONE
                etSearchInput.text.clear()
            }
        }

        etSearchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentSearchQuery = s.toString().trim()
                applyFilters(view)
            }
        })

        view.findViewById<ImageView>(R.id.btnFilterIcon).setOnClickListener {
            showSortDialog(view)
        }

        val targetTab = arguments?.getInt(ARG_TARGET_TAB, 0) ?: 0
        tabLayout.getTabAt(targetTab)?.select()
    }

    private fun updateSelectedCardVisuals(view: View, tabPosition: Int) {
        val cards = arrayOf(
            view.findViewById<MaterialCardView>(R.id.cardTotalItems),
            view.findViewById<MaterialCardView>(R.id.cardInStock),
            view.findViewById<MaterialCardView>(R.id.cardLowStock),
            view.findViewById<MaterialCardView>(R.id.cardOutOfStock)
        )

        val colors = intArrayOf(
            ContextCompat.getColor(requireContext(), R.color.status_border_total),
            ContextCompat.getColor(requireContext(), R.color.status_border_in_stock),
            ContextCompat.getColor(requireContext(), R.color.status_border_low_stock),
            ContextCompat.getColor(requireContext(), R.color.status_border_out_stock)
        )

        val standardStrokePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, resources.displayMetrics).toInt()
        val selectedStrokePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2f, resources.displayMetrics).toInt()

        for (i in cards.indices) {
            if (i == tabPosition) {
                cards[i].strokeWidth = selectedStrokePx
                cards[i].strokeColor = colors[i]
            } else {
                cards[i].strokeWidth = standardStrokePx
                cards[i].strokeColor = ContextCompat.getColor(requireContext(), R.color.border_card_default)
            }
        }
    }

    private fun showSortDialog(view: View) {
        val options = arrayOf(
            getString(R.string.action_sort_default),
            getString(R.string.action_sort_az),
            getString(R.string.action_sort_qty)
        )

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.title_filter_sort))
            .setSingleChoiceItems(options, currentSortOrder) { dialog, which ->
                currentSortOrder = which
                applyFilters(view)
                dialog.dismiss()
            }
            .show()
    }

    private fun applyFilters(view: View) {
        var filteredList = fullInventoryList

        filteredList = when (currentTabPosition) {
            1 -> filteredList.filter { it.status == MissionRepository.StockStatus.IN_STOCK }
            2 -> filteredList.filter { it.status == MissionRepository.StockStatus.LOW_STOCK }
            3 -> filteredList.filter { it.status == MissionRepository.StockStatus.OUT_OF_STOCK }
            else -> filteredList
        }

        if (currentSearchQuery.isNotEmpty()) {
            val query = currentSearchQuery.lowercase()
            filteredList = filteredList.filter {
                it.name.lowercase().contains(query) || it.sku.lowercase().contains(query)
            }
        }

        filteredList = when (currentSortOrder) {
            1 -> filteredList.sortedBy { it.name }
            2 -> filteredList.sortedBy { it.quantity }
            else -> filteredList
        }

        adapter.updateData(filteredList)
        updatePaginationText(view, filteredList.size)
    }

    private fun updatePaginationText(view: View, currentCount: Int) {
        val totalCount = fullInventoryList.size
        val tvPagination = view.findViewById<TextView>(R.id.tvPaginationFormat)
        tvPagination.text = getString(R.string.format_pagination, currentCount, totalCount)
    }
}
