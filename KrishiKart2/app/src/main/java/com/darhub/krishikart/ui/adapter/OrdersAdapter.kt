package com.darhub.krishikart.ui.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.databinding.ItemOrderCardBinding
import com.darhub.krishikart.ui.util.ProductImageMapper

class OrdersAdapter(
    private val onTrackClick: (Order) -> Unit,
    private val onViewDetailsClick: (Order) -> Unit,
    private val onPayNowClick: (Order) -> Unit
) : ListAdapter<Order, OrdersAdapter.OrderViewHolder>(OrderDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class OrderViewHolder(private val binding: ItemOrderCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(order: Order) {
            val context = binding.root.context
            binding.tvOrderId.text = "${context.getString(R.string.order_id_label)}${order.id}"
            binding.tvOrderDateTime.text = "${order.date} | ${order.time}"
            binding.tvTotalAmount.text = "₹${order.totalAmount}"
            binding.tvPaymentStatus.text = if (order.status == OrderStatus.TO_PAY) "Pending" else order.paymentStatus
            binding.tvItemCount.text = "${order.items.size} items"
            binding.tvDeliveryInfo.text = order.deliveryInfo
            
            // Shipped specific fields
            binding.tvCourierPartner.text = order.courierPartner ?: "Delhivery Express"
            binding.tvTrackingId.text = order.trackingId ?: "123456789012"
            binding.tvShippedDate.text = "${context.getString(R.string.shipped_on)}${order.shippedDate ?: "22 May, 2025 | 10:30 AM"}"
            binding.tvDeliveredDate.text = "${context.getString(R.string.delivered_on_label)}${order.deliveredDate ?: "25 May, 2025"}"

            val cancelTime = if (!order.cancelledDate.isNullOrBlank() && !order.cancelledDate.contains("06 May, 2025")) {
                order.cancelledDate
            } else {
                "${order.date} | ${order.time}"
            }
            binding.tvCancelledDate.text = "Cancelled on: $cancelTime"
            binding.tvExpectedDelivery.text = "Expected Delivery: ${order.expectedDeliveryRange ?: "25 May - 27 May, 2025"}"

            // Rating
            if (order.rating != null) {
                binding.llRating.visibility = View.VISIBLE
                binding.tvRating.text = "(${order.rating})"
            } else {
                binding.llRating.visibility = View.GONE
            }

            // Set Status UI
            setStatusUI(order.status)

            // Setup item images
            binding.llItemImages.removeAllViews()
            val maxVisible = 3
            order.items.take(maxVisible).forEach { item ->
                val imageView = ImageView(context)
                val boxSize = (46 * context.resources.displayMetrics.density).toInt()
                val params = LinearLayout.LayoutParams(boxSize, boxSize)
                params.setMargins(0, 0, (12 * context.resources.displayMetrics.density).toInt(), 0)
                imageView.layoutParams = params
                val bg = GradientDrawable()
                bg.cornerRadius = 8 * context.resources.displayMetrics.density
                bg.setStroke(1, Color.parseColor("#EEEEEE"))
                bg.setColor(Color.WHITE)
                imageView.background = bg
                
                ProductImageMapper.loadProductImage(
                    imageView,
                    imageUrl = item.imageUrl,
                    imageResId = item.imageResId,
                    productName = item.name
                )
                
                binding.llItemImages.addView(imageView)
            }

            if (order.items.size > maxVisible) {
                val tvMore = TextView(context)
                tvMore.text = "+${order.items.size - maxVisible}\nmore"
                tvMore.textSize = 10f
                tvMore.setTextColor(Color.GRAY)
                tvMore.setLineSpacing(0f, 0.8f)
                val boxSize = (46 * context.resources.displayMetrics.density).toInt()
                val params = LinearLayout.LayoutParams(boxSize, boxSize)
                tvMore.layoutParams = params
                tvMore.gravity = Gravity.CENTER
                
                val shape = GradientDrawable()
                shape.cornerRadius = 8 * context.resources.displayMetrics.density
                shape.setColor(Color.parseColor("#F5F5F5"))
                tvMore.background = shape
                
                binding.llItemImages.addView(tvMore)
            }

            binding.btnTrackOrder.setOnClickListener { onTrackClick(order) }
            binding.btnViewDetails.setOnClickListener { onViewDetailsClick(order) }
            binding.btnPayNow.setOnClickListener { onPayNowClick(order) }
            binding.root.setOnClickListener { onViewDetailsClick(order) }
            
            // Buttons and Timer visibility based on status
            binding.btnViewDetails.visibility = View.VISIBLE
            when (order.status) {
                OrderStatus.TO_PAY -> {
                    binding.llTrackingInfo.visibility = View.GONE
                    binding.llPriceInfo.visibility = View.VISIBLE
                    binding.btnTrackOrder.visibility = View.GONE
                    binding.btnPayNow.visibility = View.VISIBLE
                    binding.llTimerBar.visibility = View.VISIBLE
                    binding.tvTimerText.text = "Unpaid orders are cancelled after 30 minutes"
                    binding.llExpectedDelivery.visibility = View.VISIBLE
                    binding.llDeliveryInfo.visibility = View.GONE
                    binding.llShippedOnFooter.visibility = View.GONE
                    binding.tvExpectedDelivery.text = "${context.getString(R.string.expected_delivery)} 15 May - 17 May, 2025"
                }
                OrderStatus.PROCESSING -> {
                    binding.llTrackingInfo.visibility = View.GONE
                    binding.llPriceInfo.visibility = View.VISIBLE
                    binding.btnTrackOrder.visibility = View.GONE
                    binding.btnPayNow.visibility = View.GONE
                    binding.llTimerBar.visibility = View.GONE
                    binding.llExpectedDelivery.visibility = View.VISIBLE
                    binding.llDeliveryInfo.visibility = View.GONE
                    binding.llShippedOnFooter.visibility = View.GONE
                    binding.tvExpectedDelivery.text = "${context.getString(R.string.expected_delivery)} 15 May - 17 May, 2025"
                }
                OrderStatus.SHIPPED -> {
                    binding.llTrackingInfo.visibility = View.VISIBLE
                    binding.llPriceInfo.visibility = View.GONE
                    binding.btnTrackOrder.visibility = View.VISIBLE
                    binding.btnPayNow.visibility = View.GONE
                    binding.llTimerBar.visibility = View.GONE
                    binding.llExpectedDelivery.visibility = View.VISIBLE
                    binding.llDeliveryInfo.visibility = View.GONE
                    binding.llShippedOnFooter.visibility = View.VISIBLE
                    binding.llDeliveredOnFooter.visibility = View.GONE
                }
                OrderStatus.DELIVERED -> {
                    binding.llTrackingInfo.visibility = View.GONE
                    binding.llPriceInfo.visibility = View.VISIBLE
                    binding.btnTrackOrder.visibility = View.GONE
                    binding.btnPayNow.visibility = View.GONE
                    binding.llTimerBar.visibility = View.GONE
                    binding.llExpectedDelivery.visibility = View.GONE
                    binding.llDeliveryInfo.visibility = View.GONE
                    binding.llShippedOnFooter.visibility = View.GONE
                    binding.llDeliveredOnFooter.visibility = View.VISIBLE
                    binding.llCancelledOnFooter.visibility = View.GONE
                    binding.tvPaymentStatus.visibility = View.VISIBLE
                    binding.tvRefunded.visibility = View.GONE
                }
                OrderStatus.CANCELLED -> {
                    binding.llTrackingInfo.visibility = View.GONE
                    binding.llPriceInfo.visibility = View.VISIBLE
                    binding.btnTrackOrder.visibility = View.GONE
                    binding.btnPayNow.visibility = View.GONE
                    binding.llTimerBar.visibility = View.GONE
                    binding.llExpectedDelivery.visibility = View.GONE
                    binding.llDeliveryInfo.visibility = View.GONE
                    binding.llShippedOnFooter.visibility = View.GONE
                    binding.llDeliveredOnFooter.visibility = View.GONE
                    binding.llCancelledOnFooter.visibility = View.VISIBLE
                    binding.tvPaymentStatus.visibility = View.GONE
                    binding.tvRefunded.visibility = View.VISIBLE
                }
                else -> {
                    binding.llTrackingInfo.visibility = View.GONE
                    binding.llPriceInfo.visibility = View.VISIBLE
                    binding.btnTrackOrder.visibility = View.GONE
                    binding.btnPayNow.visibility = View.GONE
                    binding.llTimerBar.visibility = View.GONE
                    binding.llExpectedDelivery.visibility = View.GONE
                    binding.llDeliveryInfo.visibility = View.VISIBLE
                    binding.llShippedOnFooter.visibility = View.GONE
                    binding.llDeliveredOnFooter.visibility = View.GONE
                }
            }
        }

        private fun setStatusUI(status: OrderStatus) {
            val context = binding.root.context
            val bgColor: Int
            val textColor: Int
            val iconRes: Int
            val text: String
            val subText: String?

            when (status) {
                OrderStatus.SHIPPED -> {
                    bgColor = R.color.status_shipped_bg
                    textColor = R.color.status_shipped_text
                    iconRes = R.drawable.ic_delivery
                    text = context.getString(R.string.tab_shipped)
                    subText = null
                }
                OrderStatus.DELIVERED -> {
                    bgColor = R.color.status_delivered_bg
                    textColor = R.color.status_delivered_text
                    iconRes = R.drawable.ic_check_circle
                    text = context.getString(R.string.tab_delivered)
                    subText = null
                }
                OrderStatus.PROCESSING -> {
                    bgColor = R.color.status_processing_bg
                    textColor = R.color.status_processing_text
                    iconRes = R.drawable.ic_time
                    text = context.getString(R.string.tab_processing)
                    subText = context.getString(R.string.order_preparing)
                }
                OrderStatus.CANCELLED -> {
                    bgColor = R.color.status_cancelled_bg
                    textColor = R.color.status_cancelled_text
                    iconRes = R.drawable.ic_close
                    text = context.getString(R.string.tab_cancelled)
                    subText = null
                }
                OrderStatus.TO_PAY -> {
                    bgColor = R.color.status_pending_bg
                    textColor = R.color.status_pending_text
                    iconRes = R.drawable.ic_time
                    text = context.getString(R.string.payment_pending)
                    subText = null
                }
            }

            binding.statusBadge.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, bgColor))
            binding.tvStatusText.text = text
            binding.tvStatusText.setTextColor(ContextCompat.getColor(context, textColor))
            binding.ivStatusIcon.setImageResource(iconRes)
            binding.ivStatusIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, textColor))
            
            if (subText != null) {
                binding.tvStatusSubtext.visibility = View.VISIBLE
                binding.tvStatusSubtext.text = subText
            } else {
                binding.tvStatusSubtext.visibility = View.GONE
            }
        }
    }

    class OrderDiffCallback : DiffUtil.ItemCallback<Order>() {
        override fun areItemsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Order, newItem: Order): Boolean = oldItem == newItem
    }
}
