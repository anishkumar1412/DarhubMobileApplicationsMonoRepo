package com.darhub.krishikart.ui.view

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.view.View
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
import com.darhub.krishikart.ui.viewmodel.MainViewModel
import com.darhub.krishikart.ui.viewmodel.ViewModelFactory

class RefundDetailsFragment : Fragment(R.layout.fragment_refund_details) {

    private lateinit var viewModel: MainViewModel
    private lateinit var orderDetailAdapter: OrderDetailAdapter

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

        view.findViewById<ImageView>(R.id.btnCopyRefundId)?.setOnClickListener {
            val refundId = view.findViewById<TextView>(R.id.tvValRefundId)?.text?.toString() ?: "RFND2504190925"
            copyToClipboard("Refund ID", refundId)
        }

        view.findViewById<ImageView>(R.id.btnCopyUtr)?.setOnClickListener {
            val utr = view.findViewById<TextView>(R.id.tvValUtr)?.text?.toString() ?: "412345678912"
            copyToClipboard("UTR Reference", utr)
        }
    }

    private fun observeSelectedOrder(view: View) {
        viewModel.selectedOrderForPayment.observe(viewLifecycleOwner) { order ->
            if (order != null) {
                val orderIdStr = order.id.ifBlank { "KK2504190925" }
                view.findViewById<TextView>(R.id.tvOrderId)?.text = "Order ID: $orderIdStr"

                val dateStr = if (order.date.isNotBlank()) "${order.date} | ${order.time}" else "19 Apr, 2025 | 09:25 AM"
                view.findViewById<TextView>(R.id.tvCancelledDate)?.text = "Cancelled on $dateStr"

                val calculatedItemsTotal = order.items.sumOf { it.price * it.quantity }
                val totalAmt = if (order.totalAmount > 0) order.totalAmount else if (calculatedItemsTotal > 0) calculatedItemsTotal else order.subtotal
                val refundAmt = if (order.discountAmount > 0) order.discountAmount else totalAmt
                val netPaid = (totalAmt - refundAmt).coerceAtLeast(0)

                view.findViewById<TextView>(R.id.tvTotalOrderAmount)?.text = "₹$totalAmt"
                view.findViewById<TextView>(R.id.tvValRefundAmount)?.text = "₹$refundAmt"
                view.findViewById<TextView>(R.id.tvRefundAmountBadge)?.text = "₹$refundAmt"
                view.findViewById<TextView>(R.id.tvValRefundId)?.text = "RFND${orderIdStr.replace("KK", "")}"
                view.findViewById<TextView>(R.id.tvItemsCount)?.text = "${order.items.size} items"

                // Payment Summary
                view.findViewById<TextView>(R.id.tvValSummaryTotalOrderAmount)?.text = "₹$totalAmt"
                view.findViewById<TextView>(R.id.tvValSummaryRefundAmount)?.text = "₹$refundAmt"
                view.findViewById<TextView>(R.id.tvValSummaryNetPaid)?.text = "₹$netPaid"

                // Submit backend order items to RecyclerView adapter
                orderDetailAdapter.submitList(order.items)

                // Bind thumbnails dynamically from backend order items
                val ivThumb1 = view.findViewById<ImageView>(R.id.ivThumb1)
                val ivThumb2 = view.findViewById<ImageView>(R.id.ivThumb2)
                val ivThumb3 = view.findViewById<ImageView>(R.id.ivThumb3)
                val tvThumbOverflow = view.findViewById<TextView>(R.id.tvThumbOverflow)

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

    private fun copyToClipboard(label: String, text: String) {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(requireContext(), "$label copied to clipboard", Toast.LENGTH_SHORT).show()
    }
}
