package com.darhub.darhubfarmer.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import com.darhub.darhubfarmer.R

/** Copies the FULL booking id (screens only display the short form). */
fun copyBookingId(context: Context, fullBookingId: String?) {
    if (fullBookingId.isNullOrBlank()) return
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Booking ID", fullBookingId))
    Toast.makeText(context, context.getString(R.string.msg_booking_id_copied), Toast.LENGTH_SHORT).show()
}
