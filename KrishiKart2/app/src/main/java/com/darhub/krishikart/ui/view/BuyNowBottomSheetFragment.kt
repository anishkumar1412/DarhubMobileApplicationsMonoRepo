package com.darhub.krishikart.ui.view

import android.graphics.Paint
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.LayoutBuyNowBottomSheetBinding
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

class BuyNowBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: LayoutBuyNowBottomSheetBinding? = null
    private val binding get() = _binding!!

    private lateinit var mainViewModel: MainViewModel
    private lateinit var appViewModel: AppViewModel
    private lateinit var sessionManager: SessionManager

    private var productName: String = "Krishi Chelated Zinc EDTA 12%"
    private var productSize: String = "1 kg"
    private var productCategory: String = "Agricultural Product"
    private var unitPrice: Int = 160
    private var unitOldPrice: Int = 184
    private var imageResId: Int = R.drawable.img_zinc
    private var imageUrl: String? = null
    private var currentQuantity: Int = 1

    companion object {
        fun newInstance(
            name: String,
            category: String,
            size: String,
            price: Int,
            oldPrice: Int,
            imgRes: Int,
            imgUrl: String? = null
        ): BuyNowBottomSheetFragment {
            val fragment = BuyNowBottomSheetFragment()
            val args = Bundle().apply {
                putString("productName", name)
                putString("category", category)
                putString("size", size)
                putInt("price", price)
                putInt("oldPrice", oldPrice)
                putInt("imageResId", imgRes)
                putString("imageUrl", imgUrl)
            }
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = LayoutBuyNowBottomSheetBinding.inflate(inflater, container, false)

        val factory = ViewModelFactory(MainRepository())
        mainViewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]
        sessionManager = SessionManager(requireContext())

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        parseArguments()
        setupUI()
        setupAddressPreview()
        setupClickListeners()
        updateSummary()
    }

    private fun parseArguments() {
        arguments?.let { args ->
            productName = args.getString("productName", productName)
            productCategory = args.getString("category", productCategory)
            productSize = args.getString("size", productSize)
            unitPrice = args.getInt("price", unitPrice)
            unitOldPrice = args.getInt("oldPrice", unitOldPrice)
            imageResId = args.getInt("imageResId", imageResId)
            imageUrl = args.getString("imageUrl")
        }
    }

    private fun setupUI() {
        binding.tvProductName.text = productName
        binding.tvProductCategory.text = productCategory
        binding.tvProductSize.text = "Size: $productSize"
        binding.tvProductPrice.text = "₹$unitPrice"
        binding.tvProductOldPrice.text = "₹$unitOldPrice"
        binding.tvProductOldPrice.paintFlags = binding.tvProductOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

        val percentage = if (unitOldPrice > unitPrice) {
            ((unitOldPrice - unitPrice) * 100 / unitOldPrice)
        } else 0
        binding.tvDiscount.text = if (percentage > 0) "$percentage% OFF" else "OFFER"

        ProductImageMapper.loadProductImage(
            binding.ivProductImage,
            imageUrl = imageUrl,
            imageResId = imageResId,
            productName = productName
        )
        binding.tvQuantity.text = currentQuantity.toString()
    }

    private fun setupAddressPreview() {
        val savedAddr = appViewModel.userAddresses.value?.find { it.isPrimary }
            ?: appViewModel.userAddresses.value?.firstOrNull()
        val userDetails = sessionManager.getUserDetails()

        val displayName = userDetails.name.ifBlank { savedAddr?.name.orEmpty().ifBlank { "Farmer User" } }
        binding.tvDeliveryName.text = "Deliver to: $displayName"

        if (savedAddr != null) {
            val fullAddressStr = listOfNotNull(
                savedAddr.fullAddress.ifBlank { null },
                savedAddr.village.ifBlank { null },
                savedAddr.district.ifBlank { null },
                savedAddr.state.ifBlank { null },
                savedAddr.pincode.ifBlank { null }
            ).joinToString(", ")
            binding.tvDeliveryAddressDetails.text = fullAddressStr
            binding.tvDefaultBadge.visibility = if (savedAddr.isPrimary) View.VISIBLE else View.GONE
        } else {
            val fallbackAddr = userDetails.location.ifBlank { "Delivery Address Not Set" }
            binding.tvDeliveryAddressDetails.text = fallbackAddr
            binding.tvDefaultBadge.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.ivClose.setOnClickListener {
            dismiss()
        }

        binding.btnCancelBuyNow.setOnClickListener {
            dismiss()
        }

        binding.btnChangeAddress.setOnClickListener {
            dismiss()
            findNavController().navigate(R.id.addressManagementFragment)
        }

        binding.ivAdd.setOnClickListener {
            currentQuantity++
            binding.tvQuantity.text = currentQuantity.toString()
            updateSummary()
        }

        binding.ivMinus.setOnClickListener {
            if (currentQuantity > 1) {
                currentQuantity--
                binding.tvQuantity.text = currentQuantity.toString()
                updateSummary()
            }
        }

        binding.btnProceedToCheckout.setOnClickListener {
            val item = CartItem(
                id = "$productName-$productSize",
                name = productName,
                category = productCategory,
                size = productSize,
                price = unitPrice,
                oldPrice = unitOldPrice,
                discount = true,
                discountText = binding.tvDiscount.text.toString(),
                imageResId = imageResId,
                imageUrl = imageUrl,
                quantity = currentQuantity,
                isSelected = true
            )

            mainViewModel.addToCart(item)
            dismiss()
            findNavController().navigate(R.id.checkoutFragment)
        }
    }

    private fun updateSummary() {
        val totalBackendPrice = unitPrice * currentQuantity
        val totalOldMrp = (if (unitOldPrice > 0) unitOldPrice else unitPrice) * currentQuantity
        val productSavings = (totalOldMrp - totalBackendPrice).coerceAtLeast(0)
        val savingAmount = if (productSavings > 0) productSavings else 24

        val isCouponApplied = mainViewModel.isCouponApplied.value ?: true
        val appliedDiscount = if (isCouponApplied) savingAmount else 0

        val finalItemPrice = (totalBackendPrice - appliedDiscount).coerceAtLeast(0)
        val deliveryCharge = if (finalItemPrice >= 500) 0 else 60
        val finalAmount = (finalItemPrice + deliveryCharge).coerceAtLeast(0)

        val itemLabel = if (currentQuantity == 1) "1 Item" else "$currentQuantity Items"
        binding.tvBsItemTotalLabel.text = "Item Total ($itemLabel)"
        binding.tvBsItemTotalValue.text = "₹$totalBackendPrice"
        binding.tvBsYouSaveValue.text = "₹$savingAmount"
        binding.tvBsDeliveryValue.text = if (deliveryCharge == 0) "FREE" else "₹$deliveryCharge"
        binding.tvBsTotalAmountValue.text = "₹$finalAmount"

        binding.btnProceedToCheckout.text = "Proceed to Checkout ($itemLabel) →"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
