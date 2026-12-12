package com.darhub.darhubpilot.ui.fragments

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.mapper.displayId
import com.darhub.darhubpilot.data.model.AvailableRequest
import com.darhub.darhubpilot.data.model.RequestState
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.ui.auth.toUserMessage
import kotlinx.coroutines.launch
import com.darhub.darhubpilot.utils.SessionManager
import com.google.android.material.button.MaterialButton

class MissionDetailsFragment : Fragment(R.layout.fragment_mission_details) {

    private lateinit var session: SessionManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        session = SessionManager(requireContext())

        setupNavigation(view)
        setupOnlineToggle(view)
        setupBroadcastToggle(view)

        val passedRequestId = arguments?.getString("EXTRA_REQUEST_ID") ?: return
        val requestData = MissionRepository.getRequestById(passedRequestId)

        if (requestData != null) {
            populateMissionData(view, requestData)
            setupDynamicActionUI(view, requestData)
        } else {
            Toast.makeText(requireContext(), "Error loading mission details", Toast.LENGTH_SHORT).show()
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupDynamicActionUI(view: View, request: AvailableRequest) {
        val btnAction = view.findViewById<MaterialButton>(R.id.btnAcceptMissionFinal)

        when (request.state) {
            RequestState.PENDING -> {
                btnAction.text = getString(R.string.btn_accept_mission_final)
                btnAction.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
                btnAction.isEnabled = request.canAcceptToday
                if (!request.canAcceptToday) {
                    // Nothing to accept today: say when it can be accepted instead of offering a button that would be refused
                    btnAction.text = request.nextAcceptDate?.let { getString(R.string.btn_accept_on_date, it) }
                        ?: getString(R.string.btn_accept_unavailable)
                    btnAction.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.darker_gray))
                }

                btnAction.setOnClickListener {
                    // no double taps while the request is on its way
                    btnAction.showLoading(true, getString(R.string.msg_accepting), btnAction.text)
                    viewLifecycleOwner.lifecycleScope.launch {
                        val result = PilotWork.repository.accept(request.requestId)
                        if (!isAdded) return@launch
                        when (result) {
                            is AuthResult.Success -> {
                                val resultBundle = Bundle().apply { putString("ACCEPTED_REQUEST_ID", request.requestId) }
                                parentFragmentManager.setFragmentResult("MISSION_ACTION", resultBundle)
                                Toast.makeText(requireContext(), R.string.msg_request_accepted, Toast.LENGTH_SHORT).show()
                                requireActivity().onBackPressedDispatcher.onBackPressed()
                            }
                            is AuthResult.Failure -> {
                                btnAction.showLoading(false, getString(R.string.msg_accepting), getString(R.string.btn_accept_mission_final))
                                Toast.makeText(requireContext(), result.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
            RequestState.ACCEPTED -> {
                btnAction.text = getString(R.string.btn_state_accepted)
                btnAction.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
                btnAction.isEnabled = false
            }
            RequestState.DECLINED -> {
                btnAction.text = getString(R.string.btn_state_declined)
                btnAction.setBackgroundColor(ContextCompat.getColor(requireContext(), android.R.color.holo_red_dark))
                btnAction.isEnabled = false
            }
        }
    }

    private fun setupNavigation(view: View) {
        val btnBack = view.findViewById<LinearLayout>(R.id.btnBackDetails)
        btnBack.setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun setupOnlineToggle(view: View) {
        val switchOnline = view.findViewById<SwitchCompat>(R.id.switchOnlineStatusDetails)
        val tvOnlineStatus = view.findViewById<TextView>(R.id.tvOnlineStatusDetails)

        updateOnlineText(switchOnline.isChecked, tvOnlineStatus)
        switchOnline.setOnCheckedChangeListener { _, isChecked ->
            updateOnlineText(isChecked, tvOnlineStatus)
        }
    }

    private fun updateOnlineText(isOnline: Boolean, textView: TextView) {
        if (isOnline) {
            textView.text = getString(R.string.status_online)
            textView.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        } else {
            textView.text = getString(R.string.status_offline)
            textView.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }
    }

    private fun setupBroadcastToggle(view: View) {
        val switchBroadcast = view.findViewById<SwitchCompat>(R.id.switchBroadcast)
        switchBroadcast.setOnCheckedChangeListener { _, isChecked ->
            val status = if (isChecked) "ON" else "OFF"
            Toast.makeText(requireContext(), "Live Broadcast: $status", Toast.LENGTH_SHORT).show()
        }
    }

    private fun populateMissionData(view: View, request: AvailableRequest) {
        val tvBanner = view.findViewById<TextView>(R.id.tvMissionBanner)
        tvBanner.text = getString(R.string.banner_accept_mission, displayId(request.requestId))

        // Perfect 1:1 Mapping to the NEW SPLIT Central Brain granular fields
        view.findViewById<TextView>(R.id.tvDetailCropOnly).text = request.cropName
        view.findViewById<TextView>(R.id.tvDetailAreaOnly).text = getString(R.string.format_acres, request.farmAreaAcres.toString())

        view.findViewById<TextView>(R.id.tvDetailDateOnly).text = request.scheduledDate
        // Assuming timeSlot might be long, we map it directly. The XML handles the text alignment.
        view.findViewById<TextView>(R.id.tvDetailTimeOnly).text = request.timeSlot

        view.findViewById<TextView>(R.id.tvDetailLocation).text = "${request.fullAddress}\n${getString(R.string.label_delivery_address)}"

        val formattedCost = "₹${request.totalCost.toInt()}"
        view.findViewById<TextView>(R.id.tvDetailTotalCost).text = formattedCost
        view.findViewById<TextView>(R.id.tvDetailFinalAmount).text = formattedCost

        view.findViewById<TextView>(R.id.tvDetailFarmerName).text = getString(R.string.label_farmer_verified, request.farmerName)
        view.findViewById<TextView>(R.id.tvValidatorCode).text = getString(R.string.label_validator_code, "PENDING")
    }
}