package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.BookingDayLog
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.utils.BookingUi
import kotlinx.coroutines.launch

/**
 * One working day of a booking, from the real daily logs. A one-day booking shows exactly one day;
 * "next day" only appears when the booking really has another one.
 */
class DailyWorkFlowFragment : Fragment(R.layout.fragment_daily_work_flow) {

    private var bookingId: String = ""
    private var currentDay: Int = 1

    companion object {
        private const val ARG_BOOKING_ID = "arg_booking_id"
        private const val ARG_DAY = "arg_day"

        fun newInstance(bookingId: String, day: Int): DailyWorkFlowFragment = DailyWorkFlowFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_BOOKING_ID, bookingId)
                putInt(ARG_DAY, day)
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bookingId = arguments?.getString(ARG_BOOKING_ID).orEmpty()
        currentDay = arguments?.getInt(ARG_DAY) ?: 1

        view.findViewById<View>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        BookingDetailStore.get(bookingId)?.let { bind(view, it) }
        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(bookingId)?.let { bind(view, it) }
        }
    }

    private fun bind(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val logs = d.dailyWorkLogs.orEmpty().sortedBy { it.dayNumber }
        val totalDays = logs.size.coerceAtLeast(d.numOfDays ?: 1)
        val log = logs.firstOrNull { it.dayNumber == currentDay }
        val total = d.farm?.totalAcres
        val doneUpToToday = logs.filter { it.dayNumber <= currentDay }.sumOf { it.acresCompleted }
        val remaining = total?.let { (it - doneUpToToday).coerceAtLeast(0.0) }
        val coverage = if (total != null && total > 0) ((doneUpToToday / total) * 100).toInt().coerceIn(0, 100) else 0
        val completed = log?.dayStatus == "completed"
        val hasNext = currentDay < totalDays

        tv(R.id.tvBookingId).text = BookingUi.shortId(d.bookingId)
        tv(R.id.tvCropName).text = BookingUi.cropTitle(d)
        tv(R.id.tvDate).text = BookingUi.ymdLabel(log?.dateYmd) ?: BookingUi.orDash(log?.date)
        tv(R.id.tvTime).text = BookingUi.orDash(BookingUi.timeOf(log?.startedAt) ?: d.scheduledTimeWindow)
        tv(R.id.tvLocation).text = listOfNotNull(d.farm?.fieldName, total?.let { BookingUi.acres(it) })
            .joinToString(" • ").ifBlank { BookingUi.orDash(d.location) }
        tv(R.id.tvDrone).text = getString(R.string.label_drone_status, BookingUi.orDash(d.pilot?.droneName))
        tv(R.id.tvEstDays).text = BookingUi.daysLabel(totalDays).substringBefore(" working")
            .let { if (totalDays <= 1) "1 Day" else "$it Days" }
        tv(R.id.tvDayProgress).text = getString(R.string.format_day_of, currentDay, totalDays)

        setupStatMini(view.findViewById(R.id.statTotal), R.drawable.ic_saved_farm, BookingUi.acres(total), "Total Area")
        setupStatMini(view.findViewById(R.id.statCompleted), R.drawable.ic_check_circle_green, BookingUi.acres(doneUpToToday), "Completed Area")
        setupStatMini(view.findViewById(R.id.statRemaining), R.drawable.ic_target, BookingUi.acres(remaining), "Remaining Area")
        setupStatMini(view.findViewById(R.id.statCoverage), R.drawable.ic_leaf, getString(R.string.format_percentage, coverage.toString()), "Spray Coverage")

        tv(R.id.tvTodayTarget).text = total?.let { "${BookingUi.trimNumber(it)} Ac" } ?: "-"
        tv(R.id.tvTodayCompleted).text = "${BookingUi.trimNumber(log?.acresCompleted ?: 0.0)} Ac"
        tv(R.id.tvTodayRemaining).text = remaining?.let { "${BookingUi.trimNumber(it)} Ac" } ?: "-"
        tv(R.id.tvTodayFert).text = BookingUi.amountOrText(log?.fertilizerKg, "Kg", log?.fertilizerUsed)
        tv(R.id.tvTodayPest).text = BookingUi.amountOrText(log?.pesticideLtr, "L", log?.pesticideUsed)
        tv(R.id.tvTodayWater).text = BookingUi.amountOrText(log?.waterLtr, "L", log?.waterUsed)

        tv(R.id.tvHeaderStatusTitle).text = when {
            completed && !hasNext -> getString(R.string.msg_spraying_completed_title)
            completed -> getString(R.string.msg_day_saved_format, currentDay)
            else -> getString(R.string.format_day_of, currentDay, totalDays)
        }
        tv(R.id.tvHeaderStatusDesc).text = when {
            completed && !hasNext -> getString(R.string.msg_all_work_done)
            completed -> getString(R.string.msg_resume_tomorrow)
            else -> BookingUi.orDash(log?.dayStatus?.replaceFirstChar { it.uppercase() })
        }

        val btnAction = tv(R.id.btnMainAction)
        btnAction.text = if (hasNext) getString(R.string.action_next_day) else getString(R.string.action_go_order_summary)
        btnAction.setOnClickListener {
            val next = if (hasNext) newInstance(bookingId, currentDay + 1) else DailyWorkFinalFragment.newInstance(bookingId)
            parentFragmentManager.beginTransaction().replace(R.id.fragmentContainer, next).addToBackStack(null).commit()
        }

        tv(R.id.tvSummaryHeader).text = if (logs.size > 1) getString(R.string.label_all_days_summary) else getString(R.string.label_day_summary, currentDay)
        val container = view.findViewById<LinearLayout>(R.id.layoutSummaryContainer)
        container.removeAllViews()
        (logs.ifEmpty { listOfNotNull(log) }).forEach { addDetailedSummary(container, it, total) }
    }

    private fun setupStatMini(root: View, icon: Int, value: String, label: String) {
        root.findViewById<ImageView>(R.id.ivStatIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvStatValue).text = value
        root.findViewById<TextView>(R.id.tvStatLabel).text = label
    }

    private fun addDetailedSummary(container: LinearLayout, log: BookingDayLog, total: Double?) {
        val item = LayoutInflater.from(requireContext()).inflate(R.layout.item_day_summary_detailed, container, false)
        fun tv(id: Int) = item.findViewById<TextView>(id)
        val left = total?.let { (it - log.acresCompleted).coerceAtLeast(0.0) }
        tv(R.id.tvDate).text = BookingUi.ymdLabel(log.dateYmd) ?: BookingUi.orDash(log.date)
        tv(R.id.tvStart).text = BookingUi.orDash(BookingUi.timeOf(log.startedAt))
        tv(R.id.tvEnd).text = BookingUi.orDash(BookingUi.timeOf(log.endedAt))
        tv(R.id.tvTarget).text = BookingUi.acres(total)
        tv(R.id.tvCompleted).text = BookingUi.acres(log.acresCompleted)
        tv(R.id.tvRemaining).text = BookingUi.acres(left)
        tv(R.id.tvFert).text = BookingUi.amountOrText(log.fertilizerKg, "Kg", log.fertilizerUsed)
        tv(R.id.tvPest).text = BookingUi.amountOrText(log.pesticideLtr, "L", log.pesticideUsed)
        tv(R.id.tvWater).text = BookingUi.amountOrText(log.waterLtr, "L", log.waterUsed)
        tv(R.id.tvDayFooter).text = getString(R.string.format_day_record, log.dayNumber)
        container.addView(item)
    }
}
