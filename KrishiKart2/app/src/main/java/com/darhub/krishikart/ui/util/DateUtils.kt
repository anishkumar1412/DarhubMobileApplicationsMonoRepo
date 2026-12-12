package com.darhub.krishikart.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    fun getCurrentFormattedDateTime(): String {
        val formatter = SimpleDateFormat("EEE, dd MMM • hh:mm a", Locale.getDefault())
        return formatter.format(Date())
    }

    fun getCurrentDateOnly(): String {
        val formatter = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
        return formatter.format(Date())
    }

    fun getCurrentTimeOnly(): String {
        val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return formatter.format(Date())
    }

    fun getExpectedDeliveryDate(): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, 3)
        val startFormatter = SimpleDateFormat("dd MMM", Locale.getDefault())
        val startDate = startFormatter.format(calendar.time)
        calendar.add(Calendar.DAY_OF_MONTH, 2)
        val endFormatter = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
        val endDate = endFormatter.format(calendar.time)
        return "$startDate - $endDate"
    }
}
