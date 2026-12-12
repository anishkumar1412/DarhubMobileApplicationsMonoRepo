package com.darhub.darhubfarmer.data.repository

import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData
import java.util.concurrent.ConcurrentHashMap

/**
 * The booking detail the API returns, kept in memory so a screen can show what it already has at once and then
 * refresh it. One shared copy means the detail, daily-work and invoice screens always agree.
 */
object BookingDetailStore {

    private val cache = ConcurrentHashMap<String, FarmerBookingDetailData>()
    private val repository by lazy { OrderRepository() }

    fun get(bookingId: String?): FarmerBookingDetailData? = bookingId?.let { cache[it] }

    /** Fetches the latest detail from the server. Returns it, or the cached copy (possibly null) if the call fails. */
    suspend fun refresh(bookingId: String): FarmerBookingDetailData? {
        return try {
            val response = repository.getFarmerBookingDetail(bookingId)
            val detail = response.body()?.data
            if (response.isSuccessful && detail != null) {
                cache[bookingId] = detail
                detail
            } else {
                cache[bookingId]
            }
        } catch (_: Exception) {
            cache[bookingId]
        }
    }

    fun clear() = cache.clear()
}
