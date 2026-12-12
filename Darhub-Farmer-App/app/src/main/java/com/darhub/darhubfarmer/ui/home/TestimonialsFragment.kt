package com.darhub.darhubfarmer.ui.home

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.FarmerReview
import com.darhub.darhubfarmer.data.repository.FarmerStory
import com.darhub.darhubfarmer.data.repository.VideoTestimonial
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.*
import com.google.android.material.progressindicator.LinearProgressIndicator

class TestimonialsFragment : Fragment(R.layout.fragment_testimonials) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        setupQualityOverview(view)
        setupCharts(view)
        setupObservers(view)
        setupSupportGrid(view)
        setupClickListeners(view)

        appViewModel.loadTestimonials()
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnLoadMore)?.setOnClickListener {
            Toast.makeText(requireContext(), "Loading more reviews...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnViewAllVideos)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening all video testimonials...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnViewAllStories)?.setOnClickListener {
            Toast.makeText(requireContext(), "Opening all farmer stories...", Toast.LENGTH_SHORT).show()
        }
        
        view.findViewById<View>(R.id.btnShare)?.setOnClickListener {
            Toast.makeText(requireContext(), "Sharing testimonials report...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupQualityOverview(view: View) {
        setupProgressItem(view.findViewById(R.id.qualityPilot), "Pilot Service", 98, "4.9")
        setupProgressItem(view.findViewById(R.id.qualityCrop), "Crop Results", 94, "4.7")
        setupProgressItem(view.findViewById(R.id.qualityTime), "Timeliness", 96, "4.8")
        setupProgressItem(view.findViewById(R.id.qualitySupport), "Support", 92, "4.6")
    }

    private fun setupProgressItem(root: View, label: String, progress: Int, value: String) {
        root.findViewById<TextView>(R.id.tvLabel).text = label
        root.findViewById<LinearProgressIndicator>(R.id.progress).progress = progress
        root.findViewById<TextView>(R.id.tvValue).text = value
    }

    private fun setupObservers(view: View) {
        val layoutReviews = view.findViewById<LinearLayout>(R.id.layoutReviews)
        appViewModel.farmerReviews.observe(viewLifecycleOwner) { reviews ->
            layoutReviews.removeAllViews()
            reviews.forEach { review ->
                val reviewView = LayoutInflater.from(requireContext()).inflate(R.layout.item_farmer_review, layoutReviews, false)
                bindReview(reviewView, review)
                layoutReviews.addView(reviewView)
            }
        }

        val rvVideos = view.findViewById<RecyclerView>(R.id.rvVideoTestimonials)
        appViewModel.videoTestimonials.observe(viewLifecycleOwner) { videos ->
            rvVideos.adapter = VideoAdapter(videos)
        }

        val rvStories = view.findViewById<RecyclerView>(R.id.rvFarmerStories)
        appViewModel.farmerStories.observe(viewLifecycleOwner) { stories ->
            rvStories.adapter = StoryAdapter(stories)
        }
    }

    private fun bindReview(view: View, review: FarmerReview) {
        view.findViewById<TextView>(R.id.tvName).text = review.name
        view.findViewById<TextView>(R.id.tvLocation).text = review.location
        view.findViewById<TextView>(R.id.tvCrop).text = review.cropType
        view.findViewById<TextView>(R.id.tvArea).text = review.areaSize
        view.findViewById<TextView>(R.id.tvReview).text = review.reviewText
        view.findViewById<TextView>(R.id.tvDate).text = review.date
        view.findViewById<TextView>(R.id.tvRatingValue).text = review.rating.toString()
        view.findViewById<RatingBar>(R.id.ratingBar).rating = review.rating
        view.findViewById<ImageView>(R.id.ivAvatar).setImageResource(review.avatarRes)

        val ivBefore = view.findViewById<ImageView>(R.id.ivBefore)
        val ivAfter = view.findViewById<ImageView>(R.id.ivAfter)
        review.beforeImgRes?.let { ivBefore.setImageResource(it) }
        review.afterImgRes?.let { ivAfter.setImageResource(it) }
    }

    private fun setupCharts(view: View) {
        setupSatisfactionChart(view.findViewById(R.id.lineChartSatisfaction))
        setupCropRatingsChart(view.findViewById(R.id.pieChartCropRatings), view.findViewById(R.id.layoutCropLegend))
    }

    private fun setupSatisfactionChart(chart: LineChart) {
        val entries = listOf(Entry(0f, 4.2f), Entry(1f, 4.5f), Entry(2f, 4.3f), Entry(3f, 4.8f))
        val dataSet = LineDataSet(entries, "").apply {
            color = ContextCompat.getColor(requireContext(), R.color.brand_green)
            setCircleColor(color)
            lineWidth = 2f
            setDrawValues(false)
            setDrawFilled(true)
            fillColor = color
            fillAlpha = 30
        }
        chart.data = LineData(dataSet)
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.xAxis.isEnabled = false
        chart.axisLeft.isEnabled = false
        chart.axisRight.isEnabled = false
        chart.setTouchEnabled(false)
        chart.invalidate()
    }

    private fun setupCropRatingsChart(chart: PieChart, legendLayout: LinearLayout) {
        val entries = listOf(
            PieEntry(4.9f, "Rice"),
            PieEntry(4.7f, "Cotton"),
            PieEntry(4.8f, "Wheat"),
            PieEntry(4.6f, "Sugarcane")
        )
        val colors = listOf(
            ContextCompat.getColor(requireContext(), R.color.brand_green),
            Color.parseColor("#2196F3"),
            Color.parseColor("#FF9800"),
            Color.parseColor("#9C27B0")
        )

        val dataSet = PieDataSet(entries, "").apply {
            this.colors = colors
            sliceSpace = 2f
            setDrawValues(false)
        }
        chart.data = PieData(dataSet)
        chart.isDrawHoleEnabled = true
        chart.holeRadius = 75f
        chart.centerText = "4.8\nAverage"
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.invalidate()

        // Custom Legend
        legendLayout.removeAllViews()
        entries.forEachIndexed { index, entry ->
            val item = LayoutInflater.from(requireContext()).inflate(R.layout.item_crop_legend_row, legendLayout, false)
            item.findViewById<View>(R.id.viewColor).setBackgroundColor(colors[index])
            item.findViewById<TextView>(R.id.tvLabel).text = entry.label
            item.findViewById<TextView>(R.id.tvValue).text = entry.value.toString()
            legendLayout.addView(item)
        }
    }

    private fun setupSupportGrid(view: View) {
        setupSupportItem(view.findViewById(R.id.supportContact), R.drawable.ic_headset, "Contact Support")
        setupSupportItem(view.findViewById(R.id.supportIssue), R.drawable.ic_info, "Report an Issue")
        setupSupportItem(view.findViewById(R.id.supportExpert), R.drawable.ic_person_filled, "Ask an Expert")
        setupSupportItem(view.findViewById(R.id.supportShare), R.drawable.ic_share, "Share the App")
    }

    private fun setupSupportItem(root: View, icon: Int, label: String) {
        root.findViewById<ImageView>(R.id.ivIcon).setImageResource(icon)
        root.findViewById<TextView>(R.id.tvLabel).text = label
    }

    inner class VideoAdapter(private val list: List<VideoTestimonial>) : RecyclerView.Adapter<VideoAdapter.VH>() {
        inner class VH(val v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_video_testimonial, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            holder.v.findViewById<TextView>(R.id.tvTitle).text = item.title
            holder.v.findViewById<TextView>(R.id.tvAuthor).text = item.author
            holder.v.findViewById<ImageView>(R.id.ivThumb).setImageResource(item.thumbRes)
        }
        override fun getItemCount(): Int = list.size
    }

    inner class StoryAdapter(private val list: List<FarmerStory>) : RecyclerView.Adapter<StoryAdapter.VH>() {
        inner class VH(val v: View) : RecyclerView.ViewHolder(v)
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH = VH(LayoutInflater.from(parent.context).inflate(R.layout.item_farmer_story, parent, false))
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = list[position]
            holder.v.findViewById<TextView>(R.id.tvTitle).text = item.title
            holder.v.findViewById<TextView>(R.id.tvAuthor).text = item.author
            holder.v.findViewById<TextView>(R.id.tvCrop).text = item.crop
            holder.v.findViewById<ImageView>(R.id.ivThumb).setImageResource(item.thumbRes)
        }
        override fun getItemCount(): Int = list.size
    }
}
