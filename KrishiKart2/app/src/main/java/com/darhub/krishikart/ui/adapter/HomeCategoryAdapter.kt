package com.darhub.krishikart.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.darhub.krishikart.R
import com.darhub.krishikart.data.network.models.CategoryData

class HomeCategoryAdapter(
    private val categories: List<CategoryData>,
    private val onCategoryClick: (CategoryData) -> Unit
) : RecyclerView.Adapter<HomeCategoryAdapter.HomeCategoryViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HomeCategoryViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_category_home, parent, false)
        return HomeCategoryViewHolder(view)
    }

    override fun onBindViewHolder(holder: HomeCategoryViewHolder, position: Int) {
        val category = categories[position]
        holder.bind(category, onCategoryClick)
    }

    override fun getItemCount(): Int = categories.size

    class HomeCategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvCategoryTitle)
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivCategoryIcon)

        fun bind(category: CategoryData, onCategoryClick: (CategoryData) -> Unit) {
            tvTitle.text = category.name
            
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
