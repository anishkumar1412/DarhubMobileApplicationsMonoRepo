package com.darhub.krishikart.ui.view

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.LayoutCartBottomSheetBinding
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class CartBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: LayoutCartBottomSheetBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = LayoutCartBottomSheetBinding.inflate(inflater, container, false)
        
        val repository = MainRepository()
        val factory = ViewModelFactory(repository)
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupUI()
        setupClickListeners()
        observeViewModel()
    }

    private fun setupUI() {
        binding.tvProductOldPrice.paintFlags = binding.tvProductOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
    }

    private fun observeViewModel() {
        viewModel.cartItems.observe(viewLifecycleOwner) { items ->
            if (items.isNotEmpty()) {
                val lastItem = items.last()
                binding.tvProductName.text = lastItem.name
                binding.tvProductCategory.text = lastItem.category
                binding.tvProductSize.text = "Size: ${lastItem.size}"
                binding.tvProductPrice.text = "₹${lastItem.price}"
                binding.tvProductOldPrice.text = "₹${lastItem.oldPrice}"
                if (lastItem.discount) {
                    binding.tvDiscount.visibility = View.VISIBLE
                    binding.tvDiscount.text = if (lastItem.discountText.isNotEmpty()) lastItem.discountText else "15% OFF"
                } else {
                    binding.tvDiscount.visibility = View.GONE
                }

                ProductImageMapper.loadProductImage(
                    binding.ivProductImage,
                    imageUrl = lastItem.imageUrl,
                    imageResId = lastItem.imageResId,
                    productName = lastItem.name
                )
                binding.tvQuantity.text = lastItem.quantity.toString()
                
                // Dynamic Summary calculation based on cart items
                var totalBackendPrice = 0
                var totalQuantity = 0
                var totalOldMrp = 0
                
                items.forEach { item ->
                    totalBackendPrice += item.price * item.quantity
                    val mrpPerItem = if (item.oldPrice > 0) item.oldPrice else item.price
                    totalOldMrp += mrpPerItem * item.quantity
                    totalQuantity += item.quantity
                }
                
                val productSavings = (totalOldMrp - totalBackendPrice).coerceAtLeast(0)
                val savingAmount = if (productSavings > 0) productSavings else 24
                
                val isCouponApplied = viewModel.isCouponApplied.value ?: true
                val appliedDiscount = if (isCouponApplied) savingAmount else 0

                val finalItemPrice = (totalBackendPrice - appliedDiscount).coerceAtLeast(0)
                val deliveryCharge = if (finalItemPrice >= 500) 0 else 60
                val finalAmount = (finalItemPrice + deliveryCharge).coerceAtLeast(0)

                val itemLabel = if (totalQuantity == 1) "1 Item" else "$totalQuantity Items"
                binding.tvBsItemTotalLabel.text = "Item Total ($itemLabel)"
                binding.tvBsItemTotalValue.text = "₹$totalBackendPrice"
                binding.tvBsYouSaveValue.text = "₹$savingAmount"
                binding.tvBsDeliveryValue.text = if (deliveryCharge == 0) "FREE" else "₹$deliveryCharge"
                binding.tvBsTotalAmountValue.text = "₹$finalAmount"

                binding.btnViewCart.text = "View Cart ($totalQuantity) →"
            }
        }
    }

    private fun setupClickListeners() {
        binding.ivClose.setOnClickListener {
            dismiss()
        }
        
        binding.btnContinueShoppingBS.setOnClickListener {
            dismiss()
        }
        
        binding.btnViewCart.setOnClickListener {
            dismiss()
            findNavController().navigate(R.id.cartFragment)
        }
        
        binding.ivAdd.setOnClickListener {
            val items = viewModel.cartItems.value
            if (!items.isNullOrEmpty()) {
                val lastItem = items.last()
                viewModel.updateQuantity(lastItem, lastItem.quantity + 1)
            }
        }
        
        binding.ivDelete.setOnClickListener {
            val items = viewModel.cartItems.value
            if (!items.isNullOrEmpty()) {
                val lastItem = items.last()
                if (lastItem.quantity > 1) {
                    viewModel.updateQuantity(lastItem, lastItem.quantity - 1)
                } else {
                    viewModel.removeFromCart(lastItem)
                    dismiss()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
