package com.darhub.darhubpilot.ui.fragments

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.utils.showLoading
import com.darhub.darhubpilot.ui.common.reportLoadFailure
import com.darhub.darhubpilot.ui.common.withFetchLoader
import com.darhub.darhubpilot.data.auth.AuthResult
import com.darhub.darhubpilot.data.mapper.WorkFormats
import com.darhub.darhubpilot.data.model.AvailableRequest
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.model.RequestState
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.ui.adapter.AvailableRequestAdapter
import com.darhub.darhubpilot.ui.auth.toUserMessage
import com.google.android.material.button.MaterialButton
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

/**
 * The pilot's booking requests: New (waiting for an answer), Accepted and Declined.
 * Accept and Decline-with-reason are real calls to the backend; the list is always the server's copy.
 */
class RequestFragment : Fragment(R.layout.fragment_request) {

    private lateinit var rvAvailableRequests: RecyclerView
    private lateinit var requestAdapter: AvailableRequestAdapter
    private lateinit var tabLayoutRequests: TabLayout

    // We store this globally so if we go to Details and come back, it remembers where we were!
    private var currentTabIndex = 0

    /** Blocks a second tap while an accept/decline is being sent. */
    private var actionInFlight = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            requireActivity().onBackPressedDispatcher.onBackPressed()
        }

        // 1. Setup RecyclerView
        rvAvailableRequests = view.findViewById(R.id.rvAvailableRequests)
        rvAvailableRequests.layoutManager = LinearLayoutManager(requireContext())

        // 2. Initialize Adapter
        requestAdapter = AvailableRequestAdapter(
            requestList = emptyList(),
            onDetailsClicked = { request ->
                val detailsFragment = MissionDetailsFragment()
                detailsFragment.arguments = Bundle().apply {
                    putString("EXTRA_REQUEST_ID", request.requestId)
                }
                requireActivity().supportFragmentManager.beginTransaction()
                    .replace(R.id.fragment_container, detailsFragment)
                    .addToBackStack(null)
                    .commit()
            },
            onAcceptClicked = { _, request -> acceptRequest(request) },
            onDeclineClicked = { _, request -> showDeclineDialog(request) }
        )

        rvAvailableRequests.adapter = requestAdapter

        // 3. Setup Tabs & Listeners
        tabLayoutRequests = view.findViewById(R.id.tabLayoutRequests)
        setupTabs()
        setupFragmentResultListener()

        // 4. THE BACK-BUTTON FIX: Force the UI to re-select the tab we were on, and refresh the list
        tabLayoutRequests.getTabAt(currentTabIndex)?.select()
        refreshCurrentTab()
    }

    override fun onResume() {
        super.onResume()
        loadFromServer()
    }

    /** Fetches the latest bookings, then redraws. Shows what we already have until the answer arrives. */
    private fun loadFromServer(force: Boolean = false) {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withFetchLoader(centered = MissionRepository.getAllRequests().isEmpty()) { PilotWork.repository.refresh(if (force) 0 else 4_000L) }
            if (!isAdded) return@launch
            reportLoadFailure(result)
            refreshCurrentTab()
            populatePilotStats()
        }
    }

    /** Numbers from the pilot's real finished missions (there is no rating data on the backend yet). */
    private fun populatePilotStats() {
        val v = view ?: return
        val completed = MissionRepository.getAllOrders().filter { it.cardType == OrderType.COMPLETED }
        val earnings = PilotWork.repository.all()
            .filter { it.missionState == "COMPLETED" }
            .sumOf { it.totalPrice ?: 0.0 }
        v.findViewById<TextView>(R.id.tvStatEarnings).text = "₹" + WorkFormats.rupees(earnings)
        v.findViewById<TextView>(R.id.tvStatMissions).text = completed.size.toString()
        v.findViewById<TextView>(R.id.tvStatRating).text = getString(R.string.msg_stat_none)
    }

    /** Accepts the booking (all open days) on the backend, then jumps to the Accepted tab. */
    private fun acceptRequest(request: AvailableRequest) {
        if (actionInFlight) return
        actionInFlight = true
        requestAdapter.busyRequestId = request.requestId
        viewLifecycleOwner.lifecycleScope.launch {
            val result = PilotWork.repository.accept(request.requestId)
            actionInFlight = false
            requestAdapter.busyRequestId = null
            if (!isAdded) return@launch
            when (result) {
                is AuthResult.Success -> {
                    Toast.makeText(requireContext(), R.string.msg_request_accepted, Toast.LENGTH_SHORT).show()
                    switchToTab(1)
                }
                is AuthResult.Failure ->
                    Toast.makeText(requireContext(), result.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()
            }
            refreshCurrentTab()
        }
    }

    /** Helper function to physically slide the UI to a new tab */
    private fun switchToTab(index: Int) {
        currentTabIndex = index
        tabLayoutRequests.getTabAt(index)?.select()
    }

    /** Listens for tab clicks manually triggered by the user */
    private fun setupTabs() {
        tabLayoutRequests.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTabIndex = tab?.position ?: 0
                refreshCurrentTab()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    /** Filters the server's list by the active tab and hands it to the adapter. */
    private fun refreshCurrentTab() {
        val allRequests = MissionRepository.getAllRequests()

        val filteredList = when (currentTabIndex) {
            0 -> allRequests.filter { it.state == RequestState.PENDING }
            1 -> allRequests.filter { it.state == RequestState.ACCEPTED }
            2 -> allRequests.filter { it.state == RequestState.DECLINED }
            else -> allRequests
        }

        requestAdapter.updateData(filteredList)
    }

    /** MissionDetailsFragment accepts on its own; when it reports back, show the Accepted tab. */
    private fun setupFragmentResultListener() {
        parentFragmentManager.setFragmentResultListener("MISSION_ACTION", viewLifecycleOwner) { _, bundle ->
            if (bundle.getString("ACCEPTED_REQUEST_ID") != null) {
                switchToTab(1)
                refreshCurrentTab()
            }
        }
    }

    /** Asks the pilot for a decline reason and sends it with the decline. */
    private fun showDeclineDialog(request: AvailableRequest) {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_decline_reason, null)

        val etReason = dialogView.findViewById<EditText>(R.id.etDeclineReason)
        val btnCancel = dialogView.findViewById<MaterialButton>(R.id.btnCancel)
        val btnSubmit = dialogView.findViewById<MaterialButton>(R.id.btnSubmit)

        val dialog = AlertDialog.Builder(requireContext())
            .setView(dialogView)
            .setCancelable(true)
            .create()

        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        btnCancel.setOnClickListener { dialog.dismiss() }

        btnSubmit.setOnClickListener {
            val reason = etReason.text.toString().trim()

            if (reason.length < 3) {
                Toast.makeText(requireContext(), R.string.error_decline_reason_short, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (actionInFlight) return@setOnClickListener

            actionInFlight = true
            val submitLabel = btnSubmit.text
            btnSubmit.showLoading(true, getString(R.string.msg_declining), submitLabel)
            viewLifecycleOwner.lifecycleScope.launch {
                val result = PilotWork.repository.reject(request.requestId, reason)
                actionInFlight = false
                btnSubmit.showLoading(false, getString(R.string.msg_declining), submitLabel)
                if (!isAdded) return@launch
                when (result) {
                    is AuthResult.Success -> {
                        dialog.dismiss()
                        Toast.makeText(requireContext(), R.string.msg_request_declined, Toast.LENGTH_SHORT).show()
                        switchToTab(2)
                    }
                    is AuthResult.Failure ->
                        Toast.makeText(requireContext(), result.error.toUserMessage(requireContext()), Toast.LENGTH_LONG).show()
                }
                refreshCurrentTab()
            }
        }

        dialog.show()
    }
}
