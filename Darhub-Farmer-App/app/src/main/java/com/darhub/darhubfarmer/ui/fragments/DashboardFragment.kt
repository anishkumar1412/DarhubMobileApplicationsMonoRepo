package com.darhub.darhubfarmer.ui.fragments

import android.app.DatePickerDialog
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.network.models.HomeSummary
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.util.*

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // 1. Setup Dropdowns & Menus
        setupInteractiveFilters(view)

        // 2. Setup Observers
        setupObservers(view)
        setupClickListeners(view)

        // 3. Initialize Charts with a slight delay to keep navigation snappy
        view.post {
            if (!isAdded) return@post
            setupAcresSprayedChart(view.findViewById(R.id.barChartAcres))
            setupPaymentPieChart(view.findViewById(R.id.pieChartPayment))

            setupFertilizerChart(view.findViewById(R.id.barChartWeekly), "Weekly")
            setupFertilizerChart(view.findViewById(R.id.barChartMonthly), "Monthly")
            setupFertilizerChart(view.findViewById(R.id.barChartYearly), "Yearly")

            setupCropHealthPieChart(view.findViewById(R.id.pieChartCropHealth))
            setupActivityLineChart(view.findViewById(R.id.lineChartActivity))
        }

        // Use last known location or fallback to Rajkot
        val loc = appViewModel.lastLocation.value
        if (loc != null) {
            appViewModel.fetchWeather(loc.first, loc.second)
        } else {
            appViewModel.fetchWeather(22.3039, 70.8022)
        }
    }

    private fun setupObservers(view: View) {
        val tvTotalAcres = view.findViewById<TextView>(R.id.tvTotalAcres)
        val tvActiveCrops = view.findViewById<TextView>(R.id.tvActiveCrops)
        val tvUpcoming = view.findViewById<TextView>(R.id.tvUpcomingBookings)
        val tvCompleted = view.findViewById<TextView>(R.id.tvCompletedBookings)

        // Header Observers
        val tvFarmerName = view.findViewById<TextView>(R.id.tvFarmerName)
        val tvFarmerLocation = view.findViewById<TextView>(R.id.tvFarmerLocation)
        val tvWalletBalance = view.findViewById<TextView>(R.id.tvWalletBalance)
        val ivProfile = view.findViewById<ImageView>(R.id.ivFarmerProfile)

        appViewModel.farmerName.observe(viewLifecycleOwner) { tvFarmerName.text = it }
        appViewModel.farmerLocation.observe(viewLifecycleOwner) { tvFarmerLocation.text = it }
        // no wallet on the server: hide the card rather than show an invented balance
        (tvWalletBalance.parent?.parent as? View)?.visibility = View.GONE
        
        appViewModel.farmerProfileImage.observe(viewLifecycleOwner) { uriString ->
            if (!uriString.isNullOrEmpty()) {
                try {
                    ivProfile.setImageURI(Uri.parse(uriString))
                } catch (e: Exception) {
                    ivProfile.setImageResource(R.drawable.person_1)
                }
            } else {
                ivProfile.setImageResource(R.drawable.person_1)
            }
        }

        // Stats Observers
        appViewModel.upcomingCount.observe(viewLifecycleOwner) { count ->
            tvUpcoming.text = count
        }

        appViewModel.completedCount.observe(viewLifecycleOwner) { count ->
            tvCompleted.text = count
        }

        appViewModel.orderBadgeCounts.observe(viewLifecycleOwner) { counts ->
            if (counts.isNotEmpty()) {
                view.findViewById<TextView>(R.id.tvNotifCountDash).text = counts[0].toString()
            }
        }

        appViewModel.weatherForecast.observe(viewLifecycleOwner) { forecast ->
            forecast?.let {
                val rv = view.findViewById<RecyclerView>(R.id.rvWeatherTrend)
                val dailyList = it.list.filter { item -> item.dt_txt.contains("12:00:00") }
                rv.adapter = WeatherTrendAdapter(dailyList)
            }
        }

        tvTotalAcres.text = "–"
        tvActiveCrops.text = "–"
        appViewModel.homeSummary.observe(viewLifecycleOwner) { s ->
            if (s == null) return@observe
            tvTotalAcres.text = String.format(java.util.Locale.US, "%.1f", s.totalAcres)
            tvActiveCrops.text = s.activeCrops.toString()
        }
        appViewModel.loadHomeSummary()
    }

    inner class WeatherTrendAdapter(private val list: List<com.darhub.darhubfarmer.data.network.ForecastItem>) : RecyclerView.Adapter<WeatherTrendAdapter.VH>() {
        inner class VH(val v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): VH {
            val view = layoutInflater.inflate(R.layout.item_weather_daily, parent, false)
            return VH(view)
        }
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(item.dt_txt)
            holder.v.findViewById<TextView>(R.id.tvDayName).text = java.text.SimpleDateFormat("EEE", Locale.getDefault()).format(date!!)
            holder.v.findViewById<TextView>(R.id.tvDate).text = java.text.SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)
            holder.v.findViewById<TextView>(R.id.tvMaxTemp).text = "${item.main.temp_max.toInt()}°"
            holder.v.findViewById<TextView>(R.id.tvMinTemp).text = "${item.main.temp_min.toInt()}°"
            holder.v.findViewById<TextView>(R.id.tvRain).text = "10%"
        }
        override fun getItemCount(): Int = list.size
    }

    private fun setupClickListeners(view: View) {
        // Book Spraying Navigation
        view.findViewById<View>(R.id.btnNavBookSpraying).setOnClickListener {
            (requireActivity() as? com.darhub.darhubfarmer.ui.home.MainActivity)?.let { main ->
                main.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigationView)
                    .selectedItemId = R.id.nav_book
            }
        }
        
        view.findViewById<View>(R.id.btnWalletDash).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Wallet...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnNotificationsDash).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Notifications...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupInteractiveFilters(view: View) {
        // Date Selector Setup
        val btnDate = view.findViewById<LinearLayout>(R.id.btnDateSelector)
        val tvDate = view.findViewById<TextView>(R.id.tvDateSelector)
        btnDate.setOnClickListener { showDatePicker(tvDate) }

        // Acres Sprayed Filter
        val filterAcres = view.findViewById<TextView>(R.id.filterAcresSprayed)
        filterAcres.setOnClickListener { showFilterMenu(filterAcres, filterAcres, listOf("This Week", "This Month", "This Year")) }

        // Fertilizer Filters
        val filterWeekly = view.findViewById<TextView>(R.id.filterWeekly)
        filterWeekly.setOnClickListener { showFilterMenu(filterWeekly, filterWeekly, listOf("This Week", "Last Week")) }

        val filterMonthly = view.findViewById<TextView>(R.id.filterMonthly)
        filterMonthly.setOnClickListener { showFilterMenu(filterMonthly, filterMonthly, listOf("This Month", "Last Month")) }

        val filterYearly = view.findViewById<TextView>(R.id.filterYearly)
        filterYearly.setOnClickListener { showFilterMenu(filterYearly, filterYearly, listOf("This Year", "Last Year")) }

        // Activity Trend Filter
        val filterActivity = view.findViewById<TextView>(R.id.filterActivityTrend)
        filterActivity.setOnClickListener { showFilterMenu(filterActivity, filterActivity, listOf("This Week", "This Month", "This Year")) }

        // Top Activities Filter
        val filterTop = view.findViewById<TextView>(R.id.filterTopActivities)
        filterTop.setOnClickListener { showFilterMenu(filterTop, filterTop, listOf("This Week", "This Month", "This Year")) }
    }

    private fun showDatePicker(targetText: TextView) {
        val calendar = Calendar.getInstance()
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        DatePickerDialog(requireContext(), { _, selectedYear, selectedMonth, selectedDay ->
            val formattedDate = String.format("%02d %s %d", selectedDay, getMonthName(selectedMonth), selectedYear)
            targetText.text = formattedDate
        }, year, month, day).show()
    }

    private fun getMonthName(month: Int): String {
        return arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")[month]
    }

    private fun showFilterMenu(anchorView: View, textToUpdate: TextView, options: List<String>) {
        val popupMenu = PopupMenu(requireContext(), anchorView)
        options.forEachIndexed { index, option ->
            popupMenu.menu.add(0, index, 0, option)
        }

        popupMenu.setOnMenuItemClickListener { menuItem ->
            val selectedText = options[menuItem.itemId]
            if (anchorView is TextView) {
                textToUpdate.text = "$selectedText ▾"
            } else {
                textToUpdate.text = selectedText
            }
            true
        }
        popupMenu.show()
    }

    private fun setupAcresSprayedChart(barChart: BarChart) {
        val entries = arrayListOf(
            BarEntry(0f, 1.2f), BarEntry(1f, 1.0f), BarEntry(2f, 1.1f),
            BarEntry(3f, 1.3f), BarEntry(4f, 1.0f)
        )
        val dataSet = BarDataSet(entries, "")
        dataSet.colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.brand_green_dark),
            ContextCompat.getColor(requireContext(), R.color.brand_dark_blue),
            ContextCompat.getColor(requireContext(), R.color.brand_green_light),
            ContextCompat.getColor(requireContext(), R.color.brand_green_dark),
            ContextCompat.getColor(requireContext(), R.color.brand_dark_blue)
        )
        val barData = BarData(dataSet)
        barData.barWidth = 0.35f // Narrower bars
        barChart.data = barData

        val crops = arrayOf("Veg", "Cotton", "Wheat", "Sugar", "Rice")
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(crops)
        barChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.setDrawGridLines(false)
        barChart.axisLeft.setDrawGridLines(true)
        barChart.axisLeft.axisMinimum = 0f
        barChart.axisRight.isEnabled = false
        barChart.description.isEnabled = false
        barChart.legend.isEnabled = false
        barChart.invalidate()
    }

    private fun setupPaymentPieChart(pieChart: PieChart) {
        val entries = arrayListOf(
            PieEntry(30500f, ""), PieEntry(11000f, "")
        )
        val dataSet = PieDataSet(entries, "")
        dataSet.colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.brand_green),
            ContextCompat.getColor(requireContext(), R.color.brand_red)
        )
        dataSet.sliceSpace = 3f
        dataSet.setDrawValues(false) // Hide values on slices

        pieChart.data = PieData(dataSet)
        pieChart.isDrawHoleEnabled = true
        pieChart.holeRadius = 70f
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.centerText = "Total\n₹41,500"
        pieChart.setCenterTextSize(12f)
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = false
        pieChart.invalidate()
    }

    private fun setupFertilizerChart(barChart: BarChart, type: String) {
        val multiplier = if (type == "Weekly") 1f else if (type == "Monthly") 4f else 12f
        val entries = arrayListOf(
            BarEntry(0f, 35f * multiplier), BarEntry(1f, 20f * multiplier), BarEntry(2f, 10f * multiplier)
        )
        val dataSet = BarDataSet(entries, "")
        dataSet.colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.brand_green),
            ContextCompat.getColor(requireContext(), R.color.brand_orange),
            ContextCompat.getColor(requireContext(), R.color.brand_red)
        )
        val barData = BarData(dataSet)
        barData.barWidth = 0.3f // Even narrower bars for fertilizer
        barChart.data = barData

        val types = arrayOf("Urea", "NPK", "Pest")
        barChart.xAxis.valueFormatter = IndexAxisValueFormatter(types)
        barChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        barChart.xAxis.setDrawGridLines(false)
        barChart.axisLeft.axisMinimum = 0f
        barChart.axisRight.isEnabled = false
        barChart.description.isEnabled = false
        barChart.legend.isEnabled = false
        barChart.invalidate()
    }

    private fun setupCropHealthPieChart(pieChart: PieChart) {
        val entries = arrayListOf(
            PieEntry(60f, ""), PieEntry(20f, ""), PieEntry(20f, "")
        )
        val dataSet = PieDataSet(entries, "")
        dataSet.colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.brand_green),
            ContextCompat.getColor(requireContext(), R.color.brand_orange),
            ContextCompat.getColor(requireContext(), R.color.brand_red)
        )
        dataSet.sliceSpace = 0f
        dataSet.setDrawValues(false)

        pieChart.data = PieData(dataSet)
        pieChart.isDrawHoleEnabled = true
        pieChart.holeRadius = 60f
        pieChart.setHoleColor(Color.TRANSPARENT)
        pieChart.description.isEnabled = false
        pieChart.legend.isEnabled = false
        pieChart.invalidate()
    }

    private fun setupActivityLineChart(lineChart: LineChart) {
        val entries = arrayListOf(
            Entry(0f, 10f), Entry(1f, 15f), Entry(2f, 20f), Entry(3f, 18f)
        )
        val dataSet = LineDataSet(entries, "Activities Completed")
        dataSet.color = ContextCompat.getColor(requireContext(), R.color.brand_green)
        dataSet.valueTextColor = ContextCompat.getColor(requireContext(), R.color.text_primary)
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
        dataSet.setDrawCircleHole(true)
        dataSet.setDrawFilled(true)
        dataSet.fillColor = ContextCompat.getColor(requireContext(), R.color.bg_light_green_tint)

        lineChart.data = LineData(dataSet)

        val dateLabels = arrayOf("1-5 May", "6-10 May", "11-15 May", "16-20 May")
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(dateLabels)
        lineChart.xAxis.position = XAxis.XAxisPosition.BOTTOM
        lineChart.xAxis.setDrawGridLines(false)
        lineChart.axisLeft.setDrawGridLines(true)
        lineChart.axisLeft.axisMinimum = 0f
        lineChart.axisRight.isEnabled = false
        lineChart.description.isEnabled = false
        lineChart.legend.isEnabled = true
        lineChart.legend.textColor = ContextCompat.getColor(requireContext(), R.color.text_secondary)
        lineChart.invalidate()
    }
}
