package com.darhub.darhubpilot.data.model

// Mirrors the JSON structure
data class PilotRequest(
    val requestId: String,
    val farmerName: String,
    val date: String,
    val location: String,
    val status: String
)