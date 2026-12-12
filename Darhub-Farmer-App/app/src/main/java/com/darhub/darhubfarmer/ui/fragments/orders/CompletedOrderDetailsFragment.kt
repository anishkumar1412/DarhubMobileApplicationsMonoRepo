package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.utils.BookingUi
import com.darhub.darhubfarmer.utils.copyBookingId
import kotlinx.coroutines.launch
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment
import com.darhub.darhubfarmer.ui.fragments.profile.ContactSupportFragment
import com.darhub.darhubfarmer.ui.home.booking.BookFragment

class CompletedOrderDetailsFragment : Fragment(R.layout.fragment_completed_order_details) {

    private var currentBookingId: String = ""
    private var hasRatedPilot: Boolean = false
    private var submittedRating: Int = 5 // NEW: Tracks the exact stars given

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Listen for the signal AND the rating value from RatePilotFragment
        requireActivity().supportFragmentManager.setFragmentResultListener("RATING_REQUEST_KEY", this) { _, bundle ->
            hasRatedPilot = bundle.getBoolean("HAS_RATED", false)
            submittedRating = bundle.getInt("SUBMITTED_RATING", 5) // Default to 5 if something fails
            view?.let { updateFeedbackCardUI(it) }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        currentBookingId = arguments?.getString("BOOKING_ID") ?: arguments?.getString("TRANSACTION_ID") ?: ""

        hasRatedPilot = BookingDetailStore.get(currentBookingId)?.farmerRating != null
        BookingDetailStore.get(currentBookingId)?.farmerRating?.let { submittedRating = it }

        setupClickListeners(view)
        populateDynamicData(view)
        BookingDetailStore.get(currentBookingId)?.let { bindDetail(view, it) }
        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(currentBookingId)?.let { bindDetail(view, it) }
        }
    }

    /** One chip per day the booking really has (a one-day booking shows a single chip). */
    private fun setupDailyWorkSection(view: View, detail: FarmerBookingDetailData) {
        val container = view.findViewById<android.widget.LinearLayout>(R.id.layoutDailyWorkCards)
        val btnViewAll = view.findViewById<View>(R.id.btnViewAllDailyWork)
        container.removeAllViews()

        val days = detail.dailyWorkLogs.orEmpty().map { it.dayNumber }
            .ifEmpty { (1..(detail.numOfDays ?: 1).coerceAtLeast(1)).toList() }
        days.forEach { day ->
            val itemView = layoutInflater.inflate(R.layout.item_day_chip, container, false)
            itemView.findViewById<TextView>(R.id.tvDayTitle).text = getString(R.string.format_day_n, day)
            itemView.setOnClickListener { openDailyWorkFlow(day) }
            container.addView(itemView)
        }
        btnViewAll.setOnClickListener { openDailyWorkFlow(days.first()) }
    }

    private fun openDailyWorkFlow(day: Int) {
        val fragment = com.darhub.darhubfarmer.ui.home.DailyWorkFlowFragment.newInstance(currentBookingId, day)
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnTopSupport).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ContactSupportFragment())
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnCopyId).setOnClickListener {
            copyBookingId(requireContext(), currentBookingId)
        }

        view.findViewById<View>(R.id.btnDownloadReport).setOnClickListener {
            val fragment = InvoiceFragment()
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", currentBookingId)
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnViewInvoice).setOnClickListener {
            val fragment = InvoiceFragment()
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", currentBookingId)
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnBookAgain).setOnClickListener {
            val fragment = BookFragment()
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnCallPilot)?.setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Pilot...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnChatPilot)?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.cardPilotFeedback).setOnClickListener {
            val fragment = RatePilotFragment()
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", currentBookingId)
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit()
        }
    }

    /** Instant first paint from the order card; [bindDetail] then fills in everything the API knows. */
    @SuppressLint("SetTextI18n")
    private fun populateDynamicData(view: View) {
        view.findViewById<TextView>(R.id.tvBookingId).text = BookingUi.shortId(currentBookingId)
        val order = MainRepository.getOrderById(currentBookingId)
        if (order != null) {
            view.findViewById<TextView>(R.id.tvOrderTitle).text = order.title
            view.findViewById<TextView>(R.id.tvOrderDate).text = order.date
            view.findViewById<TextView>(R.id.tvOrderTime).text = order.time
            view.findViewById<TextView>(R.id.tvOrderLocation).text = order.location
            view.findViewById<TextView>(R.id.tvPilotNameSummary).text = order.pilotName
            view.findViewById<TextView>(R.id.tvOrderDrone).text = "Drone: ${order.droneName}"
            view.findViewById<TextView>(R.id.tvTotalAmount).text = order.totalAmount
        }
        updateFeedbackCardUI(view)
    }

    @SuppressLint("SetTextI18n")
    private fun bindDetail(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        val usage = d.usage
        val total = d.farm?.totalAcres
        val first = d.dailyWorkLogs.orEmpty().firstOrNull()
        val last = d.dailyWorkLogs.orEmpty().lastOrNull()
        val days = d.numOfDays ?: 1

        tv(R.id.tvBookingId).text = BookingUi.shortId(d.bookingId)
        tv(R.id.tvOrderTitle).text = BookingUi.cropTitle(d)
        tv(R.id.tvOrderDate).text = BookingUi.dateRange(d.startDate, d.endDate, days) ?: dash(d.scheduledDate)
        tv(R.id.tvOrderTime).text = dash(d.scheduledTimeWindow)
        tv(R.id.tvOrderLocation).text = dash(d.location)
        tv(R.id.tvPilotNameSummary).text = dash(d.pilot?.name)
        tv(R.id.tvOrderDrone).text = "Drone: ${dash(d.pilot?.droneName)}"
        tv(R.id.tvTotalAmount).text = dash(d.totalAmountFormatted)

        tv(R.id.tvSummaryArea).text = BookingUi.acres(total)
        tv(R.id.tvSummaryCoverage).text = getString(R.string.format_percentage, (usage?.coveragePercentage ?: 0).toString())
        tv(R.id.tvSummaryStart).text = dash(BookingUi.timeOf(first?.startedAt))
        tv(R.id.tvSummaryEnd).text = dash(BookingUi.timeOf(last?.endedAt))

        tv(R.id.tvTrackTotalAcres).text = BookingUi.acres(usage?.totalAcresCovered)
        tv(R.id.tvTrackTotalFert).text = getString(R.string.format_kg, BookingUi.trimNumber(usage?.fertilizerUsedKg ?: 0.0))
        tv(R.id.tvTrackTotalPest).text = getString(R.string.format_kg_ltr, BookingUi.trimNumber(usage?.pesticideUsedLtr ?: 0.0))
        tv(R.id.tvTrackTotalWater).text = getString(R.string.format_liters, BookingUi.trimNumber(usage?.waterUsedLtr ?: 0.0))
        tv(R.id.tvTrackTotalPayment).text = BookingUi.rupees(d.payment?.totalPayable)

        val t = d.timeline
        tv(R.id.tvTimeConfirmed).text = dash(BookingUi.eventAt(t, "ORDER_RECEIVED"))
        tv(R.id.tvTimeAssigned).text = dash(BookingUi.eventAt(t, "PILOT_ASSIGNED"))
        tv(R.id.tvTimeOnWay).text = dash(BookingUi.eventAt(t, "PILOT_ON_WAY"))
        tv(R.id.tvTimeReached).text = dash(BookingUi.eventAt(t, "PILOT_REACHED"))
        tv(R.id.tvTimeStarted).text = dash(BookingUi.eventAt(t, "SPRAYING_STARTED"))
        tv(R.id.tvTimeCompleted).text = dash(BookingUi.eventAt(t, "SPRAYING_COMPLETED"))

        tv(R.id.tvPilotNameTimeline).text = dash(d.pilot?.name)
        tv(R.id.tvPilotRatingsTimeline).text =
            if (d.pilot?.rating != null) getString(R.string.format_ratings, BookingUi.trimNumber(d.pilot.rating), (d.pilot.reviewCount ?: 0).toString())
            else getString(R.string.label_no_ratings_yet)
        tv(R.id.tvPilotDroneTimeline).text = dash(d.pilot?.droneName)
        tv(R.id.tvPilotExperience).text =
            d.pilot?.experienceYears?.let { getString(R.string.format_years_experience, it.toString()) } ?: "-"

        tv(R.id.tvPaymentTotalSum).text = dash(d.totalAmountFormatted)
        tv(R.id.tvPaymentMethodSum).text = dash(d.payment?.statusLabel ?: d.payment?.method)

        hasRatedPilot = d.farmerRating != null
        d.farmerRating?.let { submittedRating = it }
        updateFeedbackCardUI(view)
        setupDailyWorkSection(view, d)
    }

    private fun updateFeedbackCardUI(view: View) {
        val tvFeedbackTitle = view.findViewById<TextView>(R.id.tvFeedbackTitle)
        val tvFeedbackDesc = view.findViewById<TextView>(R.id.tvFeedbackDesc)
        val layoutStars = view.findViewById<ViewGroup>(R.id.layoutStars) // Typed as ViewGroup to loop through children
        val ivFeedbackArrow = view.findViewById<View>(R.id.ivFeedbackArrow)
        val cardPilotFeedback = view.findViewById<View>(R.id.cardPilotFeedback)

        if (hasRatedPilot) {
            tvFeedbackTitle.text = "Great Job!"
            tvFeedbackDesc.text = "Your field has been sprayed successfully.\nThank you for choosing our service."
            layoutStars.visibility = View.VISIBLE
            ivFeedbackArrow.visibility = View.GONE
            cardPilotFeedback.isClickable = false

            // DYNAMIC: Loop through the 5 stars and color them based on what was submitted
            for (i in 0 until layoutStars.childCount) {
                val starImage = layoutStars.getChildAt(i) as ImageView
                if (i < submittedRating) {
                    starImage.setImageResource(android.R.drawable.btn_star_big_on)
                    starImage.setColorFilter(Color.parseColor("#FFB300")) // Golden Yellow
                } else {
                    starImage.setImageResource(android.R.drawable.btn_star_big_off)
                    starImage.setColorFilter(Color.parseColor("#E0E0E0")) // Gray outline
                }
            }

        } else {
            tvFeedbackTitle.text = "Rate your pilot"
            tvFeedbackDesc.text = "Tap here to share your experience"
            layoutStars.visibility = View.GONE
            ivFeedbackArrow.visibility = View.VISIBLE
            cardPilotFeedback.isClickable = true
        }
    }
}