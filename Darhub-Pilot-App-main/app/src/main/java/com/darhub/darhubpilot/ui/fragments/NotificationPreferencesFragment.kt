package com.darhub.darhubpilot.ui.fragments

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubpilot.R
import com.darhub.darhubpilot.ui.viewmodel.AppViewModel
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Calendar
import java.util.Locale

class NotificationPreferencesFragment : Fragment(R.layout.fragment_notification_preferences) {

    private lateinit var appViewModel: AppViewModel
    
    // Channels
    private lateinit var swPush: MaterialSwitch
    private lateinit var swEmail: MaterialSwitch
    private lateinit var swSms: MaterialSwitch
    
    // Categories
    private lateinit var swMissions: MaterialSwitch
    private lateinit var swMaintenance: MaterialSwitch
    private lateinit var swInventory: MaterialSwitch
    private lateinit var swPayments: MaterialSwitch
    private lateinit var swSystem: MaterialSwitch
    
    // Quiet Hours
    private lateinit var swQuietHours: MaterialSwitch
    private lateinit var tvStartTime: TextView
    private lateinit var tvEndTime: TextView
    private lateinit var layoutQuietHoursPickers: View

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        // Edge-to-edge fix
        val header = view.findViewById<View>(R.id.layoutHeaderNotifPref)
        ViewCompat.setOnApplyWindowInsetsListener(header) { v, insets ->
            val statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            v.updatePadding(top = statusBars.top)
            insets
        }

        initViews(view)
        setupClickListeners(view)
        loadSettings()
    }

    private fun initViews(view: View) {
        // Channels
        val itemPush = view.findViewById<View>(R.id.itemPush)
        configurePreferenceItem(itemPush, R.drawable.ic_notification, R.string.label_push_notif, R.string.sub_push_notif)
        swPush = itemPush.findViewById(R.id.swNotif)

        val itemEmail = view.findViewById<View>(R.id.itemEmail)
        configurePreferenceItem(itemEmail, R.drawable.ic_email, R.string.label_email_notif, R.string.sub_email_notif) // Using ic_visibility as placeholder
        swEmail = itemEmail.findViewById(R.id.swNotif)

        val itemSms = view.findViewById<View>(R.id.itemSms)
        configurePreferenceItem(itemSms, R.drawable.ic_mobile, R.string.label_sms_notif, R.string.sub_sms_notif)
        swSms = itemSms.findViewById(R.id.swNotif)

        // Categories
        val itemMissions = view.findViewById<View>(R.id.itemMissions)
        configurePreferenceItem(itemMissions, R.drawable.ic_target, R.string.label_mission_requests, R.string.sub_mission_requests)
        swMissions = itemMissions.findViewById(R.id.swNotif)

        val itemMaintenance = view.findViewById<View>(R.id.itemMaintenance)
        configurePreferenceItem(itemMaintenance, R.drawable.ic_drone_maintenance, R.string.label_maintenance_alerts, R.string.sub_maintenance_alerts)
        swMaintenance = itemMaintenance.findViewById(R.id.swNotif)

        val itemInventory = view.findViewById<View>(R.id.itemInventory)
        configurePreferenceItem(itemInventory, R.drawable.ic_order_stock, R.string.label_inventory_alerts, R.string.sub_inventory_alerts)
        swInventory = itemInventory.findViewById(R.id.swNotif)

        val itemPayments = view.findViewById<View>(R.id.itemPayments)
        configurePreferenceItem(itemPayments, R.drawable.ic_wallet, R.string.label_payment_settlements, R.string.sub_payment_settlements)
        swPayments = itemPayments.findViewById(R.id.swNotif)

        val itemSystem = view.findViewById<View>(R.id.itemSystem)
        configurePreferenceItem(itemSystem, R.drawable.ic_settings, R.string.label_system_updates, R.string.sub_system_updates)
        swSystem = itemSystem.findViewById(R.id.swNotif)

        // Quiet Hours
        swQuietHours = view.findViewById(R.id.swQuietHours)
        tvStartTime = view.findViewById(R.id.tvStartTime)
        tvEndTime = view.findViewById(R.id.tvEndTime)
        layoutQuietHoursPickers = view.findViewById(R.id.layoutQuietHoursPickers)
    }

    private fun configurePreferenceItem(view: View, iconRes: Int, titleRes: Int, subRes: Int) {
        view.findViewById<ImageView>(R.id.ivIcon).setImageResource(iconRes)
        view.findViewById<TextView>(R.id.tvTitle).setText(titleRes)
        view.findViewById<TextView>(R.id.tvSubtitle).setText(subRes)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack).setOnClickListener {
            parentFragmentManager.popBackStack()
        }

        view.findViewById<View>(R.id.btnResetDefault).setOnClickListener {
            resetToDefault()
        }

        view.findViewById<View>(R.id.btnSavePreferences).setOnClickListener {
            saveSettings()
        }

        swQuietHours.setOnCheckedChangeListener { _, isChecked ->
            layoutQuietHoursPickers.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        view.findViewById<View>(R.id.btnStartTime).setOnClickListener {
            showTimePicker(tvStartTime)
        }

        view.findViewById<View>(R.id.btnEndTime).setOnClickListener {
            showTimePicker(tvEndTime)
        }
    }

    private fun loadSettings() {
        val settings = appViewModel.notificationSettings.value ?: AppViewModel.NotificationSettings()
        
        swPush.isChecked = settings.pushEnabled
        swEmail.isChecked = settings.emailEnabled
        swSms.isChecked = settings.smsEnabled
        
        swMissions.isChecked = settings.missionRequests
        swMaintenance.isChecked = settings.maintenanceAlerts
        swInventory.isChecked = settings.inventoryAlerts
        swPayments.isChecked = settings.paymentSettlements
        swSystem.isChecked = settings.systemUpdates
        
        swQuietHours.isChecked = settings.quietHoursEnabled
        tvStartTime.text = settings.startTime
        tvEndTime.text = settings.endTime
        
        layoutQuietHoursPickers.visibility = if (settings.quietHoursEnabled) View.VISIBLE else View.GONE
    }

    private fun saveSettings() {
        val newSettings = AppViewModel.NotificationSettings(
            pushEnabled = swPush.isChecked,
            emailEnabled = swEmail.isChecked,
            smsEnabled = swSms.isChecked,
            missionRequests = swMissions.isChecked,
            maintenanceAlerts = swMaintenance.isChecked,
            inventoryAlerts = swInventory.isChecked,
            paymentSettlements = swPayments.isChecked,
            systemUpdates = swSystem.isChecked,
            quietHoursEnabled = swQuietHours.isChecked,
            startTime = tvStartTime.text.toString(),
            endTime = tvEndTime.text.toString()
        )
        
        appViewModel.updateNotificationSettings(newSettings)
        
        (requireActivity() as? com.darhub.darhubpilot.ui.home.MainActivity)?.replaceFragment(
            NotificationSuccessFragment()
        )
    }

    private fun resetToDefault() {
        val default = AppViewModel.NotificationSettings()
        appViewModel.updateNotificationSettings(default)
        loadSettings()
    }

    private fun showTimePicker(targetTextView: TextView) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(requireContext(), { _, selectedHour, selectedMinute ->
            val amPm = if (selectedHour < 12) "AM" else "PM"
            val hourFormatted = if (selectedHour % 12 == 0) 12 else selectedHour % 12
            val timeString = String.format(Locale.getDefault(), "%02d:%02d %s", hourFormatted, selectedMinute, amPm)
            targetTextView.text = timeString
        }, hour, minute, false)

        timePickerDialog.show()
    }
}
