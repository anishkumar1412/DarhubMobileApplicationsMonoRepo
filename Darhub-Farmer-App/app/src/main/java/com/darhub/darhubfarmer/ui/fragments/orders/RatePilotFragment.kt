package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class RatePilotFragment : Fragment(R.layout.fragment_rate_pilot) {

    private var currentBookingId: String = "BK2505222001"
    private var currentRating: Int = 0

    // Banner & Summary UI
    private lateinit var tvCompletedDate: TextView
    private lateinit var ivServiceThumb: ImageView
    private lateinit var tvServiceName: TextView
    private lateinit var tvServiceDate: TextView
    private lateinit var tvServiceTime: TextView
    private lateinit var tvServiceLocation: TextView
    private lateinit var tvServicePilot: TextView
    private lateinit var tvServiceAmount: TextView

    // Rating UI
    private lateinit var ivPilotAvatar: ImageView
    private lateinit var tvRatePilotName: TextView
    private lateinit var stars: Array<ImageView>
    private lateinit var tvRatingTextState: TextView

    // Feedback UI
    private lateinit var etFeedback: EditText
    private lateinit var tvCharCount: TextView

    // Selection Cards
    private lateinit var cardPunctuality: MaterialCardView
    private lateinit var cardProfessionalism: MaterialCardView
    private lateinit var cardSprayingQuality: MaterialCardView
    private lateinit var cardCommunication: MaterialCardView
    private lateinit var cardOverall: MaterialCardView

    // Buttons
    private lateinit var btnSubmitRating: MaterialButton
    private lateinit var btnSkipRating: TextView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentBookingId = arguments?.getString("BOOKING_ID") ?: arguments?.getString("TRANSACTION_ID") ?: "BK2505222001"

        initViews(view)
        setupClickListeners(view)
        loadCentralData()
    }

    private fun initViews(view: View) {
        // Updated IDs to match fragment_rate_pilot.xml
        tvCompletedDate = view.findViewById(R.id.tvCompletedDate)
        ivServiceThumb = view.findViewById(R.id.ivServiceThumb)
        tvServiceName = view.findViewById(R.id.tvServiceName)
        tvServiceDate = view.findViewById(R.id.tvServiceDate)
        tvServiceTime = view.findViewById(R.id.tvServiceTime)
        tvServiceLocation = view.findViewById(R.id.tvServiceLocation)
        tvServicePilot = view.findViewById(R.id.tvServicePilot)
        tvServiceAmount = view.findViewById(R.id.tvServiceAmount)

        ivPilotAvatar = view.findViewById(R.id.ivPilotAvatar)
        tvRatePilotName = view.findViewById(R.id.tvRatePilotName)
        tvRatingTextState = view.findViewById(R.id.tvRatingTextState)

        stars = arrayOf(
            view.findViewById(R.id.star1),
            view.findViewById(R.id.star2),
            view.findViewById(R.id.star3),
            view.findViewById(R.id.star4),
            view.findViewById(R.id.star5)
        )

        etFeedback = view.findViewById(R.id.etFeedback)
        tvCharCount = view.findViewById(R.id.tvCharCount)

        cardPunctuality = view.findViewById(R.id.cardPunctuality)
        cardProfessionalism = view.findViewById(R.id.cardProfessionalism)
        cardSprayingQuality = view.findViewById(R.id.cardSprayingQuality)
        cardCommunication = view.findViewById(R.id.cardCommunication)
        cardOverall = view.findViewById(R.id.cardOverall)

        btnSubmitRating = view.findViewById(R.id.btnSubmitRating)
        btnSkipRating = view.findViewById(R.id.btnSkipRating)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        // Setup Star Interactivity
        for (i in stars.indices) {
            stars[i].setOnClickListener {
                setRating(i + 1)
            }
        }

        // Setup Text Counter
        etFeedback.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val length = s?.length ?: 0
                tvCharCount.text = getString(R.string.format_char_counter, length, 200)
            }
        })

        // Setup Grid Selection Toggles
        setupToggleCard(cardPunctuality, view.findViewById(R.id.ivPunctuality), view.findViewById(R.id.tvPunctuality))
        setupToggleCard(cardProfessionalism, view.findViewById(R.id.ivProfessionalism), view.findViewById(R.id.tvProfessionalism))
        setupToggleCard(cardSprayingQuality, view.findViewById(R.id.ivSprayingQuality), view.findViewById(R.id.tvSprayingQuality))
        setupToggleCard(cardCommunication, view.findViewById(R.id.ivCommunication), view.findViewById(R.id.tvCommunication))
        setupToggleCard(cardOverall, view.findViewById(R.id.ivOverall), view.findViewById(R.id.tvOverall))

        // Actions
        btnSubmitRating.setOnClickListener {
            if (currentRating == 0) {
                Toast.makeText(requireContext(), "Please select a star rating first.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            Toast.makeText(requireContext(), "Rating Submitted Successfully!", Toast.LENGTH_SHORT).show()

            // Send BOTH the success signal AND the actual rating value
            val bundle = Bundle()
            bundle.putBoolean("HAS_RATED", true)
            bundle.putInt("SUBMITTED_RATING", currentRating)
            requireActivity().supportFragmentManager.setFragmentResult("RATING_REQUEST_KEY", bundle)

            parentFragmentManager.popBackStack()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun loadCentralData() {
        val order = MainRepository.getOrderById(currentBookingId) ?: return

        val dateParts = order.date.split(",")
        val cleanDate = dateParts.firstOrNull()?.trim() ?: "12 May 2026"
        val timeSpan = order.time

        // Using safe strings to prevent IDE warnings
        tvCompletedDate.text = getString(R.string.banner_desc_service_completed, "${cleanDate}, ${timeSpan.split("-").last().trim()}")

        tvServiceName.text = order.title
        tvServiceDate.text = cleanDate
        tvServiceTime.text = timeSpan
        tvServiceLocation.text = order.location
        tvServicePilot.text = order.pilotName // The XML already has "Pilot: " hardcoded as a prefix
        tvServiceAmount.text = order.totalAmount

        tvRatePilotName.text = order.pilotName

        ivServiceThumb.setImageResource(R.drawable.img_drone_field_banner)
        ivPilotAvatar.setImageResource(R.drawable.person_1)

        tvCharCount.text = getString(R.string.format_char_counter, 0, 200)
    }

    private fun setRating(rating: Int) {
        currentRating = rating
        tvRatingTextState.visibility = View.VISIBLE

        for (i in stars.indices) {
            if (i < rating) {
                stars[i].setImageResource(R.drawable.ic_star_filled)
                stars[i].setColorFilter(Color.parseColor("#FFB300"))
            } else {
                stars[i].setImageResource(R.drawable.ic_star_outline)
                stars[i].setColorFilter(Color.parseColor("#E0E0E0"))
            }
        }

        when (rating) {
            1 -> { tvRatingTextState.text = getString(R.string.rating_1); tvRatingTextState.setTextColor(Color.parseColor("#D32F2F")) }
            2 -> { tvRatingTextState.text = getString(R.string.rating_2); tvRatingTextState.setTextColor(Color.parseColor("#F57C00")) }
            3 -> { tvRatingTextState.text = getString(R.string.rating_3); tvRatingTextState.setTextColor(Color.parseColor("#FBC02D")) }
            4 -> { tvRatingTextState.text = getString(R.string.rating_4); tvRatingTextState.setTextColor(Color.parseColor("#4CAF50")) }
            5 -> { tvRatingTextState.text = getString(R.string.rating_5); tvRatingTextState.setTextColor(Color.parseColor("#388E3C")) }
        }
    }

    private fun setupToggleCard(card: MaterialCardView, icon: ImageView, text: TextView) {
        var isSelected = false
        val defaultBg = Color.parseColor("#FFFFFF")
        val selectedBg = Color.parseColor("#F1F8F3")
        val defaultStroke = Color.parseColor("#E0E0E0")
        val selectedStroke = ContextCompat.getColor(requireContext(), R.color.brand_green)
        val defaultText = ContextCompat.getColor(requireContext(), R.color.text_secondary)
        val selectedText = ContextCompat.getColor(requireContext(), R.color.brand_green_dark)

        card.setOnClickListener {
            isSelected = !isSelected
            if (isSelected) {
                card.setCardBackgroundColor(selectedBg)
                card.strokeColor = selectedStroke
                text.setTextColor(selectedText)
                icon.visibility = View.VISIBLE
            } else {
                card.setCardBackgroundColor(defaultBg)
                card.strokeColor = defaultStroke
                text.setTextColor(defaultText)
                icon.visibility = View.GONE
            }
        }
    }
}