package com.darhub.darhubpilot.ui.adapter

import android.annotation.SuppressLint
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.google.android.material.card.MaterialCardView

class AlertsAdapter(
    private var alerts: List<MissionRepository.DroneAlert>,
    private val onClick: (MissionRepository.DroneAlert) -> Unit
) : RecyclerView.Adapter<AlertsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardMain: MaterialCardView = view.findViewById(R.id.cardAlertContainer)
        val ivIcon: ImageView = view.findViewById(R.id.ivAlertIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvAlertTitle)
        val tvBadge: TextView = view.findViewById(R.id.tvAlertBadge)
        val tvDesc: TextView = view.findViewById(R.id.tvAlertDesc)
        val tvDateLabel: TextView = view.findViewById(R.id.tvAlertDateLabel)
        val tvDateValue: TextView = view.findViewById(R.id.tvAlertDateValue)
        val tvComponent: TextView = view.findViewById(R.id.tvAlertComponent)
        val tvThirdLabel: TextView = view.findViewById(R.id.tvAlertThirdLabel)
        val tvThirdValue: TextView = view.findViewById(R.id.tvAlertThirdValue)
        val tvStatus: TextView = view.findViewById(R.id.tvAlertStatusValue)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_drone_alert, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val alert = alerts[position]

        holder.tvTitle.text = alert.title
        holder.tvDesc.text = alert.description
        holder.tvDateValue.text = alert.dateText
        holder.tvComponent.text = alert.component
        holder.tvStatus.text = alert.statusText

        when (alert.priority) {
            MissionRepository.AlertPriority.HIGH -> {
                holder.cardMain.setCardBackgroundColor("#FFF5F5".toColorInt())
                holder.cardMain.strokeColor = "#FFCDD2".toColorInt()
                holder.ivIcon.setImageResource(android.R.drawable.ic_lock_idle_charging)
                holder.ivIcon.setColorFilter("#D32F2F".toColorInt())
                holder.ivIcon.setBackgroundColor("#FFCDD2".toColorInt())
                holder.tvBadge.text = holder.itemView.context.getString(R.string.priority_high)
                holder.tvBadge.setTextColor("#D32F2F".toColorInt())
                holder.tvBadge.setBackgroundColor("#FFCDD2".toColorInt())
                holder.tvStatus.setTextColor("#D32F2F".toColorInt())
                holder.tvDateLabel.text = holder.itemView.context.getString(R.string.col_detected_on)
                holder.tvThirdLabel.text = "Flight Hours"
                holder.tvThirdValue.text = alert.flightHours
            }
            MissionRepository.AlertPriority.MEDIUM -> {
                holder.cardMain.setCardBackgroundColor("#FFFAF5".toColorInt())
                holder.cardMain.strokeColor = "#FFE0B2".toColorInt()
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_camera)
                holder.ivIcon.setColorFilter("#F57C00".toColorInt())
                holder.ivIcon.setBackgroundColor("#FFE0B2".toColorInt())
                holder.tvBadge.text = holder.itemView.context.getString(R.string.priority_medium)
                holder.tvBadge.setTextColor("#F57C00".toColorInt())
                holder.tvBadge.setBackgroundColor("#FFE0B2".toColorInt())
                holder.tvStatus.setTextColor("#F57C00".toColorInt())
                holder.tvDateLabel.text = holder.itemView.context.getString(R.string.col_detected_on)
                holder.tvThirdLabel.text = "Flight Hours"
                holder.tvThirdValue.text = alert.flightHours
            }
            MissionRepository.AlertPriority.RESOLVED -> {
                holder.cardMain.setCardBackgroundColor(Color.WHITE)
                holder.cardMain.strokeColor = "#E0E0E0".toColorInt()
                holder.ivIcon.setImageResource(android.R.drawable.presence_online)
                holder.ivIcon.setColorFilter(Color.WHITE)
                holder.ivIcon.setBackgroundColor("#4CAF50".toColorInt())
                holder.tvBadge.text = holder.itemView.context.getString(R.string.priority_resolved)
                holder.tvBadge.setTextColor("#2E7D32".toColorInt())
                holder.tvBadge.setBackgroundColor("#E8F5E9".toColorInt())
                holder.tvStatus.setTextColor("#2E7D32".toColorInt())
                holder.tvDateLabel.text = holder.itemView.context.getString(R.string.col_resolved_on)
                holder.tvThirdLabel.text = holder.itemView.context.getString(R.string.col_resolved_by)
                holder.tvThirdValue.text = alert.resolvedBy ?: "System"
            }
        }
        holder.itemView.setOnClickListener { onClick(alert) }
    }

    override fun getItemCount() = alerts.size

    fun updateData(newAlerts: List<MissionRepository.DroneAlert>) {
        alerts = newAlerts
        notifyDataSetChanged()
    }
}

class MaintenanceHistoryAdapter(
    private var records: List<MissionRepository.MaintenanceHistoryRecord>,
    private val onClick: (MissionRepository.MaintenanceHistoryRecord) -> Unit
) : RecyclerView.Adapter<MaintenanceHistoryAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDate: TextView = view.findViewById(R.id.tvHistoryDate)
        val tvTime: TextView = view.findViewById(R.id.tvHistoryTime)
        val ivIcon: ImageView = view.findViewById(R.id.ivHistoryIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvHistoryTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvHistoryDesc)
        val tvTechName: TextView = view.findViewById(R.id.tvHistoryTechName)
        val tvTechRole: TextView = view.findViewById(R.id.tvHistoryTechRole)
        val tvFlightHours: TextView = view.findViewById(R.id.tvHistoryFlightHours)
        val tvStatus: TextView = view.findViewById(R.id.tvHistoryStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_maintenance_history, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val record = records[position]
        holder.tvDate.text = record.date
        holder.tvTime.text = record.time
        holder.tvTitle.text = record.taskTitle
        holder.tvDesc.text = record.taskDesc
        holder.tvTechName.text = record.technicianName
        holder.tvTechRole.text = record.technicianRole
        holder.tvFlightHours.text = record.flightHours
        holder.tvStatus.text = record.status

        when {
            record.taskTitle.contains("Inspection") || record.taskTitle.contains("Check") -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_agenda)
                holder.ivIcon.setColorFilter("#4CAF50".toColorInt())
                holder.ivIcon.setBackgroundColor("#E8F5E9".toColorInt())
            }
            record.taskTitle.contains("Spray") || record.taskTitle.contains("Cleaning") -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_camera)
                holder.ivIcon.setColorFilter("#1976D2".toColorInt())
                holder.ivIcon.setBackgroundColor("#E3F2FD".toColorInt())
            }
            record.taskTitle.contains("Propeller") || record.taskTitle.contains("Hardware") -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_rotate)
                holder.ivIcon.setColorFilter("#F57C00".toColorInt())
                holder.ivIcon.setBackgroundColor("#FFF3E0".toColorInt())
            }
            else -> {
                holder.ivIcon.setImageResource(android.R.drawable.ic_menu_manage)
                holder.ivIcon.setColorFilter("#7B1FA2".toColorInt())
                holder.ivIcon.setBackgroundColor("#F3E5F5".toColorInt())
            }
        }
        holder.itemView.setOnClickListener { onClick(record) }
    }

    override fun getItemCount() = records.size

    fun updateData(newRecords: List<MissionRepository.MaintenanceHistoryRecord>) {
        records = newRecords
        notifyDataSetChanged()
    }
}

class PartsAdapter(
    private var parts: List<MissionRepository.PartComponent>
) : RecyclerView.Adapter<PartsAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivPartIcon)
        val tvName: TextView = view.findViewById(R.id.tvPartName)
        val tvNumber: TextView = view.findViewById(R.id.tvPartNumber)
        val tvCategory: TextView = view.findViewById(R.id.tvPartCategory)
        val tvCondition: TextView = view.findViewById(R.id.tvPartCondition)
        val tvUsage: TextView = view.findViewById(R.id.tvPartUsage)
        val tvStatus: TextView = view.findViewById(R.id.tvPartStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_part_component, parent, false)
        return ViewHolder(view)
    }

    @SuppressLint("SetTextI18n")
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val part = parts[position]
        holder.tvName.text = part.name
        holder.tvNumber.text = "P/N: ${part.partNumber}"
        holder.tvCategory.text = part.category
        holder.tvUsage.text = part.usage
        holder.tvStatus.text = part.status
        holder.tvCondition.text = "${part.conditionPct}%"

        val colorHex = when {
            part.conditionPct >= 90 -> "#4CAF50"
            part.conditionPct >= 70 -> "#F57C00"
            else -> "#D32F2F"
        }
        val bgHex = when {
            part.conditionPct >= 90 -> "#E8F5E9"
            part.conditionPct >= 70 -> "#FFF3E0"
            else -> "#FFEBEE"
        }
        holder.tvCondition.setTextColor(colorHex.toColorInt())
        holder.tvStatus.setTextColor(colorHex.toColorInt())
        holder.tvStatus.setBackgroundColor(bgHex.toColorInt())
        holder.ivIcon.setImageResource(R.drawable.ic_order_stock)
    }

    override fun getItemCount() = parts.size

    fun updateData(newParts: List<MissionRepository.PartComponent>) {
        parts = newParts
        notifyDataSetChanged()
    }
}

class MaintenanceTaskAdapter(
    private var tasks: List<MissionRepository.MaintenanceTask>,
    private val onClick: (MissionRepository.MaintenanceTask) -> Unit
) : RecyclerView.Adapter<MaintenanceTaskAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivIcon: ImageView = view.findViewById(R.id.ivTaskIcon)
        val tvTitle: TextView = view.findViewById(R.id.tvTaskTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvTaskDesc)
        val tvDueDate: TextView = view.findViewById(R.id.tvTaskDueDate)
        val tvDaysLeft: TextView = view.findViewById(R.id.tvTaskDaysLeft)
        val tvStatusBadge: TextView = view.findViewById(R.id.tvTaskStatusBadge)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_maintenance_task, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val task = tasks[position]
        holder.tvTitle.text = task.title
        holder.tvDesc.text = task.description
        holder.tvDueDate.text = task.dueDate
        holder.tvDaysLeft.text = task.daysLeftText
        holder.tvStatusBadge.text = task.status.label
        holder.tvStatusBadge.setTextColor(task.status.colorHex.toColorInt())
        holder.tvStatusBadge.setBackgroundColor(task.status.bgHex.toColorInt())

        when {
            task.title.contains("Propeller", true) -> { holder.ivIcon.setImageResource(android.R.drawable.ic_menu_rotate); holder.ivIcon.setColorFilter("#F57C00".toColorInt()); holder.ivIcon.setBackgroundColor("#FFF3E0".toColorInt()) }
            task.title.contains("Spray", true) -> { holder.ivIcon.setImageResource(android.R.drawable.ic_menu_camera); holder.ivIcon.setColorFilter("#1976D2".toColorInt()); holder.ivIcon.setBackgroundColor("#E3F2FD".toColorInt()) }
            task.title.contains("Firmware", true) -> { holder.ivIcon.setImageResource(android.R.drawable.ic_menu_manage); holder.ivIcon.setColorFilter("#7B1FA2".toColorInt()); holder.ivIcon.setBackgroundColor("#F3E5F5".toColorInt()) }
            task.title.contains("Battery", true) -> { holder.ivIcon.setImageResource(android.R.drawable.ic_lock_idle_charging); holder.ivIcon.setColorFilter("#2E7D32".toColorInt()); holder.ivIcon.setBackgroundColor("#E8F5E9".toColorInt()) }
            else -> { holder.ivIcon.setImageResource(android.R.drawable.ic_menu_agenda); holder.ivIcon.setColorFilter("#4CAF50".toColorInt()); holder.ivIcon.setBackgroundColor("#E8F5E9".toColorInt()) }
        }
        holder.itemView.setOnClickListener { onClick(task) }
    }

    override fun getItemCount() = tasks.size

    fun updateData(newTasks: List<MissionRepository.MaintenanceTask>) {
        tasks = newTasks
        notifyDataSetChanged()
    }
}

class UpcomingTimelineAdapter(
    private val tasks: List<MissionRepository.UpcomingTask>
) : RecyclerView.Adapter<UpcomingTimelineAdapter.ViewHolder>() {
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDay: TextView = view.findViewById(R.id.tvTimelineDay)
        val tvMonth: TextView = view.findViewById(R.id.tvTimelineMonth)
        val tvYear: TextView = view.findViewById(R.id.tvTimelineYear)
        val tvTitle: TextView = view.findViewById(R.id.tvTimelineTitle)
        val tvDesc: TextView = view.findViewById(R.id.tvTimelineDesc)
        val tvDaysLeft: TextView = view.findViewById(R.id.tvTimelineDaysLeft)
        val cardDot: MaterialCardView = view.findViewById(R.id.cardTimelineDot)
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_upcoming_timeline, parent, false)
        return ViewHolder(view)
    }
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val task = tasks[position]
        holder.tvDay.text = task.day
        holder.tvMonth.text = task.month
        holder.tvYear.text = task.year
        holder.tvTitle.text = task.title
        holder.tvDesc.text = task.subtitle
        holder.tvDaysLeft.text = task.daysLeft
        holder.cardDot.setCardBackgroundColor(task.dotColorHex.toColorInt())
    }
    override fun getItemCount() = tasks.size
}
