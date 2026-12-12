package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.R
import com.darhub.krishikart.data.repository.MainRepository
import com.darhub.krishikart.ui.adapter.OrderDetailAdapter
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.darhub.krishikart.ui.util.SessionManager
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class CancellationDetailsFragment : Fragment() {

    private lateinit var viewModel: MainViewModel
    private lateinit var orderDetailAdapter: OrderDetailAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_cancellation_details, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val factory = ViewModelFactory(MainRepository())
        viewModel = ViewModelProvider(requireActivity(), factory)[MainViewModel::class.java]

        setupRecyclerView(view)
        setupClickListeners(view)
        observeSelectedOrder(view)
    }

    private fun setupRecyclerView(view: View) {
        orderDetailAdapter = OrderDetailAdapter(
            onBuyAgainClick = { item ->
                viewModel.addToCart(item)
                Toast.makeText(requireContext(), "${item.name} added to cart", Toast.LENGTH_SHORT).show()
            }
        )
        orderDetailAdapter.isCancelled = true
        view.findViewById<RecyclerView>(R.id.rvOrderItems)?.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = orderDetailAdapter
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnContactSupport)?.setOnClickListener {
            try {
                findNavController().navigate(R.id.contactSupportFragment)
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Redirecting to Support...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun observeSelectedOrder(view: View) {
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { order ->
            if (order != null) {
                val orderIdStr = if (order.id.startsWith("KK")) order.id else "KK2504190925"
                view.findViewById<TextView>(R.id.tvOrderId)?.text = "Order ID: $orderIdStr"

                val dateStr = if (order.date.isNotBlank()) "${order.date} | ${order.time}" else "18 Apr, 2025 | 04:10 PM"
                view.findViewById<TextView>(R.id.tvPlacedDate)?.text = "Placed on $dateStr"

                val calculatedItemsTotal = order.items.sumOf { it.price * it.quantity }
                val totalAmt = if (order.totalAmount > 0) order.totalAmount else if (calculatedItemsTotal > 0) calculatedItemsTotal else order.subtotal
                view.findViewById<TextView>(R.id.tvTotalOrderAmount)?.text = "₹$totalAmt"

                val itemsCount = order.items.size
                view.findViewById<TextView>(R.id.tvItemsCount)?.text = "$itemsCount items"
                view.findViewById<TextView>(R.id.tvOrderedItemsHeader)?.text = "Ordered Items ($itemsCount)"

                val actualCancelDate = if (!order.cancelledDate.isNullOrBlank() && !order.cancelledDate.contains("06 May, 2025")) {
                    order.cancelledDate
                } else {
                    dateStr
                }

                view.findViewById<TextView>(R.id.tvTimelinePlacedDate)?.text = dateStr
                view.findViewById<TextView>(R.id.tvTimelineRequestedDate)?.text = actualCancelDate
                view.findViewById<TextView>(R.id.tvTimelineCancelledDate)?.text = actualCancelDate

                // Dynamic User Address & Payment Summary
                val sessionManager = SessionManager(requireContext())
                val userDetails = sessionManager.getUserDetails()
                val userName = userDetails.name.ifBlank { "Farmer User" }
                val userPhone = userDetails.phone.ifBlank { "+91 98765 43210" }
                val formattedPhone = if (userPhone.startsWith("+91")) userPhone else "+91 $userPhone"

                view.findViewById<TextView>(R.id.tvDeliveryAddressSummary)?.text = "$userName\nPatia, Bhubaneswar,\nOdisha - 751024\n$formattedPhone"

                val paymentMethodStr = if (order.paymentStatus.isNotBlank()) order.paymentStatus else "UPI Payment"
                view.findViewById<TextView>(R.id.tvPaymentMethodSummary)?.text = "$paymentMethodStr\nPaid: ₹$totalAmt\n(Refund processed)"

                view.findViewById<TextView>(R.id.tvCancelledOnSummary)?.text = actualCancelDate.replace(" | ", "\n")

                // Submit backend order items to RecyclerView adapter
                orderDetailAdapter.submitList(order.items)

                // Bind thumbnails dynamically from backend order items
                val ivThumb1 = view.findViewById<ImageView>(R.id.ivCancelThumb1)
                val ivThumb2 = view.findViewById<ImageView>(R.id.ivCancelThumb2)
                val ivThumb3 = view.findViewById<ImageView>(R.id.ivCancelThumb3)
                val tvThumbOverflow = view.findViewById<TextView>(R.id.tvCancelThumbOverflow)

                val items = order.items
                if (items.isNotEmpty()) {
                    ivThumb1?.visibility = View.VISIBLE
                    ProductImageMapper.loadProductImage(
                        ivThumb1,
                        items[0].imageUrl,
                        items[0].imageResId,
                        items[0].name
                    )

                    if (items.size > 1) {
                        ivThumb2?.visibility = View.VISIBLE
                        ProductImageMapper.loadProductImage(
                            ivThumb2,
                            items[1].imageUrl,
                            items[1].imageResId,
                            items[1].name
                        )
                    } else {
                        ivThumb2?.visibility = View.GONE
                    }

                    if (items.size > 2) {
                        ivThumb3?.visibility = View.VISIBLE
                        ProductImageMapper.loadProductImage(
                            ivThumb3,
                            items[2].imageUrl,
                            items[2].imageResId,
                            items[2].name
                        )
                    } else {
                        ivThumb3?.visibility = View.GONE
                    }

                    if (items.size > 3) {
                        tvThumbOverflow?.visibility = View.VISIBLE
                        tvThumbOverflow?.text = "+${items.size - 3}"
                    } else {
                        tvThumbOverflow?.visibility = View.GONE
                    }
                }
            }
        }
    }
}
