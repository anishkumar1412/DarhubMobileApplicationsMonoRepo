package com.darhub.darhubpilot.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.model.AvailableRequest
import com.darhub.darhubpilot.data.model.RequestState
import com.darhub.darhubpilot.utils.showLoading
import com.google.android.material.button.MaterialButton

class AvailableRequestAdapter(
    private var requestList: List<AvailableRequest>,
    private val onDetailsClicked: (AvailableRequest) -> Unit,
    private val onAcceptClicked: (Int, AvailableRequest) -> Unit,
    private val onDeclineClicked: (Int, AvailableRequest) -> Unit
) : RecyclerView.Adapter<AvailableRequestAdapter.ViewHolder>() {

    /** The request being accepted right now: its Accept button shows a spinner and the card ignores taps. */
    var busyRequestId: String? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_new_request, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val request = requestList[position]

        // Bind standard text data
        holder.tvReqId.text = displayId(request.requestId)
        holder.tvJob.text = request.jobDetails
        holder.tvStatus.text = request.statusText
        holder.tvDistance.text = request.distance

        // UI State Engine
        when (request.state) {
            RequestState.PENDING -> {
                holder.layoutActionButtons.visibility = View.VISIBLE
                holder.tvFinalStatus.visibility = View.GONE
            }
            RequestState.ACCEPTED -> {
                holder.layoutActionButtons.visibility = View.GONE
                holder.tvFinalStatus.visibility = View.VISIBLE
                holder.tvFinalStatus.text = holder.itemView.context.getString(R.string.status_accepted)
                holder.tvFinalStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, R.color.brand_green))
            }
            RequestState.DECLINED -> {
                holder.layoutActionButtons.visibility = View.GONE
                holder.tvFinalStatus.visibility = View.VISIBLE

                // NEW LOGIC: Check if a custom reason was provided
                if (!request.declineReason.isNullOrEmpty()) {
                    holder.tvFinalStatus.text = holder.itemView.context.getString(
                        R.string.format_declined_reason,
                        request.declineReason
                    )
                } else {
                    holder.tvFinalStatus.text = holder.itemView.context.getString(R.string.status_declined)
                }

                holder.tvFinalStatus.setTextColor(ContextCompat.getColor(holder.itemView.context, android.R.color.holo_red_dark))
            }
        }

        // Handle Clicks
        holder.btnDetails.setOnClickListener { onDetailsClicked(request) }
        holder.btnAccept.setOnClickListener { onAcceptClicked(position, request) }
        holder.btnDecline.setOnClickListener { onDeclineClicked(position, request) }

        val context = holder.itemView.context
        val busy = request.requestId == busyRequestId
        val idleLabel = if (request.canAcceptToday) context.getString(R.string.btn_accept)
        else request.nextAcceptDate?.let { context.getString(R.string.btn_accept_on_date, it) } ?: context.getString(R.string.btn_accept_unavailable)
        holder.btnAccept.showLoading(busy, context.getString(R.string.msg_accepting), idleLabel)
        holder.btnAccept.isEnabled = request.canAcceptToday && !busy   // work can only be accepted on its own day
        holder.btnDecline.isClickable = !busy
    }

    override fun getItemCount(): Int = requestList.size

    fun updateData(newList: List<AvailableRequest>) {
        requestList = newList
        notifyDataSetChanged()
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvReqId: TextView = itemView.findViewById(R.id.tvNewReqId)
        val tvJob: TextView = itemView.findViewById(R.id.tvNewReqJob)
        val tvStatus: TextView = itemView.findViewById(R.id.tvNewReqStatus)
        val tvDistance: TextView = itemView.findViewById(R.id.tvNewReqDistance)

        val layoutActionButtons: LinearLayout = itemView.findViewById(R.id.layoutActionButtons)
        val tvFinalStatus: TextView = itemView.findViewById(R.id.tvFinalStatus)

        val btnDetails: MaterialButton = itemView.findViewById(R.id.btnDetails)
        val btnAccept: MaterialButton = itemView.findViewById(R.id.btnAccept)
        val btnDecline: MaterialButton = itemView.findViewById(R.id.btnDecline)
    }
}