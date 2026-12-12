package com.darhub.darhubpilot.ui.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import java.text.NumberFormat

class StockOrderAdapter(
    private var items: List<MissionRepository.StockOrder>,
    private val currencyFormat: NumberFormat,
    private val onClick: (MissionRepository.StockOrder) -> Unit
) : RecyclerView.Adapter<StockOrderAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvBadge: TextView = view.findViewById(R.id.tvStockStatusBadge)
        val tvOrderId: TextView = view.findViewById(R.id.tvStockOrderId)
        val tvItemName: TextView = view.findViewById(R.id.tvStockItemName)
        val tvSku: TextView = view.findViewById(R.id.tvStockSku)
        val tvVendor: TextView = view.findViewById(R.id.tvStockVendor)
        val tvLocation: TextView = view.findViewById(R.id.tvStockLocation)
        val tvOrderedDate: TextView = view.findViewById(R.id.tvStockOrderedDate)
        val tvEstDelivery: TextView = view.findViewById(R.id.tvStockEstDelivery)
        val tvSubtext: TextView = view.findViewById(R.id.tvStockDeliverySubtext)
        val tvQty: TextView = view.findViewById(R.id.tvStockQty)
        val tvValue: TextView = view.findViewById(R.id.tvStockValue)
        val dateStep1: TextView = view.findViewById(R.id.dateStep1)
        val dateStep2: TextView = view.findViewById(R.id.dateStep2)
        val dateStep3: TextView = view.findViewById(R.id.dateStep3)
        val labelStep3: TextView = view.findViewById(R.id.labelStep3)
        val dotStep2: ImageView = view.findViewById(R.id.dotStep2)
        val dotStep3: ImageView = view.findViewById(R.id.dotStep3)
        val line1to2: View = view.findViewById(R.id.lineStep1to2)
        val line2to3: View = view.findViewById(R.id.lineStep2to3)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_stock_order, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val order = items[position]
        holder.tvBadge.text = order.status.label
        holder.tvOrderId.text = order.orderId
        holder.tvItemName.text = order.itemName
        holder.tvSku.text = "SKU: ${order.sku}"
        holder.tvVendor.text = order.vendor
        holder.tvLocation.text = order.originLocation
        holder.tvOrderedDate.text = order.orderedDate
        holder.tvEstDelivery.text = order.estDeliveryDate
        holder.tvSubtext.text = order.deliverySubtext
        holder.tvQty.text = "${order.quantity} Units"
        holder.tvValue.text = "₹${currencyFormat.format(order.orderValue)}"
        holder.dateStep1.text = order.datePlaced
        holder.dateStep2.text = order.dateShipped ?: "Pending"
        holder.dateStep3.text = order.dateTransitOrOut ?: "Pending"

        val colorGreen = Color.parseColor("#4CAF50")
        val colorBlue = Color.parseColor("#1976D2")
        val colorOrange = Color.parseColor("#F57C00")
        val colorGrey = Color.parseColor("#E0E0E0")
        val colorLightPurple = Color.parseColor("#E8EAF6")
        val colorDarkPurple = Color.parseColor("#3F51B5")

        when (order.status) {
            MissionRepository.LogisticsStatus.UPCOMING -> {
                holder.tvBadge.setTextColor(colorDarkPurple)
                holder.tvBadge.setBackgroundColor(colorLightPurple)
                holder.dotStep2.setColorFilter(colorGrey)
                holder.dotStep3.setColorFilter(colorGrey)
                holder.line1to2.setBackgroundColor(colorGrey)
                holder.line2to3.setBackgroundColor(colorGrey)
                holder.labelStep3.text = "In Transit"
                holder.labelStep3.setTextColor(colorGrey)
                holder.dotStep3.setImageResource(android.R.drawable.presence_invisible)
            }
            MissionRepository.LogisticsStatus.IN_TRANSIT -> {
                holder.tvBadge.setTextColor(colorBlue)
                holder.tvBadge.setBackgroundColor(Color.parseColor("#E3F2FD"))
                holder.dotStep2.setColorFilter(colorGreen)
                holder.dotStep3.setColorFilter(colorBlue)
                holder.line1to2.setBackgroundColor(colorGreen)
                holder.line2to3.setBackgroundColor(colorBlue)
                holder.labelStep3.text = "In Transit"
                holder.labelStep3.setTextColor(colorBlue)
                holder.dotStep3.setImageResource(android.R.drawable.ic_dialog_map)
            }
            MissionRepository.LogisticsStatus.OUT_FOR_DELIVERY -> {
                holder.tvBadge.setTextColor(colorOrange)
                holder.tvBadge.setBackgroundColor(Color.parseColor("#FFF3E0"))
                holder.dotStep2.setColorFilter(colorGreen)
                holder.dotStep3.setColorFilter(colorOrange)
                holder.line1to2.setBackgroundColor(colorGreen)
                holder.line2to3.setBackgroundColor(colorOrange)
                holder.labelStep3.text = "Out for Delivery"
                holder.labelStep3.setTextColor(colorOrange)
                holder.dotStep3.setImageResource(android.R.drawable.ic_menu_send)
            }
            else -> {}
        }
        holder.itemView.setOnClickListener { onClick(order) }
    }

    fun updateData(newItems: List<MissionRepository.StockOrder>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size
}

class TotalInventoryAdapter(
    private var items: List<MissionRepository.InventoryItem>,
    private val onClick: (MissionRepository.InventoryItem) -> Unit
) : RecyclerView.Adapter<TotalInventoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvListItemName)
        val tvSku: TextView = view.findViewById(R.id.tvListItemSku)
        val tvStatus: TextView = view.findViewById(R.id.tvListItemStatus)
        val tvQty: TextView = view.findViewById(R.id.tvListItemQty)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_total_inventory, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvName.text = item.name
        holder.tvSku.text = "SKU: ${item.sku}"
        holder.tvStatus.text = item.status.label
        holder.tvQty.text = "Qty: ${item.quantity}"
        val colorHex = when (item.status) {
            MissionRepository.StockStatus.IN_STOCK -> "#2E7D32"
            MissionRepository.StockStatus.LOW_STOCK -> "#F57C00"
            MissionRepository.StockStatus.OUT_OF_STOCK -> "#D32F2F"
            else -> "#1976D2"
        }
        holder.tvStatus.setTextColor(Color.parseColor(colorHex))
        holder.itemView.setOnClickListener { onClick(item) }
    }

    fun updateData(newItems: List<MissionRepository.InventoryItem>) {
        this.items = newItems
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = items.size
}
