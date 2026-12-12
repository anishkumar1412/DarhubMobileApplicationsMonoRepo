package com.darhub.krishikart.ui.view

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.AppViewModel

class NotificationSuccessFragment : Fragment(R.layout.fragment_notification_success) {

    private lateinit var appViewModel: AppViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        setupSummary(view)
        setupClickListeners(view)
    }

    private fun setupSummary(view: View) {
        val settings = appViewModel.notificationSettings.value ?: return

        // Channels Summary
        val enabledChannels = mutableListOf<String>()
        if (settings.pushEnabled) enabledChannels.add("Push")
        if (settings.emailEnabled) enabledChannels.add("Email")
        if (settings.smsEnabled) enabledChannels.add("SMS")

        val tvChannelsSummary = view.findViewById<TextView>(R.id.tvChannelsSummary)
        val tvChanStatus = view.findViewById<TextView>(R.id.tvChanStatus)
        
        if (enabledChannels.isEmpty()) {
            tvChannelsSummary.text = "All notification channels disabled"
            tvChanStatus.text = "Disabled"
            tvChanStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.error_red))
        } else {
            tvChannelsSummary.text = enabledChannels.joinToString(", ") + " notifications"
            tvChanStatus.text = "Enabled"
            tvChanStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
        }

        // Categories Summary
        val categories = listOf(
            settings.bookingUpdates, settings.sprayingReminders, settings.orderUpdates,
            settings.paymentNotifications, settings.weatherAlerts, settings.cropAdvisory,
            settings.offersPromotions, settings.systemUpdates
        )
        val enabledCount = categories.count { it }
        val tvCategoriesSummary = view.findViewById<TextView>(R.id.tvCategoriesSummary)
        val tvCatStatus = view.findViewById<TextView>(R.id.tvCatStatus)

        tvCategoriesSummary.text = getString(R.string.value_active_categories_format, enabledCount)
        if (enabledCount == 0) {
            tvCatStatus.text = "None"
            tvCatStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.error_red))
        } else {
            tvCatStatus.text = "Active"
            tvCatStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
        }

        // Quiet Hours Summary
        val tvQuietHoursSummary = view.findViewById<TextView>(R.id.tvQuietHoursSummary)
        val tvQHStatus = view.findViewById<TextView>(R.id.tvQHStatus)

        if (settings.quietHoursEnabled) {
            tvQuietHoursSummary.text = String.format("%s - %s", settings.startTime, settings.endTime)
            tvQHStatus.text = "Active"
            tvQHStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_green))
        } else {
            tvQuietHoursSummary.text = "Quiet hours are not set"
            tvQHStatus.text = "Disabled"
            tvQHStatus.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
        }
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            popToProfile()
        }

        view.findViewById<View>(R.id.btnGoToProfile).setOnClickListener {
            popToProfile()
        }
    }

    private fun popToProfile() {
        // Clear everything up to the account fragment
        findNavController().popBackStack(R.id.accountFragment, false)
    }
}
