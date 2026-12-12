package com.darhub.darhubfarmer.ui.fragments.orders

import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.MainRepository
import com.darhub.darhubfarmer.ui.fragments.contact.LiveChatFragment
import com.darhub.darhubfarmer.ui.fragments.profile.ContactSupportFragment

class LiveTrackingFragment : Fragment(R.layout.fragment_live_tracking) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTopBar(view)
        populateData(view)
        setupActionButtons(view)
    }

    private fun setupTopBar(view: View) {
        view.findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
        view.findViewById<View>(R.id.btnTopHelp).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, ContactSupportFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun populateData(view: View) {
        val bookingId = arguments?.getString("BOOKING_ID") ?: "DRN-115-A"
        val order = MainRepository.getOrderById(bookingId) ?: return

        // 1. Top Summary Card
        view.findViewById<TextView>(R.id.tvSummaryTitle).text = order.title
        view.findViewById<TextView>(R.id.tvSummaryLocation).text = order.location
        view.findViewById<TextView>(R.id.tvSummaryDateTime).text = "${order.date} • ${order.time}"
        view.findViewById<TextView>(R.id.tvSummaryPilot).text = "Pilot: ${order.pilotName}"
        view.findViewById<TextView>(R.id.tvSummaryDrone).text = "Drone: ${order.droneName}"
        view.findViewById<TextView>(R.id.tvEstCompletion).text = "40 mins"
        view.findViewById<TextView>(R.id.tvProgressPercent).text = "76%"

        // 2. Map Telemetry (Using string formatting to avoid hardcoding units!)
        view.findViewById<TextView>(R.id.tvDroneDistance).text = getString(R.string.value_distance_away, "450")
        view.findViewById<TextView>(R.id.tvDroneSpeed).text = getString(R.string.value_speed, "18")

        // 3. Stats Row
        val totalAcres = order.location.split("•").last().trim().removeSuffix(" Acres")
        view.findViewById<TextView>(R.id.tvAreaCompleted).text = getString(R.string.value_area_completed, "6.1", totalAcres)
        view.findViewById<TextView>(R.id.tvSprayCoverage).text = "76%" // Could also use format string
        view.findViewById<TextView>(R.id.tvRemainingArea).text = getString(R.string.value_remaining_area_acres, "1.9")

        // 4. Pilot Details Bottom
        view.findViewById<TextView>(R.id.tvPilotName).text = order.pilotName
        view.findViewById<TextView>(R.id.tvPilotRatings).text = "4.8 (98 Ratings)"
        view.findViewById<TextView>(R.id.tvPilotDrone).text = order.droneName
        view.findViewById<TextView>(R.id.tvPilotExperience).text = "5+ Years Experience"
    }

    private fun setupActionButtons(view: View) {
        view.findViewById<View>(R.id.btnCallPilot).setOnClickListener {
            Toast.makeText(requireContext(), "Calling Pilot...", Toast.LENGTH_SHORT).show()
        }
        view.findViewById<View>(R.id.btnChatPilot).setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, LiveChatFragment())
                .addToBackStack(null)
                .commit()
        }
    }
}