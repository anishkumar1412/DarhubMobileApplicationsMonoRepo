package com.darhub.darhubfarmer.ui.home.booking

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.darhub.darhubfarmer.data.network.IdempotencyKeyHolder
import com.darhub.darhubfarmer.data.network.models.*
import com.darhub.darhubfarmer.data.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class BookingViewModel : ViewModel() {

    private companion object {
        const val MAX_IN_PROGRESS_WAITS = 6
    }

    private val repository = OrderRepository()

    // --- Crops & Pricing ---
    private val _crops = MutableLiveData<List<CropModel>>()
    val crops: LiveData<List<CropModel>> = _crops

    // --- Availability ---
    private val _availability = MutableLiveData<DroneAvailabilityResponse?>()
    val availability: LiveData<DroneAvailabilityResponse?> = _availability

    // --- Order Lifecycle ---
    private val _createOrderResponse = MutableLiveData<CreateOrderResponse?>()
    val createOrderResponse: LiveData<CreateOrderResponse?> = _createOrderResponse

    private val _verifyOtpResponse = MutableLiveData<VerifyOrderOtpResponse?>()
    val verifyOtpResponse: LiveData<VerifyOrderOtpResponse?> = _verifyOtpResponse

    // --- Error State ---
    private val _error = MutableLiveData<String?>()
    val error: LiveData<String?> = _error

    // --- Server price quote ---
    private val _quote = MutableLiveData<QuoteResponse?>()
    val quote: LiveData<QuoteResponse?> = _quote
    private var quoteJob: Job? = null

    /** Asks the server what this booking costs. The screens show only what comes back; nothing is calculated here. */
    fun requestQuote(cropId: Int, acres: Double, startDate: String?) {
        quoteJob?.cancel()
        _quote.value = null
        if (cropId == 0 || acres <= 0.0) return
        quoteJob = viewModelScope.launch {
            try {
                val response = repository.quoteOrder(QuoteRequest(cropId, acres, startDate))
                if (response.isSuccessful) _quote.postValue(response.body())
                else _error.postValue(serverMessage(response) ?: "Could not get the price")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.postValue(e.message ?: "Network error")
            }
        }
    }

    fun fetchCrops() {
        viewModelScope.launch {
            try {
                val response = repository.getCrops()
                if (response.isSuccessful) _crops.postValue(response.body()?.data)
                else _error.postValue("Failed to fetch crops")
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    /** Takes the ids explicitly (from LocationPickerView.selection): there is no hidden "last selected" state. */
    fun checkAvailability(sId: Int, dId: Int, bId: Int) {
        if (sId == 0 || dId == 0 || bId == 0) return

        viewModelScope.launch {
            try {
                val response = repository.checkDroneAvailability(sId, dId, bId)
                if (response.isSuccessful) _availability.postValue(response.body())
                else _error.postValue("Failed to check availability")
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }

    // Same key for every retry of the same booking: if the first attempt reached the server but the answer was lost
    // (timeout, dropped connection, server waking up), the retry returns that booking instead of making a second one.
    private val orderKeys = IdempotencyKeyHolder()
    private var createOrderJob: Job? = null

    fun createOrder(request: CreateOrderRequest) {
        if (createOrderJob?.isActive == true) return          // a second tap while the first is still running
        val key = orderKeys.keyFor(request)
        createOrderJob = viewModelScope.launch {
            try {
                var response = repository.createOrder(request, key)
                var errorJson = errorJsonOf(response)            // an error body can be read only once
                // The same booking is still being created (an earlier attempt is running): wait and ask again
                var waits = 0
                while (response.code() == 409 && errorJson?.optString("code") == "IDEMPOTENCY_REQUEST_IN_PROGRESS" &&
                    waits < MAX_IN_PROGRESS_WAITS
                ) {
                    val seconds = response.headers()["Retry-After"]?.toLongOrNull() ?: 2L
                    delay(seconds.coerceIn(1L, 5L) * 1000)
                    waits++
                    response = repository.createOrder(request, key)
                    errorJson = errorJsonOf(response)
                }
                if (response.isSuccessful) {
                    orderKeys.clear()                            // the next booking is a new one
                    _createOrderResponse.postValue(response.body())
                } else {
                    _error.postValue(messageOf(errorJson) ?: "Failed to create order")
                }
            } catch (e: Exception) {
                // The key is kept: tapping Confirm again safely retries the same booking
                _error.postValue(e.message ?: "Network error")
            }
        }
    }

    private fun errorJsonOf(response: retrofit2.Response<*>): org.json.JSONObject? =
        if (response.isSuccessful) null
        else try {
            org.json.JSONObject(response.errorBody()?.string().orEmpty())
        } catch (_: Exception) {
            null
        }

    private fun messageOf(json: org.json.JSONObject?): String? =
        json?.optString("error")?.ifEmpty { json.optString("message") }?.ifEmpty { null }

    /** Called once the screen has acted on the response, so it is not replayed on a re-observe. */
    fun consumeCreateOrderResponse() {
        _createOrderResponse.value = null
    }

    /** The backend explains validation failures ("start_date cannot be in the past"); show that. */
    private fun serverMessage(response: retrofit2.Response<*>): String? = messageOf(errorJsonOf(response))

    fun verifyOtp(bookingId: String, otp: String) {
        viewModelScope.launch {
            try {
                val response = repository.verifyOrderOtp(bookingId, otp)
                if (response.isSuccessful) _verifyOtpResponse.postValue(response.body())
                else _error.postValue(serverMessage(response) ?: "OTP verification failed")
            } catch (e: Exception) {
                _error.postValue(e.message)
            }
        }
    }
}
