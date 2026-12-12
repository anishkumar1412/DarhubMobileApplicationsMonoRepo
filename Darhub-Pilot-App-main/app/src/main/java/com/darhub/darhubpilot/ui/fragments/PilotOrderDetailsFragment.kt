package com.darhub.darhubpilot.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.darhub.darhubpilot.ui.common.reportLoadFailure
import com.darhub.darhubpilot.ui.common.withFetchLoader
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.mapper.AssignmentMapper
import com.darhub.darhubpilot.data.mapper.ChemicalFormat
import com.darhub.darhubpilot.data.mapper.WorkFormats
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.model.ActiveDailyLog
import com.darhub.darhubpilot.data.model.Assignment
import com.darhub.darhubpilot.data.model.MissionState
import com.darhub.darhubpilot.data.model.PastDailyLogSummary
import com.darhub.darhubpilot.data.model.PilotMissionDetail
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.ui.auth.toUserMessage
import com.darhub.darhubpilot.utils.SessionManager
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * One accepted booking ("mission"): its details, today's work and the log of finished days.
 * Everything shown is the backend's copy of the booking; "Start Mission" starts the real working day.
 */
class PilotOrderDetailsFragment : Fragment(R.layout.fragment_pilot_order_details) {

    private var currentMission: PilotMissionDetail? = null
    private var assignment: Assignment? = null
    private lateinit var missionId: String
    private var actionInFlight = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener { parentFragmentManager.popBackStack() }

        missionId = arguments?.getString("MISSION_ID") ?: "Unknown"
        render(view)
    }

    override fun onResume() {
        super.onResume()
        // show what we have, then bring in the day-by-day details and the latest state from the server
        view?.let { render(it) }
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withFetchLoader { PilotWork.repository.loadDetail(missionId) }
            if (!isAdded) return@launch
            if (result is AuthResult.Success) view?.let { render(it) } else reportLoadFailure(result)
        }
    }

    /** Re-reads the booking from the repository and redraws the screen. */
    private fun render(view: View) {
        val found = PilotWork.repository.get(missionId)
        if (found == null) {
            Toast.makeText(requireContext(), R.string.auth_err_not_found, Toast.LENGTH_SHORT).show()
            parentFragmentManager.popBackStack()
            return
        }
        assignment = found
        currentMission = AssignmentMapper.toMissionDetail(found, SessionManager(requireContext()).getUserName())
        updateFullUI(view)
    }

    private fun updateFullUI(view: View) {
        val mission = currentMission ?: return
        populateBriefingData(view, mission)
        setupWorkspaceCard(view, mission.todayWorkspace)
        buildPastLogsTable(view, mission.pastLogs, mission.missionId)
        setupStateEngine(view)
        val hasChemicals = setupChemicalUsageTable(view)

        // Match Farmer App specialized status UI
        val tvStatusTitle = view.findViewById<TextView>(R.id.tvStatusTitle)
        val tvStatusSubtitle = view.findViewById<TextView>(R.id.tvStatusSubtitle)
        val ivStatusIcon = view.findViewById<ImageView>(R.id.ivStatusIcon)
        val layoutTelemetry = view.findViewById<View>(R.id.layoutTelemetry)
        val btnCallFarmer = view.findViewById<View>(R.id.btnCallFarmer)
        val btnEmergency = view.findViewById<View>(R.id.btnEmergency)
        val cardChemicalUsage = view.findViewById<View>(R.id.cardChemicalUsage)

        // Live drone telemetry has no source yet, so the panel stays hidden instead of showing made-up numbers
        layoutTelemetry.visibility = View.GONE
        btnCallFarmer.setOnClickListener { callFarmer() }

        when (mission.missionState) {
            MissionState.IN_PROGRESS -> {
                tvStatusTitle.text = getString(R.string.status_in_progress)
                tvStatusSubtitle.text = getString(R.string.status_active_desc)
                ivStatusIcon.setImageResource(R.drawable.ic_drone_active)
                btnCallFarmer.visibility = View.VISIBLE
                btnEmergency.visibility = View.VISIBLE
                cardChemicalUsage.visibility = View.GONE
            }
            MissionState.COMPLETED -> {
                tvStatusTitle.text = getString(R.string.status_completed)
                tvStatusSubtitle.text = "This mission was successfully completed"
                ivStatusIcon.setImageResource(R.drawable.ic_check_circle_green)
                btnCallFarmer.visibility = View.GONE
                btnEmergency.visibility = View.GONE
                cardChemicalUsage.visibility = if (hasChemicals) View.VISIBLE else View.GONE
            }
            else -> {
                tvStatusTitle.text = mission.missionState.name
                btnCallFarmer.visibility = View.GONE
                btnEmergency.visibility = View.GONE
                cardChemicalUsage.visibility = View.GONE
            }
        }
    }

    /** Fertilizers used over the finished days, from the saved day logs. Returns whether there is anything to show. */
    private fun setupChemicalUsageTable(view: View): Boolean {
        val table = view.findViewById<TableLayout>(R.id.tableChemicalUsage)
        if (table.childCount > 1) table.removeViews(1, table.childCount - 1)

        val used = assignment?.days.orEmpty()
            .filter { it.dayStatus == "completed" }
            .flatMap { ChemicalFormat.decode(it.workDetails?.fertilizerUsed) }

        for (chem in used) {
            val row = TableRow(requireContext()).apply {
                setPadding(0, 12, 0, 12)
            }
            fun createCell(text: String, gravity: Int = Gravity.START): TextView {
                return TextView(requireContext()).apply {
                    this.text = text
                    this.gravity = gravity
                    this.textSize = 12f
                    this.setPadding(8, 0, 8, 0)
                    this.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                    this.typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
                }
            }
            row.addView(createCell(chem.name))
            row.addView(createCell(chem.quantity, Gravity.CENTER))
            row.addView(createCell(chem.packaging, Gravity.CENTER))
            table.addView(row)
        }
        return used.isNotEmpty()
    }

    private fun setupStateEngine(view: View) {
        val mission = currentMission ?: return
        val a = assignment ?: return
        val btnPrimaryAction = view.findViewById<MaterialButton>(R.id.btnPrimaryAction)
        when (mission.missionState) {
            MissionState.UPCOMING -> {
                val startable = AssignmentMapper.startableDay(a)
                btnPrimaryAction.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.brand_dark_blue)
                if (startable != null) {
                    btnPrimaryAction.text = getString(R.string.action_start_mission)
                    btnPrimaryAction.isEnabled = !actionInFlight
                    btnPrimaryAction.setOnClickListener { startWorkingDay(view, startable.date) }
                } else {
                    // accepted, but no day is due yet (it starts on a later date)
                    val next = a.days.firstOrNull { it.dayStatus == "confirmed" }
                    btnPrimaryAction.text = next?.let { getString(R.string.action_starts_on, WorkFormats.dayMonth(it.date)) }
                        ?: getString(R.string.action_start_mission)
                    btnPrimaryAction.isEnabled = false
                }
            }
            MissionState.IN_PROGRESS -> {
                btnPrimaryAction.text = getString(R.string.action_resume_mission)
                btnPrimaryAction.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.brand_green)
                btnPrimaryAction.isEnabled = true
                btnPrimaryAction.setOnClickListener { navigateToActiveWorkspace() }
            }
            MissionState.PENDING_VERIFICATION -> {
                // every day's log is already submitted; the admin verifies it, there is nothing left for the pilot to send
                btnPrimaryAction.text = getString(R.string.status_awaiting_verification)
                btnPrimaryAction.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.status_pending)
                btnPrimaryAction.isEnabled = false
            }
            MissionState.COMPLETED -> {
                btnPrimaryAction.text = getString(R.string.status_completed_read_only)
                btnPrimaryAction.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.text_secondary)
                btnPrimaryAction.isEnabled = false
            }
            MissionState.CANCELLED -> {
                btnPrimaryAction.text = getString(R.string.status_cancelled_read_only)
                btnPrimaryAction.backgroundTintList = ContextCompat.getColorStateList(requireContext(), R.color.status_cancelled)
                btnPrimaryAction.isEnabled = false
            }
        }
    }

    /** Starts the working day on the backend, then shows the mission as in progress. */
    private fun startWorkingDay(view: View, date: String) {
        if (actionInFlight) return
        actionInFlight = true
        val btnStart = view.findViewById<MaterialButton>(R.id.btnPrimaryAction)
        btnStart.showLoading(true, getString(R.string.msg_starting), btnStart.text)

        viewLifecycleOwner.lifecycleScope.launch {
            val result = PilotWork.repository.startDay(missionId, date)
            actionInFlight = false
            if (!isAdded) return@launch
            when (result) {
                is AuthResult.Success -> {
                    Toast.makeText(requireContext(), R.string.msg_day_started, Toast.LENGTH_SHORT).show()
                    PilotWork.repository.loadDetail(missionId)
                }
                is AuthResult.Failure ->
                    Toast.makeText(requireContext(), result.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()
            }
            btnStart.showLoading(false, getString(R.string.msg_starting), btnStart.text)
            view.let { render(it) }
        }
    }

    private fun callFarmer() {
        val phone = assignment?.farmer?.phone
        if (phone.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.msg_no_phone, Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    private fun populateBriefingData(view: View, mission: PilotMissionDetail) {
        val format = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
        view.findViewById<TextView>(R.id.tvMissionId).text = displayId(mission.missionId)
        view.findViewById<TextView>(R.id.tvMissionCrop).text = mission.cropName
        view.findViewById<TextView>(R.id.tvMissionLocation).text = mission.serviceLocation
        view.findViewById<TextView>(R.id.tvPilotName).text = "Pilot: ${mission.pilotName}"

        // Calculate stats for the new 4-column layout
        val total = mission.totalAreaAcres
        val completed = mission.completedAreaAcres
        val remaining = total - completed
        val coverage = if (total > 0) (completed / total * 100).toInt() else 0

        view.findViewById<TextView>(R.id.tvMissionTotalArea).text = "${total} Acres"
        view.findViewById<TextView>(R.id.tvMissionCompletedArea).text = "${completed} Acres"
        view.findViewById<TextView>(R.id.tvRemainingArea).text = "${remaining} Acres"
        view.findViewById<TextView>(R.id.tvSprayCoverage).text = "$coverage%"

        view.findViewById<TextView>(R.id.tvMissionTotalAmount).text = "₹${format.format(mission.totalAmount)}"
        view.findViewById<TextView>(R.id.tvMissionOutstanding).text = "₹${format.format(mission.outstandingBalance)}"
    }

    private fun setupWorkspaceCard(view: View, todayWorkspace: ActiveDailyLog?) {
        val tvDesc = view.findViewById<TextView>(R.id.tvWorkspaceDesc)
        val btnOpenWorkspace = view.findViewById<MaterialButton>(R.id.btnOpenWorkspace)
        if (todayWorkspace != null) {
            tvDesc.text = getString(R.string.desc_workspace_active)
            btnOpenWorkspace.visibility = View.VISIBLE
            btnOpenWorkspace.setOnClickListener { navigateToActiveWorkspace() }
        } else {
            tvDesc.text = getString(R.string.desc_workspace_inactive)
            btnOpenWorkspace.visibility = View.GONE
            (tvDesc.parent as View).setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_screen_light))
        }
    }

    private fun buildPastLogsTable(view: View, pastLogs: List<PastDailyLogSummary>, missionId: String) {
        val table = view.findViewById<TableLayout>(R.id.tablePastDailyLogs)
        if (table.childCount > 1) table.removeViews(1, table.childCount - 1)

        if (pastLogs.isEmpty()) {
            val emptyRow = TableRow(requireContext())
            val emptyText = TextView(requireContext()).apply {
                text = getString(R.string.msg_no_logs_recorded)
                gravity = Gravity.CENTER
                setPadding(0, 32, 0, 32)
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            }
            emptyRow.addView(emptyText)
            table.addView(emptyRow)
            return
        }

        for (log in pastLogs) {
            val row = TableRow(requireContext()).apply { setPadding(0, 16, 0, 16) }
            fun createCell(text: String, isActionable: Boolean = false): TextView {
                return TextView(requireContext()).apply {
                    this.text = text
                    this.gravity = Gravity.CENTER
                    this.textSize = 13f
                    this.setPadding(8, 8, 8, 8)
                    if (isActionable) {
                        this.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
                        this.setTypeface(null, android.graphics.Typeface.BOLD)
                        this.paintFlags = this.paintFlags or android.graphics.Paint.UNDERLINE_TEXT_FLAG
                        this.setOnClickListener {
                            val fragment = PilotReadOnlyDailyLogFragment()
                            fragment.arguments = Bundle().apply {
                                putString("MISSION_ID", missionId)
                                putString("LOG_DATE", log.dateLabel)
                            }
                            parentFragmentManager.beginTransaction()
                                .replace(R.id.fragment_container, fragment)
                                .addToBackStack(null).commit()
                        }
                    } else {
                        this.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
                    }
                }
            }
            row.addView(createCell(log.dateLabel))
            row.addView(createCell(log.cropName))
            row.addView(createCell(getString(R.string.format_acres_covered, log.acresCovered.toString())))
            row.addView(createCell(getString(R.string.action_details_button), true))
            table.addView(row)
        }
    }

    private fun navigateToActiveWorkspace() {
        val workspaceFragment = ActiveDailyLogFragment()
        workspaceFragment.arguments = Bundle().apply { putString("MISSION_ID", missionId) }
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, workspaceFragment)
            .addToBackStack(null)
            .commit()
    }
}