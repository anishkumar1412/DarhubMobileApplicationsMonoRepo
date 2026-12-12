package com.darhub.darhubpilot.ui.fragments

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.repository.MissionRepository
import com.darhub.darhubpilot.data.repository.PilotWork
import com.darhub.darhubpilot.ui.adapter.MissionOrderAdapter
import com.darhub.darhubpilot.ui.common.reportLoadFailure
import com.darhub.darhubpilot.ui.common.withFetchLoader
import kotlinx.coroutines.launch

class OrdersListFragment : Fragment(R.layout.fragment_orders_list) {

    private var tabPosition: Int = 0
    private lateinit var rvOrders: RecyclerView
    private lateinit var missionAdapter: MissionOrderAdapter

    companion object {
        private const val ARG_POSITION = "arg_position"

        fun newInstance(position: Int): OrdersListFragment {
            val fragment = OrdersListFragment()
            val args = Bundle()
            args.putInt(ARG_POSITION, position)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tabPosition = arguments?.getInt(ARG_POSITION) ?: 0
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rvOrders = view.findViewById(R.id.rvOrders)
        setupRecyclerView()
    }

    override fun onResume() {
        super.onResume()
        loadFromServer()
    }

    /** Shows what is already loaded, then updates it with the server's latest. */
    private fun loadFromServer() {
        viewLifecycleOwner.lifecycleScope.launch {
            val result = withFetchLoader(centered = MissionRepository.getAllOrders().isEmpty()) { PilotWork.repository.refresh() }
            if (!isAdded) return@launch
            reportLoadFailure(result)
            missionAdapter.updateData(ordersForThisTab())
        }
    }

    private fun ordersForThisTab(): List<MissionOrder> {
        val allOrders = MissionRepository.getAllOrders()
        return when (tabPosition) {
            0 -> allOrders.filter { it.cardType == OrderType.UPCOMING }
            1 -> allOrders.filter { it.cardType == OrderType.ACTIVE }
            2 -> allOrders.filter { it.cardType == OrderType.COMPLETED }
            3 -> allOrders.filter { it.cardType == OrderType.PENDING }
            4 -> allOrders.filter { it.cardType == OrderType.CANCELLED }
            else -> allOrders
        }
    }

    private fun setupRecyclerView() {
        missionAdapter = MissionOrderAdapter(
            missionList = ordersForThisTab(),
            onCardClicked = { navigateToMissionBriefing(it.orderId) },
            onFullButtonClicked = { navigateToMissionBriefing(it.orderId) },
            onSmallButtonClicked = { clickedMission, actionType ->
                when (actionType) {
                    "CONTACT" -> callFarmer(clickedMission.orderId)
                    // "waiting for verification" has nothing to resend: show the mission, where the status is explained
                    "RESEND" -> navigateToMissionBriefing(clickedMission.orderId)
                }
            }
        )
        rvOrders.adapter = missionAdapter
        rvOrders.layoutManager = LinearLayoutManager(requireContext())
    }

    /** Opens the phone dialer with the farmer's number (the backend shares it once the booking is accepted). */
    private fun callFarmer(bookingId: String) {
        val phone = PilotWork.repository.get(bookingId)?.farmer?.phone
        if (phone.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.msg_no_phone, Toast.LENGTH_SHORT).show()
            return
        }
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    private fun navigateToMissionBriefing(missionId: String) {
        val briefingFragment = PilotOrderDetailsFragment()
        briefingFragment.arguments = Bundle().apply { putString("MISSION_ID", missionId) }

        // FIX: Use Activity's supportFragmentManager to find the main container
        requireActivity().supportFragmentManager.beginTransaction()
            .setCustomAnimations(android.R.anim.slide_in_left, android.R.anim.slide_out_right, android.R.anim.slide_in_left, android.R.anim.slide_out_right)
            .replace(R.id.fragment_container, briefingFragment)
            .addToBackStack(null)
            .commit()
    }
}
