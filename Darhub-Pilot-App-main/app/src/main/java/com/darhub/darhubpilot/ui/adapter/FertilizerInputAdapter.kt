package com.darhub.darhubpilot.ui.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.FertilizerInput

class FertilizerInputAdapter(
    private val fertilizerList: MutableList<FertilizerInput>,
    private val onRemoveClicked: (Int) -> Unit
) : RecyclerView.Adapter<FertilizerInputAdapter.FertilizerViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FertilizerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_fertilizer_input, parent, false)
        return FertilizerViewHolder(view)
    }

    override fun onBindViewHolder(holder: FertilizerViewHolder, position: Int) {
        val item = fertilizerList[position]
        val context = holder.itemView.context // Get context to access strings.xml

        holder.tvChemName.text = item.name

        // Use the proper string formatter to fix the warning
        holder.tvChemQty.text = context.getString(
            R.string.format_fertilizer_qty,
            item.quantity,
            item.unitSize,
            item.packaging
        )

        holder.btnRemoveChem.setOnClickListener {
            onRemoveClicked(position)
        }
    }

    override fun getItemCount(): Int = fertilizerList.size

    // ---> THIS WAS THE MISSING PIECE <---
    class FertilizerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvChemName: TextView = itemView.findViewById(R.id.tvChemName)
        val tvChemQty: TextView = itemView.findViewById(R.id.tvChemQty)
        val btnRemoveChem: ImageView = itemView.findViewById(R.id.btnRemoveChem)
    }
}