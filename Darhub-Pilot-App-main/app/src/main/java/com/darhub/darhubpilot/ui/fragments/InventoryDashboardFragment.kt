package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.AllInventoryAdapter
import com.darhub.darhubpilot.ui.adapter.LowStockAdapter
import com.darhub.darhubpilot.utils.SessionManager

class InventoryDashboardFragment : Fragment(R.layout.activity_inventory_dashboard) {

    private lateinit var rvAllInventory: RecyclerView
    private lateinit var rvLowStockAlerts: RecyclerView
    private lateinit var etSearch: EditText

    private lateinit var allInventoryAdapter: AllInventoryAdapter
    private var allItemsList = listOf<MissionRepository.InventoryItem>()

    // Global Filter/Sorting States
    private var currentSearchQuery = ""
    private var currentSortOrder = 0 // 0: Default, 1: Name (A-Z), 2: Qty (Low-High)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDashboardData(view)
        setupSearchFilter(view)
    }

    private fun setupHeader(view: View) {
        val session = SessionManager(requireContext())

        val tvWelcome = view.findViewById<TextView>(R.id.tvInventoryWelcome)
        tvWelcome.text = getString(R.string.welcome_inventory_title, session.getUserName())

        val switchOnline = view.findViewById<SwitchCompat>(R.id.switchOnlineStatusInv)
        val tvOnlineStatus = view.findViewById<TextView>(R.id.tvOnlineStatusInv)

        tvOnlineStatus.text = if (switchOnline.isChecked) getString(R.string.status_online) else getString(R.string.status_offline)

        switchOnline.setOnCheckedChangeListener { _, isChecked ->
            tvOnlineStatus.text = if (isChecked) getString(R.string.status_online) else getString(R.string.status_offline)
            val statusMessage = if (isChecked) "You are now Online" else "You are now Offline"
            Toast.makeText(requireContext(), statusMessage, Toast.LENGTH_SHORT).show()
        }

        // Back button (if you want to go back to HomeFragment)
        view.findViewById<ImageView>(R.id.ivProfileInventory)?.let {
             // In your original activity this was a profile icon, but typically it acts as a back button in sub-screens
             // Or you might want to add a real back button.
        }
    }

    private fun loadDashboardData(view: View) {
        allItemsList = MissionRepository.getAllInventory()
        val lowStockItems = MissionRepository.getLowStockAlerts()

        rvLowStockAlerts = view.findViewById(R.id.rvLowStockAlerts)
        rvLowStockAlerts.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvLowStockAlerts.adapter = LowStockAdapter(lowStockItems) { clickedItem ->
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ItemDetailsFragment.newInstance(clickedItem.itemId)
            )
        }

        rvAllInventory = view.findViewById(R.id.rvAllInventory)
        rvAllInventory.layoutManager = LinearLayoutManager(requireContext())
        allInventoryAdapter = AllInventoryAdapter(allItemsList) { clickedItem ->
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ItemDetailsFragment.newInstance(clickedItem.itemId)
            )
        }
        rvAllInventory.adapter = allInventoryAdapter

        view.findViewById<TextView>(R.id.tvLowStockTitle).text = getString(R.string.title_low_stock_alerts, lowStockItems.size)
        view.findViewById<TextView>(R.id.tvMyInventoryTitle).text = getString(R.string.title_my_drone_inventory, allItemsList.size)

        val tvPropellers = view.findViewById<TextView>(R.id.tvActionPropellers)
        tvPropellers?.text = getString(R.string.action_propellers)

        // =====================================================================
        // DASHBOARD ROUTING & NAVIGATION
        // =====================================================================

        view.findViewById<TextView>(R.id.tvViewValueDetails).setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ValueDashboardFragment()
            )
        }

        view.findViewById<View>(R.id.btnQuickActionTotal)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                TotalItemsFragment.newInstance(0)
            )
        }

        view.findViewById<View>(R.id.btnTotalOrders)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                StockOrdersFragment()
            )
        }

        view.findViewById<View>(R.id.btnDroneMaintenance)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                DroneMaintenanceFragment()
            )
        }

        view.findViewById<View>(R.id.actionStockHistory)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                StockHistoryFragment.newInstance("INV-002") // Example item ID
            )
        }

        view.findViewById<View>(R.id.btnAddAccessory)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                AddNewAccessoryFragment.newInstance()
            )
        }

        view.findViewById<View>(R.id.btnQuickActionLowStock)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                TotalItemsFragment.newInstance(2)
            )
        }
    }

    private fun setupSearchFilter(view: View) {
        etSearch = view.findViewById(R.id.etSearchInventory)

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                currentSearchQuery = s.toString().trim()
                applyFilters()
            }
        })

        val btnFilter = view.findViewById<View>(R.id.btnFilterInventory)
        btnFilter?.setOnClickListener {
            showSortDialog()
        }
    }

    private fun showSortDialog() {
        val options = arrayOf(
            getString(R.string.action_sort_default),
            getString(R.string.action_sort_az),
            getString(R.string.action_sort_qty)
        )

        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.title_filter_sort))
            .setSingleChoiceItems(options, currentSortOrder) { dialog, which ->
                currentSortOrder = which
                applyFilters()
                dialog.dismiss()
            }
            .show()
    }

    private fun applyFilters() {
        var filteredList = allItemsList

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

        allInventoryAdapter.updateList(filteredList)
    }
}
