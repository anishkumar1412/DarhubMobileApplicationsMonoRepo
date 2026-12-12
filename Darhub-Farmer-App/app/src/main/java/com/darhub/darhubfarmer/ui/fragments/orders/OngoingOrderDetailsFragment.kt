package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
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
import com.darhub.darhubfarmer.data.repository.Order

/**
 * Fragment displaying the comprehensive details of an active/ongoing order.
 * Serves as the "source of truth" for real-time order status, payment, and telemetry.
 */
class OngoingOrderDetailsFragment : Fragment(R.layout.fragment_ongoing_order_details) {

    private var bookingId: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bookingId = arguments?.getString("BOOKING_ID").orEmpty()

        setupClickListeners(view)
        populateDynamicData(view)
        BookingDetailStore.get(bookingId)?.let { bindDetail(view, it) }
        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(bookingId)?.let { bindDetail(view, it) }
        }
    }

    /**
     * Initializes all interactive elements on the screen, including top navigation,
     * utility actions (copying IDs), and fixed bottom action routing.
     */
    private fun setupClickListeners(view: View) {
        // --- Top Nav Actions ---
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnTopSupport).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Help Support...", Toast.LENGTH_SHORT).show()
        }

        // --- In-Screen Interactions ---
        view.findViewById<View>(R.id.btnCopyId).setOnClickListener {
            copyBookingId(requireContext(), bookingId)
        }

        view.findViewById<View>(R.id.btnViewUpdates).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Full Audit Log...", Toast.LENGTH_SHORT).show()
        }

        // --- Fixed Bottom Actions ---

        // Routes the user to the interactive Live Tracking Map
        view.findViewById<View>(R.id.btnBottomLiveTracking).setOnClickListener {
            val fragment = LiveTrackingFragment()

            // Pass the current Booking ID to the Live Tracking Fragment
            val bundle = Bundle()
            bundle.putString("BOOKING_ID", bookingId)
            fragment.arguments = bundle

            // Perform the fragment transaction to slide the map into view
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment) // Ensure this ID matches your Activity's host FrameLayout ID
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<View>(R.id.btnBottomCallPilot).setOnClickListener {
            Toast.makeText(requireContext(), "Dialing Pilot...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnBottomEmergency).setOnClickListener {
            Toast.makeText(requireContext(), "Connecting to Emergency Support!", Toast.LENGTH_LONG).show()
        }
    }

    /** First paint from the order card; [bindDetail] then shows what the API reports. */
    @SuppressLint("SetTextI18n")
    private fun populateDynamicData(view: View) {
        view.findViewById<TextView>(R.id.tvBookingId).text = BookingUi.shortId(bookingId)
        val order = MainRepository.getOrderById(bookingId) ?: return
        view.findViewById<TextView>(R.id.tvOrderTitle).text = order.title
        view.findViewById<TextView>(R.id.tvOrderDate).text = order.date
        view.findViewById<TextView>(R.id.tvOrderTime).text = order.time
        view.findViewById<TextView>(R.id.tvOrderLocation).text = order.location
        view.findViewById<TextView>(R.id.tvOrderDrone).text = "Drone: ${order.droneName}"
        view.findViewById<TextView>(R.id.tvPilotName).text = order.pilotName
        view.findViewById<TextView>(R.id.tvPilotDrone).text = order.droneName
        view.findViewById<TextView>(R.id.tvPaymentTotal).text = order.totalAmount
        view.findViewById<TextView>(R.id.tvProgressPercent).text = getString(R.string.format_percentage, order.progressPercent.toString())
        view.findViewById<ProgressBar>(R.id.progressBarOngoing).progress = order.progressPercent
    }

    @SuppressLint("SetTextI18n")
    private fun bindDetail(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        val snap = d.liveSnapshot
        val usage = d.usage
        val total = d.farm?.totalAcres
        val progress = (snap?.progressPercentage ?: d.progress?.percentage ?: usage?.coveragePercentage ?: 0).coerceIn(0, 100)
        val done = snap?.areaCompletedAcres ?: usage?.totalAcresCovered ?: 0.0
        val left = snap?.remainingAreaAcres ?: total?.let { (it - done).coerceAtLeast(0.0) }

        tv(R.id.tvBookingId).text = BookingUi.shortId(d.bookingId)
        tv(R.id.tvOrderTitle).text = BookingUi.cropTitle(d)
        tv(R.id.tvOrderDate).text = BookingUi.dateRange(d.startDate, d.endDate, d.numOfDays ?: 1) ?: dash(d.scheduledDate)
        tv(R.id.tvOrderTime).text = dash(d.scheduledTimeWindow)
        tv(R.id.tvOrderLocation).text = dash(d.location)
        tv(R.id.tvOrderDrone).text = "Drone: ${dash(d.pilot?.droneName)}"

        tv(R.id.tvEstCompletion).text = snap?.estCompletionMins?.let { getString(R.string.format_mins, it.toString()) } ?: "-"
        tv(R.id.tvProgressPercent).text = getString(R.string.format_percentage, progress.toString())
        view.findViewById<ProgressBar>(R.id.progressBarOngoing).progress = progress

        tv(R.id.tvTotalArea).text = BookingUi.acres(total)
        tv(R.id.tvAreaCompleted).text = BookingUi.acres(done)
        tv(R.id.tvRemainingArea).text = BookingUi.acres(left)
        tv(R.id.tvSprayCoverage).text = getString(R.string.format_percentage, progress.toString())

        // Drone telemetry is only available while the pilot app is streaming it
        tv(R.id.tvMapLastUpdated).text = getString(R.string.label_last_updated, dash(snap?.lastUpdatedTime))
        tv(R.id.tvDroneDistance).text = snap?.droneDistanceM?.let { getString(R.string.format_distance_start, it.toString()) } ?: "-"
        tv(R.id.tvDroneSpeed).text = snap?.droneSpeedKmh?.let { getString(R.string.format_speed, it.toString()) } ?: "-"
        tv(R.id.tvDroneAltitude).text = snap?.droneAltitudeM?.let { getString(R.string.value_altitude, it.toString()) } ?: "-"

        tv(R.id.tvPilotName).text = dash(d.pilot?.name)
        tv(R.id.tvPilotRatings).text =
            if (d.pilot?.rating != null) getString(R.string.format_ratings, BookingUi.trimNumber(d.pilot.rating), (d.pilot.reviewCount ?: 0).toString())
            else getString(R.string.label_no_ratings_yet)
        tv(R.id.tvPilotDrone).text = dash(d.pilot?.droneName)
        tv(R.id.tvPilotExperience).text =
            d.pilot?.experienceYears?.let { getString(R.string.format_experience, it.toString()) } ?: "-"

        val t = d.timeline
        tv(R.id.tvTimeConfirmed).text = dash(BookingUi.eventAt(t, "ORDER_RECEIVED"))
        tv(R.id.tvTimeAssigned).text = dash(BookingUi.eventAt(t, "PILOT_ASSIGNED"))
        tv(R.id.tvTimeReachedTimeline).text = dash(BookingUi.eventAt(t, "PILOT_REACHED"))
        tv(R.id.tvTimeSprayingTimeline).text = dash(BookingUi.eventAt(t, "SPRAYING_STARTED"))

        tv(R.id.tvPaymentTotal).text = dash(d.totalAmountFormatted)
    }
}
