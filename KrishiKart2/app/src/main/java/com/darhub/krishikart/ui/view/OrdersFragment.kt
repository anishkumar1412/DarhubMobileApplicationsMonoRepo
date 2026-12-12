package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentOrdersBinding
import com.darhub.krishikart.ui.adapter.OrdersAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.tabs.TabLayout

class OrdersFragment : Fragment() {

    private var _binding: FragmentOrdersBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var ordersAdapter: OrdersAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrdersBinding.inflate(inflater, container, false)
        
        val factory = ViewModelFactory(MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        HeaderHandler.setupHeader(this, binding.headerActions.root, viewModel)
        setupRecyclerView()
        setupClickListeners()
        setupTabs()
        observeOrderHistory()

        binding.swipeRefreshLayout.setOnRefreshListener {
            val token = SessionManager(requireContext()).getAccessToken()
            if (!token.isNullOrEmpty()) {
                viewModel.fetchMyOrdersFromApi(token)
            } else {
                binding.swipeRefreshLayout.isRefreshing = false
            }
        }

        val token = SessionManager(requireContext()).getAccessToken()
        if (!token.isNullOrEmpty()) {
            viewModel.fetchMyOrdersFromApi(token)
        }
    }

    private fun setupRecyclerView() {
        ordersAdapter = OrdersAdapter(
            onTrackClick = { order ->
                viewModel.selectOrderForPayment(order)
                findNavController().navigate(R.id.trackOrderFragment)
            },
            onViewDetailsClick = { order ->
                viewModel.selectOrderForPayment(order)
                findNavController().navigate(R.id.orderDetailFragment)
            },
            onPayNowClick = { order ->
                viewModel.selectOrderForPayment(order)
                findNavController().navigate(R.id.paymentFragment)
            }
        )
        binding.rvOrders.apply {
            adapter = ordersAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnStartShopping.setOnClickListener {
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.ordersFragment, true)
                .build()
            findNavController().navigate(R.id.categoriesFragment, null, navOptions)
        }

        binding.btnFilter.setOnClickListener {
            val filterBottomSheet = OrderFilterBottomSheetFragment()
            filterBottomSheet.onFilterAppliedListener = { status, dateRange, paymentStatus, sortBy ->
                applyCustomFilters(status, dateRange, paymentStatus, sortBy)
            }
            filterBottomSheet.show(parentFragmentManager, "OrderFilterBottomSheet")
        }
    }

    private fun setupTabs() {
        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                updateFilter()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    private fun observeOrderHistory() {
        viewModel.orderHistory.observe(viewLifecycleOwner) { orders ->
            binding.swipeRefreshLayout.isRefreshing = false
            updateFilter()
        }
    }

    private fun updateHeaderProductCounter(orders: List<Order>) {
        val totalOrdersCount = orders.size
        val totalProductsCount = orders.sumOf { order -> order.items.sumOf { item -> item.quantity } }
        
        val productLabel = if (totalProductsCount == 1) "1 Product" else "$totalProductsCount Products"
        
        binding.tvOrdersTitle.text = "My Orders ($totalOrdersCount)"
        binding.tvTotalProductsCounter.text = productLabel
        binding.tvOrdersSubtitle.text = "Total $productLabel across $totalOrdersCount order(s)"
    }

    private fun updateFilter() {
        val allOrders = viewModel.orderHistory.value ?: emptyList()
        val position = binding.tabLayout.selectedTabPosition
        
        // Show/Hide Banners
        when (position) {
            1 -> { // To Pay tab
                val pendingOrders = allOrders.filter { it.status == OrderStatus.TO_PAY }
                binding.cvPaymentPendingBanner.visibility = if (pendingOrders.isNotEmpty()) View.VISIBLE else View.GONE
                if (pendingOrders.isNotEmpty()) {
                    binding.tvPendingCount.text = getString(R.string.pending_orders_count, pendingOrders.size)
                }
                binding.cvProcessingBanner.visibility = View.GONE
                binding.cvShippedBanner.visibility = View.GONE
            }
            2 -> { // Processing tab
                val processingOrders = allOrders.filter { it.status == OrderStatus.PROCESSING }
                binding.cvProcessingBanner.visibility = if (processingOrders.isNotEmpty()) View.VISIBLE else View.GONE
                if (processingOrders.isNotEmpty()) {
                    binding.tvProcessingCount.text = getString(R.string.processing_orders_count, processingOrders.size)
                }
                binding.cvPaymentPendingBanner.visibility = View.GONE
                binding.cvShippedBanner.visibility = View.GONE
            }
            3 -> { // Shipped tab
                val shippedOrders = allOrders.filter { it.status == OrderStatus.SHIPPED }
                binding.cvShippedBanner.visibility = if (shippedOrders.isNotEmpty()) View.VISIBLE else View.GONE
                if (shippedOrders.isNotEmpty()) {
                    binding.tvShippedCount.text = getString(R.string.shipped_orders_count, shippedOrders.size)
                }
                binding.cvPaymentPendingBanner.visibility = View.GONE
                binding.cvProcessingBanner.visibility = View.GONE
                binding.cvDeliveredBanner.visibility = View.GONE
            }
            4 -> { // Delivered tab
                val deliveredOrders = allOrders.filter { it.status == OrderStatus.DELIVERED }
                binding.cvDeliveredBanner.visibility = if (deliveredOrders.isNotEmpty()) View.VISIBLE else View.GONE
                if (deliveredOrders.isNotEmpty()) {
                    binding.tvDeliveredCount.text = getString(R.string.delivered_orders_count, deliveredOrders.size)
                }
                binding.cvPaymentPendingBanner.visibility = View.GONE
                binding.cvProcessingBanner.visibility = View.GONE
                binding.cvShippedBanner.visibility = View.GONE
                binding.cvCancelledBanner.visibility = View.GONE
            }
            5 -> { // Cancelled tab
                val cancelledOrders = allOrders.filter { it.status == OrderStatus.CANCELLED }
                binding.cvCancelledBanner.visibility = if (cancelledOrders.isNotEmpty()) View.VISIBLE else View.GONE
                if (cancelledOrders.isNotEmpty()) {
                    binding.tvCancelledCount.text = getString(R.string.cancelled_orders_count, cancelledOrders.size)
                }
                binding.cvPaymentPendingBanner.visibility = View.GONE
                binding.cvProcessingBanner.visibility = View.GONE
                binding.cvShippedBanner.visibility = View.GONE
                binding.cvDeliveredBanner.visibility = View.GONE
            }
            else -> {
                binding.cvPaymentPendingBanner.visibility = View.GONE
                binding.cvProcessingBanner.visibility = View.GONE
                binding.cvShippedBanner.visibility = View.GONE
                binding.cvDeliveredBanner.visibility = View.GONE
                binding.cvCancelledBanner.visibility = View.GONE
            }
        }

        val filtered = when (position) {
            0 -> allOrders // All
            1 -> allOrders.filter { it.status == OrderStatus.TO_PAY }
            2 -> allOrders.filter { it.status == OrderStatus.PROCESSING }
            3 -> allOrders.filter { it.status == OrderStatus.SHIPPED }
            4 -> allOrders.filter { it.status == OrderStatus.DELIVERED }
            5 -> allOrders.filter { it.status == OrderStatus.CANCELLED }
            else -> allOrders
        }

        updateHeaderProductCounter(filtered)

        if (filtered.isEmpty()) {
            binding.rvOrders.visibility = View.GONE
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.llNeedHelp.root.visibility = View.GONE
        } else {
            binding.rvOrders.visibility = View.VISIBLE
            binding.layoutEmpty.visibility = View.GONE
            binding.llNeedHelp.root.visibility = View.GONE
            ordersAdapter.submitList(filtered)
        }
    }

    private fun applyCustomFilters(status: String?, dateRange: String?, paymentStatus: String?, sortBy: String?) {
        var allOrders = viewModel.orderHistory.value ?: emptyList()

        if (!status.isNullOrEmpty()) {
            allOrders = when (status) {
                "To Pay" -> {
                    binding.tabLayout.getTabAt(1)?.select()
                    allOrders.filter { it.status == OrderStatus.TO_PAY }
                }
                "Processing" -> {
                    binding.tabLayout.getTabAt(2)?.select()
                    allOrders.filter { it.status == OrderStatus.PROCESSING }
                }
                "Shipped", "On track" -> {
                    binding.tabLayout.getTabAt(3)?.select()
                    allOrders.filter { it.status == OrderStatus.SHIPPED }
                }
                "Delivered" -> {
                    binding.tabLayout.getTabAt(4)?.select()
                    allOrders.filter { it.status == OrderStatus.DELIVERED }
                }
                "Cancelled" -> {
                    binding.tabLayout.getTabAt(5)?.select()
                    allOrders.filter { it.status == OrderStatus.CANCELLED }
                }
                else -> allOrders
            }
        }

        if (!paymentStatus.isNullOrEmpty()) {
            allOrders = when (paymentStatus) {
                "Paid" -> allOrders.filter { it.paymentStatus.equals("Paid", ignoreCase = true) }
                "Pending" -> allOrders.filter { it.paymentStatus.contains("Pending", ignoreCase = true) }
                else -> allOrders
            }
        }

        if (!sortBy.isNullOrEmpty()) {
            allOrders = when (sortBy) {
                "Newest First" -> allOrders.sortedByDescending { it.id }
                "Oldest First" -> allOrders.sortedBy { it.id }
                "Highest Amount" -> allOrders.sortedByDescending { it.totalAmount }
                "Lowest Amount" -> allOrders.sortedBy { it.totalAmount }
                else -> allOrders
            }
        }

        updateHeaderProductCounter(allOrders)

        if (allOrders.isEmpty()) {
            binding.rvOrders.visibility = View.GONE
            binding.layoutEmpty.visibility = View.VISIBLE
            binding.llNeedHelp.root.visibility = View.GONE
        } else {
            binding.rvOrders.visibility = View.VISIBLE
            binding.layoutEmpty.visibility = View.GONE
            binding.llNeedHelp.root.visibility = View.GONE
            ordersAdapter.submitList(allOrders)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
