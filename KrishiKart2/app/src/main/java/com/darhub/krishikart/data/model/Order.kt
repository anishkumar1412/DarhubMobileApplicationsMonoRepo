package com.darhub.krishikart.data.model

data class Order(
    val id: String,
    val date: String,
    val time: String,
    val status: OrderStatus,
    val items: List<CartItem>,
    val totalAmount: Int,
    val subtotal: Int = 0,
    val deliveryCharges: Int = 0,
    val discountAmount: Int = 0,
    val paymentStatus: String,
    val paymentMethod: String = "UPI",
    val deliveryInfo: String,
    val courierPartner: String? = null,
    val trackingId: String? = null,
    val shippedDate: String? = null,
    val deliveredDate: String? = null,
    val cancelledDate: String? = null,
    val rating: Float? = null,
    val expectedDeliveryRange: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null
)

enum class OrderStatus {
    TO_PAY, PROCESSING, SHIPPED, DELIVERED, CANCELLED
}
