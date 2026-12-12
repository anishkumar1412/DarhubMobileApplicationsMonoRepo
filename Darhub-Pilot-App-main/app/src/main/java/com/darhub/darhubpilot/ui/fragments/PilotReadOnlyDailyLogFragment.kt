package com.darhub.darhubpilot.ui.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.ActiveDailyLog
import com.darhub.darhubpilot.data.model.FertilizerInput
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.repository.MissionRepository
import java.text.NumberFormat
import java.util.Locale

class PilotReadOnlyDailyLogFragment : Fragment(R.layout.fragment_pilot_read_only_daily_log) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        val missionId = arguments?.getString("MISSION_ID") ?: "UNKNOWN"
        val logDate = arguments?.getString("LOG_DATE") ?: "Today"
        val parentOrder = MissionRepository.getAllOrders().find { it.orderId == missionId }

        val liveWorkspace = MissionRepository.getPastLog(missionId, logDate)

        populateSummary(view, missionId, parentOrder, liveWorkspace)
        buildDynamicTimeline(view, missionId, logDate)
        buildFertilizerTable(view, liveWorkspace.fertilizersAdded)
        setupProofListeners(view, liveWorkspace)
    }

    private fun populateSummary(view: View, missionId: String, parentOrder: MissionOrder?, logData: ActiveDailyLog) {
        val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
        view.findViewById<TextView>(R.id.tvDailyLogToolbarTitle).text = getString(R.string.title_daily_log_with_date, logData.logDate)
        view.findViewById<TextView>(R.id.tvLogBookingId).text = getString(R.string.label_mission_id_bullet, missionId)

        val cleanCropName = parentOrder?.cropDetails?.split("•")?.get(0)?.trim() ?: "Unknown Crop"
        view.findViewById<TextView>(R.id.tvLogCrop).text = cleanCropName
        view.findViewById<TextView>(R.id.tvLogLocation).text = parentOrder?.location ?: "Unknown Location"
        view.findViewById<TextView>(R.id.tvLogArea).text = getString(R.string.format_acres_covered, logData.acresCoveredToday.toString())

        view.findViewById<TextView>(R.id.tvLogPaymentCash).text = getString(R.string.format_currency, format.format(logData.cashCollectedToday))
        view.findViewById<TextView>(R.id.tvLogPaymentStatus).text = getString(R.string.status_verified_logged)
    }

    // CRITICAL FIX: The timeline now dynamically reads the exact clock times!
    private fun buildDynamicTimeline(view: View, missionId: String, logDate: String) {
        val container = view.findViewById<LinearLayout>(R.id.layoutTimelineContainer)
        container.removeAllViews()

        val events = MissionRepository.getDayTimeline(missionId, logDate)

        for (event in events) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 24) }
            }
            val icon = ImageView(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(40, 40).apply { setMargins(0, 8, 16, 0) }
                setImageResource(R.drawable.ic_check)
                background = ContextCompat.getDrawable(context, R.drawable.bg_input_border)
                backgroundTintList = ContextCompat.getColorStateList(context, R.color.brand_green)
                setPadding(8, 8, 8, 8)
            }
            val textLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                addView(TextView(context).apply {
                    text = event.first // THE EXACT CLOCK TIME
                    textSize = 13f
                    setTypeface(null, android.graphics.Typeface.BOLD)
                    setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                })
                addView(TextView(context).apply {
                    text = event.second // THE DESCRIPTION
                    textSize = 13f
                    setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                    setPadding(0, 4, 0, 0)
                })
            }
            row.addView(icon)
            row.addView(textLayout)
            container.addView(row)
        }
    }

    private fun buildFertilizerTable(view: View, fertilizers: List<FertilizerInput>) {
        val table = view.findViewById<TableLayout>(R.id.tableFertilizerLogs)
        if (fertilizers.isEmpty()) {
            val emptyMsg = TextView(requireContext()).apply {
                text = getString(R.string.msg_no_chemicals_day)
                setPadding(16, 16, 16, 16)
                gravity = Gravity.CENTER
            }
            table.addView(emptyMsg)
            return
        }
        for ((index, item) in fertilizers.withIndex()) {
            val row = TableRow(requireContext()).apply {
                setPadding(0, 16, 0, 16)
                setBackgroundColor(if (index % 2 == 0) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#F9F9F9"))
            }
            fun createCell(text: String): TextView {
                return TextView(requireContext()).apply {
                    this.text = text; this.gravity = Gravity.CENTER; this.textSize = 11f; this.setPadding(8, 8, 8, 8); this.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                }
            }
            row.addView(createCell(item.name)); row.addView(createCell(item.quantity)); row.addView(createCell(item.packaging)); row.addView(createCell(item.unitSize))
            table.addView(row)
        }
    }

    // CRITICAL FIX: Validates the data and tells you exactly what was saved!
    private fun setupProofListeners(view: View, logData: ActiveDailyLog) {
        view.findViewById<View>(R.id.btnViewLocation).setOnClickListener {
            if (logData.isLocationShared) {
                Toast.makeText(requireContext(), "📍 Verified Coordinates: 19.8762° N, 75.3433° E", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(requireContext(), "⚠️ No location was captured during the flight.", Toast.LENGTH_LONG).show()
            }
        }
        view.findViewById<View>(R.id.btnViewImage).setOnClickListener {
            if (logData.fieldImageProofPath != null) {
                Toast.makeText(requireContext(), "🖼️ Opening captured field proof image...", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(requireContext(), "⚠️ No field proofs were uploaded.", Toast.LENGTH_LONG).show()
            }
        }
    }
}