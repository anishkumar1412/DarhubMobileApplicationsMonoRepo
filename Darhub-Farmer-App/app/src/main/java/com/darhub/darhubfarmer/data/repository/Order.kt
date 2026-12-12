package com.darhub.darhubfarmer.data.repository

import java.util.UUID

/**
 * Represents a drone spraying booking/order.
 */
data class Order(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: String,
    val time: String,
    val location: String,
    val pilotName: String,
    val droneName: String,
    val totalAmount: String,
    val paymentStatus: String,
    val orderStatus: OrderStatus,
    // Real booking facts from the API (defaults keep the sample orders and older callers working)
    val numOfDays: Int = 1,
    val completedDays: Int = 0,
    val progressPercent: Int = 0,
    val totalAcres: Double? = null,
    val createdAt: String? = null,
    /** When the booking last changed status: "Completed on ..." / "Cancelled on ..." */
    val statusUpdatedAt: String? = null,
    val cancellationReason: String? = null
)

// Enum to strictly manage the different states a tab can represent
enum class OrderStatus {
    UPCOMING, ONGOING, COMPLETED, CANCELLED, PENDING, ALL
}

/**
 * Represents a payment transaction record.
 */
data class TransactionModel(
    val title: String, 
    val idText: String, 
    val idIcon: Int, 
    val date: String,
    val amount: String, 
    val status: String, 
    val statusColor: String, 
    val statusIcon: Int,
    val imageRes: Int, 
    val isWallet: Boolean, 
    val paymentMethod: String, 
    val downloadText: String, 
    val progress: Int,
    val originalAmount: String = "", 
    val refundDate: String = "", 
    val requestedDate: String = "", 
    val approvedDate: String = "", 
    val refundedDate: String = "",
    val cancellationFee: String = "", 
    val refundAmount: String = "", 
    val cancelReason: String = "", 
    val cancelledOn: String = ""
)