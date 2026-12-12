package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentCartBinding
import com.darhub.krishikart.ui.adapter.CartAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class CartFragment : Fragment() {

    private var _binding: FragmentCartBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var cartAdapter: CartAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCartBinding.inflate(inflater, container, false)
        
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
        observeCart()
    }

    private fun setupHeader() {
        val headerView = requireView().findViewById<View>(R.id.headerActions)
        HeaderHandler.setupHeader(this, headerView, viewModel)
    }

    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(
            onQuantityChanged = { item, newQuantity ->
                viewModel.updateQuantity(item, newQuantity)
            },
            onItemDeleted = { item ->
                viewModel.removeFromCart(item)
                Toast.makeText(requireContext(), "${item.name} removed from cart", Toast.LENGTH_SHORT).show()
            },
            onWishlistToggle = { item ->
                Toast.makeText(requireContext(), "${item.name} added to wishlist", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvCart.apply {
            adapter = cartAdapter
            layoutManager = LinearLayoutManager(requireContext())
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            if (!findNavController().popBackStack()) {
                findNavController().navigate(R.id.homeFragment)
            }
        }
        
        binding.btnContinueShoppingMain.setOnClickListener {
            findNavController().navigate(R.id.homeFragment)
        }
        
        binding.btnStartShopping.setOnClickListener {
            val navOptions = NavOptions.Builder()
                .setPopUpTo(R.id.cartFragment, true)
                .build()
            findNavController().navigate(R.id.homeFragment, null, navOptions)
        }
        
        binding.btnCheckoutMain.setOnClickListener {
            if (!(viewModel.cartItems.value.isNullOrEmpty())) {
                findNavController().navigate(R.id.checkoutFragment)
            } else {
                Toast.makeText(requireContext(), "Your cart is empty", Toast.LENGTH_SHORT).show()
            }
        }
        
        binding.btnClearCart.setOnClickListener {
            viewModel.clearCart()
            Toast.makeText(requireContext(), "Cart cleared", Toast.LENGTH_SHORT).show()
        }

        binding.cardSaveBanner.visibility = View.GONE
    }

    private fun observeCart() {
        viewModel.cartItems.observe(viewLifecycleOwner) { items ->
            if (items.isNullOrEmpty()) {
                binding.scrollView.visibility = View.GONE
                binding.layoutEmpty.visibility = View.VISIBLE
                binding.bottomBar.visibility = View.GONE
                binding.tvCartTitle.text = "My Cart (0)"
            } else {
                binding.scrollView.visibility = View.VISIBLE
                binding.layoutEmpty.visibility = View.GONE
                binding.bottomBar.visibility = View.VISIBLE
                
                cartAdapter.submitList(items.toList())
                updateSummary(items)
            }
        }
    }

    private fun updateSummary(items: List<CartItem>) {
        var totalBackendPrice = 0
        var totalQuantity = 0
        
        items.forEach { item ->
            totalBackendPrice += item.price * item.quantity
            totalQuantity += item.quantity
        }
        
        val appliedDiscount = 0
        val finalItemPrice = totalBackendPrice
        val deliveryCharge = if (finalItemPrice >= 500) 0 else 60
        val finalAmount = finalItemPrice + deliveryCharge
        
        binding.tvCartTitle.text = getString(R.string.my_cart_count, totalQuantity)
        binding.tvItemTotalLabel.text = "Total MRP ($totalQuantity items)"
        binding.tvItemTotalValue.text = "₹$totalBackendPrice"

        binding.tvDiscountValue.text = "₹0"
        binding.tvDiscountValue.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_gray))
        
        binding.cardSaveBanner.visibility = View.GONE
        binding.tvSaveSummary.visibility = View.GONE

        binding.tvDeliveryValue.text = if (deliveryCharge == 0) "FREE" else "₹$deliveryCharge"
        binding.tvTotalValue.text = "₹$finalAmount"
        
        val itemLabel = if (totalQuantity == 1) "1 Item" else "$totalQuantity Items"
        binding.btnCheckoutMain.text = "Proceed to Checkout ($itemLabel) →"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
