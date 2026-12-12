package com.darhub.darhubfarmer.utils

import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.darhub.darhubfarmer.R
import com.darhub.darhubfarmer.data.repository.OrderRepository
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * Asks the farmer for a cancellation reason, then calls POST /api/farmer/bookings/{id}/cancel.
 * [onCancelled] runs after the server confirms the cancellation.
 */
fun Fragment.confirmAndCancelBooking(bookingId: String, onCancelled: () -> Unit) {
    if (bookingId.isBlank()) return
    val reasons = resources.getStringArray(R.array.cancel_reasons)
    var selected = 0
    MaterialAlertDialogBuilder(requireContext())
        .setTitle(R.string.dialog_title_cancel_booking)
        .setSingleChoiceItems(reasons, selected) { _, which -> selected = which }
        .setPositiveButton(R.string.action_yes_cancel) { _, _ -> submitCancel(bookingId, reasons[selected], onCancelled) }
        .setNegativeButton(R.string.action_keep_booking, null)
        .show()
}

private fun Fragment.submitCancel(bookingId: String, reason: String, onCancelled: () -> Unit) {
    val appContext = requireContext().applicationContext
    viewLifecycleOwner.lifecycleScope.launch {
        try {
            val response = OrderRepository().cancelFarmerBooking(bookingId, reason)
            if (response.isSuccessful) {
                Toast.makeText(appContext, R.string.msg_booking_cancelled, Toast.LENGTH_SHORT).show()
                onCancelled()
            } else {
                val msg = runCatching { JSONObject(response.errorBody()?.string().orEmpty()).optString("message") }
                    .getOrNull()?.takeIf { it.isNotBlank() } ?: appContext.getString(R.string.msg_cancel_failed)
                Toast.makeText(appContext, msg, Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(appContext, R.string.msg_cancel_failed, Toast.LENGTH_LONG).show()
        }
    }
}
