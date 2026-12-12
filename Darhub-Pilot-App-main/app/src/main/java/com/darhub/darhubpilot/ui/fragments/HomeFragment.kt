package com.darhub.darhubpilot.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.common.reportLoadFailure
import com.darhub.darhubpilot.ui.common.withFetchLoader
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.model.PilotRequest
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.darhub.darhubpilot.ui.adapter.RequestAdapter
import com.darhub.darhubpilot.utils.SessionManager
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment(R.layout.fragment_home) {

    private lateinit var session: SessionManager
    private lateinit var rvRequests: RecyclerView
    private lateinit var requestAdapter: RequestAdapter

    private var notificationBell: com.darhub.darhubpilot.notifications.NotificationBell? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        notificationBell = com.darhub.darhubpilot.notifications.NotificationBell(this, view.findViewById(R.id.layoutBell), view.findViewById(R.id.tvBellBadge))

        // Initialize SessionManager and configure profile header
        session = SessionManager(requireContext())
        val tvWelcomeName = view.findViewById<TextView>(R.id.tvWelcomeName)
        val tvPilotLocation = view.findViewById<TextView>(R.id.tvPilotLocation)

        val pilotName = session.getUserName()
        val location = session.getUserDetails()[SessionManager.KEY_LOCATION]

        tvWelcomeName.text = getString(R.string.welcome_pilot_placeholder, pilotName)
        tvPilotLocation.text = location

        // Initialize online/offline status toggle
        setupOnlineToggle(view)

        // Configure RecyclerView for horizontal scrolling
        rvRequests = view.findViewById(R.id.rvRequests)
        rvRequests.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)

        // Initialize adapter with an empty list (onResume will fill it)
        requestAdapter = RequestAdapter(emptyList()) { clickedRequest ->
            Toast.makeText(requireContext(), "Opening Details for: ${clickedRequest.requestId}", Toast.LENGTH_SHORT).show()
        }
        rvRequests.adapter = requestAdapter

        // Setup Navigation and Actions
        setupViewAllButton(view)
        setupQuickActions(view)

        // Initialize calendar component
        setupCalendar(view)

        // Initial Data Load
        updateDashboardSummaries(view)
    }

    /**
     * Ensures all lists and math summaries are always perfectly up-to-date
     * every time the pilot returns to the Home screen.
     */
    override fun onResume() {
        super.onResume()
        notificationBell?.refresh()
        redraw()
        // then bring in the server's latest bookings and redraw once more
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withFetchLoader { PilotWork.repository.refresh() }
            if (!isAdded) return@launch
            reportLoadFailure(result)
            redraw()
        }
    }

    private fun redraw() {
        // 1. Refresh the horizontal Quick View requests
        val latestRequests = getRecentRequestsFromBrain()
        requestAdapter = RequestAdapter(latestRequests) { clickedRequest ->
            Toast.makeText(requireContext(), "Opening Details for: ${displayId(clickedRequest.requestId)}", Toast.LENGTH_SHORT).show()
        }
        rvRequests.adapter = requestAdapter

        // 2. Refresh the Today & Month math cards!
        view?.let { updateDashboardSummaries(it) }
    }

    // ==========================================
    // REGION: Central Brain Translator
    // ==========================================

    private fun updateDashboardSummaries(view: View) {
        val todaySummary = MissionRepository.getTodaySummary()
        val monthSummary = MissionRepository.getThisMonthSummary()

        // Formatters for exactly matching the mockup
        val todayStr = SimpleDateFormat("MMMM dd, yyyy", Locale.ENGLISH).format(Date())
        val monthStr = SimpleDateFormat("MMMM", Locale.ENGLISH).format(Date()).uppercase(Locale.ENGLISH)
        val currencyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))

        // --- Bind "Today" Card ---
        view.findViewById<TextView>(R.id.tvTodayDate).text = todayStr
        view.findViewById<TextView>(R.id.tvTodayCompletedCount).text = todaySummary.completedCount.toString()
        view.findViewById<TextView>(R.id.tvTodayAcreage).text = String.format(Locale.ENGLISH, "%.1f", todaySummary.acreage)
        view.findViewById<TextView>(R.id.tvTodayAmount).text = getString(R.string.format_currency, currencyFormat.format(todaySummary.totalAmount))

        // --- Bind "This Month" Card ---
        view.findViewById<TextView>(R.id.tvMonthLabel).text = monthStr
        view.findViewById<TextView>(R.id.tvMonthCompletedCount).text = monthSummary.completedCount.toString()
        view.findViewById<TextView>(R.id.tvMonthAcreage).text = String.format(Locale.ENGLISH, "%.1f", monthSummary.acreage)
    }

    private fun getRecentRequestsFromBrain(): List<PilotRequest> {
        val allOrders = MissionRepository.getAllOrders()

        // Take only the top 3 most recent items for the Quick View
        return allOrders.take(3).map { order ->
            val statusString = when(order.cardType) {
                OrderType.ACTIVE -> "Ongoing"
                OrderType.UPCOMING -> "Upcoming"
                OrderType.PENDING -> "Pending"
                OrderType.COMPLETED -> "Completed"
                OrderType.CANCELLED -> "Cancelled"
            }

            PilotRequest(
                requestId = order.orderId,
                farmerName = order.clientName,
                date = order.date,
                location = order.location,
                status = statusString
            )
        }
    }

    // ==========================================
    // REGION: Navigation & UI Setup
    // ==========================================

    private fun setupQuickActions(view: View) {
        val btnInventory = view.findViewById<LinearLayout>(R.id.btnActionInventory)

        btnInventory?.setOnClickListener {
            // Navigate to the Inventory Dashboard Fragment!
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                com.darhub.darhubpilot.ui.fragments.InventoryDashboardFragment()
            )
        }
    }

    private fun setupViewAllButton(view: View) {
        val btnViewAll = view.findViewById<TextView>(R.id.tvViewAllRequests)

        btnViewAll?.setOnClickListener {
            val bottomNav = requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)
            if (bottomNav != null) {
                bottomNav.selectedItemId = R.id.nav_request
            } else {
                Toast.makeText(requireContext(), "Navigation Error", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupOnlineToggle(view: View) {
        val switchOnlineStatus = view.findViewById<SwitchCompat>(R.id.switchOnlineStatus)
        val tvOnlineStatus = view.findViewById<TextView>(R.id.tvOnlineStatus)

        tvOnlineStatus.text = if (switchOnlineStatus.isChecked) getString(R.string.status_online) else getString(R.string.status_offline)

        switchOnlineStatus.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                tvOnlineStatus.text = getString(R.string.status_online)
                tvOnlineStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            } else {
                tvOnlineStatus.text = getString(R.string.status_offline)
                tvOnlineStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
        }
    }

    private fun setupCalendar(view: View) {
        val calendarView = view.findViewById<MaterialCalendarView>(R.id.calendarViewPilot)
        calendarView.selectedDate = CalendarDay.today()

        calendarView.setOnDateChangedListener { _, date, _ ->
            val selectedDateStr = "${date.year}-${date.month}-${date.day}"
            val message = getString(R.string.msg_fetching_schedule, selectedDateStr)
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }
}