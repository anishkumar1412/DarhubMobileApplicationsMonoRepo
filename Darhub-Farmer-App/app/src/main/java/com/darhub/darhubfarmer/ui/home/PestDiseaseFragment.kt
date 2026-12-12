package com.darhub.darhubfarmer.ui.home

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.darhub.darhubfarmer.R
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton

class PestDiseaseFragment : Fragment() {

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

    // Top & Middle Actions
    private lateinit var btnBack: ImageButton
    private lateinit var btnNotifications: ImageButton
    private lateinit var btnChangeCrop: MaterialButton
    private lateinit var tvViewHistory: TextView
    private lateinit var tvViewAllAlts: TextView

    // Product Buttons
    private lateinit var btnBuyNow: MaterialButton
    private lateinit var btnBookDrone: MaterialButton

    // Footer Actions
    private lateinit var btnCall: MaterialButton
    private lateinit var btnWhatsapp: MaterialButton
    private lateinit var btnVideoCall: MaterialButton

    // AI Diagnosis Upload Buttons
    private lateinit var btnTakePhoto: LinearLayout
    private lateinit var btnUploadImage: LinearLayout
    private lateinit var btnRecordVoice: LinearLayout

    // =========================================================================
    // Activity Result Launchers for Camera, Gallery, and Voice
    // =========================================================================

    /**
     * Camera Launcher: Opens the device camera and captures a photo.
     */
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            Toast.makeText(requireContext(), "Photo captured successfully for AI Diagnosis!", Toast.LENGTH_SHORT).show()
            // TODO: Pass 'bitmap' to your AI processing ViewModel or API service
        } else {
            Toast.makeText(requireContext(), "Photo capture cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Gallery Launcher: Opens system file picker to select an image.
     */
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            Toast.makeText(requireContext(), "Image selected for AI Diagnosis!", Toast.LENGTH_SHORT).show()
            // TODO: Upload or process selected image URI
        } else {
            Toast.makeText(requireContext(), "No image selected.", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Speech Recognizer Launcher: Captures spoken audio instructions and converts them to text.
     */
    private val voiceLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val spokenResults = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = spokenResults?.getOrNull(0)

            if (!spokenText.isNullOrEmpty()) {
                Toast.makeText(requireContext(), "Voice Instruction Captured: \"$spokenText\"", Toast.LENGTH_LONG).show()
                // TODO: Send 'spokenText' as additional input for the AI diagnosis
            }
        } else {
            Toast.makeText(requireContext(), "Voice recording cancelled.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_pest_disease, container, false)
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
        tvViewHistory = view.findViewById(R.id.tvViewHistory)

        btnBuyNow = view.findViewById(R.id.btnBuyNow)
        btnBookDrone = view.findViewById(R.id.btnBookDrone)
        tvViewAllAlts = view.findViewById(R.id.tvViewAllAlts)

        btnCall = view.findViewById(R.id.btnCall)
        btnWhatsapp = view.findViewById(R.id.btnWhatsapp)
        btnVideoCall = view.findViewById(R.id.btnVideoCall)

        btnTakePhoto = view.findViewById(R.id.btnTakePhoto)
        btnUploadImage = view.findViewById(R.id.btnUploadImage)
        btnRecordVoice = view.findViewById(R.id.btnRecordVoice)
    }

    private fun setupClickListeners() {
        btnBack.setOnClickListener { requireActivity().onBackPressedDispatcher.onBackPressed() }
        btnNotifications.setOnClickListener { Toast.makeText(requireContext(), "Notifications", Toast.LENGTH_SHORT).show() }
        btnChangeCrop.setOnClickListener { Toast.makeText(requireContext(), "Change Crop", Toast.LENGTH_SHORT).show() }
        tvViewHistory.setOnClickListener { Toast.makeText(requireContext(), "Viewing History", Toast.LENGTH_SHORT).show() }

        btnBuyNow.setOnClickListener { Toast.makeText(requireContext(), "Processing Order...", Toast.LENGTH_SHORT).show() }
        btnBookDrone.setOnClickListener { Toast.makeText(requireContext(), "Booking Drone...", Toast.LENGTH_SHORT).show() }
        tvViewAllAlts.setOnClickListener { Toast.makeText(requireContext(), "Loading All Alternatives...", Toast.LENGTH_SHORT).show() }

        btnCall.setOnClickListener { Toast.makeText(requireContext(), "Calling Expert...", Toast.LENGTH_SHORT).show() }
        btnWhatsapp.setOnClickListener { Toast.makeText(requireContext(), "Opening WhatsApp...", Toast.LENGTH_SHORT).show() }
        btnVideoCall.setOnClickListener { Toast.makeText(requireContext(), "Starting Video Call...", Toast.LENGTH_SHORT).show() }

        // Real Camera Action
        btnTakePhoto.setOnClickListener {
            cameraLauncher.launch(null)
        }

        // Real Gallery Picker Action
        btnUploadImage.setOnClickListener {
            galleryLauncher.launch("image/*")
        }

        // Real Voice Recorder Action (Speech Recognizer)
        btnRecordVoice.setOnClickListener {
            launchVoiceInput()
        }
    }

    /**
     * Launches the system speech recognition dialog for recording instructions.
     */
    private fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak instructions for AI Diagnosis...")
        }

        try {
            voiceLauncher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(
                requireContext(),
                "Speech recognition is not supported on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun setupTabs() {
        selectTab(tabPestDisease, ivTabPestDisease, tvTabPestDisease)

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