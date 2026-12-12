package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentTrackOrderMapBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class TrackOrderMapFragment : Fragment() {

    private var _binding: FragmentTrackOrderMapBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTrackOrderMapBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupHeader()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupHeader() {
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnNeedHelp.setOnClickListener {
            Toast.makeText(requireContext(), "Redirecting to Support...", Toast.LENGTH_SHORT).show()
        }

        binding.cvTrackOnMap.setOnClickListener {
            Toast.makeText(requireContext(), "Full Map View coming soon!", Toast.LENGTH_SHORT).show()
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

    private fun bindOrderData(order: Order) {
        binding.tvOrderId.text = "Order ID: ${order.id}"
        binding.tvPlacedDate.text = "Placed on ${order.date}  |  ${order.time}"
        binding.tvOrderItemsTitle.text = "Order Items (${order.items.size})"
        binding.tvOrderTotal.text = "₹${order.totalAmount}"
        binding.tvCourierPartner.text = order.courierPartner ?: "Standard Courier"
        binding.tvTrackingId.text = order.trackingId ?: order.id

        // Dynamic Shipping Address
        val sessionManager = SessionManager(requireContext())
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

        // Add thumbnails dynamically to llOrderItems
        binding.llOrderItems.removeAllViews()
        val context = requireContext()
        val density = resources.displayMetrics.density
        val boxSize = (40 * density).toInt()

        order.items.take(4).forEach { item ->
            val imageView = ImageView(context)
            val params = LinearLayout.LayoutParams(boxSize, boxSize)
            params.setMargins(0, 0, (8 * density).toInt(), 0)
            imageView.layoutParams = params
            
            // Try loading URL if available, fallback to local resource
            if (!item.imageUrl.isNullOrBlank()) {
                Glide.with(context)
                    .load(item.imageUrl)
                    .placeholder(item.imageResId)
                    .error(item.imageResId)
                    .into(imageView)
            } else {
                imageView.setImageResource(item.imageResId)
            }
            
            imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
            imageView.setPadding((4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
            imageView.setBackgroundResource(R.drawable.bg_button_outlined)
            binding.llOrderItems.addView(imageView)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
