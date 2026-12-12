package com.darhub.darhubpilot.ui.fragments

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.ui.adapter.AllInventoryAdapter
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.formatter.ValueFormatter
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ValueDashboardFragment : Fragment(R.layout.activity_value_dashboard) {

    private val currencyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))

    companion object {
        val MOCK_TREND_VALUES = listOf(
            240_000f, 265_000f, 280_000f, 310_000f, 325_000f, 345_000f
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupHeader(view)
        populateAnalyticalData(view)
    }

    private fun setupHeader(view: View) {
        view.findViewById<ImageView>(R.id.btnBackValueDash).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun populateAnalyticalData(view: View) {
        val data = MissionRepository.getValueDashboardData()

        bindMetricCard(view, R.id.tvOverviewAssetValue,   R.id.tvOverviewAssetTrend,   R.id.tvOverviewAssetSub,   data.totalAsset)
        bindMetricCard(view, R.id.tvOverviewBrokenValue,  R.id.tvOverviewBrokenTrend,  R.id.tvOverviewBrokenSub,  data.brokenAsset)
        bindMetricCard(view, R.id.tvOverviewOrderValue,   R.id.tvOverviewOrderTrend,   R.id.tvOverviewOrderSub,   data.orderStock)
        bindMetricCard(view, R.id.tvOverviewPendingValue, null,                         R.id.tvOverviewPendingSub, data.pendingOrdersValue)

        setupLineChart(view)

        val totalLabel = "₹${currencyFormat.format(data.totalAsset.valueAmount)}"
        setupPieChart(view, data.categories, totalLabel)

        buildCategoryLegend(view, data.categories)
        buildLocationBars(view, data.locations)

        val rv = view.findViewById<RecyclerView>(R.id.rvTopValueItems)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = AllInventoryAdapter(data.topItems) { clickedItem ->
            (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
                ItemDetailsFragment.newInstance(clickedItem.itemId)
            )
        }
    }

    private fun bindMetricCard(
        view: View,
        valueId: Int,
        trendId: Int?,
        subId: Int,
        metric: MissionRepository.MetricWithTrend
    ) {
        view.findViewById<TextView>(valueId)?.text = "₹${currencyFormat.format(metric.valueAmount)}"
        view.findViewById<TextView>(subId)?.text   = metric.subtitle

        if (trendId == null) return

        val tvTrend = view.findViewById<TextView>(trendId) ?: return
        if (metric.trendPercentage == 0.0) {
            tvTrend.visibility = View.GONE
            return
        }
        tvTrend.visibility = View.VISIBLE
        val arrow = if (metric.isTrendPositive) "↑" else "↓"
        tvTrend.text = "$arrow ${metric.trendPercentage}% vs last month"

        val good = (metric.isTrendPositive && !metric.isLowerBetter) ||
                (!metric.isTrendPositive && metric.isLowerBetter)
        tvTrend.setTextColor(Color.parseColor(if (good) "#4CAF50" else "#D32F2F"))
    }

    private fun setupLineChart(view: View) {
        val chart = view.findViewById<LineChart>(R.id.lineChartTrend) ?: return
        val labels = getLast6MonthLabels()

        val entries = MOCK_TREND_VALUES.mapIndexed { i, v -> Entry(i.toFloat(), v) }

        val dataSet = LineDataSet(entries, "").apply {
            color              = Color.parseColor("#1976D2")
            lineWidth          = 2.5f
            setCircleColor(Color.parseColor("#1976D2"))
            circleRadius       = 4f
            circleHoleRadius   = 2f
            setDrawFilled(true)
            fillColor          = Color.parseColor("#1976D2")
            fillAlpha          = 45
            setDrawValues(true)
            valueTextSize      = 7.5f
            valueTextColor     = Color.parseColor("#1A1A1A")
            mode               = LineDataSet.Mode.CUBIC_BEZIER
            valueFormatter     = object : ValueFormatter() {
                override fun getFormattedValue(value: Float) =
                    "₹${currencyFormat.format(value.toLong())}"
            }
        }

        chart.apply {
            data = LineData(dataSet)
            description.isEnabled  = false
            legend.isEnabled       = false
            setTouchEnabled(false)
            setPinchZoom(false)
            setDrawGridBackground(false)
            setExtraOffsets(8f, 20f, 8f, 4f)

            xAxis.apply {
                valueFormatter          = IndexAxisValueFormatter(labels)
                position                = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity             = 1f
                isGranularityEnabled    = true
                textColor               = Color.parseColor("#757575")
                textSize                = 9f
                setAvoidFirstLastClipping(true)
            }

            axisLeft.apply {
                setDrawGridLines(true)
                gridColor   = Color.parseColor("#F0F0F0")
                textColor   = Color.parseColor("#757575")
                textSize    = 9f
                valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float) =
                        if (value == 0f) "₹0" else "₹${(value / 100_000).toInt()}L"
                }
            }

            axisRight.isEnabled = false
            invalidate()
        }
    }

    private fun getLast6MonthLabels(): List<String> {
        val fmt = SimpleDateFormat("MMM ''yy", Locale.getDefault())
        return (5 downTo 0).map { offset ->
            Calendar.getInstance().apply { add(Calendar.MONTH, -offset) }.time.let(fmt::format)
        }
    }

    private fun setupPieChart(
        view: View,
        categories: List<MissionRepository.CategoryValue>,
        centerText: String
    ) {
        val chart = view.findViewById<PieChart>(R.id.pieChartCategory) ?: return

        val entries = categories.map { PieEntry(it.percentage.toFloat(), "") }
        val colors  = categories.map { Color.parseColor(it.colorHex) }

        val dataSet = PieDataSet(entries, "").apply {
            this.colors    = colors
            sliceSpace     = 2f
            setDrawValues(false)
        }

        chart.apply {
            data                      = PieData(dataSet)
            isDrawHoleEnabled         = true
            holeRadius                = 58f
            transparentCircleRadius   = 62f
            setHoleColor(Color.WHITE)
            setCenterText("$centerText\nTotal")
            setCenterTextSize(10f)
            setCenterTextColor(Color.parseColor("#1A1A1A"))
            description.isEnabled     = false
            legend.isEnabled          = false
            setTouchEnabled(false)
            setDrawEntryLabels(false)
            setExtraOffsets(4f, 4f, 4f, 4f)
            invalidate()
        }
    }

    private fun buildCategoryLegend(view: View, categories: List<MissionRepository.CategoryValue>) {
        val container = view.findViewById<LinearLayout>(R.id.layoutCategoryLegend) ?: return
        container.removeAllViews()

        for (cat in categories) {
            val row = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity     = Gravity.CENTER_VERTICAL
                setPadding(0, 0, 0, 14)
            }

            val dot = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(20, 20).apply { marginEnd = 10 }
                background   = GradientDrawable().also {
                    it.shape = GradientDrawable.OVAL
                    it.setColor(Color.parseColor(cat.colorHex))
                }
            }

            val textCol = LinearLayout(requireContext()).apply {
                orientation  = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            textCol.addView(TextView(requireContext()).apply {
                text      = cat.categoryName
                textSize  = 11f
                typeface  = android.graphics.Typeface.DEFAULT_BOLD
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            })
            textCol.addView(TextView(requireContext()).apply {
                text      = "₹${currencyFormat.format(cat.amount)} (${cat.percentage}%)"
                textSize  = 9.5f
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            })

            row.addView(dot)
            row.addView(textCol)
            container.addView(row)
        }
    }

    private fun buildLocationBars(view: View, locations: List<MissionRepository.LocationValue>) {
        val container = view.findViewById<LinearLayout>(R.id.layoutLocationBars) ?: return
        container.removeAllViews()

        for (loc in locations) {
            val labelRow = LinearLayout(requireContext()).apply {
                orientation  = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            labelRow.addView(TextView(requireContext()).apply {
                text         = loc.locationName
                textSize     = 11f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setTextColor(ContextCompat.getColor(context, R.color.text_primary))
            })
            labelRow.addView(TextView(requireContext()).apply {
                text     = "₹${currencyFormat.format(loc.amount)} (${loc.percentage}%)"
                textSize = 11f
                setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            })

            val bar = ProgressBar(requireContext(), null, android.R.attr.progressBarStyleHorizontal).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 18
                ).apply { setMargins(0, 8, 0, 20) }
                max              = 100
                progress         = loc.percentage.toInt()
                progressTintList = ColorStateList.valueOf(Color.parseColor("#1976D2"))
            }

            container.addView(labelRow)
            container.addView(bar)
        }
    }
}
