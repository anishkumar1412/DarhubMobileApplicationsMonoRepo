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
import kotlin.math.abs

class StockHistoryAdapter(
    private val items: List<MissionRepository.StockTransaction>
) : RecyclerView.Adapter<StockHistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivTransactionIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvTransactionTitle)
        val tvBadge: TextView = view.findViewById(R.id.tvTransactionBadge)
        val tvRef: TextView = view.findViewById(R.id.tvTransactionRef)
        val tvReason: TextView = view.findViewById(R.id.tvTransactionReason)
        val tvUser: TextView = view.findViewById(R.id.tvTransactionUser)
        val tvDate: TextView = view.findViewById(R.id.tvTransactionDate)
        val tvTime: TextView = view.findViewById(R.id.tvTransactionTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_stock_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val tx = items[position]
        val context = holder.itemView.context

        holder.tvTitle.text = tx.title
        holder.tvRef.text = tx.referenceNo
        holder.tvReason.text = context.getString(R.string.label_reason_format, tx.reason)
        holder.tvUser.text = context.getString(R.string.label_user_format, tx.user)
        holder.tvDate.text = tx.date
        holder.tvTime.text = tx.time

        // Apply dynamic conditional formatting
        if (tx.quantityChange < 0) {
            val formatRes = if (tx.quantityChange == -1) R.string.format_negative_unit else R.string.format_negative_unit
            // The string format expects positive absolute value, so we format it with minus in XML or let the int carry it.
            // Since tx.quantityChange is already negative (-1, -2), passing it directly works.
            holder.tvBadge.text = "${tx.quantityChange} Unit(s)"

            if (tx.type == MissionRepository.TransactionType.DEDUCTION_TESTING) {
                // Testing = Orange
                holder.ivIcon.setImageResource(android.R.drawable.ic_dialog_info)
                holder.ivIcon.setColorFilter(Color.parseColor("#F57C00"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#FFF3E0"))
                holder.tvBadge.setTextColor(Color.parseColor("#F57C00"))
                holder.tvBadge.setBackgroundColor(Color.parseColor("#FFF3E0"))
            } else {
                // Damage/Missing = Red
                holder.ivIcon.setImageResource(android.R.drawable.ic_delete)
                holder.ivIcon.setColorFilter(Color.parseColor("#D32F2F"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#FFEBEE"))
                holder.tvBadge.setTextColor(Color.parseColor("#D32F2F"))
                holder.tvBadge.setBackgroundColor(Color.parseColor("#FFEBEE"))
            }
        } else {
            // Addition = Green
            holder.tvBadge.text = "+${tx.quantityChange} Unit(s)"
            holder.ivIcon.setImageResource(android.R.drawable.ic_menu_add)
            holder.ivIcon.setColorFilter(Color.parseColor("#2E7D32"))
            holder.ivIcon.setBackgroundColor(Color.parseColor("#E8F5E9"))
            holder.tvBadge.setTextColor(Color.parseColor("#2E7D32"))
            holder.tvBadge.setBackgroundColor(Color.parseColor("#E8F5E9"))
        }
    }

    override fun getItemCount() = items.size
}