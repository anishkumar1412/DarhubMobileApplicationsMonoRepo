package com.darhub.krishikart.ui.adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.databinding.ItemCartBinding
import com.darhub.krishikart.ui.util.ProductImageMapper

class CartAdapter(
    private val onQuantityChanged: (CartItem, Int) -> Unit,
    private val onItemDeleted: (CartItem) -> Unit,
    private val onWishlistToggle: (CartItem) -> Unit
) : ListAdapter<CartItem, CartAdapter.CartViewHolder>(CartDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class CartViewHolder(private val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: CartItem) {
            ProductImageMapper.loadProductImage(
                binding.ivProduct,
                imageUrl = item.imageUrl,
                imageResId = item.imageResId,
                productName = item.name
            )

            binding.tvName.text = item.name
            binding.tvSize.text = item.size
            binding.tvPrice.text = "₹${item.price}"
            binding.tvOldPrice.text = "₹${item.oldPrice}"
            binding.tvOldPrice.paintFlags = binding.tvOldPrice.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            if (item.discount) {
                binding.tvDiscount.visibility = View.VISIBLE
                val percentage = if (item.oldPrice > item.price) {
                    ((item.oldPrice - item.price) * 100 / item.oldPrice)
                } else 0
                binding.tvDiscount.text = if (item.discountText.isNotEmpty()) item.discountText else if (percentage > 0) "$percentage% OFF" else "OFFER"
            } else {
                binding.tvDiscount.visibility = View.GONE
            }
            binding.tvQuantity.text = item.quantity.toString()
            
            // Mock Rating
            binding.tvRatingValue.text = "4.6 (128)"

            binding.ivAdd.setOnClickListener {
                onQuantityChanged(item, item.quantity + 1)
            }

            binding.ivMinus.setOnClickListener {
                if (item.quantity > 1) {
                    onQuantityChanged(item, item.quantity - 1)
                } else {
                    onItemDeleted(item)
                }
            }
            
            binding.btnRemove.setOnClickListener {
                onItemDeleted(item)
            }

            binding.ivHeart.setOnClickListener {
                onWishlistToggle(item)
            }
        }
    }

    class CartDiffCallback : DiffUtil.ItemCallback<CartItem>() {
        override fun areItemsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: CartItem, newItem: CartItem): Boolean {
            return oldItem == newItem
        }
    }
}
