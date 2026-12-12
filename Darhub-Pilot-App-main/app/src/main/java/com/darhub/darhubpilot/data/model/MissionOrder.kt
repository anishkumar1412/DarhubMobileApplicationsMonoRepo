package com.darhub.darhubpilot.data.model

data class MissionOrder(
    val orderId: String,
    val date: String,
    val categoryTitle: String,
    val clientName: String,
    val location: String,
    val cropDetails: String,
    val fieldArea: String?,
    val droneStatus: String?,
    val detailedStatus: String,
    val payoutAmount: String?,
    val cardType: OrderType
)

enum class OrderType {
    ACTIVE, UPCOMING, PENDING, COMPLETED, CANCELLED // <-- The missing CANCELLED state!
}