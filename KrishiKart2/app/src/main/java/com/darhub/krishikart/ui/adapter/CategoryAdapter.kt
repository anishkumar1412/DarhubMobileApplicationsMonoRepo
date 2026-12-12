package com.darhub.krishikart.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.CategoryData

class CategoryAdapter(
    private val categories: List<CategoryData>,
    private val onCategoryClick: (CategoryData) -> Unit
) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category, parent, false)
        return CategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
        val category = categories[position]
        holder.bind(category, onCategoryClick)
    }

    override fun getItemCount(): Int = categories.size

    class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvDesc: TextView = itemView.findViewById(R.id.tvDesc)
        private val tvCount: TextView = itemView.findViewById(R.id.tvCount)
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)

        fun bind(category: CategoryData, onCategoryClick: (CategoryData) -> Unit) {
            tvTitle.text = category.name
            tvDesc.text = category.description ?: ""
            val count = category.productsCount ?: category.products ?: 0
            val countStr = "$count Products"
            tvCount.text = countStr
            
            val imageUrl = category.image
            if (!imageUrl.isNullOrEmpty()) {
                Glide.with(itemView.context)
                    .load(imageUrl)
                    .placeholder(R.drawable.ic_fertilizer) // fallback
                    .into(ivIcon)
            } else {
                ivIcon.setImageResource(R.drawable.ic_fertilizer)
            }

            itemView.setOnClickListener { onCategoryClick(category) }
        }
    }
}
