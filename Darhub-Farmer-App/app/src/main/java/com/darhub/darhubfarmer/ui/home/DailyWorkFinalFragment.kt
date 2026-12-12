package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.utils.BookingUi
import kotlinx.coroutines.launch

/** Final report of a booking: every number comes from the booking detail the API returns. */
class DailyWorkFinalFragment : Fragment(R.layout.fragment_daily_work_final) {

    companion object {
        private const val ARG_BOOKING_ID = "arg_booking_id"

        fun newInstance(bookingId: String) = DailyWorkFinalFragment().apply {
            arguments = Bundle().apply { putString(ARG_BOOKING_ID, bookingId) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val bookingId = arguments?.getString(ARG_BOOKING_ID).orEmpty()

        view.findViewById<View>(R.id.btnBackFinal).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnBackToOrders).setOnClickListener {
            parentFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        }

        BookingDetailStore.get(bookingId)?.let { bind(view, it) }
        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(bookingId)?.let { bind(view, it) }
        }
    }

    private fun bind(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val usage = d.usage
        val logs = d.dailyWorkLogs.orEmpty().sortedBy { it.dayNumber }
        val days = logs.size.coerceAtLeast(d.numOfDays ?: 1)
        val daysText = if (days == 1) "1 Day" else "$days Days"
        val total = d.farm?.totalAcres
        val covered = usage?.totalAcresCovered ?: 0.0
        val pay = d.payment

        tv(R.id.fTotalArea).text = BookingUi.acres(total)
        tv(R.id.fCompleted).text = BookingUi.acres(covered)
        tv(R.id.fCoverage).text = getString(R.string.format_percentage, (usage?.coveragePercentage ?: 0).toString())
        tv(R.id.fTotalDays).text = daysText

        tv(R.id.fFert).text = getString(R.string.format_kg, BookingUi.trimNumber(usage?.fertilizerUsedKg ?: 0.0))
        tv(R.id.fPest).text = getString(R.string.format_liters, BookingUi.trimNumber(usage?.pesticideUsedLtr ?: 0.0))
        tv(R.id.fWater).text = getString(R.string.format_liters, BookingUi.trimNumber(usage?.waterUsedLtr ?: 0.0))
        tv(R.id.fProducts).text = BookingUi.orDash(d.service?.spraySolution)

        tv(R.id.fTotalAmt).text = BookingUi.rupees(pay?.totalPayable)
        tv(R.id.fPaidAmt).text = BookingUi.rupees(if (d.isPaid) pay?.totalPayable else 0.0)
        tv(R.id.fPaidNote).text = BookingUi.orDash(pay?.statusLabel)
        tv(R.id.fMethod).text = BookingUi.orDash(pay?.method)
        tv(R.id.fStatus).text = BookingUi.orDash(pay?.statusLabel)
        tv(R.id.fTxn).text = BookingUi.orDash(pay?.onlineTxnId ?: pay?.cashConfirmationCode)

        tv(R.id.fCrop).text = BookingUi.orDash(d.farm?.cropName)
        tv(R.id.fField).text = listOfNotNull(d.farm?.fieldName, total?.let { BookingUi.acres(it) })
            .joinToString(" • ").ifBlank { "-" }
        tv(R.id.fStartDate).text = BookingUi.ymdLabel(d.startDate) ?: "-"
        tv(R.id.fReportDays).text = daysText
        tv(R.id.fPilotName).text = BookingUi.orDash(d.pilot?.name)
        tv(R.id.fPilotExp).text = d.pilot?.experienceYears
            ?.let { getString(R.string.format_years_experience, it.toString()) } ?: "-"

        val container = view.findViewById<LinearLayout>(R.id.layoutDayWiseTable)
        container.removeAllViews()
        logs.forEachIndexed { index, log ->
            val row = LayoutInflater.from(requireContext()).inflate(R.layout.item_day_wise_row, container, false)
            row.findViewById<TextView>(R.id.tvDay).text = getString(R.string.format_day_n, log.dayNumber)
            row.findViewById<TextView>(R.id.tvDate).text = BookingUi.ymdLabel(log.dateYmd) ?: BookingUi.orDash(log.date)
            row.findViewById<TextView>(R.id.tvStatus).text = log.dayStatus.replaceFirstChar { it.uppercase() }
            row.findViewById<TextView>(R.id.tvArea).text = BookingUi.acres(log.acresCompleted)
            row.findViewById<TextView>(R.id.tvFert).text = BookingUi.amountOrText(log.fertilizerKg, "Kg", log.fertilizerUsed)
            row.findViewById<TextView>(R.id.tvPest).text = BookingUi.amountOrText(log.pesticideLtr, "L", log.pesticideUsed)
            row.findViewById<TextView>(R.id.tvWater).text = BookingUi.amountOrText(log.waterLtr, "L", log.waterUsed)
            container.addView(row)
            if (index < logs.size - 1) {
                val line = View(requireContext())
                line.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1)
                line.setBackgroundColor(resources.getColor(R.color.bg_divider, null))
                container.addView(line)
            }
        }
    }
}
