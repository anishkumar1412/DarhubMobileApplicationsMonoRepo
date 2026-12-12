package com.darhub.darhubfarmer.data.repository

import com.darhub.darhubfarmer.data.network.RetrofitClient
import com.darhub.darhubfarmer.data.network.stableIdempotencyKey
import com.darhub.darhubfarmer.data.network.models.*
import retrofit2.Response

class OrderRepository {

    private val apiService = RetrofitClient.apiService

    // --- Locations ---

    suspend fun getStates(): Response<List<StateModel>> {
        return apiService.getStates()
    }

    suspend fun getDistricts(stateId: Int): Response<List<DistrictModel>> {
        return apiService.getDistricts(stateId)
    }

    suspend fun getBlocks(districtId: Int): Response<List<BlockModel>> {
        return apiService.getBlocks(districtId)
    }

    suspend fun getPanchayats(blockId: Int): Response<List<PanchayatModel>> {
        return apiService.getPanchayats(blockId)
    }

    suspend fun matchLocation(state: String?, district: String?, places: List<String>): Response<MatchedLocation> {
        return apiService.matchLocation(state, district, places.joinToString("|").ifEmpty { null })
    }

    // --- Crops ---

    suspend fun getCrops(): Response<CropListResponse> {
        return apiService.getCrops()
    }

    // --- Availability ---

    suspend fun checkDroneAvailability(stateId: Int, districtId: Int, blockId: Int): Response<DroneAvailabilityResponse> {
        val request = DroneAvailabilityRequest(stateId, districtId, blockId)
        return apiService.checkDroneAvailability(request)
    }

    // --- Order Lifecycle ---

    /** [idempotencyKey]: the same key for every retry of this booking (see IdempotencyKeyHolder). */
    suspend fun createOrder(request: CreateOrderRequest, idempotencyKey: String): Response<CreateOrderResponse> {
        return apiService.createOrder(request, idempotencyKey)
    }

    suspend fun quoteOrder(request: QuoteRequest): Response<QuoteResponse> = apiService.quoteOrder(request)

    suspend fun verifyOrderOtp(bookingId: String, otp: String): Response<VerifyOrderOtpResponse> {
        val request = VerifyOrderOtpRequest(bookingId, otp)
        return apiService.verifyOrderOtp(request)
    }

    suspend fun filterOrders(userId: Int): Response<FilterOrderResponse> {
        val request = FilterOrderRequest(userId)
        return apiService.filterOrders(request)
    }

    // --- Farmer Bookings APIs (FARMER_BOOKINGS_API.md) ---

    suspend fun getBookingStatuses(): Response<BookingStatusesResponse> {
        return apiService.getBookingStatuses()
    }

    suspend fun getFarmerBookings(status: String? = null, page: Int = 1, limit: Int = 10): Response<FarmerBookingsListResponse> {
        return apiService.getFarmerBookings(status = status, page = page, limit = limit)
    }

    suspend fun getBookingsSyncVersion(): Response<BookingSyncVersionResponse> {
        return apiService.getBookingsSyncVersion()
    }

    suspend fun getFarmerBookingDetail(bookingId: String): Response<FarmerBookingDetailResponse> {
        return apiService.getFarmerBookingDetail(bookingId)
    }

    suspend fun cancelFarmerBooking(bookingId: String, reason: String): Response<ApiResponse<Unit>> {
        // A booking is cancelled once: a retry of the same cancellation gets the first answer back
        return apiService.cancelFarmerBooking(bookingId, CancelBookingRequest(reason), stableIdempotencyKey("cancel", bookingId, reason))
    }

    suspend fun rescheduleFarmerBooking(bookingId: String, newDate: String, newTimeWindow: String): Response<ApiResponse<Unit>> {
        return apiService.rescheduleFarmerBooking(bookingId, RescheduleBookingRequest(newDate, newTimeWindow))
    }

    suspend fun rateFarmerBooking(bookingId: String, rating: Int): Response<ApiResponse<Unit>> {
        return apiService.rateFarmerBooking(bookingId, RateBookingRequest(rating))
    }
}
