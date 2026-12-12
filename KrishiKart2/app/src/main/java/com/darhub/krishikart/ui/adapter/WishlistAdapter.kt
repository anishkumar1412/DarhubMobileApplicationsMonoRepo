package com.darhub.krishikart.ui.adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.WishlistItem
import com.darhub.krishikart.databinding.ItemWishlistBinding

class WishlistAdapter(
    private val onAddToCartClick: (WishlistItem) -> Unit,
    private val onRemoveClick: (WishlistItem) -> Unit,
    private val onSelectionToggle: (WishlistItem) -> Unit
) : ListAdapter<WishlistItem, WishlistAdapter.WishlistViewHolder>(WishlistDiffCallback()) {

    var isManageMode: Boolean = false
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): WishlistViewHolder {
        val binding = ItemWishlistBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return WishlistViewHolder(binding)
    }

    override fun onBindViewHolder(holder: WishlistViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class WishlistViewHolder(private val binding: ItemWishlistBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: WishlistItem) {
            binding.cbSelect.visibility = if (isManageMode) View.VISIBLE else View.GONE
            binding.cbSelect.isChecked = item.isSelected
            binding.cbSelect.setBackgroundResource(
                if (item.isSelected) R.drawable.ic_check_circle else R.drawable.ic_check_circle_outline
            )

            binding.ivProduct.setImageResource(item.imageResId)
            binding.tvProductName.text = item.name
            binding.tvProductSize.text = item.size
            binding.tvRatingValue.text = "${item.rating} (${item.reviewCount})"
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

            binding.btnAddToCart.setOnClickListener { onAddToCartClick(item) }
            binding.btnRemove.setOnClickListener { onRemoveClick(item) }
            binding.ivHeart.setOnClickListener { onRemoveClick(item) }
            
            binding.cbSelect.setOnClickListener { onSelectionToggle(item) }
            binding.root.setOnClickListener {
                if (isManageMode) {
                    onSelectionToggle(item)
                }
            }
        }
    }

    class WishlistDiffCallback : DiffUtil.ItemCallback<WishlistItem>() {
        override fun areItemsTheSame(oldItem: WishlistItem, newItem: WishlistItem): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: WishlistItem, newItem: WishlistItem): Boolean {
            return oldItem == newItem
        }
    }
}
