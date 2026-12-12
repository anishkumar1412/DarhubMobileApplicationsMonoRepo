package com.darhub.darhubfarmer.ui.fragments.orders

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.google.android.material.card.MaterialCardView
import com.prolificinteractive.materialcalendarview.CalendarDay
import com.prolificinteractive.materialcalendarview.MaterialCalendarView
import java.text.SimpleDateFormat
import java.util.Locale

class RescheduleBookingFragment : Fragment(R.layout.fragment_reschedule_booking) {

    private var selectedDate: String? = null
    private var selectedTimeStr: String? = null
    private var bookingId: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        bookingId = arguments?.getString("BOOKING_ID") ?: "DRN-115-A"

        setupTopBar(view)
        populateCurrentData(view)
        setupCalendar(view)
        setupTimeSlots(view)
        setupConfirmButton(view)
    }

    private fun setupTopBar(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<TextView>(R.id.btnCancel).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    private fun populateCurrentData(view: View) {
        val order = bookingId?.let { MainRepository.getOrderById(it) } ?: return

        // Summary Card Top Data
        view.findViewById<TextView>(R.id.tvSummaryTitle).text = order.title
        view.findViewById<TextView>(R.id.tvSummaryDate).text = order.date
        view.findViewById<TextView>(R.id.tvSummaryTime).text = order.time
        view.findViewById<TextView>(R.id.tvSummaryLocation).text = order.location
        view.findViewById<TextView>(R.id.tvSummaryPilot).text = order.pilotName
        view.findViewById<TextView>(R.id.tvSummaryDrone).text = order.droneName
        view.findViewById<TextView>(R.id.tvSummaryAmount).text = order.totalAmount

        // Bottom Box Current Data
        view.findViewById<TextView>(R.id.tvCurrentSummary).text = "${order.date}\n${order.time.split("-").first().trim()}"
    }

    private fun setupCalendar(view: View) {
        val calendarView = view.findViewById<MaterialCalendarView>(R.id.calendarViewReschedule)

        // Block past dates so the user can only reschedule into the future
        calendarView.state().edit().setMinimumDate(CalendarDay.today()).commit()
        calendarView.selectionColor = ContextCompat.getColor(requireContext(), R.color.brand_green)

        calendarView.setOnDateChangedListener { _, date, _ ->
            // Format selected date beautifully
            val cal = java.util.Calendar.getInstance().apply {
                set(date.year, date.month - 1, date.day)
            }
            val format = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            selectedDate = format.format(cal.time)

            updateBottomSummary(view)
        }
    }

    private fun setupTimeSlots(view: View) {
        val cardEarly = view.findViewById<MaterialCardView>(R.id.cardTimeEarly)
        val cardMorning = view.findViewById<MaterialCardView>(R.id.cardTimeMorning)
        val cardAfternoon = view.findViewById<MaterialCardView>(R.id.cardTimeAfternoon)

        val iconEarly = view.findViewById<ImageView>(R.id.iconTimeEarly)
        val iconMorning = view.findViewById<ImageView>(R.id.iconTimeMorning)
        val iconAfternoon = view.findViewById<ImageView>(R.id.iconTimeAfternoon)

        // FIXED: We now grab the descriptions (which hold the exact times) instead of the titles
        val descEarly = view.findViewById<TextView>(R.id.tvTimeEarlyDesc)
        val descMorning = view.findViewById<TextView>(R.id.tvTimeMorningDesc)
        val descAfternoon = view.findViewById<TextView>(R.id.tvTimeAfternoonDesc)

        // Helper function to visually reset all slots to an unselected state
        fun resetSlots() {
            val unselectedColor = Color.parseColor("#BDBDBD")
            val defaultBg = Color.WHITE

            cardEarly.setCardBackgroundColor(defaultBg)
            cardEarly.strokeColor = Color.parseColor("#E0E0E0")
            iconEarly.setImageResource(R.drawable.ic_circle_outline)
            iconEarly.setColorFilter(unselectedColor)

            cardMorning.setCardBackgroundColor(defaultBg)
            cardMorning.strokeColor = Color.parseColor("#E0E0E0")
            iconMorning.setImageResource(R.drawable.ic_circle_outline)
            iconMorning.setColorFilter(unselectedColor)

            cardAfternoon.setCardBackgroundColor(defaultBg)
            cardAfternoon.strokeColor = Color.parseColor("#E0E0E0")
            iconAfternoon.setImageResource(R.drawable.ic_circle_outline)
            iconAfternoon.setColorFilter(unselectedColor)
        }

        // Helper function to highlight the clicked slot
        fun selectSlot(card: MaterialCardView, icon: ImageView, exactTimeString: String) {
            resetSlots()
            val greenColor = ContextCompat.getColor(requireContext(), R.color.brand_green)

            card.setCardBackgroundColor(Color.parseColor("#F1F8F3")) // Light green bg
            card.strokeColor = greenColor
            icon.setImageResource(R.drawable.ic_check_circle_green) // Filled check icon
            icon.setColorFilter(greenColor)

            // Save the exact time string!
            selectedTimeStr = exactTimeString
            updateBottomSummary(view)
        }

        // FIXED: Pass the description text (e.g., "09:00 AM - 12:00 PM") to the selectSlot function!
        cardEarly.setOnClickListener { selectSlot(cardEarly, iconEarly, descEarly.text.toString()) }
        cardMorning.setOnClickListener { selectSlot(cardMorning, iconMorning, descMorning.text.toString()) }
        cardAfternoon.setOnClickListener { selectSlot(cardAfternoon, iconAfternoon, descAfternoon.text.toString()) }
    }

    private fun updateBottomSummary(view: View) {
        val tvNewSummary = view.findViewById<TextView>(R.id.tvNewSummary)

        if (selectedDate != null && selectedTimeStr != null) {
            tvNewSummary.text = "$selectedDate\n$selectedTimeStr"
        } else if (selectedDate != null) {
            tvNewSummary.text = "$selectedDate\nSelect Time"
        } else {
            tvNewSummary.text = getString(R.string.value_not_selected)
        }
    }

    /**
     * Validates user selection and launches the Success Confirmation Dialog.
     */
    private fun setupConfirmButton(view: View) {
        view.findViewById<View>(R.id.btnConfirmReschedule).setOnClickListener {
            val order = bookingId?.let { MainRepository.getOrderById(it) } ?: return@setOnClickListener

            // 1. Validation barrier
            if (selectedDate == null || selectedTimeStr == null) {
                Toast.makeText(requireContext(), "Please select a new date and time", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Launch the dialog and pass the newly selected schedule!
            val dialog = RescheduleConfirmedDialog.newInstance(
                bookingId = order.id,
                oldDate = order.date,
                oldTime = order.time,
                newDate = selectedDate!!,          // The date the user just picked!
                newTime = selectedTimeStr!!,       // The time the user just picked!
                amount = order.totalAmount
            )

            dialog.show(parentFragmentManager, "RescheduleConfirmedDialog")
        }
    }
}