package com.darhub.krishikart.ui.view

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.data.network.models.ApiOrderTrackingResponse
import com.darhub.krishikart.databinding.FragmentOrderDetailBinding
import com.darhub.krishikart.ui.adapter.OrderDetailAdapter
import com.darhub.krishikart.ui.util.HeaderHandler
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory
import com.google.android.material.button.MaterialButton
import com.google.android.material.imageview.ShapeableImageView
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class OrderDetailFragment : Fragment() {

    private var _binding: FragmentOrderDetailBinding? = null
    private val binding get() = _binding!!

    private lateinit var viewModel: MainViewModel
    private lateinit var orderDetailAdapter: OrderDetailAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOrderDetailBinding.inflate(inflater, container, false)
        
        val factory = ViewModelFactory(com.darhub.krishikart.data.repository.MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory).get(MainViewModel::class.java)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val headerView = view.findViewById<View>(R.id.headerActions)
        if (headerView != null) {
            HeaderHandler.setupHeader(this, headerView, viewModel)
        }
        setupRecyclerView()
        setupClickListeners()
        observeSelectedOrder()
    }

    private fun setupRecyclerView() {
        orderDetailAdapter = OrderDetailAdapter(
            onBuyAgainClick = { item ->
                viewModel.addToCart(item)
                Toast.makeText(requireContext(), "${item.name} added to cart", Toast.LENGTH_SHORT).show()
            }
        )
        binding.rvOrderItems.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = orderDetailAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        binding.btnViewCancellationPolicy.setOnClickListener {
            findNavController().navigate(R.id.action_orderDetailFragment_to_cancellationDetailsFragment)
        }

        binding.btnViewRefundDetails.setOnClickListener {
            findNavController().navigate(R.id.refundDetailsFragment)
        }

        binding.btnNeedHelp.setOnClickListener {
            Toast.makeText(requireContext(), "Redirecting to Support...", Toast.LENGTH_SHORT).show()
        }

        binding.btnExpandItems.setOnClickListener {
            Toast.makeText(requireContext(), "Showing all items", Toast.LENGTH_SHORT).show()
        }

        binding.btnChangeAddress.setOnClickListener {
            findNavController().navigate(R.id.action_orderDetailFragment_to_selectDeliveryAddressFragment)
        }

        binding.btnWriteReview.setOnClickListener {
            val selectedOrder = viewModel.selectedOrderForPayment.value
            val firstItem = selectedOrder?.items?.firstOrNull()
            val bundle = Bundle().apply {
                if (firstItem != null) {
                    putString("productName", firstItem.name)
                    putInt("productImage", firstItem.imageResId)
                }
            }
            findNavController().navigate(R.id.action_orderDetailFragment_to_writeReviewFragment, bundle)
        }

        binding.btnCancelOrder.setOnClickListener {
            showCancelReasonDialog()
        }
    }

    private fun showCancelReasonDialog() {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.layout_dialog_cancel_reason, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val btnClose = dialogView.findViewById<ImageView>(R.id.btnCloseDialog)
        val btnNext = dialogView.findViewById<MaterialButton>(R.id.btnNext)

        val llReason1 = dialogView.findViewById<LinearLayout>(R.id.llReason1)
        val llReason2 = dialogView.findViewById<LinearLayout>(R.id.llReason2)
        val llReason3 = dialogView.findViewById<LinearLayout>(R.id.llReason3)
        val llReason4 = dialogView.findViewById<LinearLayout>(R.id.llReason4)
        val llReason5 = dialogView.findViewById<LinearLayout>(R.id.llReason5)
        val llReason6 = dialogView.findViewById<LinearLayout>(R.id.llReason6)

        val rbReason1 = dialogView.findViewById<RadioButton>(R.id.rbReason1)
        val rbReason2 = dialogView.findViewById<RadioButton>(R.id.rbReason2)
        val rbReason3 = dialogView.findViewById<RadioButton>(R.id.rbReason3)
        val rbReason4 = dialogView.findViewById<RadioButton>(R.id.rbReason4)
        val rbReason5 = dialogView.findViewById<RadioButton>(R.id.rbReason5)
        val rbReason6 = dialogView.findViewById<RadioButton>(R.id.rbReason6)

        val layouts = listOf(llReason1, llReason2, llReason3, llReason4, llReason5, llReason6)
        val radioButtons = listOf(rbReason1, rbReason2, rbReason3, rbReason4, rbReason5, rbReason6)
        val reasons = listOf(
            "Order Placed by Mistake",
            "Found a Better Price",
            "Delivery is Delayed",
            "Product Not Needed Anymore",
            "Payment Issue",
            "Other Reason"
        )

        var selectedIndex = 0

        fun selectReason(index: Int) {
            selectedIndex = index
            for (i in layouts.indices) {
                val isSelected = (i == index)
                radioButtons[i]?.isChecked = isSelected
                layouts[i]?.setBackgroundResource(
                    if (isSelected) R.drawable.bg_card_selected else R.drawable.bg_card_unselected
                )
            }
        }

        for (i in layouts.indices) {
            val idx = i
            layouts[i]?.setOnClickListener {
                selectReason(idx)
            }
            radioButtons[i]?.setOnClickListener {
                selectReason(idx)
            }
        }

        selectReason(selectedIndex)

        btnClose?.setOnClickListener {
            dialog.dismiss()
        }

        btnNext?.setOnClickListener {
            dialog.dismiss()
            val chosenReason = reasons[selectedIndex]
            showCancelProductConfirmDialog(chosenReason)
        }

        dialog.show()
    }

    private fun showCancelProductConfirmDialog(reason: String) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.layout_dialog_cancel_product_confirm, null)
        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val btnClose = dialogView.findViewById<ImageView>(R.id.btnCloseDialog)
        val btnGoBack = dialogView.findViewById<MaterialButton>(R.id.btnGoBack)
        val btnConfirmCancel = dialogView.findViewById<MaterialButton>(R.id.btnConfirmCancel)
        val tvReasonDisplay = dialogView.findViewById<TextView>(R.id.tvSelectedReasonDisplay)

        val ivThumb = dialogView.findViewById<ShapeableImageView>(R.id.ivDialogProductThumb)
        val tvName = dialogView.findViewById<TextView>(R.id.tvDialogProductName)
        val tvDetails = dialogView.findViewById<TextView>(R.id.tvDialogProductDetails)
        val tvPrice = dialogView.findViewById<TextView>(R.id.tvDialogProductPrice)

        tvReasonDisplay?.text = reason

        val order = viewModel.selectedOrderForPayment.value
        val firstItem = order?.items?.firstOrNull()
        if (firstItem != null) {
            tvName?.text = firstItem.name
            tvDetails?.text = "Size: ${firstItem.size} • Qty: ${firstItem.quantity}"
            tvPrice?.text = "₹${firstItem.price * firstItem.quantity}"
            if (firstItem.imageResId != 0) {
                ivThumb?.setImageResource(firstItem.imageResId)
            }
        }

        btnClose?.setOnClickListener {
            dialog.dismiss()
        }

        btnGoBack?.setOnClickListener {
            dialog.dismiss()
            showCancelReasonDialog()
        }

        btnConfirmCancel?.setOnClickListener {
            dialog.dismiss()
            performOrderCancellation(reason)
        }

        dialog.show()
    }

    private fun performOrderCancellation(reason: String) {
        val order = viewModel.selectedOrderForPayment.value
        val token = SessionManager(requireContext()).getAccessToken()

        showButtonLoadingState()

        if (order != null && !token.isNullOrEmpty()) {
            viewModel.cancelOrderOnApi(
                token = token,
                orderId = order.id,
                reason = reason,
                onSuccess = { message ->
                    showButtonSuccessState()
                    Toast.makeText(requireContext(), getString(R.string.order_cancelled_success), Toast.LENGTH_SHORT).show()
                },
                onError = { errorMessage ->
                    showButtonNormalState()
                    Toast.makeText(requireContext(), errorMessage, Toast.LENGTH_LONG).show()
                }
            )
        } else {
            showButtonSuccessState()
            Toast.makeText(requireContext(), getString(R.string.order_cancelled_success), Toast.LENGTH_SHORT).show()
        }
    }

    private fun showButtonNormalState() {
        binding.flCancelButtonContainer.visibility = View.VISIBLE
        binding.btnCancelOrder.visibility = View.VISIBLE
        binding.llCancellingLoader.visibility = View.GONE
        binding.llCancelSuccess.visibility = View.GONE
    }

    private fun showButtonLoadingState() {
        binding.flCancelButtonContainer.visibility = View.VISIBLE
        binding.btnCancelOrder.visibility = View.GONE
        binding.llCancellingLoader.visibility = View.VISIBLE
        binding.llCancelSuccess.visibility = View.GONE
    }

    private fun showButtonSuccessState() {
        binding.flCancelButtonContainer.visibility = View.VISIBLE
        binding.btnCancelOrder.visibility = View.GONE
        binding.llCancellingLoader.visibility = View.GONE
        binding.llCancelSuccess.visibility = View.VISIBLE
    }

    private fun observeSelectedOrder() {
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { order ->
            if (order != null) {
                bindOrderData(order)
                updateStatusUI(order)
                
                val token = SessionManager(requireContext()).getAccessToken()
                if (!token.isNullOrEmpty()) {
                    viewModel.fetchOrderTracking(token, order.id)
                }
            }
        }
        
        viewModel.orderTrackingDetails.observe(viewLifecycleOwner) { tracking ->
            if (tracking != null && tracking.success) {
                val realOrder = tracking.toOrder()
                bindOrderData(realOrder)
                updateStatusUI(realOrder)

                // Populate step times from live tracking events
                tracking.items?.forEach { item ->
                    item.liveTracking?.forEach { event ->
                        val status = event.trackingStatus?.uppercase(Locale.ROOT) ?: ""
                        val formattedDate = formatTrackingDate(event.trackingStatusDate)
                        when {
                            status.contains("PLACED") || status.contains("PENDING") -> binding.tvStep1Time.text = formattedDate
                            status.contains("CONFIRM") -> binding.tvStep2Time.text = formattedDate
                            status.contains("PACK") -> binding.tvStep3TimeDetail.text = formattedDate
                            status.contains("SHIP") -> {
                                binding.tvStep4Time.text = formattedDate
                                binding.tvStep2Time.text = formattedDate
                            }
                            status.contains("DELIVER") -> binding.tvStep5Time.text = formattedDate
                        }
                    }
                }
            }
        }
        
        viewModel.isCancellingOrder.observe(viewLifecycleOwner) { isCancelling ->
            if (isCancelling) {
                showButtonLoadingState()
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
                val outFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
                return outFormat.format(dateObj)
            }
        } catch (e: Exception) {
            // Fallback
        }
        return isoDateStr
    }

    private fun bindOrderData(order: Order) {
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

        binding.tvDeliveryAddress.text = addrText

        binding.tvOrderId.text = "Order ID: ${order.id}"
        binding.tvPlacedDate.text = "Placed on ${order.date}  |  ${order.time}"
        binding.tvOrderItemsTitle.text = "Order Items (${order.items.size})"

        // Set dynamic step times
        val placedTimeStr = "${order.date} | ${order.time}"
        binding.tvStep1Time.text = placedTimeStr
        binding.tvStep2Time.text = placedTimeStr
        binding.tvStep3TimeDetail.text = order.date
        binding.tvStep4Time.text = order.shippedDate ?: order.date
        binding.tvStep5Time.text = order.deliveredDate ?: order.expectedDeliveryRange ?: "Pending"
        
        // Items Adapter
        orderDetailAdapter.isCancelled = order.status == OrderStatus.CANCELLED
        orderDetailAdapter.submitList(order.items)
        
        // Expand footer
        if (order.items.size > 4) {
            binding.btnExpandItems.visibility = View.VISIBLE
            binding.tvMoreItems.text = "+${order.items.size - 4} more item"
        } else {
            binding.btnExpandItems.visibility = View.GONE
        }

        // Payment Summary from Backend
        val calculatedSubtotal = order.items.sumOf { it.price * it.quantity }
        val backendSubtotal = if (calculatedSubtotal > 0) {
            calculatedSubtotal
        } else if (order.subtotal > 0) {
            order.subtotal
        } else {
            order.totalAmount
        }

        val backendDiscount = order.discountAmount
        val backendDelivery = if (backendSubtotal >= 500) 0 else 60
        val backendTotal = (backendSubtotal + backendDelivery - backendDiscount).coerceAtLeast(0)

        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))

        binding.tvItemTotalLabel.text = getString(R.string.item_total_count, order.items.size)
        binding.tvItemTotal.text = "₹${formatter.format(backendSubtotal)}"

        if (backendDiscount > 0) {
            binding.llDiscountRow.visibility = View.VISIBLE
            binding.tvDiscountAmount.text = "-₹${formatter.format(backendDiscount)}"
        } else {
            binding.llDiscountRow.visibility = View.GONE
        }

        if (backendDelivery > 0) {
            binding.tvDeliveryCharges.text = "₹${formatter.format(backendDelivery)}"
            binding.tvDeliveryCharges.setTextColor(ContextCompat.getColor(requireContext(), R.color.black))
        } else {
            binding.tvDeliveryCharges.text = "FREE"
            binding.tvDeliveryCharges.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_green))
        }

        binding.tvTotalAmount.text = "₹${formatter.format(backendTotal)}"

        val paidDate = order.date
        val paymentMethodStr = if (order.paymentMethod.isNotBlank()) order.paymentMethod else "UPI"
        binding.tvPaidVia.text = "Paid via $paymentMethodStr"
        binding.tvPaidOnDate.text = "Paid on $paidDate"
    }

    private fun updateStatusUI(order: Order) {
        val context = requireContext()
        val greenColor = ContextCompat.getColor(context, R.color.primary_green)
        val grayColor = ContextCompat.getColor(context, R.color.divider_gray)
        val orangeColor = ContextCompat.getColor(context, R.color.status_pending_text)
        val pendingBg = ContextCompat.getColor(context, R.color.status_pending_bg)

        // Reset Stepper to default (Gray)
        val steps = listOf(binding.ivStep1, binding.ivStep2, binding.ivStep3, binding.ivStep4, binding.ivStep5)
        val lines = listOf(binding.line1to2, binding.line2to3Detail, binding.line3to4Detail, binding.line4to5Detail)
        
        steps.forEach { it.imageTintList = ColorStateList.valueOf(grayColor) }
        lines.forEach { it.setBackgroundColor(grayColor) }
        binding.ivStep5.backgroundTintList = ColorStateList.valueOf(grayColor)

        when (order.status) {
            OrderStatus.DELIVERED -> {
                binding.tvStatusBadge.text = getString(R.string.tab_delivered)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_delivered_bg))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_delivered_text))

                binding.cvDeliveredBannerDetail.visibility = View.VISIBLE
                binding.cvCancelledBannerDetail.visibility = View.GONE
                binding.tvDeliveredOnDate.text = order.deliveredDate ?: order.date
                
                binding.llCancelledExtraInfo.visibility = View.GONE
                binding.cvRateReview.visibility = View.VISIBLE
                binding.cvFooterMessage.visibility = View.GONE

                // Stepper - All Green
                steps.forEach { it.imageTintList = ColorStateList.valueOf(greenColor) }
                lines.forEach { it.setBackgroundColor(greenColor) }
                binding.ivStep5.backgroundTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep5.imageTintList = ColorStateList.valueOf(android.graphics.Color.WHITE)

                binding.cvRateReview.visibility = View.VISIBLE
                binding.cvFooterMessage.visibility = View.GONE
            }
            OrderStatus.SHIPPED -> {
                binding.tvStatusBadge.text = getString(R.string.tab_shipped)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_shipped_bg))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_shipped_text))

                binding.cvDeliveredBannerDetail.visibility = View.GONE
                binding.cvCancelledBannerDetail.visibility = View.GONE
                binding.cvRateReview.visibility = View.GONE
                binding.cvFooterMessage.visibility = View.VISIBLE
                binding.llCancelledExtraInfo.visibility = View.GONE
                binding.tvFooterTitle.text = "Order is Shipped"
                binding.tvFooterDesc.text = "Your order is in transit and will reach you soon."
                showButtonNormalState()

                // Stepper - Up to Shipped Green
                binding.ivStep1.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep2.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep3.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep4.imageTintList = ColorStateList.valueOf(greenColor)
                binding.line1to2.setBackgroundColor(greenColor)
                binding.line2to3Detail.setBackgroundColor(greenColor)
                binding.line3to4Detail.setBackgroundColor(greenColor)
            }
            OrderStatus.PROCESSING -> {
                binding.tvStatusBadge.text = getString(R.string.tab_processing)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_processing_bg))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_processing_text))

                binding.cvDeliveredBannerDetail.visibility = View.GONE
                binding.cvCancelledBannerDetail.visibility = View.GONE
                binding.cvRateReview.visibility = View.GONE
                binding.cvFooterMessage.visibility = View.VISIBLE
                binding.llCancelledExtraInfo.visibility = View.GONE
                binding.tvFooterTitle.text = "Order is being prepared"
                binding.tvFooterDesc.text = "We are preparing your order. It will be shipped soon."
                
                showButtonNormalState()

                // Stepper - Up to Packed Green
                binding.ivStep1.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep2.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep3.imageTintList = ColorStateList.valueOf(greenColor)
                binding.line1to2.setBackgroundColor(greenColor)
                binding.line2to3Detail.setBackgroundColor(greenColor)
            }
            OrderStatus.TO_PAY -> {
                binding.tvStatusBadge.text = getString(R.string.payment_pending)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(pendingBg)
                binding.tvStatusBadge.setTextColor(orangeColor)

                binding.cvDeliveredBannerDetail.visibility = View.GONE
                binding.cvCancelledBannerDetail.visibility = View.GONE
                binding.cvRateReview.visibility = View.GONE
                binding.cvFooterMessage.visibility = View.VISIBLE
                binding.llCancelledExtraInfo.visibility = View.GONE
                binding.tvFooterTitle.text = "Complete your payment"
                binding.tvFooterDesc.text = getString(R.string.order_confirmation_pending_msg)
                
                showButtonNormalState()

                // Stepper - Only Placed Green
                binding.ivStep1.imageTintList = ColorStateList.valueOf(greenColor)
            }
            OrderStatus.CANCELLED -> {
                binding.tvStatusBadge.text = getString(R.string.tab_cancelled)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_cancelled_bg))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_cancelled_text))

                binding.cvDeliveredBannerDetail.visibility = View.GONE
                binding.cvCancelledBannerDetail.visibility = View.VISIBLE
                binding.cvRateReview.visibility = View.GONE
                binding.cvFooterMessage.visibility = View.GONE
                binding.llCancelledExtraInfo.visibility = View.VISIBLE
                
                val cancelDateStr = if (!order.cancelledDate.isNullOrBlank() && !order.cancelledDate.contains("06 May, 2025")) {
                    order.cancelledDate
                } else {
                    "${order.date} | ${order.time}"
                }
                binding.tvCancelledOnDate.text = cancelDateStr
                binding.tvCancelledOnDateExtra.text = cancelDateStr
                binding.tvRefundAmount.text = "₹${order.totalAmount}"
                binding.tvRefundDate.text = "Refunded on\n${order.deliveredDate?.replace("|", "at") ?: "Pending"}"

                // Mock stepper times for Cancelled state
                binding.tvStep1Time.text = "${order.date} | ${order.time}"
                binding.tvStep2Time.text = "${order.date} | ${order.time}"
                binding.tvStep3TimeDetail.text = "${order.date} | ${order.time}"
                binding.tvStep4Time.text = "-"
                binding.tvStep5Time.text = cancelDateStr

                // Stepper - Up to Packed Green, Step 5 Red/X
                binding.ivStep1.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep2.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep3.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep4.imageTintList = ColorStateList.valueOf(greenColor)
                binding.ivStep5.imageTintList = ColorStateList.valueOf(android.graphics.Color.WHITE)
                binding.ivStep5.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.badge_red))
                binding.ivStep5.setImageResource(R.drawable.ic_close)
                binding.tvStep5Title.text = getString(R.string.tab_cancelled)

                binding.line1to2.setBackgroundColor(greenColor)
                binding.line2to3Detail.setBackgroundColor(greenColor)
                binding.line3to4Detail.setBackgroundColor(greenColor)
                binding.line4to5Detail.setBackgroundColor(greenColor)
            }
            else -> {
                binding.cvDeliveredBannerDetail.visibility = View.GONE
                binding.cvCancelledBannerDetail.visibility = View.GONE
                binding.cvRateReview.visibility = View.GONE
                binding.cvFooterMessage.visibility = View.VISIBLE
                binding.llCancelledExtraInfo.visibility = View.GONE
                
                binding.tvStatusBadge.text = getString(R.string.tab_cancelled)
                binding.tvStatusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_cancelled_bg))
                binding.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.status_cancelled_text))
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
