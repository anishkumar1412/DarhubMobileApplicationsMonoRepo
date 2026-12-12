package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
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

/**
 * Fragment displaying the details of a Cancelled order, including cancellation reasons,
 * refund status, and a comparative timeline.
 */
class CancelledOrderDetailsFragment : Fragment(R.layout.fragment_cancelled_order_details) {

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

    private fun setupClickListeners(view: View) {
        // --- Navigation ---
        val popBackAction = View.OnClickListener { parentFragmentManager.popBackStack() }
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener(popBackAction)
        view.findViewById<View>(R.id.btnBottomBackBookings).setOnClickListener(popBackAction)

        view.findViewById<View>(R.id.btnTopSupport).setOnClickListener {
            Toast.makeText(requireContext(), "Opening Help Support...", Toast.LENGTH_SHORT).show()
        }

        // --- Core Interactions ---
        view.findViewById<View>(R.id.btnCopyId).setOnClickListener {
            copyBookingId(requireContext(), bookingId)
        }

        view.findViewById<View>(R.id.btnContactSupport).setOnClickListener {
            Toast.makeText(requireContext(), "Routing to Contact Support...", Toast.LENGTH_SHORT).show()
        }
    }

    /** First paint from the order card; [bindDetail] then shows the real reason, times and refund. */
    @SuppressLint("SetTextI18n")
    private fun populateDynamicData(view: View) {
        view.findViewById<TextView>(R.id.tvBookingId).text = BookingUi.shortId(bookingId)
        val order = MainRepository.getOrderById(bookingId) ?: return
        view.findViewById<TextView>(R.id.tvOrderTitle).text = order.title
        view.findViewById<TextView>(R.id.tvOrderDate).text = order.date
        view.findViewById<TextView>(R.id.tvOrderTime).text = order.time
        view.findViewById<TextView>(R.id.tvOrderLocation).text = order.location
        view.findViewById<TextView>(R.id.tvOrderPilot).text = getString(R.string.label_pilot_prefix) + order.pilotName
        view.findViewById<TextView>(R.id.tvOrderDrone).text = "Drone: ${order.droneName}"
        view.findViewById<TextView>(R.id.tvTotalAmount).text = order.totalAmount
        view.findViewById<TextView>(R.id.tvCancelReason).text =
            order.cancellationReason ?: getString(R.string.label_reason_not_given)
    }

    @SuppressLint("SetTextI18n")
    private fun bindDetail(view: View, d: FarmerBookingDetailData) {
        fun tv(id: Int) = view.findViewById<TextView>(id)
        val dash = BookingUi::orDash
        val date = BookingUi.dateRange(d.startDate, d.endDate, d.numOfDays ?: 1) ?: dash(d.scheduledDate)
        val cancelledAt = dash(BookingUi.eventAt(d.timeline, "ORDER_CANCELLED"))
        val pay = d.payment
        // Money is only refunded when it was actually paid
        val refund = pay?.refundAmount ?: if (d.isPaid) pay?.totalPayable else 0.0
        val refundText = BookingUi.rupees(refund)
        val refundStatus = pay?.refundStatus ?: if ((refund ?: 0.0) > 0) "Refund Processing" else "No payment taken"

        tv(R.id.tvBookingId).text = BookingUi.shortId(d.bookingId)
        tv(R.id.tvOrderTitle).text = BookingUi.cropTitle(d)
        tv(R.id.tvOrderDate).text = date
        tv(R.id.tvOrderTime).text = dash(d.scheduledTimeWindow)
        tv(R.id.tvOrderLocation).text = dash(d.location)
        tv(R.id.tvOrderPilot).text = getString(R.string.label_pilot_prefix) + (d.pilot?.name ?: "-")
        tv(R.id.tvOrderDrone).text = "Drone: ${dash(d.pilot?.droneName)}"
        tv(R.id.tvTotalAmount).text = dash(d.totalAmountFormatted)
        tv(R.id.tvRefundedAmount).text = refundText

        tv(R.id.tvCancelledDate).text = cancelledAt
        tv(R.id.tvCancelReason).text = d.cancellationReason?.takeIf { it.isNotBlank() } ?: getString(R.string.label_reason_not_given)
        tv(R.id.tvRefundStatusHeader).text = getString(R.string.label_refund_status_format, refundStatus)

        tv(R.id.tvScheduledPicDate).text = getString(R.string.format_date_time_bullet, date, dash(d.scheduledTimeWindow))
        tv(R.id.tvCancelledPicDate).text = cancelledAt

        tv(R.id.tvTimeConfirmed).text = dash(BookingUi.eventAt(d.timeline, "ORDER_RECEIVED"))
        tv(R.id.tvTimeAssigned).text = dash(BookingUi.eventAt(d.timeline, "PILOT_ASSIGNED"))
        tv(R.id.tvTimeOnWay).text = dash(BookingUi.eventAt(d.timeline, "PILOT_ON_WAY"))
        tv(R.id.tvTimeCancelled).text = cancelledAt

        tv(R.id.tvPaymentTotalSum).text = dash(d.totalAmountFormatted)
        tv(R.id.tvPaymentMethodSum).text = dash(pay?.statusLabel ?: pay?.method)
        tv(R.id.tvPaymentRefundedSum).text = refundText
    }
}
