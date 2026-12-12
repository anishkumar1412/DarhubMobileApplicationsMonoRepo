package com.darhub.darhubpilot.ui.fragments

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.graphics.toColorInt
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.AlertsAdapter
import com.darhub.darhubpilot.ui.adapter.MaintenanceHistoryAdapter
import com.darhub.darhubpilot.ui.adapter.MaintenanceTaskAdapter
import com.darhub.darhubpilot.ui.adapter.PartsAdapter
import com.darhub.darhubpilot.ui.adapter.UpcomingTimelineAdapter
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.datepicker.MaterialDatePicker
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.tabs.TabLayout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

class DroneMaintenanceFragment : Fragment(R.layout.activity_drone_maintenance) {

    private lateinit var rvTasks: RecyclerView
    private lateinit var adapter: MaintenanceTaskAdapter
    private var allTasksList = listOf<MissionRepository.MaintenanceTask>()
    private var currentFilteredTasks = listOf<MissionRepository.MaintenanceTask>()

    private lateinit var partsAdapter: PartsAdapter
    private var allParts = listOf<MissionRepository.PartComponent>()
    private var currentFilteredParts = listOf<MissionRepository.PartComponent>()
    private var partsCurrentPage = 1
    private val partsPerPage = 5
    private var partsSearchQuery = ""
    private var partsCategoryFilter = "All Categories"

    private lateinit var historyAdapter: MaintenanceHistoryAdapter
    private var allHistoryRecords = listOf<MissionRepository.MaintenanceHistoryRecord>()
    private var currentFilteredHistory = listOf<MissionRepository.MaintenanceHistoryRecord>()
    private var historyCurrentPage = 1
    private val historyPerPage = 6

    private lateinit var activeAlertsAdapter: AlertsAdapter
    private lateinit var resolvedAlertsAdapter: AlertsAdapter
    private var allAlerts = listOf<MissionRepository.DroneAlert>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        loadDataAndSetupUI(view)
        setupDynamicTabs(view)
        setupOverviewInteractions(view)
        setupPartsInteractions(view)
        setupHistoryInteractions(view)
        setupAlertsInteractions(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackMaintenance).setOnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<View>(R.id.btnMaintenanceTaskForm)?.setOnClickListener {
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                MaintenanceTaskFormFragment()
            )
        }
        view.findViewById<View>(R.id.btnHistory)?.setOnClickListener {
            view.findViewById<TabLayout>(R.id.tabLayoutDrone).selectTab(view.findViewById<TabLayout>(R.id.tabLayoutDrone).getTabAt(4))
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadDataAndSetupUI(view: View) {
        val data = MissionRepository.getDroneMaintenanceData()
        allTasksList = data.maintenanceTasks
        currentFilteredTasks = allTasksList

        view.findViewById<TextView>(R.id.tvDroneModel).text = data.profile.modelName
        val tvStatusPill = view.findViewById<TextView>(R.id.tvDroneStatusPill)
        tvStatusPill.text = data.profile.status.label
        tvStatusPill.setTextColor(data.profile.status.colorHex.toColorInt())
        tvStatusPill.setBackgroundColor(data.profile.status.bgHex.toColorInt())

        view.findViewById<TextView>(R.id.tvDroneId).text = data.profile.droneId
        view.findViewById<TextView>(R.id.tvDroneFlightTime).text = data.profile.totalFlightTime
        view.findViewById<TextView>(R.id.tvDroneTotalFlights).text = data.profile.totalFlights.toString()

        val progressDonut = view.findViewById<CircularProgressIndicator>(R.id.progressHealthDonut)
        progressDonut.progress = data.profile.healthScore
        view.findViewById<TextView>(R.id.tvHealthScoreValue).text = "${data.profile.healthScore}%"

        view.findViewById<TextView>(R.id.tvMetricHealthStatus).text = data.metrics.overallHealthStatus
        view.findViewById<TextView>(R.id.tvMetricHealthScore).text = "${data.metrics.overallHealthScore}%"
        view.findViewById<TextView>(R.id.tvMetricNextDate).text = getString(R.string.placeholder_maintenance_days)
        view.findViewById<TextView>(R.id.tvMetricNextDateSub).text = data.metrics.nextMaintenanceDate
        view.findViewById<TextView>(R.id.tvMetricTimeLeft).text = data.metrics.flightTimeLeft
        view.findViewById<TextView>(R.id.tvMetricAlerts).text = data.metrics.activeAlerts.toString()

        view.findViewById<TextView>(R.id.tvSplitHealthScore).text = "${data.metrics.overallHealthScore}%"
        view.findViewById<TextView>(R.id.tvSplitNextDate).text = data.metrics.nextMaintenanceDate
        buildHealthProgressBars(view, data.systemHealthList)

        rvTasks = view.findViewById(R.id.rvMaintenanceTasks)
        rvTasks.layoutManager = LinearLayoutManager(requireContext())
        adapter = MaintenanceTaskAdapter(currentFilteredTasks) {}
        rvTasks.adapter = adapter

        buildNextMaintenanceChecklist(view)
        val rvTimeline = view.findViewById<RecyclerView>(R.id.rvUpcomingTimeline)
        rvTimeline.layoutManager = LinearLayoutManager(requireContext())
        rvTimeline.adapter = UpcomingTimelineAdapter(MissionRepository.getUpcomingMaintenanceTasks())

        allParts = MissionRepository.getDroneParts()
        currentFilteredParts = allParts
        val rvParts = view.findViewById<RecyclerView>(R.id.rvPartsComponents)
        rvParts.layoutManager = LinearLayoutManager(requireContext())
        partsAdapter = PartsAdapter(emptyList())
        rvParts.adapter = partsAdapter
        updatePartsPaginationUI(view)

        allHistoryRecords = MissionRepository.getMaintenanceHistoryRecords()
        currentFilteredHistory = allHistoryRecords
        val rvHistory = view.findViewById<RecyclerView>(R.id.rvMaintenanceHistory)
        rvHistory.layoutManager = LinearLayoutManager(requireContext())
        historyAdapter = MaintenanceHistoryAdapter(emptyList()) {}
        rvHistory.adapter = historyAdapter
        updateHistoryPaginationUI(view)

        allAlerts = MissionRepository.getDroneAlerts()
        val activeAlerts = allAlerts.filter { it.priority != MissionRepository.AlertPriority.RESOLVED }
        val resolvedAlerts = allAlerts.filter { it.priority == MissionRepository.AlertPriority.RESOLVED }

        view.findViewById<TextView>(R.id.tvAlertsTabTitle).text = getString(R.string.title_alerts_tab, activeAlerts.size)

        val rvActiveAlerts = view.findViewById<RecyclerView>(R.id.rvActiveAlerts)
        rvActiveAlerts.layoutManager = LinearLayoutManager(requireContext())
        activeAlertsAdapter = AlertsAdapter(activeAlerts) {}
        rvActiveAlerts.adapter = activeAlertsAdapter

        val rvResolvedAlerts = view.findViewById<RecyclerView>(R.id.rvResolvedAlerts)
        rvResolvedAlerts.layoutManager = LinearLayoutManager(requireContext())
        resolvedAlertsAdapter = AlertsAdapter(resolvedAlerts) {}
        rvResolvedAlerts.adapter = resolvedAlertsAdapter
    }

    private fun setupDynamicTabs(view: View) {
        val tabLayout = view.findViewById<TabLayout>(R.id.tabLayoutDrone)
        val layoutOverview = view.findViewById<View>(R.id.layoutTabOverview)
        val layoutSchedule = view.findViewById<View>(R.id.layoutTabSchedule)
        val layoutParts = view.findViewById<View>(R.id.layoutTabParts)
        val layoutAlerts = view.findViewById<View>(R.id.layoutTabAlerts)
        val layoutHistory = view.findViewById<View>(R.id.layoutTabHistory)
        val layoutOverviewMetrics = view.findViewById<View>(R.id.layoutOverviewMetrics)

        tabLayout.removeAllTabs()
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_overview))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_maintenance_schedule))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.tab_parts_components))
        tabLayout.addTab(tabLayout.newTab().setText("Alerts"))
        tabLayout.addTab(tabLayout.newTab().setText(R.string.title_maintenance_history_tab))

        tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                layoutOverview.visibility = View.GONE
                layoutSchedule.visibility = View.GONE
                layoutParts.visibility = View.GONE
                layoutAlerts.visibility = View.GONE
                layoutHistory.visibility = View.GONE
                layoutOverviewMetrics.visibility = View.GONE

                when (tab?.position) {
                    0 -> {
                        layoutOverview.visibility = View.VISIBLE
                        layoutOverviewMetrics.visibility = View.VISIBLE
                    }
                    1 -> {
                        layoutOverviewMetrics.visibility = View.VISIBLE
                        layoutSchedule.visibility = View.VISIBLE
                    }
                    2 -> {
                        layoutParts.visibility = View.VISIBLE
                    }
                    3 -> {
                        layoutOverviewMetrics.visibility = View.VISIBLE
                        layoutAlerts.visibility = View.VISIBLE
                    }
                    4 -> {
                        layoutOverviewMetrics.visibility = View.VISIBLE
                        layoutHistory.visibility = View.VISIBLE
                    }
                }
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })

        view.findViewById<TextView>(R.id.tvMetricNextDate)?.parent?.parent?.let { card ->
            (card as View).setOnClickListener { tabLayout.selectTab(tabLayout.getTabAt(1)) }
        }
    }

    private fun setupAlertsInteractions(view: View) {
        val btnFilter = view.findViewById<View>(R.id.btnAlertsFilter)
        btnFilter.setOnClickListener {
            val popup = PopupMenu(requireContext(), btnFilter)
            popup.menu.add("Sort by Highest Priority")
            popup.menu.add("Sort by Date")
            popup.setOnMenuItemClickListener {
                Toast.makeText(requireContext(), "Sorting applied", Toast.LENGTH_SHORT).show()
                true
            }
            popup.show()
        }
    }

    private fun setupOverviewInteractions(view: View) {
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupFilters)
        chipGroup.setOnCheckedChangeListener { _, checkedId ->
            currentFilteredTasks = when (checkedId) {
                R.id.chipUpcoming -> allTasksList.filter { it.status == MissionRepository.TaskStatus.UPCOMING || it.status == MissionRepository.TaskStatus.SCHEDULED }
                R.id.chipPending -> allTasksList.filter { it.status == MissionRepository.TaskStatus.PENDING }
                R.id.chipOverdue -> allTasksList.filter { it.status == MissionRepository.TaskStatus.OVERDUE }
                R.id.chipCompleted -> allTasksList.filter { it.status == MissionRepository.TaskStatus.COMPLETED }
                else -> allTasksList
            }
            adapter.updateData(currentFilteredTasks)
        }
    }

    private fun setupHistoryInteractions(view: View) {
        view.findViewById<View>(R.id.btnHistoryPrev).setOnClickListener {
            if (historyCurrentPage > 1) { historyCurrentPage--; updateHistoryPaginationUI(view) }
        }
        view.findViewById<View>(R.id.btnHistoryNext).setOnClickListener {
            val maxPage = ceil(currentFilteredHistory.size.toDouble() / historyPerPage).toInt()
            if (historyCurrentPage < maxPage) { historyCurrentPage++; updateHistoryPaginationUI(view) }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun updateHistoryPaginationUI(view: View) {
        val totalItems = currentFilteredHistory.size
        val maxPage = ceil(totalItems.toDouble() / historyPerPage).toInt().coerceAtLeast(1)
        if (historyCurrentPage > maxPage) historyCurrentPage = maxPage

        val startIndex = (historyCurrentPage - 1) * historyPerPage
        val endIndex = min(startIndex + historyPerPage, totalItems)
        val pagedList = currentFilteredHistory.subList(startIndex, endIndex)

        historyAdapter.updateData(pagedList)
        val tvInfo = view.findViewById<TextView>(R.id.tvHistoryPaginationInfo)
        tvInfo.text = if (totalItems == 0) "Showing 0 records" else "Showing ${startIndex + 1} to $endIndex of $totalItems records"
    }

    private fun setupPartsInteractions(view: View) {
        val etSearch = view.findViewById<EditText>(R.id.etSearchParts)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                partsSearchQuery = s.toString().lowercase()
                partsCurrentPage = 1
                applyPartsFilters(view)
            }
        })
    }

    private fun applyPartsFilters(view: View) {
        currentFilteredParts = allParts.filter { part ->
            val matchesSearch = part.name.lowercase().contains(partsSearchQuery) || part.partNumber.contains(partsSearchQuery)
            val matchesCategory = partsCategoryFilter == "All Categories" || part.category == partsCategoryFilter
            matchesSearch && matchesCategory
        }
        updatePartsPaginationUI(view)
    }

    @SuppressLint("SetTextI18n")
    private fun updatePartsPaginationUI(view: View) {
        val totalItems = currentFilteredParts.size
        val maxPage = ceil(totalItems.toDouble() / partsPerPage).toInt().coerceAtLeast(1)
        if (partsCurrentPage > maxPage) partsCurrentPage = maxPage

        val startIndex = (partsCurrentPage - 1) * partsPerPage
        val endIndex = min(startIndex + partsPerPage, totalItems)
        val pagedList = currentFilteredParts.subList(startIndex, endIndex)

        partsAdapter.updateData(pagedList)
        val tvInfo = view.findViewById<TextView>(R.id.tvPartsPaginationInfo)
        tvInfo.text = if (totalItems == 0) "Showing 0 parts" else "Showing ${startIndex + 1} to $endIndex of $totalItems parts"
    }

    @SuppressLint("SetTextI18n")
    private fun buildHealthProgressBars(view: View, healthList: List<MissionRepository.SystemHealth>) {
        val container = view.findViewById<LinearLayout>(R.id.layoutHealthBars)
        container.removeAllViews()

        for (item in healthList) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16) }
            }

            val textRow = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }

            textRow.addView(TextView(requireContext()).apply {
                text = item.systemName
                textSize = 9f
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            textRow.addView(TextView(requireContext()).apply {
                text = "${item.healthPercentage}%"
                textSize = 9f
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                typeface = Typeface.DEFAULT_BOLD
            })

            val progressBar = LinearProgressIndicator(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 8, 0, 0) }
                trackThickness = 12
                trackCornerRadius = 6
                progress = item.healthPercentage
                setIndicatorColor("#4CAF50".toColorInt())
                trackColor = "#E8F5E9".toColorInt()
            }

            row.addView(textRow)
            row.addView(progressBar)
            container.addView(row)
        }
    }

    private fun buildNextMaintenanceChecklist(view: View) {
        val container = view.findViewById<LinearLayout>(R.id.layoutNextMaintenanceChecklist) ?: return
        container.removeAllViews()

        val checklistItems = listOf(
            Pair("Routine Inspection", true), Pair("Propeller Check", true),
            Pair("Spray System Cleaning", true), Pair("Firmware Check", false),
            Pair("Battery Health Check", false)
        )

        for (item in checklistItems) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { setMargins(0, 0, 0, 16) }
            }

            row.addView(TextView(requireContext()).apply {
                text = item.first
                textSize = 8f
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })

            val iconView = if (item.second) {
                ImageView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(32, 32)
                    setImageResource(android.R.drawable.presence_online)
                    setColorFilter("#4CAF50".toColorInt())
                }
            } else {
                MaterialCardView(requireContext()).apply {
                    layoutParams = LinearLayout.LayoutParams(28, 28)
                    radius = 14f
                    setCardBackgroundColor(Color.TRANSPARENT)
                    strokeColor = "#E0E0E0".toColorInt()
                    strokeWidth = 3
                    cardElevation = 0f
                }
            }

            row.addView(iconView)
            container.addView(row)
        }
    }
}
