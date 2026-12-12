package com.darhub.krishikart.ui.view

import com.darhub.krishikart.data.model.Order
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentOrderSuccessBinding
import com.darhub.krishikart.ui.adapter.CheckoutAdapter
import com.darhub.krishikart.ui.util.DateUtils
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class OrderSuccessFragment : Fragment() {

    private var _binding: FragmentOrderSuccessBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var checkoutAdapter: CheckoutAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderSuccessBinding.inflate(inflater, container, false)
        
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
        observeOrderDetails()
    }

    private fun setupHeader() {
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupRecyclerView() {
        checkoutAdapter = CheckoutAdapter()
        binding.rvOrderItems.apply {
            adapter = checkoutAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack(R.id.homeFragment, false)
        }
        
        binding.btnContinueShopping.setOnClickListener {
            findNavController().navigate(R.id.homeFragment)
        }
        
        binding.btnTrackOrder.setOnClickListener {
            findNavController().navigate(R.id.trackOrderFragment)
        }
        
        binding.btnViewInvoice.setOnClickListener {
            findNavController().navigate(R.id.invoiceFragment)
        }
    }

    private fun observeOrderDetails() {
        // Set User Details
        val sessionManager = SessionManager(requireContext())
        val userDetails = sessionManager.getUserDetails()
        val firstName = userDetails.name.split(" ").firstOrNull() ?: userDetails.name
        binding.tvThankYou.text = "Thank You, $firstName!"
        
        val contactInfo = listOf(userDetails.email, userDetails.phone).filter { it.isNotBlank() }.joinToString(" | ")
        if (contactInfo.isNotBlank()) {
            binding.tvOrderConfirmation.text = "We have sent the order confirmation to\n$contactInfo"
        }

        // Set Address dynamically based on Primary address or session fallback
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
            binding.tvShippingAddressSuccess.text = "${userDetails.name}\n$fullAddr\n+91 ${userDetails.phone}"
        } else {
            val fallbackAddr = userDetails.location.ifBlank { "Delivery Address Not Set" }
            binding.tvShippingAddressSuccess.text = "${userDetails.name}\n$fallbackAddr\n+91 ${userDetails.phone}"
        }

        // Get latest order ID and Date & Time
        viewModel.orderHistory.observe(viewLifecycleOwner) { history ->
            val selected = viewModel.selectedOrderForPayment.value
            val order = selected ?: history.firstOrNull()
            if (order != null) {
                binding.tvOrderId.text = "Order ID: ${order.id}"
                binding.tvOrderSuccessDateTime.text = "${order.date}  ${order.time}"
                binding.tvSuccessPaymentMethod.text = if (order.paymentMethod.isNotBlank()) order.paymentMethod else "UPI"
                binding.tvSuccessPaymentStatus.text = if (order.paymentStatus.isNotBlank()) order.paymentStatus else "Paid"
                showPaidLabel(order)
            } else {
                binding.tvOrderSuccessDateTime.text = "${DateUtils.getCurrentDateOnly()}  ${DateUtils.getCurrentTimeOnly()}"
            }
        }

        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { selectedOrder ->
            if (selectedOrder != null) {
                binding.tvOrderId.text = "Order ID: ${selectedOrder.id}"
                binding.tvOrderSuccessDateTime.text = "${selectedOrder.date}  ${selectedOrder.time}"
                binding.tvSuccessPaymentMethod.text = if (selectedOrder.paymentMethod.isNotBlank()) selectedOrder.paymentMethod else "UPI"
                binding.tvSuccessPaymentStatus.text = if (selectedOrder.paymentStatus.isNotBlank()) selectedOrder.paymentStatus else "Paid"
                showPaidLabel(selectedOrder)
            }
        }

        viewModel.lastOrderItems.observe(viewLifecycleOwner) { items ->
            if (items != null) {
                checkoutAdapter.submitList(items)
                binding.tvOrderItemsTitle.text = "Order Items (${items.sumOf { it.quantity }})"
            }
        }

        viewModel.lastOrderTotal.observe(viewLifecycleOwner) { total ->
            if (total != null) {
                // Free delivery logic check if it was included in total
                binding.tvTotalAmountSuccess.text = "₹$total"
            }
        }
    }

    /** Never claim "Paid" unless the server says so. */
    private fun showPaidLabel(order: Order) {
        binding.tvTotalPaidLabel.text = when {
            order.paymentStatus.equals("PAID", ignoreCase = true) -> "Paid"
            order.paymentMethod.equals("COD", ignoreCase = true) -> "Pay on delivery"
            else -> "Not paid yet"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
