package com.darhub.darhubpilot.ui.adapter

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository

class AttachmentAdapter(
    private val images: List<Uri>,
    private val onRemove: (Int) -> Unit
) : RecyclerView.Adapter<AttachmentAdapter.ViewHolder>() {

    class ViewHolder(
        val frame: FrameLayout,
        val ivImage: ImageView,
        val btnRemove: ImageView
    ) : RecyclerView.ViewHolder(frame)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val ctx = parent.context
        val frame = FrameLayout(ctx).apply {
            layoutParams = ViewGroup.MarginLayoutParams(
                dpToPx(64, ctx), dpToPx(64, ctx)
            ).apply { marginEnd = dpToPx(8, ctx) }
            setBackgroundColor(Color.parseColor("#F5F5F5"))
        }
        val ivImage = ImageView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            scaleType = ImageView.ScaleType.CENTER_CROP
        }
        val btnRemove = ImageView(ctx).apply {
            layoutParams = FrameLayout.LayoutParams(
                dpToPx(18, ctx), dpToPx(18, ctx)
            ).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(dpToPx(4, ctx), dpToPx(4, ctx), dpToPx(4, ctx), dpToPx(4, ctx))
            }
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setColorFilter(Color.parseColor("#D32F2F"))
            setBackgroundResource(android.R.drawable.presence_invisible)
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
        }
        frame.addView(ivImage)
        frame.addView(btnRemove)
        return ViewHolder(frame, ivImage, btnRemove)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.ivImage.setImageURI(images[position])
        holder.btnRemove.setOnClickListener { onRemove(position) }
    }

    override fun getItemCount() = images.size

    private fun dpToPx(dp: Int, context: Context): Int =
        (dp * context.resources.displayMetrics.density).toInt()
}

class ChecklistAdapter(
    private val items: List<MissionRepository.ChecklistItem>
) : RecyclerView.Adapter<ChecklistAdapter.ViewHolder>() {

    private val statusOptions = arrayOf("Good", "Updated", "Wear & Tear", "Needs Repair", "Damaged", "Not Checked")
    private val greenStatuses = setOf("Good", "Updated")
    private val redStatuses   = setOf("Damaged")
    private val actualStatuses: MutableList<String> = items.map { it.actualStatus }.toMutableList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon      : ImageView = view.findViewById(R.id.ivCheckIcon)
        val tvName      : TextView  = view.findViewById(R.id.tvCheckName)
        val tvSubtext   : TextView  = view.findViewById(R.id.tvCheckSub)
        val tvExpected  : TextView  = view.findViewById(R.id.tvExpectedStatus)
        val tvActual    : TextView  = view.findViewById(R.id.tvActualStatus)
        val ivActualDot : ImageView = view.findViewById(R.id.ivActualDot)
        val tvRemarks   : TextView  = view.findViewById(R.id.tvRemarks)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_form_checklist, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item          = items[position]
        val currentStatus = actualStatuses[position]
        holder.tvName.text    = item.componentName
        holder.tvSubtext.text = item.componentSubtext
        holder.tvExpected.text = item.expectedStatus
        holder.tvRemarks.text  = item.remarks
        applyStatusStyle(holder, currentStatus)

        val openPicker = View.OnClickListener {
            val preSelected = statusOptions.indexOf(currentStatus).coerceAtLeast(0)
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Select Actual Status")
                .setSingleChoiceItems(statusOptions, preSelected) { dialog, which ->
                    actualStatuses[position] = statusOptions[which]
                    notifyItemChanged(position)
                    dialog.dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
        holder.tvActual.setOnClickListener(openPicker)
        holder.ivActualDot.setOnClickListener(openPicker)

        when {
            item.componentName.contains("Propeller", ignoreCase = true) -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_rotate)
                holder.ivIcon.setColorFilter(Color.parseColor("#F57C00"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#FFF3E0"))
            }
            item.componentName.contains("Spray", ignoreCase = true) -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_camera)
                holder.ivIcon.setColorFilter(Color.parseColor("#1976D2"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#E3F2FD"))
            }
            item.componentName.contains("Firmware", ignoreCase = true) -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_manage)
                holder.ivIcon.setColorFilter(Color.parseColor("#7B1FA2"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#F3E5F5"))
            }
            item.componentName.contains("Battery", ignoreCase = true) -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_lock_idle_charging)
                holder.ivIcon.setColorFilter(Color.parseColor("#2E7D32"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#E8F5E9"))
            }
            else -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_agenda)
                holder.ivIcon.setColorFilter(Color.parseColor("#4CAF50"))
                holder.ivIcon.setBackgroundColor(Color.parseColor("#E8F5E9"))
            }
        }
    }

    override fun getItemCount() = items.size

    private fun applyStatusStyle(holder: ViewHolder, status: String) {
        val (colorHex, dotRes) = when (status) {
            in greenStatuses -> Pair("#4CAF50", android.R.drawable.presence_online)
            in redStatuses   -> Pair("#D32F2F", android.R.drawable.presence_busy)
            else             -> Pair("#F57C00", android.R.drawable.presence_away)
        }
        val color = Color.parseColor(colorHex)
        holder.tvActual.text = status
        holder.tvActual.setTextColor(color)
        holder.tvActual.paintFlags = holder.tvActual.paintFlags or Paint.UNDERLINE_TEXT_FLAG
        holder.ivActualDot.setImageResource(dotRes)
        holder.ivActualDot.setColorFilter(color)
    }

    fun getActualStatuses(): List<String> = actualStatuses.toList()
}
