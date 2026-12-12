package com.darhub.darhubpilot.ui.fragments

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.StockOrderAdapter
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout
import java.text.NumberFormat
import java.util.Locale

class StockOrdersFragment : Fragment(R.layout.activity_stock_orders) {

    private lateinit var rvOrders: RecyclerView
    private lateinit var tabLayout: TabLayout
    private lateinit var etSearch: EditText
    private lateinit var adapter: StockOrderAdapter
    private var allOrdersList = listOf<MissionRepository.StockOrder>()

    private val currencyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupInteractions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackStockOrders).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun loadDataAndSetupUI(view: View) {
        allOrdersList = MissionRepository.getAllStockOrders()
        val summary = MissionRepository.getStockOrderSummary()

        view.findViewById<TextView>(R.id.tvSumTotalOrders).text = summary.totalOrders.toString()
        view.findViewById<TextView>(R.id.tvSumTotalItems).text = summary.totalItems.toString()
        view.findViewById<TextView>(R.id.tvSumTotalValue).text = "₹${currencyFormat.format(summary.totalValue)}"
        view.findViewById<TextView>(R.id.tvSumAvgDelivery).text = summary.avgDeliveryDays.toString()

        tabLayout = view.findViewById(R.id.tabLayoutStockOrders)
        tabLayout.removeAllTabs()
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_all_orders, summary.totalOrders)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_in_transit, summary.inTransitCount)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_out_for_delivery, summary.outForDeliveryCount)))
        tabLayout.addTab(tabLayout.newTab().setText(getString(R.string.tab_upcoming_count, summary.upcomingCount)))

        rvOrders = view.findViewById(R.id.rvStockOrders)
        rvOrders.layoutManager = LinearLayoutManager(requireContext())

        adapter = StockOrderAdapter(allOrdersList, currencyFormat) { order ->
            showTrackShipmentBottomSheet(order)
        }
        rvOrders.adapter = adapter

        updatePaginationText(view, allOrdersList.size, summary.totalOrders)
    }

    private fun showTrackShipmentBottomSheet(order: MissionRepository.StockOrder) {
        val bottomSheetDialog = BottomSheetDialog(requireContext())
        val sheetView = layoutInflater.inflate(R.layout.layout_track_shipment_bottom_sheet, null)

        sheetView.findViewById<TextView>(R.id.tvSheetAwb).text = "BLR${order.orderId.takeLast(6)}"
        sheetView.findViewById<TextView>(R.id.tvSheetCourier).text = if(order.vendor.contains("Sky")) "BlueDart Express" else "Delhivery"
        sheetView.findViewById<TextView>(R.id.tvSheetFrom).text = order.originLocation.replace("From: ", "")
        sheetView.findViewById<TextView>(R.id.tvSheetTotalItems).text = "${order.quantity} Units"
        sheetView.findViewById<TextView>(R.id.tvSheetValue).text = "₹${currencyFormat.format(order.orderValue)}"

        sheetView.findViewById<TextView>(R.id.tvSheetDate1).text = order.orderedDate
        sheetView.findViewById<TextView>(R.id.tvSheetTime1).text = "10:30 AM"

        val date2 = sheetView.findViewById<TextView>(R.id.tvSheetDate2)
        val time2 = sheetView.findViewById<TextView>(R.id.tvSheetTime2)
        val date3 = sheetView.findViewById<TextView>(R.id.tvSheetDate3)
        val time3 = sheetView.findViewById<TextView>(R.id.tvSheetTime3)

        if (order.dateShipped == "Pending") {
            date2.text = "Pending"
            time2.text = "--:--"
        } else {
            date2.text = "${order.dateShipped}, 2025"
            time2.text = "05:45 PM"
        }

        if (order.dateTransitOrOut == "Pending") {
            date3.text = "Pending"
            time3.text = "--:--"
        } else {
            date3.text = "${order.dateTransitOrOut}, 2025"
            time3.text = "09:20 AM"
        }

        sheetView.findViewById<TextView>(R.id.tvSheetDate4).text = order.estDeliveryDate

        val line1Right = sheetView.findViewById<View>(R.id.line1Right)
        val line2Left = sheetView.findViewById<View>(R.id.line2Left)
        val line2Right = sheetView.findViewById<View>(R.id.line2Right)
        val line3Left = sheetView.findViewById<View>(R.id.line3Left)
        val line3Right = sheetView.findViewById<View>(R.id.line3Right)
        val line4Left = sheetView.findViewById<View>(R.id.line4Left)

        val ivStep2 = sheetView.findViewById<ImageView>(R.id.ivStep2)
        val ivStep3Ring = sheetView.findViewById<FrameLayout>(R.id.ivStep3Ring)
        val ivStep3 = sheetView.findViewById<ImageView>(R.id.ivStep3)
        val tvSheetLabel3 = sheetView.findViewById<TextView>(R.id.tvSheetLabel3)

        val colorGreen = Color.parseColor("#4CAF50")
        val colorBlue = Color.parseColor("#1976D2")
        val colorBlueLight = Color.parseColor("#E3F2FD")
        val colorOrange = Color.parseColor("#F57C00")
        val colorOrangeLight = Color.parseColor("#FFF3E0")
        val colorGrey = Color.parseColor("#E0E0E0")

        when (order.status) {
            MissionRepository.LogisticsStatus.UPCOMING -> {
                line1Right.setBackgroundColor(colorGrey)
                line2Left.setBackgroundColor(colorGrey)
                ivStep2.backgroundTintList = ColorStateList.valueOf(colorGrey)
                ivStep2.setImageResource(android.R.drawable.presence_invisible)
                line2Right.setBackgroundColor(colorGrey)
                line3Left.setBackgroundColor(colorGrey)
                ivStep3Ring.backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
                ivStep3.backgroundTintList = ColorStateList.valueOf(colorGrey)
                ivStep3.setImageResource(android.R.drawable.presence_invisible)
                tvSheetLabel3.text = "In Transit"
                tvSheetLabel3.setTextColor(colorGrey)
            }
            MissionRepository.LogisticsStatus.IN_TRANSIT -> {
                line1Right.setBackgroundColor(colorGreen)
                line2Left.setBackgroundColor(colorGreen)
                ivStep2.backgroundTintList = ColorStateList.valueOf(colorGreen)
                ivStep2.setImageResource(android.R.drawable.presence_online)
                line2Right.setBackgroundColor(colorGreen)
                line3Left.setBackgroundColor(colorGreen)
                ivStep3Ring.backgroundTintList = ColorStateList.valueOf(colorBlueLight)
                ivStep3.backgroundTintList = ColorStateList.valueOf(colorBlue)
                ivStep3.setImageResource(android.R.drawable.ic_dialog_map)
                tvSheetLabel3.text = "In Transit"
                tvSheetLabel3.setTextColor(colorBlue)
                line3Right.setBackgroundColor(colorGrey)
                line4Left.setBackgroundColor(colorGrey)
            }
            MissionRepository.LogisticsStatus.OUT_FOR_DELIVERY -> {
                line1Right.setBackgroundColor(colorGreen)
                line2Left.setBackgroundColor(colorGreen)
                ivStep2.backgroundTintList = ColorStateList.valueOf(colorGreen)
                ivStep2.setImageResource(android.R.drawable.presence_online)
                line2Right.setBackgroundColor(colorGreen)
                line3Left.setBackgroundColor(colorGreen)
                ivStep3Ring.backgroundTintList = ColorStateList.valueOf(colorOrangeLight)
                ivStep3.backgroundTintList = ColorStateList.valueOf(colorOrange)
                ivStep3.setImageResource(android.R.drawable.ic_menu_send)
                tvSheetLabel3.text = "Out for Delivery"
                tvSheetLabel3.setTextColor(colorOrange)
                line3Right.setBackgroundColor(colorGrey)
                line4Left.setBackgroundColor(colorGrey)
            }
            else -> {}
        }

        bottomSheetDialog.setContentView(sheetView)
        bottomSheetDialog.show()
    }

    private fun setupInteractions(view: View) {
        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                applyFilters(view, tab?.position ?: 0, etSearch.text.toString())
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        etSearch = view.findViewById(R.id.etSearchOrders)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                applyFilters(view, tabLayout.selectedTabPosition, s.toString().trim())
            }
        })
    }

    private fun applyFilters(view: View, tabPosition: Int, query: String) {
        var filteredList = allOrdersList

        filteredList = when (tabPosition) {
            1 -> filteredList.filter { it.status == MissionRepository.LogisticsStatus.IN_TRANSIT }
            2 -> filteredList.filter { it.status == MissionRepository.LogisticsStatus.OUT_FOR_DELIVERY }
            3 -> filteredList.filter { it.status == MissionRepository.LogisticsStatus.UPCOMING }
            else -> filteredList
        }

        if (query.isNotEmpty()) {
            val q = query.lowercase()
            filteredList = filteredList.filter {
                it.orderId.lowercase().contains(q) ||
                        it.itemName.lowercase().contains(q) ||
                        it.vendor.lowercase().contains(q)
            }
        }

        adapter.updateData(filteredList)
        updatePaginationText(view, filteredList.size, MissionRepository.getStockOrderSummary().totalOrders)
    }

    private fun updatePaginationText(view: View, currentCount: Int, totalCount: Int) {
        val tvPagination = view.findViewById<TextView>(R.id.tvPaginationFormat)
        tvPagination.text = "Showing 1 to $currentCount of $totalCount orders"
    }
}
