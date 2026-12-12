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
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CropAdvisoryOverviewFragment : Fragment() {

    // ViewModel
    private lateinit var appViewModel: AppViewModel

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

    // Interactive Elements
    private lateinit var btnBack: ImageButton
    private lateinit var btnNotifications: ImageButton
    private lateinit var btnChangeCrop: MaterialButton
    private lateinit var tvFullForecast: TextView
    private lateinit var tvViewAllAdvisories: TextView
    private lateinit var btnContactSupport: MaterialButton

    // Weather Views
    private lateinit var tvWeatherLocation: TextView
    private lateinit var ivCurrentWeatherIcon: ImageView
    private lateinit var tvCurrentTemp: TextView
    private lateinit var tvCurrentCondition: TextView
    private lateinit var tvHumidityValue: TextView
    private lateinit var tvWindValue: TextView
    private lateinit var tvRainChanceValue: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_crop_advisory_overview, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupClickListeners()
        setupTabs()
        setupWeatherObservers()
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
        tvFullForecast = view.findViewById(R.id.tvFullForecast)
        tvViewAllAdvisories = view.findViewById(R.id.tvViewAllAdvisories)
        btnContactSupport = view.findViewById(R.id.btnContactSupport)

        // Weather Views
        tvWeatherLocation = view.findViewById(R.id.tvWeatherLocation)
        ivCurrentWeatherIcon = view.findViewById(R.id.ivCurrentWeatherIcon)
        tvCurrentTemp = view.findViewById(R.id.tvCurrentTemp)
        tvCurrentCondition = view.findViewById(R.id.tvCurrentCondition)
        tvHumidityValue = view.findViewById(R.id.tvHumidityValue)
        tvWindValue = view.findViewById(R.id.tvWindValue)
        tvRainChanceValue = view.findViewById(R.id.tvRainChanceValue)
    }

    private fun setupWeatherObservers() {
        appViewModel.currentWeather.observe(viewLifecycleOwner) { weather ->
            weather?.let {
                tvWeatherLocation.text = it.name
                tvCurrentTemp.text = "${it.main.temp.toInt()}°C"
                tvCurrentCondition.text = it.weather.firstOrNull()?.main ?: "Clear"
                tvHumidityValue.text = "${it.main.humidity}%"
                tvWindValue.text = "${it.wind.speed} km/h"
                
                val iconRes = when (it.weather.firstOrNull()?.main?.lowercase()) {
                    "clear" -> R.drawable.ic_sun
                    "clouds" -> R.drawable.ic_sun_cloud
                    "rain", "drizzle" -> R.drawable.ic_rain_cloud
                    "thunderstorm" -> R.drawable.ic_rain_cloud
                    else -> R.drawable.ic_sun_cloud
                }
                ivCurrentWeatherIcon.setImageResource(iconRes)
            }
        }

        appViewModel.weatherForecast.observe(viewLifecycleOwner) { forecast ->
            forecast?.list?.let { items ->
                val dailyForecasts = items.filter { it.dt_txt.contains("12:00:00") }.take(5)
                
                dailyForecasts.forEachIndexed { index, item ->
                    updateForecastDay(index + 1, item)
                }
                
                tvRainChanceValue.text = "Low" 
            }
        }
    }

    private fun updateForecastDay(dayNumber: Int, item: com.darhub.darhubfarmer.data.network.ForecastItem) {
        val view = view ?: return
        val date = Date(item.dt * 1000)
        val dayName = SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        val dateDay = SimpleDateFormat("dd", Locale.getDefault()).format(date)

        val nameId = resources.getIdentifier("tvDay${dayNumber}Name", "id", requireContext().packageName)
        val dateId = resources.getIdentifier("tvDay${dayNumber}Date", "id", requireContext().packageName)
        val iconId = resources.getIdentifier("ivDay${dayNumber}Icon", "id", requireContext().packageName)
        val highId = resources.getIdentifier("tvDay${dayNumber}High", "id", requireContext().packageName)
        val lowId = resources.getIdentifier("tvDay${dayNumber}Low", "id", requireContext().packageName)
        val rainId = resources.getIdentifier("tvDay${dayNumber}Rain", "id", requireContext().packageName)

        if (nameId != 0) view.findViewById<TextView>(nameId)?.text = dayName
        if (dateId != 0) view.findViewById<TextView>(dateId)?.text = dateDay
        if (highId != 0) view.findViewById<TextView>(highId)?.text = "${item.main.temp_max.toInt()}°"
        if (lowId != 0) view.findViewById<TextView>(lowId)?.text = "${item.main.temp_min.toInt()}°"
        
        if (rainId != 0) {
            view.findViewById<TextView>(rainId)?.text = if (item.weather.firstOrNull()?.main?.lowercase()?.contains("rain") == true) "High" else "0%"
        }

        if (iconId != 0) {
            val iconRes = when (item.weather.firstOrNull()?.main?.lowercase()) {
                "clear" -> R.drawable.ic_sun
                "clouds" -> R.drawable.ic_cloud
                "rain", "drizzle" -> R.drawable.ic_rain_cloud
                else -> R.drawable.ic_sun_cloud
            }
            view.findViewById<ImageView>(iconId)?.setImageResource(iconRes)
        }
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        btnNotifications.setOnClickListener { Toast.makeText(requireContext(), "Notifications", Toast.LENGTH_SHORT).show() }
        btnChangeCrop.setOnClickListener { Toast.makeText(requireContext(), "Opening Crop Selector...", Toast.LENGTH_SHORT).show() }
        tvFullForecast.setOnClickListener { Toast.makeText(requireContext(), "Opening Weather Forecast...", Toast.LENGTH_SHORT).show() }
        tvViewAllAdvisories.setOnClickListener { Toast.makeText(requireContext(), "Loading All Advisories...", Toast.LENGTH_SHORT).show() }
        btnContactSupport.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun setupTabs() {
        // Mark Overview as Selected Initial state
        selectTab(tabOverview, ivTabOverview, tvTabOverview)

        tabOverview.setOnClickListener {
            // Check if we are already here (or if we want to go back to the original CropAdvisoryFragment)
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, CropAdvisoryFragment())
                    .commit()
            }
        }

        tabCropHealth.setOnClickListener {
            selectTab(tabCropHealth, ivTabCropHealth, tvTabCropHealth)
            parentFragmentManager.beginTransaction().replace(R.id.fragmentContainer,
                CropHealthFragment()
            ).commit()
        }

        tabRecommendations.setOnClickListener {
            selectTab(tabRecommendations, ivTabRecommendations, tvTabRecommendations)
            parentFragmentManager.beginTransaction().replace(R.id.fragmentContainer,
                CropRecommendationsFragment()
            ).commit()
        }

        tabPestDisease.setOnClickListener {
            selectTab(tabPestDisease, ivTabPestDisease, tvTabPestDisease)
            parentFragmentManager.beginTransaction().replace(R.id.fragmentContainer,
                PestDiseaseFragment()
            ).commit()
        }

        tabCalendar.setOnClickListener {
            selectTab(tabCalendar, ivTabCalendar, tvTabCalendar)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CalendarFragment())
                .commit()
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
