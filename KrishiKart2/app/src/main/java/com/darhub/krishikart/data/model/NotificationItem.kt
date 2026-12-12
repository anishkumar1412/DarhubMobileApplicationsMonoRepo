package com.darhub.krishikart.data.model

data class NotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val time: String,
    val type: NotificationType,
    val isUnread: Boolean = false,
    val hasThumbnails: Boolean = false,
    val sectionHeader: String? = null,
    val orderId: String? = null,
    val statusLabel: String? = null,
    val extraThumbnails: Int = 0,
    val offerLabel1: String? = null,
    val offerLabel2: String? = null,
    val cartItems: List<CartItem>? = null
)

enum class NotificationType {
    SHIPPED, OFFER, DELIVERED, PRICE_DROP, WELCOME, OUT_FOR_DELIVERY, CONFIRMED, 
    FREE_DELIVERY_OFFER, WEEKEND_SALE, GARDEN_SALE, MEMBER_OFFER, REFER_EARN,
    PRODUCT_LAUNCH, DELIVERY_UPDATE, APP_UPDATE, FESTIVAL_SALE, SUSTAINABILITY, SECURITY, THANK_YOU
}
