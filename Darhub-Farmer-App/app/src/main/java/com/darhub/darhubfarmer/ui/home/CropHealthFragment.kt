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

class CropHealthFragment : Fragment() {

    // Tab Components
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
    private lateinit var btnChangeCrop: MaterialButton
    private lateinit var tvViewHealthDetails: TextView
    private lateinit var btnViewReport: MaterialButton
    private lateinit var tvViewAllIssues: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_crop_health, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
        setupTabs()
    }

    /**
     * Initializes all UI components from the layout.
     */
    private fun initViews(view: View) {
        // Tabs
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

        // Buttons & Links
        btnChangeCrop = view.findViewById(R.id.btnChangeCrop)
        tvViewHealthDetails = view.findViewById(R.id.tvViewHealthDetails)
        btnViewReport = view.findViewById(R.id.btnViewReport)
        tvViewAllIssues = view.findViewById(R.id.tvViewAllIssues)

        // Navigation
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    /**
     * Sets up click listeners for standalone interactive elements.
     */
    private fun setupClickListeners() {
        btnChangeCrop.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Crop Selector...", Toast.LENGTH_SHORT).show()
        }

        tvViewHealthDetails.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Detailed Health Factors...", Toast.LENGTH_SHORT).show()
        }

        btnViewReport.setOnClickListener {
            Toast.makeText(requireContext(), "Opening Last Visit Report...", Toast.LENGTH_SHORT).show()
        }

        tvViewAllIssues.setOnClickListener {
            Toast.makeText(requireContext(), "Opening All Detected Issues...", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Configures the click listeners for the custom tab bar and sets the initial state.
     */
    private fun setupTabs() {
        // Set initial state for this fragment
        selectTab(tabCropHealth, ivTabCropHealth, tvTabCropHealth)

        tabOverview.setOnClickListener {
            // Goes back to the main CropAdvisoryFragment (Overview)
            parentFragmentManager.popBackStack(null, 0)
        }

        tabCropHealth.setOnClickListener {
            selectTab(tabCropHealth, ivTabCropHealth, tvTabCropHealth)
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
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CalendarFragment())
                .commit()
        }
    }

    /**
     * Handles tab switching visually by resetting all styles and highlighting the selected index.
     */
    private fun selectTab(selectedLayout: LinearLayout, selectedIcon: ImageView, selectedText: TextView) {
        val colorGray = ContextCompat.getColor(requireContext(), R.color.text_secondary_gray)
        val colorWhite = ContextCompat.getColor(requireContext(), R.color.text_white)

        val allTabs = listOf(tabOverview, tabCropHealth, tabRecommendations, tabPestDisease, tabCalendar)
        val allIcons = listOf(ivTabOverview, ivTabCropHealth, ivTabRecommendations, ivTabPestDisease, ivTabCalendar)
        val allTexts = listOf(tvTabOverview, tvTabCropHealth, tvTabRecommendations, tvTabPestDisease, tvTabCalendar)

        // Reset all tabs to default state
        for (i in allTabs.indices) {
            allTabs[i].background = null
            allIcons[i].setColorFilter(colorGray)
            allTexts[i].setTextColor(colorGray)
        }

        // Apply active styling to the clicked tab
        selectedLayout.setBackgroundResource(R.drawable.bg_tab_selected_adv)
        selectedIcon.setColorFilter(colorWhite)
        selectedText.setTextColor(colorWhite)
    }
}