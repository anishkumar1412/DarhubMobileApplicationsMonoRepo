package com.darhub.darhubpilot.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.WorkingArea

class WorkingAreaAdapter(
    private var items: List<WorkingArea>,
    private val onDeleteClick: (WorkingArea) -> Unit
) : RecyclerView.Adapter<WorkingAreaAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvPreferenceLabel: TextView = view.findViewById(R.id.tvPreferenceLabel)
        val tvAreaDetails: TextView = view.findViewById(R.id.tvAreaDetails)
        val btnDelete: ImageView = view.findViewById(R.id.btnDeleteArea)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_working_area, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val area = items[position]
        val context = holder.itemView.context

        holder.tvPreferenceLabel.text = context.getString(R.string.label_preference_n, position + 1)
        holder.tvAreaDetails.text = "${area.village}, ${area.taluka}, ${area.district}, ${area.state} - ${area.pincode}"

        holder.btnDelete.setOnClickListener { onDeleteClick(area) }
    }

    override fun getItemCount() = items.size

    fun updateList(newItems: List<WorkingArea>) {
        items = newItems
        notifyDataSetChanged()
    }
}
