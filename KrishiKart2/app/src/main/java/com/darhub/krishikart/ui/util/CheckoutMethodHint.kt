package com.darhub.krishikart.ui.util

/** Maps a screen's option label to Razorpay Checkout's preselected method. */
fun checkoutMethodHint(label: String): String? = when (label) {
    "UPI" -> "upi"
    "Credit / Debit Card" -> "card"
    "Net Banking" -> "netbanking"
    "Wallet" -> "wallet"
    else -> null
}
