package com.darhub.darhubpilot.ui.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository.InventoryItem
import com.darhub.darhubpilot.data.repository.MissionRepository.StockStatus

// ==========================================
// 1. ALL INVENTORY (Vertical List)
// ==========================================
class AllInventoryAdapter(
    private var items: List<InventoryItem>,
    private val onItemClick: (InventoryItem) -> Unit
) : RecyclerView.Adapter<AllInventoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvListItemName)
        val tvSku: TextView = view.findViewById(R.id.tvListItemSku)
        val tvQty: TextView = view.findViewById(R.id.tvListItemQty)
        val tvStatus: TextView = view.findViewById(R.id.tvListItemStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_inventory_list, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvName.text = item.name
        holder.tvSku.text = context.getString(R.string.format_sku, item.sku)
        holder.tvQty.text = context.getString(R.string.label_qty, item.quantity)
        holder.tvStatus.text = item.status.label

        // Dynamic Badge Colors
        when (item.status) {
            StockStatus.IN_STOCK -> {
                holder.tvStatus.setTextColor(Color.parseColor("#2E7D32")) // Green
                holder.tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
            }
            StockStatus.LOW_STOCK -> {
                holder.tvStatus.setTextColor(Color.parseColor("#F57C00")) // Orange
                holder.tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
            }
            StockStatus.OUT_OF_STOCK -> {
                holder.tvStatus.setTextColor(Color.parseColor("#D32F2F")) // Red
                holder.tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
            }
            else -> {
                holder.tvStatus.setTextColor(Color.parseColor("#1976D2")) // Blue
                holder.tvStatus.setBackgroundColor(Color.parseColor("#E3F2FD"))
            }
        }

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount() = items.size

    // For the Search Bar feature
    fun updateList(newItems: List<InventoryItem>) {
        items = newItems
        notifyDataSetChanged()
    }
}

// ==========================================
// 2. LOW STOCK ALERTS (Horizontal Carousel)
// ==========================================
class LowStockAdapter(
    private val items: List<InventoryItem>,
    private val onItemClick: (InventoryItem) -> Unit
) : RecyclerView.Adapter<LowStockAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvPartName)
        val tvQty: TextView = view.findViewById(R.id.tvPartQty)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_low_stock, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val context = holder.itemView.context

        holder.tvName.text = item.name
        holder.tvQty.text = context.getString(R.string.label_qty, item.quantity)

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    override fun getItemCount() = items.size
}