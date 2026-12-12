package com.darhub.darhubpilot.ui.fragments

import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.common.reportLoadFailure
import com.darhub.darhubpilot.ui.common.withFetchLoader
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.DayViewDecorator
import com.prolificinteractive.materialcalendarview.DayViewFacade
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// Data Model
// ─────────────────────────────────────────────────────────────────────────────
data class DashboardStats(
    val paymentSettled: String,
    val paymentPending: String,
    val paymentLost: String,

    val acresCorn: Int,       val progCorn: Int,
    val acresRice: Int,       val progRice: Int,
    val acresSugarcane: Int,  val progSugarcane: Int,
    val acresCotton: Int,     val progCotton: Int,
    val acresWheat: Int,      val progWheat: Int,
    val acresCashew: Int,     val progCashew: Int,

    val workingDaysTotal: Int,
    val workingDaysActive: Int,

    val farmersServed: String,
    val missionsCompleted: String,
    val pilotRating: String,

    val activeMissionId: String,
    val activeMissionProgress: Int
)

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initial Data Fetch
        val data = calculateDynamicStats()
        populateDashboard(view, data)
        setupLineChart(view)
        setupMiniCalendar(view, data.workingDaysActive, data.workingDaysTotal)
        setupClickListeners(view)
    }

    /**
     * Every time the pilot navigates back to the Dashboard, recalculate the stats!
     */
    override fun onResume() {
        super.onResume()
        redraw()
        // then bring in the server's latest bookings and redraw once more
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withFetchLoader { PilotWork.repository.refresh() }
            if (!isAdded) return@launch
            reportLoadFailure(result)
            redraw()
        }
    }

    private fun redraw() {
        view?.let { populateDashboard(it, calculateDynamicStats()) }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // DYNAMIC DATA CALCULATOR (The Smart Math)
    // ─────────────────────────────────────────────────────────────────────────
    private fun calculateDynamicStats(): DashboardStats {
        val allOrders = MissionRepository.getAllOrders()

        var settledTotal = 0
        var pendingTotal = 0
        var lostTotal = 0

        var completedCount = 0
        val uniqueFarmers = mutableSetOf<String>()

        var activeId = "None"
        var activeProgress = 0

        // Helper: Extracts numerical rupee value from either payoutAmount OR cropDetails
        fun extractPrice(order: MissionOrder): Int {
            if (!order.payoutAmount.isNullOrEmpty()) {
                return order.payoutAmount.replace("[^\\d]".toRegex(), "").toIntOrNull() ?: 0
            }
            if (order.cropDetails.contains("₹")) {
                val parts = order.cropDetails.split("₹")
                if (parts.size > 1) {
                    return parts[1].replace("[^\\d]".toRegex(), "").toIntOrNull() ?: 0
                }
            }
            return 0
        }

        // Loop through all orders and calculate totals
        for (order in allOrders) {
            val price = extractPrice(order)

            // Track Unique Farmers (ignoring generic auto-generated names)
            if (order.clientName != "Unknown" && !order.clientName.contains("New Client")) {
                uniqueFarmers.add(order.clientName)
            }

            when (order.cardType) {
                OrderType.COMPLETED -> {
                    settledTotal += price
                    completedCount++
                }
                OrderType.PENDING, OrderType.UPCOMING -> {
                    pendingTotal += price
                }
                OrderType.ACTIVE -> {
                    activeId = displayId(order.orderId)
                    activeProgress = missionProgressPercent(order.orderId)
                    pendingTotal += price // Active jobs count as pending money
                }
                OrderType.CANCELLED -> {
                    lostTotal += price
                }
            }
        }

        // Format numbers to Indian Rupee standard (e.g., 22,500)
        val format = NumberFormat.getNumberInstance(Locale("en", "IN"))
        val formattedSettled = "₹${format.format(settledTotal)}"
        val formattedPending = "₹${format.format(pendingTotal)}"
        val formattedLost = "₹${format.format(lostTotal)}"

        return DashboardStats(
            paymentSettled = formattedSettled,
            paymentPending = formattedPending,
            paymentLost = formattedLost,

            // Keep crop and calendar stats static for now (requires deep API history)
            acresCorn = 42, progCorn = 85,
            acresRice = 21, progRice = 45,
            acresSugarcane = 9, progSugarcane = 25,
            acresCotton = 15, progCotton = 35,
            acresWheat = 12, progWheat = 30,
            acresCashew = 5, progCashew = 10,
            workingDaysTotal = 30, workingDaysActive = 18,
            pilotRating = "4.9",

            // Inject the dynamic counts
            farmersServed = uniqueFarmers.size.toString(),
            missionsCompleted = completedCount.toString(),
            activeMissionId = activeId,
            activeMissionProgress = activeProgress
        )
    }

    /** Share of the booking's acres already finished, from the saved day logs. */
    private fun missionProgressPercent(bookingId: String): Int {
        val a = PilotWork.repository.get(bookingId) ?: return 0
        if (a.landInAcres <= 0.0) return 0
        val done = a.days.filter { it.dayStatus == "completed" }.sumOf { it.acresCompleted }
        return (done / a.landInAcres * 100).toInt().coerceIn(0, 100)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // UI Population
    // ─────────────────────────────────────────────────────────────────────────
    private fun populateDashboard(view: View, data: DashboardStats) {
        view.findViewById<TextView>(R.id.tvPaymentSettled).text = data.paymentSettled
        view.findViewById<TextView>(R.id.tvPaymentPending).text = data.paymentPending
        view.findViewById<TextView>(R.id.tvPaymentLost).text    = data.paymentLost

        bindCrop(view, R.id.tvAcresCorn,      R.id.progCorn,      data.acresCorn,      data.progCorn)
        bindCrop(view, R.id.tvAcresRice,      R.id.progRice,      data.acresRice,      data.progRice)
        bindCrop(view, R.id.tvAcresSugarcane, R.id.progSugarcane, data.acresSugarcane, data.progSugarcane)
        bindCrop(view, R.id.tvAcresCotton,    R.id.progCotton,    data.acresCotton,    data.progCotton)
        bindCrop(view, R.id.tvAcresWheat,     R.id.progWheat,     data.acresWheat,     data.progWheat)
        bindCrop(view, R.id.tvAcresCashew,    R.id.progCashew,    data.acresCashew,    data.progCashew)

        view.findViewById<TextView>(R.id.tvFarmersServed).text      = data.farmersServed
        view.findViewById<TextView>(R.id.tvMissionsCompleted).text   = data.missionsCompleted
        view.findViewById<TextView>(R.id.tvRating).text              = data.pilotRating

        // Handle Active Mission UI safely
        view.findViewById<TextView>(R.id.tvActiveMissionId).text = data.activeMissionId
        if (data.activeMissionId == "None") {
            view.findViewById<TextView>(R.id.tvActiveMissionStatus).text = "No active flight operations"
        } else {
            view.findViewById<TextView>(R.id.tvActiveMissionStatus).text = "Status: IN PROGRESS (${data.activeMissionProgress}%)"
        }

        view.findViewById<TextView>(R.id.tvWorkingDaysRatio).text =
            getString(R.string.format_working_days_ratio, data.workingDaysActive, data.workingDaysTotal)
    }

    private fun bindCrop(view: View, tvAcresId: Int, progId: Int, acres: Int, progress: Int) {
        view.findViewById<TextView>(tvAcresId).text = "$acres Ac"
        view.findViewById<LinearProgressIndicator>(progId).progress = progress
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Line Chart & Calendar (Unchanged Logic)
    // ─────────────────────────────────────────────────────────────────────────
    private fun setupLineChart(view: View) {
        val lineChart = view.findViewById<LineChart>(R.id.lineChartDashboard)
        val entries = arrayListOf(
            Entry(0f,  5000f), Entry(5f,  7500f), Entry(10f, 6000f),
            Entry(15f, 12000f), Entry(20f, 15000f), Entry(25f, 18000f), Entry(30f, 22500f)
        )
        val dataSet = LineDataSet(entries, "Total Earnings").apply {
            color = ContextCompat.getColor(requireContext(), R.color.brand_green)
            setDrawFilled(true)
            fillColor = ContextCompat.getColor(requireContext(), R.color.bg_payment_green)
            setDrawCircles(false)
            mode = LineDataSet.Mode.CUBIC_BEZIER
        }
        lineChart.apply {
            data = LineData(dataSet)
            description.isEnabled = false
            axisRight.isEnabled = false
            xAxis.setDrawGridLines(false)
            animateX(1000)
        }
    }

    private fun setupMiniCalendar(view: View, workedDays: Int, totalDays: Int) {
        val calendarView = view.findViewById<MaterialCalendarView>(R.id.miniCalendarWorkDays)
        calendarView.isClickable  = false
        calendarView.isFocusable  = false
        val workedDaySet = buildWorkedDaySet(workedDays, totalDays)
        calendarView.addDecorator(WorkDayDecorator(requireContext(), workedDaySet))
    }

    private fun buildWorkedDaySet(workedDays: Int, totalDays: Int): Set<CalendarDay> {
        val result = mutableSetOf<CalendarDay>()
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        for (day in 1..totalDays) {
            if (result.size >= workedDays) break
            if (day % 3 != 0) result.add(CalendarDay.from(year, month, day))
        }
        return result
    }

    private inner class WorkDayDecorator(context: Context, private val workedDaySet: Set<CalendarDay>) : DayViewDecorator {
        private val greenColor  = ContextCompat.getColor(context, R.color.brand_green)
        override fun shouldDecorate(day: CalendarDay) = day in workedDaySet
        override fun decorate(view: DayViewFacade) {
            view.addSpan(ForegroundColorSpan(greenColor))
            view.addSpan(StyleSpan(Typeface.BOLD))
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<MaterialButton>(R.id.btnManageMission).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Live Mission Control...", Toast.LENGTH_SHORT).show()
        }
        fun navigateToList(filterType: String) {
            val fragment = PilotPaymentListFragment()
            fragment.arguments = Bundle().apply { putString("FILTER_TYPE", filterType) }
            parentFragmentManager.beginTransaction()
                .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right, android.R.anim.slide_in_left, android.R.anim.slide_out_right)
                .replace(R.id.fragment_container, fragment).addToBackStack(null).commit()
        }
        view.findViewById<View>(R.id.btnNavSettled).setOnClickListener { navigateToList("SETTLED") }
        view.findViewById<View>(R.id.btnNavPending).setOnClickListener { navigateToList("PENDING") }
        view.findViewById<View>(R.id.btnNavCancelled).setOnClickListener { navigateToList("CANCELLED") }
    }
}