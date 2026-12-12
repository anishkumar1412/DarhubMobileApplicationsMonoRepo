package com.darhub.krishikart.data.network.models

import com.google.gson.annotations.SerializedName

/** POST /api/payments/create-order */
data class CreatePaymentOrderRequest(
    @SerializedName("order_id") val orderId: String
)

data class PaymentPrefill(
    @SerializedName("name") val name: String? = null,
    @SerializedName("contact") val contact: String? = null,
    @SerializedName("email") val email: String? = null
)

/** Everything Razorpay Checkout needs. The amount is decided by the server, in paise. */
data class PaymentOrderData(
    @SerializedName("key_id") val keyId: String,
    @SerializedName("razorpay_order_id") val razorpayOrderId: String,
    @SerializedName("amount") val amount: Int,
    @SerializedName("currency") val currency: String,
    @SerializedName("order_id") val orderId: String,
    @SerializedName("prefill") val prefill: PaymentPrefill? = null
)

/** POST /api/payments/verify: the signed result from Checkout */
data class VerifyPaymentRequest(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("razorpay_payment_id") val paymentId: String,
    @SerializedName("razorpay_order_id") val razorpayOrderId: String,
    @SerializedName("razorpay_signature") val signature: String
)

data class PaymentStatusData(
    @SerializedName("order_id") val orderId: String,
    @SerializedName("payment_status") val paymentStatus: String,
    @SerializedName("order_status") val orderStatus: String
)

data class PaymentResponse<T>(
    @SerializedName("success") val success: Boolean,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null
)
