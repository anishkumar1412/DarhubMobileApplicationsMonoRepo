package com.darhub.darhubfarmer.ui.fragments.orders

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.repository.OrderStatus
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment

/**
 * Displays a specific list of orders within the ViewPager based on their status.
 * Observes the SharedViewModel to apply real-time search and filter sorting.
 */
class OrdersListFragment : Fragment() {

    private var tabPosition: Int = 0
    private lateinit var rvOrders: RecyclerView
    private lateinit var adapter: OrdersAdapter

    private lateinit var sharedViewModel: OrdersViewModel
    private var originalList: List<Order> = emptyList()

    companion object {
        private const val ARG_TAB_POSITION = "arg_tab_position"

        fun newInstance(position: Int): OrdersListFragment {
            val fragment = OrdersListFragment()
            val args = Bundle()
            args.putInt(ARG_TAB_POSITION, position)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabPosition = arguments?.getInt(ARG_TAB_POSITION) ?: 0
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_orders_list, container, false)
        rvOrders = view.findViewById(R.id.rvOrders)
        return view
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedViewModel = ViewModelProvider(requireActivity())[OrdersViewModel::class.java]

        setupRecyclerView()
        setupObservers()
    }

    /**
     * Initializes the RecyclerView and maps action callbacks from the OrdersAdapter
     * to their respective Fragment transactions or operations.
     */
    private fun setupRecyclerView() {
        rvOrders.layoutManager = LinearLayoutManager(requireContext())
        
        originalList = emptyList()

        adapter = OrdersAdapter(originalList) { order, action ->
            when (action) {
                "VIEW_DETAILS" -> {
                    // Intelligently route to the correct details screen based on order status
                    when (order.orderStatus) {
                        OrderStatus.ONGOING -> openOngoingOrderDetails(order.id)
                        OrderStatus.COMPLETED -> openCompletedOrderDetails(order.id)
                        OrderStatus.CANCELLED -> openCancelledOrderDetails(order.id)
                        OrderStatus.PENDING -> openPendingOrderDetails(order.id)
                        else -> openOrderDetails(order.id)
                    }
                }
                "RESCHEDULE" -> openRescheduleScreen(order.id)
                "LIVE_TRACKING" -> openLiveTrackingScreen(order.id)

                // FIXED: Route both DOWNLOAD_REPORT and VIEW_INVOICE directly to the Invoice Screen!
                "DOWNLOAD_REPORT" -> openInvoiceScreen(order.id)
                "VIEW_INVOICE" -> openInvoiceScreen(order.id)

                "CALL_PILOT" -> Toast.makeText(requireContext(), "Calling ${order.pilotName}...", Toast.LENGTH_SHORT).show()
                "CHAT_PILOT" -> {
                    parentFragmentManager.beginTransaction()
                        .replace(R.id.fragmentContainer, LiveChatFragment())
                        .addToBackStack(null)
                        .commit()
                }
                "BOOK_AGAIN" -> Toast.makeText(requireContext(), "Rebooking ${order.title}...", Toast.LENGTH_SHORT).show()
                else -> Toast.makeText(requireContext(), "$action clicked", Toast.LENGTH_SHORT).show()
            }
        }
        rvOrders.adapter = adapter
    }

    /**
     * Navigates to the standard OrderDetailsFragment for generic or upcoming bookings.
     */
    private fun openOrderDetails(bookingId: String) {
        val fragment = OrderDetailsFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the specialized OngoingOrderDetailsFragment for active telemetry and tracking.
     */
    private fun openOngoingOrderDetails(bookingId: String) {
        val fragment = OngoingOrderDetailsFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the specialized CompletedOrderDetailsFragment for completed telemetry and tracking.
     */
    private fun openCompletedOrderDetails(bookingID: String) {
        val fragment = CompletedOrderDetailsFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingID)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }
    /**
     * Navigates to the specialized CancelledOrderDetailsFragment for completed telemtry and tracking
     */
    private fun openCancelledOrderDetails(bookingID: String) {
        val fragment = CancelledOrderDetailsFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingID)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the specialized PendingOrderDetailsFragment for pending telemtry and tracking
     */
    private fun openPendingOrderDetails(bookingID: String) {
        val fragment = PendingOrderDetailsFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingID)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the RescheduleBookingFragment for adjusting service timelines.
     */
    private fun openRescheduleScreen(bookingId: String) {
        val fragment = RescheduleBookingFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the LiveTrackingFragment for real-time drone and pilot location monitoring.
     */
    private fun openLiveTrackingScreen(bookingId: String) {
        val fragment = LiveTrackingFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Navigates to the InvoiceFragment to view and download the billing details.
     */
    private fun openInvoiceScreen(bookingId: String) {
        val fragment = InvoiceFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        requireActivity().supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /**
     * Observes the SharedViewModel to apply global search queries and sort filters dynamically.
     */
    private fun setupObservers() {
        sharedViewModel.ordersList.observe(viewLifecycleOwner) { fetchedOrders ->
            val status = getStatusFromPosition(tabPosition)
            if (!fetchedOrders.isNullOrEmpty()) {
                originalList = if (status == OrderStatus.ALL) {
                    fetchedOrders
                } else {
                    fetchedOrders.filter { it.orderStatus == status }
                }
            } else {
                originalList = emptyList()
            }
            applyFilters(sharedViewModel.searchQuery.value ?: "", sharedViewModel.currentFilterIndex.value ?: 0)
        }

        sharedViewModel.searchQuery.observe(viewLifecycleOwner) { query ->
            applyFilters(query, sharedViewModel.currentFilterIndex.value ?: 0)
        }

        sharedViewModel.currentFilterIndex.observe(viewLifecycleOwner) { filterIndex ->
            applyFilters(sharedViewModel.searchQuery.value ?: "", filterIndex)
        }
    }

    /**
     * Executes sorting and text-matching logic against the original data list,
     * then dispatches the result to the adapter.
     */
    private fun applyFilters(query: String, filterIndex: Int) {
        var filteredList = originalList

        // 1. Apply Text Search (Matches Title, Pilot, or Drone)
        if (query.isNotEmpty()) {
            filteredList = filteredList.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.pilotName.contains(query, ignoreCase = true) ||
                        it.droneName.contains(query, ignoreCase = true)
            }
        }

        // 2. Apply Sorting Logic
        filteredList = when (filterIndex) {
            0 -> filteredList // Newest First (Default)
            1 -> filteredList.reversed() // Oldest First
            2 -> filteredList.sortedByDescending { extractPrice(it.totalAmount) } // Price: High to Low
            3 -> filteredList.sortedBy { extractPrice(it.totalAmount) } // Price: Low to High
            else -> filteredList
        }

        // 3. Dispatch updated data to the adapter
        adapter.updateList(filteredList)
    }

    /**
     * Strips non-numeric characters from the pricing string to allow mathematical sorting.
     */
    private fun extractPrice(amountString: String): Int {
        return amountString.replace("[^\\d]".toRegex(), "").toIntOrNull() ?: 0
    }

    /**
     * Maps tab index to Domain OrderStatus enum.
     */
    private fun getStatusFromPosition(position: Int): OrderStatus {
        return when (position) {
            0 -> OrderStatus.UPCOMING
            1 -> OrderStatus.ONGOING
            2 -> OrderStatus.COMPLETED
            3 -> OrderStatus.PENDING
            4 -> OrderStatus.CANCELLED
            else -> OrderStatus.ALL
        }
    }
}
