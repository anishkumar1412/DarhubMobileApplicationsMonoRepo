package com.darhub.darhubpilot.ui.fragments

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.widget.ViewPager2
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.adapter.OrdersPagerAdapter
import com.google.android.material.card.MaterialCardView
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class OrdersFragment : Fragment(R.layout.fragment_orders) {

    private lateinit var tabUpcoming: MaterialCardView
    private lateinit var tabOngoing: MaterialCardView
    private lateinit var tabCompleted: MaterialCardView
    private lateinit var tabPending: MaterialCardView
    private lateinit var tabCancelled: MaterialCardView
    private lateinit var tabAll: MaterialCardView

    private lateinit var tvUpcoming: TextView
    private lateinit var tvOngoing: TextView
    private lateinit var tvCompleted: TextView
    private lateinit var tvPending: TextView
    private lateinit var tvCancelled: TextView
    private lateinit var tvAll: TextView

    private lateinit var viewPager: ViewPager2
    private lateinit var calendarView: MaterialCalendarView

    private val statusColors by lazy {
        intArrayOf(
            ContextCompat.getColor(requireContext(), R.color.status_upcoming),
            ContextCompat.getColor(requireContext(), R.color.status_ongoing),
            ContextCompat.getColor(requireContext(), R.color.status_completed),
            ContextCompat.getColor(requireContext(), R.color.status_pending),
            ContextCompat.getColor(requireContext(), R.color.status_cancelled),
            ContextCompat.getColor(requireContext(), R.color.black)
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupViewPagerAndTabs()
        setupCalendar()
        setupHeaderActions(view)
    }

    private fun initViews(view: View) {
        tabUpcoming = view.findViewById(R.id.tabUpcoming)
        tabOngoing = view.findViewById(R.id.tabOngoing)
        tabCompleted = view.findViewById(R.id.tabCompleted)
        tabPending = view.findViewById(R.id.tabPending)
        tabCancelled = view.findViewById(R.id.tabCancelled)
        tabAll = view.findViewById(R.id.tabAll)

        tvUpcoming = view.findViewById(R.id.tvUpcoming)
        tvOngoing = view.findViewById(R.id.tvOngoing)
        tvCompleted = view.findViewById(R.id.tvCompleted)
        tvPending = view.findViewById(R.id.tvPending)
        tvCancelled = view.findViewById(R.id.tvCancelled)
        tvAll = view.findViewById(R.id.tvAll)

        viewPager = view.findViewById(R.id.viewPagerOrders)
        calendarView = view.findViewById(R.id.calendarViewOrders)

        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupViewPagerAndTabs() {
        val adapter = OrdersPagerAdapter(this)
        viewPager.adapter = adapter

        val tabs = arrayOf(
            tabUpcoming to tvUpcoming,
            tabOngoing to tvOngoing,
            tabCompleted to tvCompleted,
            tabPending to tvPending,
            tabCancelled to tvCancelled,
            tabAll to tvAll
        )

        tabs.forEachIndexed { index, pair ->
            pair.first.setOnClickListener {
                viewPager.currentItem = index
            }
        }

        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateTabAppearances(position)
            }
        })
    }

    private fun updateTabAppearances(selectedIndex: Int) {
        val tabs = arrayOf(tabUpcoming, tabOngoing, tabCompleted, tabPending, tabCancelled, tabAll)
        val texts = arrayOf(tvUpcoming, tvOngoing, tvCompleted, tvPending, tvCancelled, tvAll)

        tabs.forEachIndexed { index, card ->
            val isSelected = index == selectedIndex
            val color = statusColors[index]
            val textView = texts[index]

            if (isSelected) {
                card.setCardBackgroundColor(color)
                card.strokeColor = color
                textView.setTextColor(Color.WHITE)
            } else {
                card.setCardBackgroundColor(Color.WHITE)
                card.strokeColor = color
                textView.setTextColor(color)
            }
        }
    }

    private fun setupHeaderActions(view: View) {
        view.findViewById<View>(R.id.btnSearchOrders).setOnClickListener {
            Toast.makeText(requireContext(), "Search Missions...", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btnFilterOrders).setOnClickListener {
            Toast.makeText(requireContext(), "Filter Missions...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupCalendar() {
        calendarView.selectionColor = ContextCompat.getColor(requireContext(), R.color.brand_green)
        calendarView.setOnDateChangedListener { _, date, _ ->
            Toast.makeText(requireContext(), "Filtering: ${date.day}/${date.month}/${date.year}", Toast.LENGTH_SHORT).show()
        }
    }
}