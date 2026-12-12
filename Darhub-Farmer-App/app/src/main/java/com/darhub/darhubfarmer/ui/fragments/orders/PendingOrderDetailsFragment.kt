package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import com.darhub.darhubfarmer.data.network.models.isCancellableByFarmer
import com.darhub.darhubfarmer.data.repository.BookingDetailStore
import com.darhub.darhubfarmer.utils.BookingUi
import com.darhub.darhubfarmer.utils.confirmAndCancelBooking
import com.darhub.darhubfarmer.utils.copyBookingId
import kotlinx.coroutines.launch

/**
 * Fragment displaying the details of an order waiting for Admin/Pilot confirmation.
 * Emphasizes the "Pending" state and provides timeline expectations.
 */
class PendingOrderDetailsFragment : Fragment(R.layout.fragment_pending_order_details) {

    private var bookingId: String = ""

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        bookingId = arguments?.getString("BOOKING_ID").orEmpty()

        setupClickListeners(view)
        populateDynamicData(view)
    }

    private fun setupClickListeners(view: View) {
        // --- Navigation ---
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnTopSupport).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Help Support...", Toast.LENGTH_SHORT).show()
        }

        // --- Interactions ---
        view.findViewById<View>(R.id.btnCopyId).setOnClickListener {
            copyBookingId(requireContext(), bookingId)
        }

        view.findViewById<View>(R.id.btnEditBooking).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Edit Booking Screen...", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<View>(R.id.btnCancelBooking).setOnClickListener {
            confirmAndCancelBooking(bookingId) { parentFragmentManager.popBackStack() }
        }
    }

    @SuppressLint("SetTextI18n")
    private fun populateDynamicData(view: View) {
        view.findViewById<TextView>(R.id.tvBookingId).text = BookingUi.shortId(bookingId)
        MainRepository.getOrderById(bookingId)?.let { bindBookingCard(view, it) }
        BookingDetailStore.get(bookingId)?.let { bindBookingDetail(view, it) }

        viewLifecycleOwner.lifecycleScope.launch {
            BookingDetailStore.refresh(bookingId)?.let { bindBookingDetail(view, it) }
        }
    }

    private fun bindBookingCard(view: View, order: Order) {
        view.findViewById<TextView>(R.id.tvBookingId).text = BookingUi.shortId(order.id)
        view.findViewById<TextView>(R.id.tvOrderTitle).text = order.title
        view.findViewById<TextView>(R.id.tvOrderDate).text = order.date
        view.findViewById<TextView>(R.id.tvOrderTime).text = order.time
        view.findViewById<TextView>(R.id.tvOrderLocation).text = order.location
        view.findViewById<TextView>(R.id.tvPilotStatus).text = getString(R.string.label_pilot_status, order.pilotName)
        view.findViewById<TextView>(R.id.tvDroneStatus).text = getString(R.string.label_drone_status, order.droneName)
        view.findViewById<TextView>(R.id.tvTotalAmount).text = order.totalAmount
        view.findViewById<TextView>(R.id.tvReqDate).text = order.date
        view.findViewById<TextView>(R.id.tvReqTime).text = order.time
        view.findViewById<TextView>(R.id.tvPaymentTotalSum).text = order.totalAmount
    }

    private fun bindBookingDetail(view: View, detail: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        val date = BookingUi.dateRange(detail.startDate, detail.endDate, detail.numOfDays ?: 1) ?: dash(detail.scheduledDate)
        val payment = dash(detail.payment?.statusLabel ?: detail.paymentStatus)
        tv(R.id.tvBookingId).text = BookingUi.shortId(detail.bookingId)
        tv(R.id.tvOrderTitle).text = BookingUi.cropTitle(detail)
        tv(R.id.tvOrderDate).text = date
        tv(R.id.tvOrderTime).text = dash(detail.scheduledTimeWindow)
        tv(R.id.tvOrderLocation).text = dash(detail.location)
        tv(R.id.tvPilotStatus).text = getString(R.string.label_pilot_status, detail.pilot?.name ?: dash(detail.pilotAssignmentStatus))
        tv(R.id.tvDroneStatus).text = getString(R.string.label_drone_status, detail.pilot?.droneName ?: dash(detail.droneAssignmentStatus))
        tv(R.id.tvTotalAmount).text = dash(detail.totalAmountFormatted)
        tv(R.id.tvPaymentMethod).text = payment
        tv(R.id.tvReqDate).text = date
        tv(R.id.tvReqTime).text = dash(detail.scheduledTimeWindow)
        tv(R.id.tvTimeCreated).text = dash(detail.createdAt)
        tv(R.id.tvPaymentTotalSum).text = dash(detail.totalAmountFormatted)
        tv(R.id.tvPaymentMethodSum).text = payment
        view.findViewById<View>(R.id.btnCancelBooking).visibility = if (detail.isCancellableByFarmer()) View.VISIBLE else View.GONE
    }
}
