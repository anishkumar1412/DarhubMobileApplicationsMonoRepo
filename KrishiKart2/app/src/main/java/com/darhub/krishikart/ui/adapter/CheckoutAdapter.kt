package com.darhub.krishikart.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.databinding.ItemCheckoutBinding
import com.darhub.krishikart.ui.util.ProductImageMapper

class CheckoutAdapter : ListAdapter<CartItem, CheckoutAdapter.CheckoutViewHolder>(CheckoutDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CheckoutViewHolder {
        val binding = ItemCheckoutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CheckoutViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CheckoutViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class CheckoutViewHolder(private val binding: ItemCheckoutBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CartItem) {
            binding.tvName.text = item.name
            binding.tvSize.text = "Size: ${item.size}"
            binding.tvPrice.text = "₹${item.price}"
            binding.tvQuantity.text = "Qty: ${item.quantity}"
            
            ProductImageMapper.loadProductImage(
                binding.ivProduct,
                imageUrl = item.imageUrl,
                imageResId = item.imageResId,
                productName = item.name
            )

            if (item.discount) {
                binding.tvDiscount.visibility = View.VISIBLE
                val percentage = if (item.oldPrice > item.price) {
                    ((item.oldPrice - item.price) * 100 / item.oldPrice)
                } else 0
                binding.tvDiscount.text = if (item.discountText.isNotEmpty()) item.discountText else if (percentage > 0) "$percentage% OFF" else "OFFER"
            } else {
                binding.tvDiscount.visibility = View.GONE
            }
        }
    }

    class CheckoutDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.id == newItem.id
        }
        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
}
