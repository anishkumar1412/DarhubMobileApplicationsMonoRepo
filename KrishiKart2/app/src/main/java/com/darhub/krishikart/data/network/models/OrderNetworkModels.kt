package com.darhub.krishikart.data.network.models

import com.darhub.krishikart.R
import com.darhub.krishikart.data.model.CartItem
import com.darhub.krishikart.data.model.Order
import com.darhub.krishikart.data.model.OrderStatus
import com.darhub.krishikart.ui.util.ProductImageMapper
import com.google.gson.annotations.SerializedName
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Item element in POST /api/orders/create request payload
 */
data class CreateOrderItemRequest(
    // The exact product + size. The server takes the price from this, not from the app.
    @SerializedName("inventory_id")
    val inventoryId: Int? = null,

    @SerializedName("product_name")
    val productName: String,

    @SerializedName("size")
    val size: String,

    @SerializedName("unit_price")
    val unitPrice: Double,

    @SerializedName("quantity")
    val quantity: Int
)

/**
 * Request payload for POST /api/orders/create
 */
data class CreateOrderRequest(
    @SerializedName("customer_name")
    val customerName: String,

    @SerializedName("customer_phone")
    val customerPhone: String,

    @SerializedName("customer_email")
    val customerEmail: String? = null,

    @SerializedName("delivery_address")
    val deliveryAddress: String,

    @SerializedName("landmark")
    val landmark: String? = null,

    @SerializedName("city_or_village")
    val cityOrVillage: String,

    @SerializedName("district")
    val district: String,

    @SerializedName("state")
    val state: String,

    @SerializedName("pincode")
    val pincode: String,

    @SerializedName("payment_method")
    val paymentMethod: String? = "COD",

    @SerializedName("delivery_charges")
    val deliveryCharges: Double? = 0.0,

    @SerializedName("discount_amount")
    val discountAmount: Double? = 0.0,

    @SerializedName("notes")
    val notes: String? = null,

    @SerializedName("items")
    val items: List<CreateOrderItemRequest>
)

/**
 * Single item element in order response
 */
data class ApiOrderItem(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("product_name")
    val productName: String? = null,

    @SerializedName("size")
    val size: String? = null,

    @SerializedName("unit_price")
    val unitPrice: String? = null,

    @SerializedName("quantity")
    val quantity: Int? = null,

    @SerializedName("total_price")
    val totalPrice: String? = null
)

/**
 * Single Order object returned by Alkab's Order API
 */
data class ApiOrderData(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("user_id")
    val userId: String? = null,

    @SerializedName("customer_name")
    val customerName: String? = null,

    @SerializedName("customer_phone")
    val customerPhone: String? = null,

    @SerializedName("customer_email")
    val customerEmail: String? = null,

    @SerializedName("delivery_address")
    val deliveryAddress: String? = null,

    @SerializedName("landmark")
    val landmark: String? = null,

    @SerializedName("city_or_village")
    val cityOrVillage: String? = null,

    @SerializedName("district")
    val district: String? = null,

    @SerializedName("state")
    val state: String? = null,

    @SerializedName("pincode")
    val pincode: String? = null,

    @SerializedName("total_items")
    val totalItems: Int? = null,

    @SerializedName("subtotal")
    val subtotal: String? = null,

    @SerializedName("delivery_charges")
    val deliveryCharges: String? = null,

    @SerializedName("discount_amount")
    val discountAmount: String? = null,

    @SerializedName("total_amount")
    val totalAmount: String? = null,

    @SerializedName("payment_method")
    val paymentMethod: String? = null,

    @SerializedName("payment_status")
    val paymentStatus: String? = null,

    @SerializedName("order_status")
    val orderStatus: String? = null,

    @SerializedName("created_on")
    val createdOn: String? = null,

    @SerializedName("cancelled_on")
    val cancelledOn: String? = null,

    @SerializedName("items")
    val items: List<ApiOrderItem>? = null
) {
    /**
     * Maps [ApiOrderData] from backend server response to UI [Order] model.
     */
    fun toOrder(): Order {
        val parsedSubtotal = subtotal?.toDoubleOrNull()?.toInt()
            ?: items?.sumOf { (it.unitPrice?.toDoubleOrNull()?.toInt() ?: 0) * (it.quantity ?: 1) }
            ?: 0

        val parsedDelivery = deliveryCharges?.toDoubleOrNull()?.toInt() ?: if (parsedSubtotal >= 500) 0 else 60
        val parsedDiscount = discountAmount?.toDoubleOrNull()?.toInt() ?: 0

        val parsedTotalAmount = totalAmount?.toDoubleOrNull()?.toInt()
            ?: (parsedSubtotal + parsedDelivery - parsedDiscount).coerceAtLeast(0)

        val mappedStatus = when (orderStatus?.uppercase(Locale.ROOT)) {
            "PAYMENT_PENDING" -> OrderStatus.TO_PAY
            "PLACED", "PENDING", "TO_PAY" -> OrderStatus.PROCESSING
            "PROCESSING" -> OrderStatus.PROCESSING
            "SHIPPED" -> OrderStatus.SHIPPED
            "DELIVERED" -> OrderStatus.DELIVERED
            "CANCELLED" -> OrderStatus.CANCELLED
            else -> OrderStatus.PROCESSING
        }

        var formattedDate = "Today"
        var formattedTime = "12:00 PM"
        var formattedCancelledDate: String? = null

        if (!createdOn.isNullOrEmpty()) {
            try {
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                val dateObj = isoFormat.parse(createdOn)
                if (dateObj != null) {
                    val dateOut = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
                    val timeOut = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    formattedDate = dateOut.format(dateObj)
                    formattedTime = timeOut.format(dateObj)
                }
            } catch (e: Exception) {
                // Fallback
            }
        }

        if (!cancelledOn.isNullOrEmpty()) {
            try {
                val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                isoFormat.timeZone = TimeZone.getTimeZone("UTC")
                val dateObj = isoFormat.parse(cancelledOn)
                if (dateObj != null) {
                    val dateOut = SimpleDateFormat("dd MMM, yyyy", Locale.getDefault())
                    val timeOut = SimpleDateFormat("hh:mm a", Locale.getDefault())
                    formattedCancelledDate = "${dateOut.format(dateObj)} | ${timeOut.format(dateObj)}"
                }
            } catch (e: Exception) {
                formattedCancelledDate = cancelledOn
            }
        }

        val mappedCartItems = items?.map { item ->
            val pName = item.productName ?: "Agricultural Item"
            val uPrice = item.unitPrice?.toDoubleOrNull()?.toInt() ?: 100
            CartItem(
                id = item.id?.toString() ?: pName,
                name = pName,
                category = "Agricultural Product",
                size = item.size ?: "Standard",
                price = uPrice,
                oldPrice = (uPrice * 1.15).toInt(),
                discount = false,
                discountText = "10% OFF",
                quantity = item.quantity ?: 1,
                imageResId = ProductImageMapper.getImageResForProduct(pName)
            )
        } ?: emptyList()

        val fullDeliveryStr = listOfNotNull(deliveryAddress, cityOrVillage, district, state, pincode)
            .filter { it.isNotBlank() }
            .joinToString(", ")

        return Order(
            id = orderId ?: id?.toString() ?: "ORD-${System.currentTimeMillis()}",
            date = formattedDate,
            time = formattedTime,
            status = mappedStatus,
            items = mappedCartItems,
            totalAmount = parsedTotalAmount,
            subtotal = if (parsedSubtotal > 0) parsedSubtotal else parsedTotalAmount,
            deliveryCharges = parsedDelivery,
            discountAmount = 0,
            paymentStatus = paymentStatus ?: "Pending",
            paymentMethod = paymentMethod ?: "UPI",
            deliveryInfo = if (fullDeliveryStr.isNotEmpty()) "Delivery to: $fullDeliveryStr" else "Delivery in progress",
            courierPartner = null,
            trackingId = orderId ?: id?.toString(),
            cancelledDate = formattedCancelledDate,
            customerName = customerName,
            customerPhone = customerPhone
        )
    }
}

/**
 * Response model for POST /api/orders/create
 */
data class CreateOrderResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("data")
    val data: ApiOrderData? = null,

    @SerializedName("error")
    val error: String? = null
)

/**
 * Response model for GET /api/orders/my-orders
 */
data class GetMyOrdersResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("count")
    val count: Int? = null,

    @SerializedName("data")
    val data: List<ApiOrderData>? = null,

    @SerializedName("error")
    val error: String? = null
)

/**
 * Request payload for POST /api/orders/cancel/:order_id
 */
data class CancelOrderRequest(
    @SerializedName("reason")
    val reason: String? = "Cancelled by customer"
)

/**
 * Data element in CancelOrderResponse
 */
data class CancelOrderData(
    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("order_status")
    val orderStatus: String? = null,
    
    @SerializedName("cancelled_reason")
    val cancelledReason: String? = null
)

/**
 * Response model for POST /api/orders/cancel/:order_id
 */
data class CancelOrderResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("message")
    val message: String? = null,
    
    @SerializedName("data")
    val data: CancelOrderData? = null
)

/**
 * Shipping details for an order item
 */
data class ApiShippingDetail(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("order_item_id")
    val orderItemId: Int? = null,

    @SerializedName("courier_partner")
    val courierPartner: String? = null,

    @SerializedName("tracking_id")
    val trackingId: String? = null,

    @SerializedName("vehicle_no")
    val vehicleNo: String? = null,

    @SerializedName("booking_date")
    val bookingDate: String? = null,

    @SerializedName("expected_delivery_date")
    val expectedDeliveryDate: String? = null,

    @SerializedName("item_status")
    val itemStatus: String? = null
)

/**
 * Live tracking timeline event for an order item
 */
data class ApiLiveTrackingEvent(
    @SerializedName("id")
    val id: Int? = null,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("order_item_id")
    val orderItemId: Int? = null,

    @SerializedName("tracking_status")
    val trackingStatus: String? = null,

    @SerializedName("tracking_status_date")
    val trackingStatusDate: String? = null,

    @SerializedName("tracking_status_loc")
    val trackingStatusLoc: String? = null
)

/**
 * Item element in tracking response
 */
data class ApiTrackingItem(
    @SerializedName("order_item_id")
    val orderItemId: Int? = null,

    @SerializedName("product_id")
    val productId: String? = null,

    @SerializedName("product_name")
    val productName: String? = null,

    @SerializedName("size")
    val size: String? = null,

    @SerializedName("quantity")
    val quantity: Int? = null,

    @SerializedName("unit_price")
    val unitPrice: String? = null,

    @SerializedName("total_price")
    val totalPrice: String? = null,

    @SerializedName("item_status")
    val itemStatus: String? = null,

    @SerializedName("shipping_detail")
    val shippingDetail: ApiShippingDetail? = null,

    @SerializedName("live_tracking")
    val liveTracking: List<ApiLiveTrackingEvent>? = null
)

/**
 * Response model for GET /api/orders/tracking/:order_id and /api/orders/track/:order_id
 */
data class ApiOrderTrackingResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("order_status")
    val orderStatus: String? = null,

    @SerializedName("payment_status")
    val paymentStatus: String? = null,

    @SerializedName("payment_method")
    val paymentMethod: String? = null,

    @SerializedName("total_amount")
    val totalAmount: String? = null,

    @SerializedName("customer_name")
    val customerName: String? = null,

    @SerializedName("customer_phone")
    val customerPhone: String? = null,

    @SerializedName("delivery_address")
    val deliveryAddress: String? = null,

    @SerializedName("items")
    val items: List<ApiTrackingItem>? = null,

    @SerializedName("count")
    val count: Int? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("error")
    val error: String? = null
) {
    /**
     * Maps [ApiOrderTrackingResponse] to UI [Order] model using real backend data.
     */
    fun toOrder(): Order {
        val parsedTotal = totalAmount?.toDoubleOrNull()?.toInt() ?: 0
        val mappedStatus = when (orderStatus?.uppercase(Locale.ROOT)) {
            "PAYMENT_PENDING" -> OrderStatus.TO_PAY
            "PLACED", "PENDING", "TO_PAY" -> OrderStatus.PROCESSING
            "PROCESSING" -> OrderStatus.PROCESSING
            "SHIPPED" -> OrderStatus.SHIPPED
            "DELIVERED" -> OrderStatus.DELIVERED
            "CANCELLED" -> OrderStatus.CANCELLED
            else -> OrderStatus.PROCESSING
        }

        val firstItem = items?.firstOrNull()
        val shipping = firstItem?.shippingDetail
        val allLocs = firstItem?.liveTracking?.mapNotNull { it.trackingStatusLoc }?.joinToString(" ") ?: ""

        var courier = shipping?.courierPartner
        if (courier.isNullOrBlank()) {
            courier = when {
                allLocs.contains("BlueDart", ignoreCase = true) -> "BlueDart"
                allLocs.contains("Delhivery", ignoreCase = true) -> "Delhivery"
                allLocs.contains("FedEx", ignoreCase = true) -> "FedEx"
                allLocs.contains("DTDC", ignoreCase = true) -> "DTDC"
                else -> null
            }
        }

        var tId = shipping?.trackingId
        if (tId.isNullOrBlank() || tId == orderId) {
            val awbMatch = Regex("AWB:\\s*([A-Za-z0-9_-]+)", RegexOption.IGNORE_CASE).find(allLocs)
            if (awbMatch != null) {
                tId = awbMatch.groupValues[1]
            } else {
                tId = orderId
            }
        }

        val expDate = shipping?.expectedDeliveryDate
        val bookedDate = shipping?.bookingDate?.take(10)

        val mappedCartItems = items?.map { item ->
            val pName = item.productName ?: "Agricultural Item"
            val uPrice = item.unitPrice?.toDoubleOrNull()?.toInt() ?: 100
            CartItem(
                id = item.orderItemId?.toString() ?: item.productId ?: pName,
                name = pName,
                category = "Agricultural Product",
                size = item.size ?: "Standard",
                price = uPrice,
                oldPrice = (uPrice * 1.15).toInt(),
                discount = false,
                discountText = "10% OFF",
                quantity = item.quantity ?: 1,
                imageResId = ProductImageMapper.getImageResForProduct(pName),
                itemStatus = item.itemStatus ?: item.shippingDetail?.itemStatus
            )
        } ?: emptyList()

        val calculatedSubtotal = mappedCartItems.sumOf { it.price * it.quantity }
        val parsedSubtotal = if (calculatedSubtotal > 0) calculatedSubtotal else parsedTotal
        val parsedDelivery = if (parsedSubtotal >= 500) 0 else 60
        val finalTotal = (parsedSubtotal + parsedDelivery).coerceAtLeast(0)

        return Order(
            id = orderId ?: "ORD-00000",
            date = bookedDate ?: "Today",
            time = "12:00 PM",
            status = mappedStatus,
            items = mappedCartItems,
            totalAmount = finalTotal,
            subtotal = parsedSubtotal,
            deliveryCharges = parsedDelivery,
            discountAmount = 0,
            paymentStatus = paymentStatus ?: "Paid",
            paymentMethod = paymentMethod ?: "UPI",
            deliveryInfo = deliveryAddress ?: "Delivery in progress",
            courierPartner = courier,
            trackingId = tId,
            expectedDeliveryRange = expDate,
            customerName = customerName,
            customerPhone = customerPhone
        )
    }
}

/**
 * Response model for GET /api/orders/tracking/:order_id/item/:order_item_id
 */
data class ApiSpecificItemTrackingResponse(
    @SerializedName("success")
    val success: Boolean,

    @SerializedName("order_id")
    val orderId: String? = null,

    @SerializedName("order_item_id")
    val orderItemId: Int? = null,

    @SerializedName("item")
    val item: ApiTrackingItem? = null,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("error")
    val error: String? = null
)

