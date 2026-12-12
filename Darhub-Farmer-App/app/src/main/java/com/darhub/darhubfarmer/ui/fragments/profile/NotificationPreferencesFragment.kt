package com.darhub.darhubfarmer.ui.fragments.profile

import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.ui.viewmodels.AppViewModel
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Calendar

class NotificationPreferencesFragment : Fragment(R.layout.fragment_notification_preferences) {

    private lateinit var appViewModel: AppViewModel
    
    // Channels
    private lateinit var swPush: MaterialSwitch
    private lateinit var swEmail: MaterialSwitch
    private lateinit var swSms: MaterialSwitch
    
    // Categories
    private lateinit var swBooking: MaterialSwitch
    private lateinit var swSpraying: MaterialSwitch
    private lateinit var swOrder: MaterialSwitch
    private lateinit var swPayment: MaterialSwitch
    private lateinit var swWeather: MaterialSwitch
    private lateinit var swAdvisory: MaterialSwitch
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
        configurePreferenceItem(itemPush, R.drawable.ic_bell, R.string.label_push_notif, R.string.sub_push_notif)
        swPush = itemPush.findViewById(R.id.swNotif)

        val itemEmail = view.findViewById<View>(R.id.itemEmail)
        configurePreferenceItem(itemEmail, R.drawable.ic_email, R.string.label_email_notif, R.string.sub_email_notif)
        swEmail = itemEmail.findViewById(R.id.swNotif)

        val itemSms = view.findViewById<View>(R.id.itemSms)
        configurePreferenceItem(itemSms, R.drawable.ic_mobile, R.string.label_sms_notif, R.string.sub_sms_notif)
        swSms = itemSms.findViewById(R.id.swNotif)

        // Categories
        val itemBooking = view.findViewById<View>(R.id.itemBooking)
        configurePreferenceItem(itemBooking, R.drawable.ic_calendar, R.string.label_booking_updates, R.string.sub_booking_updates)
        swBooking = itemBooking.findViewById(R.id.swNotif)

        val itemSpraying = view.findViewById<View>(R.id.itemSpraying)
        configurePreferenceItem(itemSpraying, R.drawable.ic_drone_active, R.string.label_spraying_reminders, R.string.sub_spraying_reminders)
        swSpraying = itemSpraying.findViewById(R.id.swNotif)

        val itemOrder = view.findViewById<View>(R.id.itemOrder)
        configurePreferenceItem(itemOrder, R.drawable.ic_box, R.string.label_order_updates, R.string.sub_order_updates)
        swOrder = itemOrder.findViewById(R.id.swNotif)

        val itemPayment = view.findViewById<View>(R.id.itemPayment)
        configurePreferenceItem(itemPayment, R.drawable.ic_rupee, R.string.label_payment_notif, R.string.sub_payment_notif)
        swPayment = itemPayment.findViewById(R.id.swNotif)

        val itemWeather = view.findViewById<View>(R.id.itemWeather)
        configurePreferenceItem(itemWeather, R.drawable.ic_cloud_sun, R.string.label_weather_alerts, R.string.sub_weather_alerts)
        swWeather = itemWeather.findViewById(R.id.swNotif)

        val itemAdvisory = view.findViewById<View>(R.id.itemAdvisory)
        configurePreferenceItem(itemAdvisory, R.drawable.ic_leaf, R.string.label_crop_advisory_notif, R.string.sub_crop_advisory_notif)
        swAdvisory = itemAdvisory.findViewById(R.id.swNotif)

        val itemOffers = view.findViewById<View>(R.id.itemOffers)
        configurePreferenceItem(itemOffers, R.drawable.ic_discount, R.string.label_offers_promotions, R.string.sub_offers_promotions)
        swOffers = itemOffers.findViewById(R.id.swNotif)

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
        
        swBooking.isChecked = settings.bookingUpdates
        swSpraying.isChecked = settings.sprayingReminders
        swOrder.isChecked = settings.orderUpdates
        swPayment.isChecked = settings.paymentNotifications
        swWeather.isChecked = settings.weatherAlerts
        swAdvisory.isChecked = settings.cropAdvisory
        swOffers.isChecked = settings.offersPromotions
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
            bookingUpdates = swBooking.isChecked,
            sprayingReminders = swSpraying.isChecked,
            orderUpdates = swOrder.isChecked,
            paymentNotifications = swPayment.isChecked,
            weatherAlerts = swWeather.isChecked,
            cropAdvisory = swAdvisory.isChecked,
            offersPromotions = swOffers.isChecked,
            systemUpdates = swSystem.isChecked,
            quietHoursEnabled = swQuietHours.isChecked,
            startTime = tvStartTime.text.toString(),
            endTime = tvEndTime.text.toString()
        )
        
        appViewModel.updateNotificationSettings(newSettings)
        
        // Navigate to Success
        parentFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, NotificationSuccessFragment())
            .addToBackStack(null)
            .commit()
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
            val timeString = String.format("%02d:%02d %s", hourFormatted, selectedMinute, amPm)
            targetTextView.text = timeString
        }, hour, minute, false)

        timePickerDialog.show()
    }
}
