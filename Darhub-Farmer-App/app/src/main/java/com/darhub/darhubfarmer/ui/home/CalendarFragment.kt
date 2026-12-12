package com.darhub.darhubfarmer.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.google.android.material.button.MaterialButton
import com.prolificinteractive.materialcalendarview.MaterialCalendarView

class CalendarFragment : Fragment() {

    // Tabs
    private lateinit var tabOverview: LinearLayout
    private lateinit var ivTabOverview: ImageView
    private lateinit var tvTabOverview: TextView
    private lateinit var tabCropHealth: LinearLayout
    private lateinit var ivTabCropHealth: ImageView
    private lateinit var tvTabCropHealth: TextView
    private lateinit var tabRecommendations: LinearLayout
    private lateinit var ivTabRecommendations: ImageView
    private lateinit var tvTabRecommendations: TextView
    private lateinit var tabPestDisease: LinearLayout
    private lateinit var ivTabPestDisease: ImageView
    private lateinit var tvTabPestDisease: TextView
    private lateinit var tabCalendar: LinearLayout
    private lateinit var ivTabCalendar: ImageView
    private lateinit var tvTabCalendar: TextView

    // Actions & Calendar
    private lateinit var btnBack: ImageButton
    private lateinit var btnNotifications: ImageButton
    private lateinit var btnChangeCrop: MaterialButton
    private lateinit var btnTodayCalendar: TextView
    private lateinit var calendarViewOrders: MaterialCalendarView

    // Schedule Cards
    private lateinit var cardScheduleNutrition: LinearLayout
    private lateinit var cardScheduleIrrigation: LinearLayout
    private lateinit var cardSchedulePest: LinearLayout

    // Sync Button
    private lateinit var btnSyncDevice: MaterialButton

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_calendar, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
        setupTabs()
    }

    private fun initViews(view: View) {
        tabOverview = view.findViewById(R.id.tabOverview)
        ivTabOverview = view.findViewById(R.id.ivTabOverview)
        tvTabOverview = view.findViewById(R.id.tvTabOverview)
        tabCropHealth = view.findViewById(R.id.tabCropHealth)
        ivTabCropHealth = view.findViewById(R.id.ivTabCropHealth)
        tvTabCropHealth = view.findViewById(R.id.tvTabCropHealth)
        tabRecommendations = view.findViewById(R.id.tabRecommendations)
        ivTabRecommendations = view.findViewById(R.id.ivTabRecommendations)
        tvTabRecommendations = view.findViewById(R.id.tvTabRecommendations)
        tabPestDisease = view.findViewById(R.id.tabPestDisease)
        ivTabPestDisease = view.findViewById(R.id.ivTabPestDisease)
        tvTabPestDisease = view.findViewById(R.id.tvTabPestDisease)
        tabCalendar = view.findViewById(R.id.tabCalendar)
        ivTabCalendar = view.findViewById(R.id.ivTabCalendar)
        tvTabCalendar = view.findViewById(R.id.tvTabCalendar)

        btnBack = view.findViewById(R.id.btnBack)
        btnNotifications = view.findViewById(R.id.btnNotifications)
        btnChangeCrop = view.findViewById(R.id.btnChangeCrop)

        calendarViewOrders = view.findViewById(R.id.calendarViewOrders)
        btnTodayCalendar = view.findViewById(R.id.btnTodayCalendar)

        cardScheduleNutrition = view.findViewById(R.id.cardScheduleNutrition)
        cardScheduleIrrigation = view.findViewById(R.id.cardScheduleIrrigation)
        cardSchedulePest = view.findViewById(R.id.cardSchedulePest)

        btnSyncDevice = view.findViewById(R.id.btnSyncDevice)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        btnNotifications.setOnClickListener { Toast.makeText(requireContext(), "Notifications", Toast.LENGTH_SHORT).show() }
        btnChangeCrop.setOnClickListener { Toast.makeText(requireContext(), "Opening Crop Selector...", Toast.LENGTH_SHORT).show() }

        btnTodayCalendar.setOnClickListener {
            calendarViewOrders.currentDate = com.prolificinteractive.materialcalendarview.CalendarDay.today()
            calendarViewOrders.clearSelection()
            calendarViewOrders.setDateSelected(com.prolificinteractive.materialcalendarview.CalendarDay.today(), true)
            Toast.makeText(requireContext(), "Navigated to Today", Toast.LENGTH_SHORT).show()
        }

        // Navigate to specific task details when a schedule item is clicked
        cardScheduleNutrition.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, UreaRecommendationDetailsFragment())
                .addToBackStack(null)
                .commit()
        }

        cardScheduleIrrigation.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, IrrigationRecommendationDetailsFragment())
                .addToBackStack(null)
                .commit()
        }

        cardSchedulePest.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PestRecommendationDetailsFragment())
                .addToBackStack(null)
                .commit()
        }

        btnSyncDevice.setOnClickListener {
            Toast.makeText(requireContext(), "Syncing tasks to device calendar...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupTabs() {
        selectTab(tabCalendar, ivTabCalendar, tvTabCalendar)

        tabOverview.setOnClickListener {
            parentFragmentManager.popBackStack(null, 0)
        }

        tabCropHealth.setOnClickListener {
            selectTab(tabCropHealth, ivTabCropHealth, tvTabCropHealth)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CropHealthFragment())
                .commit()
        }

        tabRecommendations.setOnClickListener {
            selectTab(tabRecommendations, ivTabRecommendations, tvTabRecommendations)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CropRecommendationsFragment())
                .commit()
        }

        tabPestDisease.setOnClickListener {
            selectTab(tabPestDisease, ivTabPestDisease, tvTabPestDisease)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PestDiseaseFragment())
                .commit()
        }

        tabCalendar.setOnClickListener {
            selectTab(tabCalendar, ivTabCalendar, tvTabCalendar)
        }
    }

    private fun selectTab(selectedLayout: LinearLayout, selectedIcon: ImageView, selectedText: TextView) {
        val colorGray = ContextCompat.getColor(requireContext(), R.color.text_secondary_gray)
        val colorWhite = ContextCompat.getColor(requireContext(), R.color.text_white)

        val allTabs = listOf(tabOverview, tabCropHealth, tabRecommendations, tabPestDisease, tabCalendar)
        val allIcons = listOf(ivTabOverview, ivTabCropHealth, ivTabRecommendations, ivTabPestDisease, ivTabCalendar)
        val allTexts = listOf(tvTabOverview, tvTabCropHealth, tvTabRecommendations, tvTabPestDisease, tvTabCalendar)

        for (i in allTabs.indices) {
            allTabs[i].background = null
            allIcons[i].setColorFilter(colorGray)
            allTexts[i].setTextColor(colorGray)
        }

        selectedLayout.setBackgroundResource(R.drawable.bg_tab_selected_adv)
        selectedIcon.setColorFilter(colorWhite)
        selectedText.setTextColor(colorWhite)
    }
}