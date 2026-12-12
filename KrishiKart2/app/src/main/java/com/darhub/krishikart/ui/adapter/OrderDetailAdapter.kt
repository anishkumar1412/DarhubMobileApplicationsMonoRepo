package com.darhub.krishikart.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.databinding.ItemOrderDetailProductBinding
import com.darhub.krishikart.ui.util.ProductImageMapper
import java.util.Locale

class OrderDetailAdapter(
    private val onBuyAgainClick: (CartItem) -> Unit
) : ListAdapter<CartItem, OrderDetailAdapter.ViewHolder>(DiffCallback()) {

    var isCancelled: Boolean = false

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderDetailProductBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemOrderDetailProductBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CartItem) {
            ProductImageMapper.loadProductImage(
                binding.ivProduct,
                imageUrl = item.imageUrl,
                imageResId = item.imageResId,
                productName = item.name
            )

            binding.tvName.text = item.name
            binding.tvSize.text = "Size: ${item.size}"
            binding.tvQuantity.text = "Qty: ${item.quantity}"
            binding.tvPrice.text = "₹${item.price * item.quantity}"
            
            if (!item.itemStatus.isNullOrBlank()) {
                binding.btnBuyAgain.visibility = View.GONE
                binding.tvItemStatus.visibility = View.VISIBLE
                binding.tvItemStatus.text = item.itemStatus
                when (item.itemStatus.uppercase(Locale.ROOT)) {
                    "DELIVERED" -> binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.status_delivered_text))
                    "SHIPPED" -> binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.status_shipped_text))
                    "PROCESSING", "PLACED", "CONFIRMED" -> binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.status_processing_text))
                    "CANCELLED" -> binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.badge_red))
                    else -> binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.text_green))
                }
            } else if (isCancelled) {
                binding.btnBuyAgain.visibility = View.GONE
                binding.tvItemStatus.visibility = View.VISIBLE
                binding.tvItemStatus.text = "CANCELLED"
                binding.tvItemStatus.setTextColor(ContextCompat.getColor(binding.root.context, R.color.badge_red))
            } else {
                binding.btnBuyAgain.visibility = View.VISIBLE
                binding.tvItemStatus.visibility = View.GONE
            }

            binding.btnBuyAgain.setOnClickListener { onBuyAgainClick(item) }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean =
            oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean =
            oldItem == newItem
    }
}
