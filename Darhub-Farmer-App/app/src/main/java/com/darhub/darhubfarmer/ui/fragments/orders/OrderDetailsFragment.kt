package com.darhub.darhubfarmer.ui.fragments.orders

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.network.models.isCancellableByFarmer
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.utils.BookingUi
import com.darhub.darhubfarmer.utils.confirmAndCancelBooking
import com.darhub.darhubfarmer.utils.copyBookingId
import kotlinx.coroutines.launch
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.repository.OrderStatus
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment
import com.darhub.darhubfarmer.ui.fragments.orders.InvoiceFragment
import com.darhub.darhubfarmer.ui.fragments.profile.ContactSupportFragment

/**
 * Fragment responsible for displaying the comprehensive details of a specific order.
 * Currently configured to display the "Upcoming" booking state UI.
 */
class OrderDetailsFragment : Fragment(R.layout.fragment_booking_details_upcoming) {

    private var bookingId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bookingId = arguments?.getString("BOOKING_ID")
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTopBar(view)
        setupBookingIdCopy(view)
        setupActionButtons(view)
        populateTimeline(view, null)
        populateBookingData(view)
        BookingDetailStore.get(bookingId)?.let { bindDetail(view, it) }
        bookingId?.let { id ->
            viewLifecycleOwner.lifecycleScope.launch {
                BookingDetailStore.refresh(id)?.let { bindDetail(view, it) }
            }
        }
    }

    /**
     * Initializes top navigation and support interactions.
     */
    private fun setupTopBar(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<LinearLayout>(R.id.btnTopSupport).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ContactSupportFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    /**
     * Configures the copy-to-clipboard functionality for the Booking ID.
     */
    private fun setupBookingIdCopy(view: View) {
        val tvBookingIdVal = view.findViewById<TextView>(R.id.tvBookingIdVal)
        val btnCopyId = view.findViewById<ImageView>(R.id.btnCopyId)

        tvBookingIdVal.text = BookingUi.shortId(bookingId)

        btnCopyId.setOnClickListener { copyBookingId(requireContext(), bookingId) }
    }

    /**
     * Binds click listeners to all primary and secondary action buttons.
     */
    private fun setupActionButtons(view: View) {
        // Pilot Interaction Actions
        view.findViewById<LinearLayout>(R.id.btnCallPilot).setOnClickListener {
            Toast.makeText(requireContext(), "Calling Pilot...", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<LinearLayout>(R.id.btnChatPilot).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }

        // Payment & Invoice Actions
        view.findViewById<LinearLayout>(R.id.btnViewPriceBreakdown).setOnClickListener {
            Toast.makeText(requireContext(), "Showing Price Breakdown...", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<LinearLayout>(R.id.btnDownloadInvoice).setOnClickListener {
            navigateToInvoice()
        }
        view.findViewById<LinearLayout>(R.id.btnBottomDownload).setOnClickListener {
            navigateToInvoice()
        }

        // Booking Management Actions
        view.findViewById<LinearLayout>(R.id.btnBottomReschedule).setOnClickListener {
            // Navigate to the Reschedule screen
            val fragment = RescheduleBookingFragment()
            requireActivity().supportFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, fragment) // Ensure R.id.fragment_container matches your Activity's host container
                .addToBackStack(null)
                .commit()
        }

        view.findViewById<LinearLayout>(R.id.btnBottomCancel).setOnClickListener {
            bookingId?.let { id -> confirmAndCancelBooking(id) { parentFragmentManager.popBackStack() } }
        }
    }

    private fun navigateToInvoice() {
        val fragment = InvoiceFragment()
        val bundle = Bundle()
        bundle.putString("BOOKING_ID", bookingId)
        fragment.arguments = bundle

        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    /** Fills the five timeline steps; a step the booking has not reached yet says "Yet to start". */
    private fun populateTimeline(view: View, d: FarmerBookingDetailData?) {
        val t = d?.timeline
        fun step(id: Int, title: Int, vararg events: String) {
            val v = view.findViewById<View>(id)
            v.findViewById<TextView>(R.id.tvStepTitle).text = getString(title)
            v.findViewById<TextView>(R.id.tvStepSubtitle).text =
                BookingUi.eventAt(t, *events) ?: getString(R.string.status_yet_to_start)
        }
        step(R.id.timelineStep1, R.string.timeline_booking_confirmed, "ORDER_RECEIVED")
        step(R.id.timelineStep2, R.string.timeline_pilot_assigned, "PILOT_ASSIGNED")
        step(R.id.timelineStep3, R.string.timeline_pilot_on_way, "PILOT_ON_WAY")
        step(R.id.timelineStep4, R.string.timeline_spraying_started, "SPRAYING_STARTED")
        step(R.id.timelineStep5, R.string.timeline_service_completed, "SPRAYING_COMPLETED")
    }

    /** First paint from the order card; [bindDetail] replaces it with the full API detail. */
    private fun populateBookingData(view: View) {
        val order = bookingId?.let { MainRepository.getOrderById(it) } ?: return
        view.findViewById<TextView>(R.id.tvSummaryTitle).text = order.title
        view.findViewById<TextView>(R.id.tvSummaryDate).text = order.date
        view.findViewById<TextView>(R.id.tvSummaryTime).text = order.time
        view.findViewById<TextView>(R.id.tvSummaryLocation).text = order.location
        view.findViewById<TextView>(R.id.tvPilotName).text = order.pilotName
        view.findViewById<TextView>(R.id.tvPilotDrone).text = order.droneName
        view.findViewById<TextView>(R.id.tvPaymentAmount).text = order.totalAmount
    }

    private fun bindDetail(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        tv(R.id.tvBookingIdVal).text = BookingUi.shortId(d.bookingId)
        tv(R.id.tvSummaryTitle).text = BookingUi.cropTitle(d)
        tv(R.id.tvSummaryDate).text = BookingUi.dateRange(d.startDate, d.endDate, d.numOfDays ?: 1) ?: dash(d.scheduledDate)
        tv(R.id.tvSummaryTime).text = dash(d.scheduledTimeWindow)
        tv(R.id.tvSummaryLocation).text = dash(d.location)

        tv(R.id.tvPilotName).text = dash(d.pilot?.name ?: getString(R.string.status_yet_to_start).takeIf { d.pilot == null })
        tv(R.id.tvPilotDrone).text = dash(d.pilot?.droneName)
        tv(R.id.tvPilotRatings).text =
            if (d.pilot?.rating != null) getString(R.string.format_ratings, BookingUi.trimNumber(d.pilot.rating), (d.pilot.reviewCount ?: 0).toString())
            else getString(R.string.label_no_ratings_yet)
        tv(R.id.tvPilotExperience).text =
            d.pilot?.experienceYears?.let { getString(R.string.format_experience, it.toString()) } ?: "-"
        // The backend does not track the pilot's live position before the job starts
        tv(R.id.tvEta).text = "-"
        tv(R.id.tvPilotDistance).text = "-"

        tv(R.id.tvPaymentAmount).text = dash(d.totalAmountFormatted)
        view.findViewById<View>(R.id.btnBottomCancel).visibility = if (d.isCancellableByFarmer()) View.VISIBLE else View.GONE
        populateTimeline(view, d)
    }
}
