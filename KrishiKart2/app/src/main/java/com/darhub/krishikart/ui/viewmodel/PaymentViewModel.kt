package com.darhub.krishikart.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.darhub.krishikart.data.network.RetrofitClient
import com.darhub.krishikart.data.network.models.CreatePaymentOrderRequest
import com.darhub.krishikart.data.network.models.PaymentOrderData
import com.darhub.krishikart.data.network.models.PaymentStatusData
import com.darhub.krishikart.data.network.models.VerifyPaymentRequest
import com.darhub.krishikart.ui.util.SessionManager
import com.google.gson.JsonParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import retrofit2.Response

sealed interface PaymentState {
    data object Idle : PaymentState
    data object Starting : PaymentState
    data class Ready(val data: PaymentOrderData, val method: String?) : PaymentState
    data object CheckoutOpen : PaymentState
    data object Confirming : PaymentState
    data class Paid(val orderId: String) : PaymentState
    data class Processing(val orderId: String) : PaymentState
    data class NotPaid(val orderId: String, val method: String?, val message: String) : PaymentState
}

/**
 * The app never decides that something is paid. It shows success only when OUR SERVER says PAID.
 * The order id is saved on the phone before Checkout opens, so a killed app can recover.
 */
class PaymentViewModel(application: Application) : AndroidViewModel(application) {

    private val api = RetrofitClient.instance
    private val session = SessionManager(application)

    private val _state = MutableLiveData<PaymentState>(PaymentState.Idle)
    val state: LiveData<PaymentState> = _state

    private var method: String? = null

    /** `preferredMethod` is only a hint for Checkout: "upi", "card", "netbanking" or "wallet". */
    fun pay(orderId: String, preferredMethod: String? = null) {
        val current = _state.value
        if (current is PaymentState.Starting || current is PaymentState.Confirming ||
            current is PaymentState.CheckoutOpen
        ) return // no double payments
        method = preferredMethod
        _state.value = PaymentState.Starting
        viewModelScope.launch {
            try {
                val response = api.createPaymentOrder(CreatePaymentOrderRequest(orderId))
                val data = response.body()?.data
                if (response.isSuccessful && data != null) {
                    session.savePendingPayment(data.orderId)
                    _state.value = PaymentState.Ready(data, preferredMethod)
                } else {
                    _state.value = PaymentState.NotPaid(orderId, method, errorOf(response))
                }
            } catch (e: Exception) {
                _state.value = PaymentState.NotPaid(orderId, method, "Network error. Please try again.")
            }
        }
    }

    fun checkoutOpened() {
        _state.value = PaymentState.CheckoutOpen
    }

    fun onCheckoutSuccess(paymentId: String?, razorpayOrderId: String?, signature: String?) {
        val orderId = session.getPendingPayment() ?: return
        _state.value = PaymentState.Confirming
        viewModelScope.launch {
            var status: PaymentStatusData? = null
            if (paymentId != null && razorpayOrderId != null && signature != null) {
                status = try {
                    api.verifyPayment(VerifyPaymentRequest(orderId, paymentId, razorpayOrderId, signature))
                        .body()?.data
                } catch (e: Exception) {
                    null // the webhook or the server's own check will still record it
                }
            }
            if (status?.paymentStatus != "PAID") status = poll(orderId, attempts = 10) ?: status
            finish(orderId, status, checkoutSucceeded = true)
        }
    }

    fun onCheckoutError() {
        val orderId = session.getPendingPayment() ?: return
        _state.value = PaymentState.Confirming
        // An error here does NOT prove no money was taken: ask the server first.
        viewModelScope.launch { finish(orderId, poll(orderId, attempts = 2), checkoutSucceeded = false) }
    }

    /** Called when the app starts: did a payment finish while we were closed? */
    fun checkPendingPayment() {
        val orderId = session.getPendingPayment() ?: return
        if (_state.value != PaymentState.Idle) return
        viewModelScope.launch {
            val status = fetchStatus(orderId) ?: return@launch
            when {
                status.paymentStatus == "PAID" -> finish(orderId, status, checkoutSucceeded = true)
                status.orderStatus == "CANCELLED" -> session.savePendingPayment(null)
            }
        }
    }

    fun consume() {
        _state.value = PaymentState.Idle
    }

    private suspend fun fetchStatus(orderId: String): PaymentStatusData? = try {
        api.getPaymentStatus(orderId).body()?.data
    } catch (e: Exception) {
        null
    }

    private suspend fun poll(orderId: String, attempts: Int): PaymentStatusData? {
        var last: PaymentStatusData? = null
        repeat(attempts) {
            delay(3000)
            last = fetchStatus(orderId) ?: last
            if (last?.paymentStatus == "PAID" || last?.orderStatus == "CANCELLED") return last
        }
        return last
    }

    private fun finish(orderId: String, status: PaymentStatusData?, checkoutSucceeded: Boolean) {
        _state.value = when {
            status?.paymentStatus == "PAID" -> {
                session.savePendingPayment(null)
                PaymentState.Paid(orderId)
            }
            status?.orderStatus == "CANCELLED" -> {
                session.savePendingPayment(null)
                PaymentState.NotPaid(orderId, method, "This order was cancelled. Any money taken will be refunded.")
            }
            checkoutSucceeded -> PaymentState.Processing(orderId)
            else -> PaymentState.NotPaid(
                orderId, method,
                "Payment was not completed. If money was taken, your order will update automatically or you will be refunded."
            )
        }
    }

    private fun errorOf(response: Response<*>): String = try {
        JsonParser.parseString(response.errorBody()?.string()).asJsonObject.get("message").asString
    } catch (e: Exception) {
        "Could not start the payment (HTTP ${response.code()})"
    }
}
