package com.darhub.darhubfarmer.ui.fragments.orders

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.data.repository.OrderStatus
import com.darhub.darhubfarmer.utils.BookingUi

/**
 * Multi-view Adapter responsible for rendering different states of orders
 * (Upcoming, Ongoing, Completed, Cancelled, Pending) in the RecyclerView.
 */
class OrdersAdapter(
    private var orders: List<Order>,
    private val onActionClick: (Order, String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    // View Type Constants for efficient RecyclerView recycling
    companion object {
        private const val TYPE_UPCOMING = 0
        private const val TYPE_ONGOING = 1
        private const val TYPE_COMPLETED = 2
        private const val TYPE_CANCELLED = 3
        private const val TYPE_PENDING = 4
    }

    override fun getItemViewType(position: Int): Int {
        return when (orders[position].orderStatus) {
            OrderStatus.UPCOMING -> TYPE_UPCOMING
            OrderStatus.ONGOING -> TYPE_ONGOING
            OrderStatus.COMPLETED -> TYPE_COMPLETED
            OrderStatus.CANCELLED -> TYPE_CANCELLED
            OrderStatus.PENDING -> TYPE_PENDING
            OrderStatus.ALL -> TYPE_UPCOMING // Should not happen
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_UPCOMING -> UpcomingViewHolder(inflater.inflate(R.layout.item_order_upcoming, parent, false))
            TYPE_ONGOING -> OngoingViewHolder(inflater.inflate(R.layout.item_order_ongoing, parent, false))
            TYPE_COMPLETED -> CompletedViewHolder(inflater.inflate(R.layout.item_order_completed, parent, false))
            TYPE_CANCELLED -> CancelledViewHolder(inflater.inflate(R.layout.item_order_cancelled, parent, false))
            TYPE_PENDING -> PendingViewHolder(inflater.inflate(R.layout.item_order_pending, parent, false))
            else -> UpcomingViewHolder(inflater.inflate(R.layout.item_order_upcoming, parent, false)) // Safe fallback
        }
    }

    @SuppressLint("SetTextI18n") // Suppresses lint warnings for dummy data concatenations
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val order = orders[position]
        // Use 'ctx' to avoid shadowing Kotlin's experimental 'context' keyword
        val ctx = holder.itemView.context

        when (holder) {
            is UpcomingViewHolder -> {
                holder.tvTitle.text = order.title
                holder.tvDate.text = order.date
                holder.tvTime.text = order.time
                holder.tvLocation.text = order.location
                holder.tvPilot.text = order.pilotName
                holder.tvDrone.text = order.droneName
                holder.tvAmount.text = order.totalAmount
                holder.tvPaymentStatus.text = order.paymentStatus   // what the server says, never a fixed "Paid"
                holder.tvPaymentStatus.setTextColor(ContextCompat.getColor(ctx, if (order.paymentStatus.equals("Paid", true)) R.color.brand_green else R.color.text_secondary))

                holder.btnViewDetails.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
                holder.btnReschedule.setOnClickListener { onActionClick(order, "RESCHEDULE") }
            }

            is OngoingViewHolder -> {
                holder.tvTitle.text = order.title
                holder.tvDate.text = order.date
                holder.tvTime.text = order.time
                holder.tvLocation.text = order.location
                holder.tvBookingId.text = BookingUi.shortId(order.id)
                holder.tvPilot.text = order.pilotName
                holder.tvPilotDrone.text = order.droneName

                // The API sends no pilot ratings yet, so say so instead of showing a made-up score
                holder.tvPilotRatings.text = ctx.getString(R.string.label_no_ratings_yet)
                // "Est. Completion" shows where the job is: Day X of N
                val currentDay = (order.completedDays + 1).coerceAtMost(order.numOfDays)
                holder.tvEstCompletion.text = ctx.getString(R.string.format_day_of, currentDay, order.numOfDays)

                // Real progress from the API
                holder.progressBar.progress = order.progressPercent
                holder.tvProgressPercent.text = ctx.getString(R.string.format_percentage, order.progressPercent.toString())

                holder.btnLiveTracking.setOnClickListener { onActionClick(order, "LIVE_TRACKING") }
                holder.btnCallPilot.setOnClickListener { onActionClick(order, "CALL_PILOT") }
                holder.btnChatPilot.setOnClickListener { onActionClick(order, "CHAT_PILOT") }
                holder.btnViewDetails.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
            }

            is CompletedViewHolder -> {
                holder.tvTitle.text = order.title
                holder.tvBookingId.text = BookingUi.shortId(order.id)
                holder.tvDate.text = order.date
                holder.tvTime.text = order.time
                holder.tvLocation.text = order.location
                holder.tvAmount.text = order.totalAmount
                holder.tvPilot.text = order.pilotName

                // Real completion time and job length from the API
                holder.tvCompletedDateBadge.text = ctx.getString(R.string.format_completed_on, order.statusUpdatedAt ?: order.date)

                holder.tvDuration.text = BookingUi.daysLabel(order.numOfDays)
                holder.tvPaymentMethod.text = order.paymentStatus
                holder.tvPilotRatings.text = ctx.getString(R.string.label_no_ratings_yet)

                // Action Callbacks mapped to fragment logic
                holder.btnDownloadInvoice.setOnClickListener { onActionClick(order, "DOWNLOAD_REPORT") }
                holder.btnCallPilot.setOnClickListener { onActionClick(order, "CALL_PILOT") }
                holder.btnChatPilot.setOnClickListener { onActionClick(order, "CHAT_PILOT") }
                holder.btnViewDetails.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
            }

            is CancelledViewHolder -> {
                holder.tvTitle.text = order.title
                holder.tvBookingId.text = BookingUi.shortId(order.id)
                holder.tvDate.text = order.date
                holder.tvTime.text = order.time
                holder.tvLocation.text = order.location
                holder.tvAmount.text = order.totalAmount

                // Pilot Info
                holder.tvPilot.text = order.pilotName
                holder.tvPilotDrone.text = order.droneName
                holder.tvPilotRatings.text = ctx.getString(R.string.label_no_ratings_yet)

                // Real cancellation facts from the API
                holder.tvDuration.text = BookingUi.daysLabel(order.numOfDays)
                holder.tvCancelReason.text = ctx.getString(
                    R.string.format_cancel_reason,
                    order.cancellationReason?.takeIf { it.isNotBlank() } ?: ctx.getString(R.string.label_reason_not_given)
                )
                holder.tvCancelledDateBadge.text = ctx.getString(R.string.format_cancelled_on, order.statusUpdatedAt ?: order.date)

                // Action Callbacks
                holder.btnCallPilot.setOnClickListener { onActionClick(order, "CALL_PILOT") }
                holder.btnChatPilot.setOnClickListener { onActionClick(order, "CHAT_PILOT") }
                holder.btnViewDetailsSmall.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
                holder.btnViewMoreDetails.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
            }

            is PendingViewHolder -> {
                holder.tvTitle.text = order.title
                holder.tvBookingId.text = BookingUi.shortId(order.id)
                holder.tvDate.text = order.date
                holder.tvTime.text = order.time
                holder.tvLocation.text = order.location

                // Pilot Info
                holder.tvPilot.text = order.pilotName
                holder.tvPilotDrone.text = order.droneName
                holder.tvPilotRatings.text = ctx.getString(R.string.label_no_ratings_yet)

                // Real booking facts from the API
                holder.tvDuration.text = BookingUi.daysLabel(order.numOfDays)
                holder.tvRequestedDateBadge.text = ctx.getString(R.string.format_requested_on, order.createdAt ?: order.date)

                // Actions
                holder.btnCallPilot.setOnClickListener { onActionClick(order, "CALL_PILOT") }
                holder.btnChatPilot.setOnClickListener { onActionClick(order, "CHAT_PILOT") }
                holder.btnViewOnMap.setOnClickListener { onActionClick(order, "VIEW_ON_MAP") }
                holder.btnViewDetails.setOnClickListener { onActionClick(order, "VIEW_DETAILS") }
            }
        }
    }

    override fun getItemCount(): Int = orders.size

    @SuppressLint("NotifyDataSetChanged") // Suppressed for now; upgrade to DiffUtil later for larger datasets
    fun updateList(newOrders: List<Order>) {
        this.orders = newOrders
        notifyDataSetChanged()
    }

    // ==========================================
    // REGION: ViewHolders (Removed 'inner' to make them static and memory efficient)
    // ==========================================

    class UpcomingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvOrderTitle)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTime: TextView = view.findViewById(R.id.tvOrderTime)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvPilot: TextView = view.findViewById(R.id.tvOrderPilot)
        val tvDrone: TextView = view.findViewById(R.id.tvOrderDrone)
        val tvAmount: TextView = view.findViewById(R.id.tvTotalAmount)
        val tvPaymentStatus: TextView = view.findViewById(R.id.tvPaymentStatus)

        val btnViewDetails: View = view.findViewById(R.id.btnViewDetails)
        val btnReschedule: View = view.findViewById(R.id.btnReschedule)
    }

    class OngoingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvOrderTitle)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTime: TextView = view.findViewById(R.id.tvOrderTime)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvBookingId: TextView = view.findViewById(R.id.tvBookingId)

        val tvPilot: TextView = view.findViewById(R.id.tvOrderPilot)
        val tvPilotRatings: TextView = view.findViewById(R.id.tvPilotRatings)
        val tvPilotDrone: TextView = view.findViewById(R.id.tvPilotDrone)

        val progressBar: ProgressBar = view.findViewById(R.id.progressBarOngoing)
        val tvProgressPercent: TextView = view.findViewById(R.id.tvProgressPercent)
        val tvEstCompletion: TextView = view.findViewById(R.id.tvEstCompletion)

        val btnCallPilot: View = view.findViewById(R.id.btnCallPilot)
        val btnChatPilot: View = view.findViewById(R.id.btnChatPilot)
        val btnLiveTracking: View = view.findViewById(R.id.btnLiveTracking)
        val btnViewDetails: View = view.findViewById(R.id.btnViewDetails)
    }

    class CompletedViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvCompletedDateBadge: TextView = view.findViewById(R.id.tvCompletedDateBadge)
        val tvTitle: TextView = view.findViewById(R.id.tvOrderTitle)
        val tvBookingId: TextView = view.findViewById(R.id.tvBookingId)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTime: TextView = view.findViewById(R.id.tvOrderTime)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvDuration: TextView = view.findViewById(R.id.tvOrderDuration)

        val tvPaymentMethod: TextView = view.findViewById(R.id.tvPaymentMethod)
        val tvAmount: TextView = view.findViewById(R.id.tvTotalAmount)
        val btnDownloadInvoice: View = view.findViewById(R.id.btnDownloadInvoice)

        val tvPilot: TextView = view.findViewById(R.id.tvOrderPilot)
        val tvPilotRatings: TextView = view.findViewById(R.id.tvPilotRatings)

        val btnCallPilot: View = view.findViewById(R.id.btnCallPilot)
        val btnChatPilot: View = view.findViewById(R.id.btnChatPilot)
        val btnViewDetails: View = view.findViewById(R.id.btnViewDetails)
    }

    @Suppress("SpellCheckingInspection") // Avoid spelling inspection warning on 'Cancelled'
    class CancelledViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvOrderTitle)
        val tvBookingId: TextView = view.findViewById(R.id.tvBookingId)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTime: TextView = view.findViewById(R.id.tvOrderTime)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvDuration: TextView = view.findViewById(R.id.tvOrderDuration)

        val tvAmount: TextView = view.findViewById(R.id.tvTotalAmount)
        val tvCancelReason: TextView = view.findViewById(R.id.tvCancelReason)
        val tvCancelledDateBadge: TextView = view.findViewById(R.id.tvCancelledDateBadge)

        val tvPilot: TextView = view.findViewById(R.id.tvOrderPilot)
        val tvPilotRatings: TextView = view.findViewById(R.id.tvPilotRatings)
        val tvPilotDrone: TextView = view.findViewById(R.id.tvPilotDrone)

        val btnCallPilot: View = view.findViewById(R.id.btnCallPilot)
        val btnChatPilot: View = view.findViewById(R.id.btnChatPilot)
        val btnViewDetailsSmall: View = view.findViewById(R.id.btnViewDetailsSmall)
        val btnViewMoreDetails: View = view.findViewById(R.id.btnViewMoreDetails)
    }

    class PendingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitle: TextView = view.findViewById(R.id.tvOrderTitle)
        val tvBookingId: TextView = view.findViewById(R.id.tvBookingId)
        val tvDate: TextView = view.findViewById(R.id.tvOrderDate)
        val tvTime: TextView = view.findViewById(R.id.tvOrderTime)
        val tvLocation: TextView = view.findViewById(R.id.tvOrderLocation)
        val tvDuration: TextView = view.findViewById(R.id.tvOrderDuration)

        val tvRequestedDateBadge: TextView = view.findViewById(R.id.tvRequestedDateBadge)

        val tvPilot: TextView = view.findViewById(R.id.tvOrderPilot)
        val tvPilotRatings: TextView = view.findViewById(R.id.tvPilotRatings)
        val tvPilotDrone: TextView = view.findViewById(R.id.tvPilotDrone)

        val btnCallPilot: View = view.findViewById(R.id.btnCallPilot)
        val btnChatPilot: View = view.findViewById(R.id.btnChatPilot)

        val btnViewOnMap: View = view.findViewById(R.id.btnViewOnMap)
        val btnViewDetails: View = view.findViewById(R.id.btnViewDetails)
    }
}