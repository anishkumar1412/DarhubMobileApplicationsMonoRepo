package com.darhub.darhubpilot.ui.adapter

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.OrderType
import com.google.android.material.button.MaterialButton

class MissionOrderAdapter(
    private var missionList: List<MissionOrder>,
    private val onCardClicked: (MissionOrder) -> Unit,
    private val onFullButtonClicked: (MissionOrder) -> Unit,
    private val onSmallButtonClicked: (MissionOrder, String) -> Unit
) : RecyclerView.Adapter<MissionOrderAdapter.MissionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MissionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order_card, parent, false)
        return MissionViewHolder(view)
    }

    override fun onBindViewHolder(holder: MissionViewHolder, position: Int) {
        val mission = missionList[position]
        val context = holder.itemView.context

        holder.itemView.setOnClickListener { onCardClicked(mission) }

        holder.tvOrderTitle.text = mission.categoryTitle
        holder.tvOrderDate.text = mission.date
        holder.tvOrderId.text = "ID: ${displayId(mission.orderId)}"
        holder.tvClientDetails.text = "Client: ${mission.clientName}"
        holder.tvOrderLocation.text = "${mission.location} • ${mission.fieldArea ?: "N/A"}"
        
        holder.tvPayoutAmount.text = mission.payoutAmount ?: "₹0"

        // Handle Status and Badge
        setupStatusUI(holder, mission)

        // Primary Action Button logic
        holder.btnPrimaryAction.visibility = View.VISIBLE
        holder.btnViewDetails.setOnClickListener { onCardClicked(mission) }

        when (mission.cardType) {
            OrderType.ACTIVE -> {
                holder.btnPrimaryAction.text = context.getString(R.string.action_go_to_live_mission)
                holder.btnPrimaryAction.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.brand_green_dark))
                holder.btnPrimaryAction.setOnClickListener { onFullButtonClicked(mission) }
            }
            OrderType.UPCOMING -> {
                holder.btnPrimaryAction.text = context.getString(R.string.action_contact_client)
                holder.btnPrimaryAction.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.brand_dark_blue))
                holder.btnPrimaryAction.setOnClickListener { onSmallButtonClicked(mission, "CONTACT") }
            }
            OrderType.PENDING -> {
                holder.btnPrimaryAction.text = context.getString(R.string.action_resend_verification)
                holder.btnPrimaryAction.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_pending))
                holder.btnPrimaryAction.setOnClickListener { onSmallButtonClicked(mission, "RESEND") }
            }
            OrderType.COMPLETED -> {
                holder.btnPrimaryAction.visibility = View.GONE
            }
            OrderType.CANCELLED -> {
                holder.btnPrimaryAction.visibility = View.GONE
            }
        }
    }

    private fun setupStatusUI(holder: MissionViewHolder, mission: MissionOrder) {
        val context = holder.itemView.context
        val statusColor = when (mission.cardType) {
            OrderType.ACTIVE -> ContextCompat.getColor(context, R.color.status_ongoing)
            OrderType.UPCOMING -> ContextCompat.getColor(context, R.color.status_upcoming)
            OrderType.PENDING -> ContextCompat.getColor(context, R.color.status_pending)
            OrderType.COMPLETED -> ContextCompat.getColor(context, R.color.status_completed)
            OrderType.CANCELLED -> ContextCompat.getColor(context, R.color.status_cancelled)
        }

        holder.tvBadgeStatus.text = mission.cardType.name
        holder.tvBadgeStatus.setTextColor(statusColor)
        
        holder.tvStatusText.text = mission.detailedStatus
        holder.tvStatusText.setTextColor(statusColor)
        holder.ivStatusIcon.imageTintList = ColorStateList.valueOf(statusColor)
        
        // Semi-transparent background for status container
        val alphaColor = Color.argb(30, Color.red(statusColor), Color.green(statusColor), Color.blue(statusColor))
        holder.statusContainer.backgroundTintList = ColorStateList.valueOf(alphaColor)
    }

    override fun getItemCount(): Int = missionList.size

    fun updateData(newList: List<MissionOrder>) {
        missionList = newList
        notifyDataSetChanged()
    }

    class MissionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOrderTitle: TextView = itemView.findViewById(R.id.tvOrderTitle)
        val tvOrderDate: TextView = itemView.findViewById(R.id.tvOrderDate)
        val tvOrderId: TextView = itemView.findViewById(R.id.tvOrderId)
        val tvClientDetails: TextView = itemView.findViewById(R.id.tvClientDetails)
        val tvOrderLocation: TextView = itemView.findViewById(R.id.tvOrderLocation)
        val tvBadgeStatus: TextView = itemView.findViewById(R.id.tvBadgeStatus)
        val tvStatusText: TextView = itemView.findViewById(R.id.tvStatusText)
        val ivStatusIcon: ImageView = itemView.findViewById(R.id.ivStatusIcon)
        val statusContainer: LinearLayout = itemView.findViewById(R.id.statusContainer)
        val tvPayoutAmount: TextView = itemView.findViewById(R.id.tvPayoutAmount)
        val btnPrimaryAction: MaterialButton = itemView.findViewById(R.id.btnPrimaryAction)
        val btnViewDetails: MaterialButton = itemView.findViewById(R.id.btnViewDetails)
    }
}