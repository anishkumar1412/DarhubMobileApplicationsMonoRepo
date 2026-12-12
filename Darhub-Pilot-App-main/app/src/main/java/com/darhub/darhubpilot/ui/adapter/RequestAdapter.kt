package com.darhub.darhubpilot.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.model.PilotRequest

/**
 * Adapter responsible for rendering PilotRequest data into the RecyclerView.
 * Now includes a higher-order function (onItemClicked) to handle user interactions.
 */
class RequestAdapter(
    private var requestList: List<PilotRequest>,
    private val onItemClicked: (PilotRequest) -> Unit // Added: Passes the clicked request back to the Fragment
) : RecyclerView.Adapter<RequestAdapter.RequestViewHolder>() {

    // Creates the visual card in memory
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_request_card, parent, false)
        return RequestViewHolder(view)
    }

    // Connects the data to the text views and sets up interactions
    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        val request = requestList[position]

        // Populate text fields
        holder.tvFarmerName.text = request.farmerName
        holder.tvDate.text = request.date
        holder.tvLocation.text = request.location
        holder.tvReqNumber.text = "Req No. ${displayId(request.requestId)}"
        holder.tvStatus.text = request.status

        // Attach the click listener to the entire card layout
        holder.itemView.setOnClickListener {
            onItemClicked(request)
        }
    }

    override fun getItemCount(): Int = requestList.size

    /**
     * Replaces the current dataset and refreshes the RecyclerView.
     * Call this when tab filters change or when new data arrives from the API.
     */
    fun updateData(newList: List<PilotRequest>) {
        requestList = newList
        notifyDataSetChanged()
    }

    // Holds the references to our XML IDs
    class RequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvFarmerName: TextView = itemView.findViewById(R.id.tvFarmerName)
        val tvDate: TextView = itemView.findViewById(R.id.tvRequestDate)
        val tvLocation: TextView = itemView.findViewById(R.id.tvLocation)
        val tvReqNumber: TextView = itemView.findViewById(R.id.tvReqNumber)
        val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
    }
}