package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.databinding.FragmentPaymentBinding
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.PaymentViewModel
import com.darhub.krishikart.ui.util.checkoutMethodHint
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class PaymentFragment : Fragment() {

    private var _binding: FragmentPaymentBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private var selectedPaymentMethod = "UPI"

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPaymentBinding.inflate(inflater, container, false)
        
        val factory = ViewModelFactory(MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupHeader()
        setupClickListeners()
        setupPaymentSelection()
        observeSelectedOrder()
    }

    private fun setupHeader() {
        HeaderHandler.setupHeader(this, binding.headerActions.root, viewModel)
    }

    private fun setupPaymentSelection() {
        val options = listOf(
            Triple(binding.cvUpiOption, binding.rbUpi, "UPI"),
            Triple(binding.cvCardOption, binding.rbCard, "Credit / Debit Card"),
            Triple(binding.cvNetBankingOption, binding.rbNetBanking, "Net Banking"),
            Triple(binding.cvWalletOption, binding.rbWallet, "Wallet"),
            Triple(binding.cvLaterOption, binding.rbLater, "Pay Later"),
            Triple(binding.cvCodOption, binding.rbCod, "Cash on Delivery (COD)")
        )

        // This screen pays an existing ONLINE order, so COD / Pay Later do not apply.
        binding.cvLaterOption.visibility = View.GONE
        binding.cvCodOption.visibility = View.GONE

        options.forEach { (card, rb, method) ->
            card.setOnClickListener {
                selectedPaymentMethod = method
                options.forEach { (c, r, _) ->
                    val isSelected = c == card
                    r.isChecked = isSelected
                    val colorRes = if (isSelected) R.color.text_green else R.color.text_gray
                    r.buttonTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(requireContext(), colorRes)
                    )
                    c.strokeColor = ContextCompat.getColor(
                        requireContext(), 
                        if (isSelected) R.color.text_green else R.color.divider_gray
                    )
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnViewDetails.setOnClickListener {
            findNavController().navigate(R.id.orderDetailFragment)
        }

        binding.btnFinalPay.setOnClickListener {
            val order = viewModel.selectedOrderForPayment.value
            if (order != null) {
                ViewModelProvider(requireActivity())[PaymentViewModel::class.java]
                    .pay(order.id, checkoutMethodHint(selectedPaymentMethod))
            }
        }
    }

    private fun observeSelectedOrder() {
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { order ->
            if (order != null) {
                displayOrderDetails(order)
            }
        }
    }

    private fun displayOrderDetails(order: Order) {
        binding.tvPaymentItemCount.text = "${order.items.size} Items"
        binding.tvTotalValue.text = "₹${order.totalAmount}"
        binding.btnFinalPay.text = getString(R.string.pay_amount_btn, "₹${order.totalAmount}")

        // Programmatically add item images
        binding.llPaymentItems.removeAllViews()
        val context = requireContext()
        val density = resources.displayMetrics.density
        val boxSize = (42 * density).toInt()
        
        order.items.take(4).forEach { item ->
            val imageView = ImageView(context)
            val params = LinearLayout.LayoutParams(boxSize, boxSize)
            params.setMargins(0, 0, (8 * density).toInt(), 0)
            imageView.layoutParams = params
            imageView.setImageResource(item.imageResId)
            imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
            imageView.setPadding((6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt(), (6 * density).toInt())
            imageView.setBackgroundResource(R.drawable.bg_button_outlined)
            binding.llPaymentItems.addView(imageView)
        }

        if (order.items.size > 4) {
            // Add a +X text if needed
        }

        binding.tvPriceLabel.text = "Price (${order.items.size} Items)"
        binding.tvPriceValue.text = "₹${order.subtotal}"
        binding.rowDiscount.visibility = if (order.discountAmount > 0) View.VISIBLE else View.GONE
        binding.tvDiscountValue.text = "- ₹${order.discountAmount}"
        binding.tvDeliveryValue.text = if (order.deliveryCharges > 0) "₹${order.deliveryCharges}" else "FREE"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
