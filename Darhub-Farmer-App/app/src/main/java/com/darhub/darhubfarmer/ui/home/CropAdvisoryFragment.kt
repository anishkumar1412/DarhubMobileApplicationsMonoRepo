package com.darhub.darhubfarmer.ui.home

import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.button.MaterialButton

class CropAdvisoryFragment : Fragment() {

    // UI Input Components
    private lateinit var etConcernDescription: EditText
    private lateinit var tvCharCount: TextView
    private lateinit var btnChooseImages: MaterialButton
    private lateinit var svImagePreview: HorizontalScrollView
    private lateinit var llImageContainer: LinearLayout
    private lateinit var btnSubmitAdvisory: MaterialButton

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

    // Launchers for Image Selection
    private val takePhotoLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap: Bitmap? ->
        bitmap?.let { addImageToPreview(it, null) }
    }

    private val pickGalleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { addImageToPreview(null, it) }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_crop_advisory, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        initViews(view)
        setupClickListeners()
        setupTextWatcher()
        setupTabs()
    }

    /**
     * Initializes all UI components from the layout.
     */
    private fun initViews(view: View) {
        // Inputs & Containers
        etConcernDescription = view.findViewById(R.id.etConcernDescription)
        tvCharCount = view.findViewById(R.id.tvCharCount)
        btnChooseImages = view.findViewById(R.id.btnChooseImages)
        svImagePreview = view.findViewById(R.id.svImagePreview)
        llImageContainer = view.findViewById(R.id.llImageContainer)
        btnSubmitAdvisory = view.findViewById(R.id.btnSubmitAdvisory)

        // Tabs Configuration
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

        // Navigation
        view.findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupClickListeners() {
        btnChooseImages.setOnClickListener {
            showBottomSheetImagePicker()
        }

        // Navigate to the Results Overview when Submit is clicked
        btnSubmitAdvisory.setOnClickListener {
            val description = etConcernDescription.text.toString().trim()
            val hasImages = llImageContainer.childCount > 0

            if (description.isEmpty()) {
                Toast.makeText(requireContext(), "Please describe your concern", Toast.LENGTH_SHORT).show()
                etConcernDescription.requestFocus()
                return@setOnClickListener
            }

            if (!hasImages) {
                Toast.makeText(requireContext(), "Please upload at least one image of your crop", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CropAdvisoryOverviewFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    /**
     * Displays a BottomSheetDialog for selecting the image source (Camera or Gallery).
     */
    private fun showBottomSheetImagePicker() {
        val bottomSheetDialog = BottomSheetDialog(requireContext())

        // Build the Bottom Sheet layout programmatically
        val container = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 48, 64, 48)
            setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.bg_card))
        }

        val tvTitle = TextView(requireContext()).apply {
            text = "Select Image Source"
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary_dark))
            setPadding(0, 0, 0, 48)
        }

        val tvCamera = TextView(requireContext()).apply {
            text = "Take Photo"
            textSize = 16f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary_dark))
            setPadding(0, 24, 0, 24)
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_camera, 0, 0, 0)
            compoundDrawablePadding = 32
            setOnClickListener {
                takePhotoLauncher.launch(null)
                bottomSheetDialog.dismiss()
            }
        }

        val tvGallery = TextView(requireContext()).apply {
            text = "Choose from Gallery"
            textSize = 16f
            setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary_dark))
            setPadding(0, 32, 0, 24)
            setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_gallery, 0, 0, 0)
            compoundDrawablePadding = 32
            setOnClickListener {
                pickGalleryLauncher.launch("image/*")
                bottomSheetDialog.dismiss()
            }
        }

        container.addView(tvTitle)
        container.addView(tvCamera)
        container.addView(tvGallery)

        bottomSheetDialog.setContentView(container)
        bottomSheetDialog.show()
    }

    /**
     * Renders the selected image within a FrameLayout wrapper that includes a delete button.
     */
    private fun addImageToPreview(bitmap: Bitmap?, uri: Uri?) {
        svImagePreview.visibility = View.VISIBLE

        // Convert dp to px for dynamic layout sizing
        val sizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 80f, resources.displayMetrics).toInt()
        val marginPx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 12f, resources.displayMetrics).toInt()
        val btnSizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24f, resources.displayMetrics).toInt()

        // Container for the image and the delete button
        val frameLayout = FrameLayout(requireContext()).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, marginPx, 0)
            }
        }

        val imageView = ImageView(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(sizePx, sizePx)
            scaleType = ImageView.ScaleType.CENTER_CROP
        }

        if (bitmap != null) {
            imageView.setImageBitmap(bitmap)
        } else if (uri != null) {
            imageView.setImageURI(uri)
        }

        // Delete Button Overlay
        val deleteButton = ImageButton(requireContext()).apply {
            layoutParams = FrameLayout.LayoutParams(btnSizePx, btnSizePx).apply {
                gravity = Gravity.TOP or Gravity.END
                setMargins(0, 4, 4, 0)
            }
            setImageResource(android.R.drawable.ic_menu_close_clear_cancel)
            setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.transparent))
            setColorFilter(ContextCompat.getColor(requireContext(), R.color.notification_red))

            setOnClickListener {
                llImageContainer.removeView(frameLayout)
                if (llImageContainer.childCount == 0) {
                    svImagePreview.visibility = View.GONE
                }
            }
        }

        frameLayout.addView(imageView)
        frameLayout.addView(deleteButton)
        llImageContainer.addView(frameLayout)
    }

    /**
     * Sets up click listeners for the custom tab bar.
     */
    private fun setupTabs() {
        tabOverview.setOnClickListener {
            selectTab(tabOverview, ivTabOverview, tvTabOverview)
        }

        tabCropHealth.setOnClickListener {
            // Update UI to show selection
            selectTab(tabCropHealth, ivTabCropHealth, tvTabCropHealth)

            // Navigate to the Crop Health Fragment
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CropHealthFragment())
                .addToBackStack(null)
                .commit()
        }

        tabRecommendations.setOnClickListener {
            selectTab(tabRecommendations, ivTabRecommendations, tvTabRecommendations)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CropRecommendationsFragment())
                .addToBackStack(null)
                .commit()
        }

        tabPestDisease.setOnClickListener {
            selectTab(tabPestDisease, ivTabOverview, tvTabPestDisease)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, PestDiseaseFragment())
                .addToBackStack(null)
                .commit()
        }

        tabCalendar.setOnClickListener {
            selectTab(tabCalendar, ivTabCalendar, tvTabCalendar)
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CalendarFragment())
                .addToBackStack(null)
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

    /**
     * Attaches a TextWatcher to dynamically update the character count for the description field.
     */
    private fun setupTextWatcher() {
        etConcernDescription.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val length = s?.length ?: 0
                tvCharCount.text = "$length/250"
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }
}