package com.darhub.darhubpilot.data.model

// Defines the strict states a request can be in
enum class RequestState {
    PENDING,
    ACCEPTED,
    DECLINED
}

// Represents the data for a job a pilot can accept
data class AvailableRequest(
    val requestId: String,

    // --- NEW: Granular Fields matching the Farmer's Booking App ---
    val cropName: String,         // e.g., "Rice"
    val farmAreaAcres: Double,    // e.g., 1.0
    val scheduledDate: String,    // e.g., "22/05/2026"
    val timeSlot: String,         // e.g., "Early Morning (06:00 AM - 09:00 AM)"
    val fullAddress: String,      // e.g., "Itkur, Georai, Beed, Maharashtra, 431127"
    val totalCost: Double,        // e.g., 300.0
    val farmerName: String,       // e.g., "Rajesh Kumar"

    // Original required fields
    val distance: String,
    var state: RequestState = RequestState.PENDING,
    var declineReason: String? = null,
    // Work is accepted on its own day only: Accept is enabled just when a day dated today waits for an answer
    val canAcceptToday: Boolean = true,
    val nextAcceptDate: String? = null
) {
    // --- CRITICAL FIX: Computed properties ---
    // By calculating these on the fly, we don't break your RequestAdapter or Home Screen!
    val jobDetails: String
        get() = "$cropName Spraying • ₹${totalCost.toInt()}"

    val statusText: String
        get() = if (state == RequestState.PENDING) "Status: *PILOT DISPATCH Required" else "Status: ${state.name}"
}