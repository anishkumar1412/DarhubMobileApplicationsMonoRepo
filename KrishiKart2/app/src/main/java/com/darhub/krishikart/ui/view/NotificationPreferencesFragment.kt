package com.darhub.krishikart.ui.view

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import com.darhub.krishikart.R
import com.darhub.krishikart.ui.viewmodel.AppViewModel
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Calendar

class NotificationPreferencesFragment : Fragment(R.layout.fragment_notification_preferences) {

    private lateinit var appViewModel: AppViewModel
    
    // Channels
    private lateinit var swPush: MaterialSwitch
    private lateinit var swEmail: MaterialSwitch
    private lateinit var swSms: MaterialSwitch
    
    // Categories
    private lateinit var swOrder: MaterialSwitch
    private lateinit var swPayment: MaterialSwitch
    private lateinit var swOffers: MaterialSwitch
    private lateinit var swSystem: MaterialSwitch
    
    // Quiet Hours
    private lateinit var swQuietHours: MaterialSwitch
    private lateinit var tvStartTime: TextView
    private lateinit var tvEndTime: TextView
    private lateinit var layoutQuietHoursPickers: View

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        appViewModel = ViewModelProvider(requireActivity())[AppViewModel::class.java]

        initViews(view)
        setupClickListeners(view)
        loadSettings()
    }

    private fun initViews(view: View) {
        // Channels
        val itemPush = view.findViewById<View>(R.id.itemPush)
        if (itemPush != null) {
            configurePreferenceItem(itemPush, R.drawable.ic_bell, R.string.label_push_notif, R.string.sub_push_notif)
            swPush = itemPush.findViewById(R.id.swNotif)
        }

        val itemEmail = view.findViewById<View>(R.id.itemEmail)
        if (itemEmail != null) {
            configurePreferenceItem(itemEmail, R.drawable.ic_email, R.string.label_email_notif, R.string.sub_email_notif)
            swEmail = itemEmail.findViewById(R.id.swNotif)
        }

        val itemSms = view.findViewById<View>(R.id.itemSms)
        if (itemSms != null) {
            configurePreferenceItem(itemSms, R.drawable.ic_mobile, R.string.label_sms_notif, R.string.sub_sms_notif)
            swSms = itemSms.findViewById(R.id.swNotif)
        }

        // Categories
        val itemOrder = view.findViewById<View>(R.id.itemOrder)
        if (itemOrder != null) {
            configurePreferenceItem(itemOrder, R.drawable.ic_box, R.string.label_order_updates, R.string.sub_order_updates)
            swOrder = itemOrder.findViewById(R.id.swNotif)
        }

        val itemPayment = view.findViewById<View>(R.id.itemPayment)
        if (itemPayment != null) {
            configurePreferenceItem(itemPayment, R.drawable.ic_rupee, R.string.label_payment_notif, R.string.sub_payment_notif)
            swPayment = itemPayment.findViewById(R.id.swNotif)
        }

        val itemOffers = view.findViewById<View>(R.id.itemOffers)
        if (itemOffers != null) {
            configurePreferenceItem(itemOffers, R.drawable.ic_discount, R.string.label_offers_promotions, R.string.sub_offers_promotions)
            swOffers = itemOffers.findViewById(R.id.swNotif)
        }

        val itemSystem = view.findViewById<View>(R.id.itemSystem)
        if (itemSystem != null) {
            configurePreferenceItem(itemSystem, R.drawable.ic_settings, R.string.label_system_updates, R.string.sub_system_updates)
            swSystem = itemSystem.findViewById(R.id.swNotif)
        }

        // Quiet Hours
        swQuietHours = view.findViewById(R.id.swQuietHours)
        tvStartTime = view.findViewById(R.id.tvStartTime)
        tvEndTime = view.findViewById(R.id.tvEndTime)
        layoutQuietHoursPickers = view.findViewById(R.id.layoutQuietHoursPickers)
    }

    private fun configurePreferenceItem(view: View, iconRes: Int, titleRes: Int, subRes: Int) {
        view.findViewById<ImageView>(R.id.ivIcon)?.setImageResource(iconRes)
        view.findViewById<TextView>(R.id.tvTitle)?.setText(titleRes)
        view.findViewById<TextView>(R.id.tvSubtitle)?.setText(subRes)
    }

    private fun setupClickListeners(view: View) {
        view.findViewById<View>(R.id.btnBack)?.setOnClickListener {
            findNavController().popBackStack()
        }

        view.findViewById<View>(R.id.btnResetDefault)?.setOnClickListener {
            resetToDefault()
        }

        view.findViewById<View>(R.id.btnSavePreferences)?.setOnClickListener {
            saveSettings()
        }

        swQuietHours.setOnCheckedChangeListener { _, isChecked ->
            layoutQuietHoursPickers.visibility = if (isChecked) View.VISIBLE else View.GONE
        }

        view.findViewById<View>(R.id.btnStartTime)?.setOnClickListener {
            showTimePicker(tvStartTime)
        }

        view.findViewById<View>(R.id.btnEndTime)?.setOnClickListener {
            showTimePicker(tvEndTime)
        }
    }

    private fun loadSettings() {
        val settings = appViewModel.notificationSettings.value ?: AppViewModel.NotificationSettings()
        
        if (::swPush.isInitialized) swPush.isChecked = settings.pushEnabled
        if (::swEmail.isInitialized) swEmail.isChecked = settings.emailEnabled
        if (::swSms.isInitialized) swSms.isChecked = settings.smsEnabled
        
        if (::swOrder.isInitialized) swOrder.isChecked = settings.orderUpdates
        if (::swPayment.isInitialized) swPayment.isChecked = settings.paymentNotifications
        if (::swOffers.isInitialized) swOffers.isChecked = settings.offersPromotions
        if (::swSystem.isInitialized) swSystem.isChecked = settings.systemUpdates
        
        swQuietHours.isChecked = settings.quietHoursEnabled
        tvStartTime.text = settings.startTime
        tvEndTime.text = settings.endTime
        
        layoutQuietHoursPickers.visibility = if (settings.quietHoursEnabled) View.VISIBLE else View.GONE
    }

    private fun saveSettings() {
        val currentSettings = appViewModel.notificationSettings.value ?: AppViewModel.NotificationSettings()
        val newSettings = currentSettings.copy(
            pushEnabled = if (::swPush.isInitialized) swPush.isChecked else currentSettings.pushEnabled,
            emailEnabled = if (::swEmail.isInitialized) swEmail.isChecked else currentSettings.emailEnabled,
            smsEnabled = if (::swSms.isInitialized) swSms.isChecked else currentSettings.smsEnabled,
            orderUpdates = if (::swOrder.isInitialized) swOrder.isChecked else currentSettings.orderUpdates,
            paymentNotifications = if (::swPayment.isInitialized) swPayment.isChecked else currentSettings.paymentNotifications,
            offersPromotions = if (::swOffers.isInitialized) swOffers.isChecked else currentSettings.offersPromotions,
            systemUpdates = if (::swSystem.isInitialized) swSystem.isChecked else currentSettings.systemUpdates,
            quietHoursEnabled = swQuietHours.isChecked,
            startTime = tvStartTime.text.toString(),
            endTime = tvEndTime.text.toString()
        )
        
        appViewModel.updateNotificationSettings(newSettings)
        
        findNavController().navigate(R.id.action_notificationPreferencesFragment_to_notificationSuccessFragment)
    }

    private fun resetToDefault() {
        val default = AppViewModel.NotificationSettings()
        appViewModel.updateNotificationSettings(default)
        loadSettings()
        Toast.makeText(requireContext(), "Reset to default", Toast.LENGTH_SHORT).show()
    }

    private fun showTimePicker(targetTextView: TextView) {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        val timePickerDialog = TimePickerDialog(requireContext(), { _, selectedHour, selectedMinute ->
            val amPm = if (selectedHour < 12) "AM" else "PM"
            val hourFormatted = if (selectedHour % 12 == 0) 12 else selectedHour % 12
            val timeString = String.format("%02d:%02d %s", hourFormatted, selectedMinute, amPm)
            targetTextView.text = timeString
        }, hour, minute, false)

        timePickerDialog.show()
    }
}
