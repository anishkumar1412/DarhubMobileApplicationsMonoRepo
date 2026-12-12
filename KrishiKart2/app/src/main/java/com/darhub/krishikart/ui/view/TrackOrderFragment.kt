package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentTrackOrderBinding
import com.darhub.krishikart.ui.adapter.CheckoutAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TrackOrderFragment : Fragment() {

    private var _binding: FragmentTrackOrderBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var checkoutAdapter: CheckoutAdapter
    private var isItemsExpanded = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrackOrderBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupHeader()
        setupRecyclerView()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupHeader() {
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupRecyclerView() {
        checkoutAdapter = CheckoutAdapter()
        binding.rvTrackOrderItems.apply {
            adapter = checkoutAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        
        binding.btnTrackOnMap.setOnClickListener {
            findNavController().navigate(R.id.trackOrderMapFragment)
        }

        binding.btnNeedHelp.setOnClickListener {
            Toast.makeText(requireContext(), "Redirecting to Support...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun observeViewModel() {
        viewModel.orderHistory.observe(viewLifecycleOwner) { history ->
            val selectedOrder = viewModel.selectedOrderForPayment.value
            val orderToTrack = selectedOrder ?: history.firstOrNull()
            if (orderToTrack != null) {
                bindOrderData(orderToTrack)
                val token = SessionManager(requireContext()).getAccessToken()
                if (!token.isNullOrEmpty()) {
                    viewModel.fetchOrderTracking(token, orderToTrack.id)
                }
            }
        }
        
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { selectedOrder ->
            if (selectedOrder != null) {
                bindOrderData(selectedOrder)
                val token = SessionManager(requireContext()).getAccessToken()
                if (!token.isNullOrEmpty()) {
                    viewModel.fetchOrderTracking(token, selectedOrder.id)
                }
            }
        }

        viewModel.orderTrackingDetails.observe(viewLifecycleOwner) { tracking ->
            if (tracking != null && tracking.success) {
                val realOrder = tracking.toOrder()
                bindOrderData(realOrder)

                // Populate dynamic live tracking timeline
                binding.llLiveTrackingContainer.removeAllViews()
                val context = requireContext()
                val liveEvents = tracking.items?.flatMap { it.liveTracking ?: emptyList() } ?: emptyList()

                if (liveEvents.isNotEmpty()) {
                    liveEvents.forEachIndexed { index, event ->
                        val eventView = LayoutInflater.from(context).inflate(R.layout.item_live_tracking_event, binding.llLiveTrackingContainer, false)
                        val tvStatus = eventView.findViewById<TextView>(R.id.tvTrackingStatus)
                        val tvDetails = eventView.findViewById<TextView>(R.id.tvTrackingDetails)
                        val vLine = eventView.findViewById<View>(R.id.vLine)

                        tvStatus?.text = event.trackingStatus ?: "In transit"
                        val formattedDate = formatTrackingDate(event.trackingStatusDate)
                        val loc = event.trackingStatusLoc ?: ""
                        tvDetails?.text = if (loc.isNotBlank()) "$formattedDate\n$loc" else formattedDate

                        if (index == liveEvents.size - 1) {
                            vLine?.visibility = View.GONE
                        }
                        binding.llLiveTrackingContainer.addView(eventView)
                    }
                } else {
                    val tvEmpty = TextView(context).apply {
                        text = "No live tracking events recorded yet."
                        setTextColor(ContextCompat.getColor(context, R.color.text_gray))
                        textSize = 12f
                    }
                    binding.llLiveTrackingContainer.addView(tvEmpty)
                }
            }
        }
    }

    private fun formatTrackingDate(isoDateStr: String?): String {
        if (isoDateStr.isNullOrBlank()) return ""
        try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
            isoFormat.timeZone = TimeZone.getTimeZone("UTC")
            val cleanStr = isoDateStr.substringBefore('.').removeSuffix("Z")
            val dateObj = isoFormat.parse(cleanStr)
            if (dateObj != null) {
                val outFormat = SimpleDateFormat("dd MMM, yyyy | hh:mm a", Locale.getDefault())
                return outFormat.format(dateObj)
            }
        } catch (e: Exception) {
            // Fallback
        }
        return isoDateStr
    }

    private fun bindOrderData(order: Order) {
        val context = requireContext()
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))

        // Header info
        binding.tvOrderId.text = "Order ID: ${order.id}"
        binding.tvPlacedDate.text = "Placed on ${order.date}  |  ${order.time}"

        // Dynamic Shipping Address
        val sessionManager = SessionManager(context)
        val userDetails = sessionManager.getUserDetails()
        val userName = order.customerName?.ifBlank { null } ?: userDetails.name.ifBlank { "Farmer User" }
        val userPhone = order.customerPhone?.ifBlank { null } ?: userDetails.phone.ifBlank { "9876543210" }
        val formattedPhone = if (userPhone.startsWith("+91")) userPhone else "+91 $userPhone"

        val addrText = if (order.deliveryInfo.isNotBlank() && order.deliveryInfo != "Delivery in progress") {
            val cleanAddr = order.deliveryInfo.removePrefix("Delivery to: ")
            "$userName\n$cleanAddr\n$formattedPhone"
        } else {
            val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
            val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary } ?: appViewModel.userAddresses.value?.firstOrNull()
            if (savedAddr != null) {
                val fullAddr = listOfNotNull(
                    savedAddr.fullAddress.ifBlank { null },
                    savedAddr.village.ifBlank { null },
                    savedAddr.district.ifBlank { null },
                    savedAddr.state.ifBlank { null },
                    savedAddr.pincode.ifBlank { null }
                ).joinToString(", ")
                "$userName\n$fullAddr\n$formattedPhone"
            } else {
                val fallbackAddr = userDetails.location.ifBlank { "Delivery Address Not Set" }
                "$userName\n$fallbackAddr\n$formattedPhone"
            }
        }
        binding.tvShippingAddress.text = addrText

        // Tracking Details
        binding.tvCourierPartner.text = order.courierPartner ?: "Express Courier"
        binding.tvTrackingId.text = order.trackingId ?: order.id

        // Order Items & Expand/Collapse Toggle
        val itemsCount = order.items.size
        val itemNoun = if (itemsCount == 1) "Item" else "Items"
        binding.tvOrderItemsTitle.text = "Order Items ($itemsCount)"
        binding.tvTrackOrderItemsLabel.text = "$itemsCount $itemNoun"

        val collapseThreshold = 2
        if (itemsCount > collapseThreshold) {
            binding.btnViewLess.visibility = View.VISIBLE
            updateExpandedItemsUI(order, collapseThreshold)
            binding.btnViewLess.setOnClickListener {
                isItemsExpanded = !isItemsExpanded
                updateExpandedItemsUI(order, collapseThreshold)
            }
        } else {
            binding.btnViewLess.visibility = View.GONE
            checkoutAdapter.submitList(order.items)
        }

        // Payment Summary dynamically computed from order backend payload
        val calculatedSubtotal = order.items.sumOf { it.price * it.quantity }
        val backendSubtotal = if (calculatedSubtotal > 0) {
            calculatedSubtotal
        } else if (order.subtotal > 0) {
            order.subtotal
        } else {
            order.totalAmount
        }

        val backendDelivery = if (backendSubtotal >= 500) 0 else 60
        val backendDiscount = order.discountAmount
        val backendTotal = (backendSubtotal + backendDelivery - backendDiscount).coerceAtLeast(0)

        binding.tvTrackItemTotalLabel.text = "Item Total ($itemsCount $itemNoun)"
        binding.tvTrackItemTotal.text = "₹${formatter.format(backendSubtotal)}"

        if (backendDelivery > 0) {
            binding.tvTrackDeliveryCharges.text = "₹${formatter.format(backendDelivery)}"
            binding.tvTrackDeliveryCharges.setTextColor(ContextCompat.getColor(context, R.color.black))
        } else {
            binding.tvTrackDeliveryCharges.text = "FREE"
            binding.tvTrackDeliveryCharges.setTextColor(ContextCompat.getColor(context, R.color.text_green))
        }

        binding.tvOrderTotal.text = "₹${formatter.format(backendTotal)}"

        // Payment Method & Status
        binding.tvTrackPaymentMethod.text = if (order.paymentMethod.isNotBlank()) order.paymentMethod else "UPI"
        binding.tvTrackPaymentStatus.text = if (order.paymentStatus.isNotBlank()) order.paymentStatus else "Paid"
        binding.tvTrackPaidOn.text = "Paid on: ${order.date} | ${order.time}"
    }

    private fun updateExpandedItemsUI(order: Order, threshold: Int) {
        if (isItemsExpanded) {
            checkoutAdapter.submitList(order.items)
            binding.btnViewLess.text = "View less"
            binding.btnViewLess.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_drop_up, 0)
        } else {
            checkoutAdapter.submitList(order.items.take(threshold))
            val remaining = order.items.size - threshold
            val remainingNoun = if (remaining == 1) "item" else "items"
            binding.btnViewLess.text = "+$remaining more $remainingNoun"
            binding.btnViewLess.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.ic_arrow_drop_down, 0)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}