package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.data.network.models.CreateOrderItemRequest
import com.darhub.krishikart.data.network.models.CreateOrderRequest
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentCheckoutBinding
import com.darhub.krishikart.ui.adapter.CheckoutAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.PaymentViewModel
import com.darhub.krishikart.ui.util.checkoutMethodHint
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class CheckoutFragment : Fragment() {

    private var _binding: FragmentCheckoutBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var checkoutAdapter: CheckoutAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheckoutBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupHeader()
        setupUserDetails()
        setupRecyclerView()
        setupClickListeners()
        setupPaymentSelection()
        observeCart()
    }

    private fun setupHeader() {
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupUserDetails() {
        val sessionManager = SessionManager(requireContext())
        val userDetails = sessionManager.getUserDetails()
        val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        
        val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary } ?: appViewModel.userAddresses.value?.firstOrNull()

        binding.tvCustomerName.text = userDetails.name.ifBlank { "Farmer User" }
        
        if (savedAddr != null) {
            val fullAddr = listOfNotNull(
                savedAddr.fullAddress.ifBlank { null },
                savedAddr.village.ifBlank { null },
                savedAddr.district.ifBlank { null },
                savedAddr.state.ifBlank { null },
                savedAddr.pincode.ifBlank { null }
            ).joinToString(", ")
            binding.tvCustomerAddress.text = "$fullAddr\n+91 ${userDetails.phone}"
        } else {
            val fallbackAddr = userDetails.location.ifBlank { "Delivery Address Not Set" }
            binding.tvCustomerAddress.text = "$fallbackAddr\n+91 ${userDetails.phone}"
        }
    }

    private var selectedPaymentMethod = "UPI"

    private fun setupPaymentSelection() {
        val options = listOf(
            Triple(binding.rowUpi, binding.rbUpi, "UPI"),
            Triple(binding.rowCard, binding.rbCard, "Credit / Debit Card"),
            Triple(binding.rowNetBanking, binding.rbNetBanking, "Net Banking"),
            Triple(binding.rowWallet, binding.rbWallet, "Wallet"),
            Triple(binding.rowCod, binding.rbCod, "Cash on Delivery (COD)")
        )

        options.forEach { (row, rb, method) ->
            row.setOnClickListener {
                selectedPaymentMethod = method
                options.forEach { (r, b, _) ->
                    val isSelected = r == row
                    b.isChecked = isSelected
                    val colorRes = if (isSelected) R.color.text_green else R.color.text_gray
                    b.buttonTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), colorRes)
                    )
                    r.setBackgroundResource(if (isSelected) R.drawable.bg_cart_success else 0)
                }
            }
        }
    }

    private fun setupRecyclerView() {
        checkoutAdapter = CheckoutAdapter()
        binding.rvCheckoutItems.apply {
            adapter = checkoutAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
        
        binding.btnEditAddress.setOnClickListener {
            findNavController().navigate(R.id.action_checkoutFragment_to_addressManagementFragment)
        }
        
        binding.btnAddNewAddress.setOnClickListener {
            findNavController().navigate(R.id.action_checkoutFragment_to_addressManagementFragment)
        }
        
        binding.btnPlaceOrder.setOnClickListener {
            val sessionManager = SessionManager(requireContext())
            val token = sessionManager.getAccessToken()
            val userDetails = sessionManager.getUserDetails()
            val appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
            val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary } ?: appViewModel.userAddresses.value?.firstOrNull()

            val cartItems = viewModel.cartItems.value?.filter { it.isSelected } ?: emptyList()

            if (cartItems.isEmpty()) {
                Toast.makeText(requireContext(), "No items selected in cart", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (token.isNullOrEmpty()) {
                Toast.makeText(requireContext(), "No auth token found. Please log in first to place order on backend server.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            var totalBackendPrice = 0
            cartItems.forEach { item ->
                totalBackendPrice += item.price * item.quantity
            }

            val calcDeliveryCharge = if (totalBackendPrice >= 500) 0.0 else 60.0

            val orderItems = cartItems.map { item ->
                CreateOrderItemRequest(
                    inventoryId = item.inventoryId,
                    productName = item.name,
                    size = item.size.ifBlank { "Standard" },
                    unitPrice = item.price.toDouble(),
                    quantity = item.quantity
                )
            }

            val addressLine = savedAddr?.fullAddress ?: userDetails.location.ifBlank { "Delivery Address" }
            val villageName = savedAddr?.village ?: userDetails.location.ifBlank { "Bhubaneswar" }
            val districtName = savedAddr?.district ?: "Khordha"
            val stateName = savedAddr?.state ?: "Odisha"
            val pincodeVal = savedAddr?.pincode ?: "751001"

            val createRequest = CreateOrderRequest(
                customerName = userDetails.name.ifBlank { "Farmer User" },
                customerPhone = userDetails.phone.ifBlank { "9876543210" },
                customerEmail = userDetails.email.ifBlank { null },
                deliveryAddress = addressLine,
                landmark = null,
                cityOrVillage = villageName,
                district = districtName,
                state = stateName,
                pincode = pincodeVal,
                // Razorpay Checkout handles UPI, cards etc. The server only needs COD or ONLINE.
                paymentMethod = if (selectedPaymentMethod.startsWith("Cash")) "COD" else "ONLINE",
                deliveryCharges = calcDeliveryCharge,
                discountAmount = 0.0,
                notes = null,
                items = orderItems
            )

            val paymentViewModel = ViewModelProvider(requireActivity())[PaymentViewModel::class.java]
            val checkoutHint = checkoutMethodHint(selectedPaymentMethod)

            viewModel.createOrderOnApi(
                token = token,
                request = createRequest,
                onSuccess = { order ->
                    if (order.status == OrderStatus.TO_PAY) {
                        viewModel.selectOrderForPayment(order)
                        paymentViewModel.pay(order.id, checkoutHint) // MainActivity opens Checkout
                    } else {
                        Toast.makeText(requireContext(), "Order placed successfully!", Toast.LENGTH_SHORT).show()
                        findNavController().navigate(R.id.orderSuccessFragment)
                    }
                },
                onError = { errorMsg ->
                    Toast.makeText(requireContext(), errorMsg, Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    private fun observeCart() {
        viewModel.isPlacingOrder.observe(viewLifecycleOwner) { isPlacing ->
            if (isPlacing) {
                binding.btnPlaceOrder.isEnabled = false
                binding.btnPlaceOrder.text = ""
                binding.progressBarPlaceOrder.visibility = View.VISIBLE
            } else {
                binding.btnPlaceOrder.isEnabled = true
                binding.btnPlaceOrder.text = "Place Order →"
                binding.progressBarPlaceOrder.visibility = View.GONE
            }
        }

        viewModel.cartItems.observe(viewLifecycleOwner) { items ->
            val selectedItems = items.filter { it.isSelected }
            if (selectedItems.isEmpty()) {
                findNavController().popBackStack()
                return@observe
            }
            checkoutAdapter.submitList(selectedItems)
            updateSummary(selectedItems)
        }
    }

    private fun updateSummary(items: List<CartItem>) {
        var totalBackendPrice = 0
        var totalCount = 0
        
        items.forEach { 
            totalBackendPrice += it.price * it.quantity
            totalCount += it.quantity
        }

        val deliveryCharge = if (totalBackendPrice >= 500) 0 else 60
        val finalAmount = totalBackendPrice + deliveryCharge
        
        binding.tvOrderItemsTitle.text = "Order Items ($totalCount items)"
        binding.tvSummaryItemTotalLabel.text = "Item Total ($totalCount Items)"
        binding.tvSummaryItemTotalValue.text = "₹$totalBackendPrice"
        binding.tvSummaryDiscountValue.text = "₹0"
        binding.tvSummaryDeliveryValue.text = if (deliveryCharge == 0) "FREE" else "₹$deliveryCharge"
        binding.tvSummaryTotalValue.text = "₹$finalAmount"
        binding.tvBottomTotal.text = "₹$finalAmount"
        
        binding.tvSummarySaveMessage.visibility = View.GONE
        binding.tvBottomSave.visibility = View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
