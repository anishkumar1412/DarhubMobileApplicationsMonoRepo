package com.darhub.darhubfarmer.ui.fragments.orders

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.viewpager2.widget.ViewPager2
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.databinding.FragmentOrdersBinding
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade

import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.repository.OrderStatus

/**
 * The root Fragment for the Orders section.
 * Manages the top toolbar, ViewPager2 synchronization with TabLayout,
 * and the dynamic styling of the MaterialCalendarView based on order status.
 */
class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!

    private lateinit var sharedViewModel: OrdersViewModel
    private lateinit var appViewModel: AppViewModel

    // Tab configuration constants
    private val tabTitles = arrayOf(
        R.string.tab_upcoming, R.string.tab_ongoing, R.string.tab_completed,
        R.string.tab_pending, R.string.tab_cancelled, R.string.tab_all
    )

    // Dummy counts for the badge UI (now 6 tabs)
    private val tabBadgeCounts = arrayOf(3, 1, 5, 2, 1, 12)

    // Colors mapping
    private val statusColors by lazy {
        intArrayOf(
            ContextCompat.getColor(requireContext(), R.color.status_upcoming),
            ContextCompat.getColor(requireContext(), R.color.status_ongoing),
            ContextCompat.getColor(requireContext(), R.color.status_completed),
            ContextCompat.getColor(requireContext(), R.color.status_pending),
            ContextCompat.getColor(requireContext(), R.color.status_cancelled),
            ContextCompat.getColor(requireContext(), R.color.black)
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        sharedViewModel = ViewModelProvider(requireActivity())[OrdersViewModel::class.java]
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        setupViewPagerAndCustomTabs()
        setupCalendar()
        setupObservers()

        // The authenticated booking endpoint derives the farmer from the JWT.
        sharedViewModel.fetchOrders()

        // Initialize view with the current orders
        updateCalendarHighlights(0, sharedViewModel.ordersList.value)
    }

    // Real-time updates: poll only while the Orders screen is on screen (stops when another screen replaces it or
    // the app goes to the background; the first poll on return catches anything that changed meanwhile)
    override fun onStart() {
        super.onStart()
        sharedViewModel.startPolling()
    }

    override fun onStop() {
        sharedViewModel.stopPolling()
        super.onStop()
    }

    private fun setupObservers() {
        // Observe the shared ViewModel to handle deep-linked tab navigation (e.g., from HomeFragment)
        sharedViewModel.selectedTab.observe(viewLifecycleOwner) { tabIndex ->
            if (binding.viewPagerOrders.currentItem != tabIndex && tabIndex < tabTitles.size) {
                binding.viewPagerOrders.currentItem = tabIndex
            }
        }

        // Observe real orders list to highlight calendar dates dynamically
        sharedViewModel.ordersList.observe(viewLifecycleOwner) { orders ->
            _binding?.let {
                updateCalendarHighlights(binding.viewPagerOrders.currentItem, orders)
            }
        }
    }

    // --- Search & Filter Dialogs ---
    private fun showSearchDialog() {
        val input = EditText(requireContext())
        input.hint = " e.g. Rice, Rajendra, DJI"
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.setPadding(48, 32, 48, 32)
        input.setText(sharedViewModel.searchQuery.value)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.action_search_orders))
            .setView(input)
            .setPositiveButton("Search") { _, _ ->
                sharedViewModel.setSearchQuery(input.text.toString().trim())
            }
            .setNegativeButton("Clear") { _, _ ->
                sharedViewModel.setSearchQuery("")
            }
            .show()
    }

    private fun showFilterDialog() {
        val options = arrayOf("Date: Newest First", "Date: Oldest First", "Price: High to Low", "Price: Low to High")
        var selectedItem = sharedViewModel.currentFilterIndex.value ?: 0

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.action_filter_orders))
            .setSingleChoiceItems(options, selectedItem) { _, which ->
                selectedItem = which
            }
            .setPositiveButton("Apply") { _, _ ->
                sharedViewModel.setFilterOption(selectedItem)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    /**
     * Initializes ViewPager2 and custom grid tabs.
     */
    private fun setupViewPagerAndCustomTabs() {
        val adapter = OrdersPagerAdapter(this)
        binding.viewPagerOrders.adapter = adapter

        val tabs = arrayOf(
            binding.tabUpcoming to binding.tvUpcoming,
            binding.tabOngoing to binding.tvOngoing,
            binding.tabCompleted to binding.tvCompleted,
            binding.tabPending to binding.tvPending,
            binding.tabCancelled to binding.tvCancelled,
            binding.tabAll to binding.tvAll
        )

        tabs.forEachIndexed { index, pair ->
            pair.first.setOnClickListener {
                binding.viewPagerOrders.currentItem = index
            }
        }

        binding.viewPagerOrders.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                _binding?.let { b ->
                    updateCalendarHighlights(position, sharedViewModel.ordersList.value)
                    tabs.forEachIndexed { index, pair ->
                        updateTabAppearance(pair.first, pair.second, index == position, index)
                    }
                }
            }
        })
    }

    private fun updateTabAppearance(card: com.google.android.material.card.MaterialCardView, textView: TextView, isSelected: Boolean, index: Int) {
        val color = statusColors[index]
        if (isSelected) {
            card.setCardBackgroundColor(color)
            card.strokeColor = color
            textView.setTextColor(Color.WHITE)
        } else {
            card.setCardBackgroundColor(Color.WHITE)
            card.strokeColor = color
            textView.setTextColor(color)
        }
    }

    /**
     * Configures basic calendar behavior and interaction listeners.
     */
    private fun setupCalendar() {
        binding.calendarViewOrders.selectionColor = ContextCompat.getColor(requireContext(), R.color.brand_green)
        binding.calendarViewOrders.clearSelection()

        binding.calendarViewOrders.setOnDateChangedListener { widget, date, selected ->
            val today = CalendarDay.today()
            if (date.isBefore(today)) {
                if (selected) widget.setDateSelected(date, false)
                Toast.makeText(requireContext(), getString(R.string.msg_past_date_error), Toast.LENGTH_SHORT).show()
                return@setOnDateChangedListener
            }
            Toast.makeText(requireContext(), "Filtering: ${date.day}/${date.month}/${date.year}", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Refreshes the Calendar decorators based on actual order dates from backend/repository.
     */
    private fun updateCalendarHighlights(tabPosition: Int, ordersList: List<Order>? = null) {
        val calendar = _binding?.calendarViewOrders ?: return
        calendar.removeDecorators()
        calendar.addDecorator(PastDateDecorator())

        val ordersToUse = ordersList.orEmpty()

        val mappedStatus = when (tabPosition) {
            0 -> OrderStatus.UPCOMING
            1 -> OrderStatus.ONGOING
            2 -> OrderStatus.COMPLETED
            3 -> OrderStatus.PENDING
            4 -> OrderStatus.CANCELLED
            else -> OrderStatus.ALL
        }

        if (mappedStatus == OrderStatus.ALL) {
            val statusMap = mapOf(
                OrderStatus.UPCOMING to statusColors[0],
                OrderStatus.ONGOING to statusColors[1],
                OrderStatus.COMPLETED to statusColors[2],
                OrderStatus.PENDING to statusColors[3],
                OrderStatus.CANCELLED to statusColors[4]
            )

            statusMap.forEach { (status, color) ->
                val dates = ordersToUse
                    .filter { it.orderStatus == status }
                    .mapNotNull { parseOrderDateToCalendarDay(it.date) }
                    .toSet()
                if (dates.isNotEmpty()) {
                    calendar.addDecorator(StatusDecorator(color, dates))
                }
            }
        } else {
            val color = statusColors[tabPosition]
            val dates = ordersToUse
                .filter { it.orderStatus == mappedStatus }
                .mapNotNull { parseOrderDateToCalendarDay(it.date) }
                .toSet()

            if (dates.isNotEmpty()) {
                calendar.addDecorator(StatusDecorator(color, dates))
            }
        }

        calendar.invalidateDecorators()
    }

    private fun parseOrderDateToCalendarDay(dateStr: String?): CalendarDay? {
        if (dateStr.isNullOrBlank()) return null
        try {
            val cleanStr = if (dateStr.contains("T")) dateStr.substringBefore("T") else dateStr
            if (cleanStr.contains("-")) {
                val parts = cleanStr.split("-")
                if (parts.size == 3) {
                    val year = parts[0].toIntOrNull() ?: return null
                    val month = parts[1].toIntOrNull() ?: return null
                    val day = parts[2].toIntOrNull() ?: return null
                    return CalendarDay.from(year, month, day)
                }
            }
            val spaceParts = dateStr.trim().split("\\s+".toRegex())
            if (spaceParts.size >= 3) {
                val day = spaceParts[0].toIntOrNull() ?: return null
                val monthStr = spaceParts[1]
                val year = spaceParts[2].toIntOrNull() ?: return null
                val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                val monthIdx = monthNames.indexOfFirst { monthStr.startsWith(it, ignoreCase = true) }
                if (monthIdx != -1) {
                    return CalendarDay.from(year, monthIdx + 1, day)
                }
            }
        } catch (_: Exception) {}
        return null
    }

    // --- Decorators for MaterialCalendarView ---

    // FIXED: Removed redundant 'inner' keyword
    private class StatusDecorator(
        private val dotColor: Int,
        private val dates: Collection<CalendarDay>
    ) : DayViewDecorator {
        override fun shouldDecorate(day: CalendarDay) = dates.contains(day)
        override fun decorate(view: DayViewFacade) {
            val drawable = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(dotColor)
            }
            view.setBackgroundDrawable(drawable)
            view.addSpan(ForegroundColorSpan(Color.WHITE))
        }
    }

    // FIXED: Removed redundant 'inner' keyword
    private class PastDateDecorator : DayViewDecorator {
        private val today = CalendarDay.today()
        override fun shouldDecorate(day: CalendarDay) = day.isBefore(today)
        override fun decorate(view: DayViewFacade) {
            view.addSpan(ForegroundColorSpan(Color.parseColor("#B0B0B0")))
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
