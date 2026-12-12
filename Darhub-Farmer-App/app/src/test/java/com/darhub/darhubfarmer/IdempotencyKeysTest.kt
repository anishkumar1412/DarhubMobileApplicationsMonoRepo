package com.darhub.darhubfarmer

import com.darhub.darhubfarmer.data.network.IdempotencyKeyHolder
import com.darhub.darhubfarmer.data.network.models.CreateOrderRequest
import com.darhub.darhubfarmer.data.network.models.OrderAddress
import com.darhub.darhubfarmer.data.network.models.OrderFarmerDetails
import com.darhub.darhubfarmer.data.network.stableIdempotencyKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdempotencyKeysTest {

    private fun order(acres: Double = 3.0) = CreateOrderRequest(
        startDate = "2026-11-10", cropTypeId = 2, landInAcres = acres, price = 4500.0, tax = 225.0,
        totalPrice = 4725.0, discount = 0.0, userId = 7,
        farmerDetails = OrderFarmerDetails("Ramesh", "9000000101", "r@example.com"),
        address = OrderAddress(state = 34, district = 103, block = 57, village = "Moraiya", address1 = "Farm", address2 = null),
    )

    @Test
    fun `the same booking sent again (a retry) reuses its key`() {
        val keys = IdempotencyKeyHolder()
        // a new request object with the same content, as BookStep3 builds on every tap
        assertEquals(keys.keyFor(order()), keys.keyFor(order()))
    }

    @Test
    fun `a changed booking gets a new key`() {
        val keys = IdempotencyKeyHolder()
        assertNotEquals(keys.keyFor(order(3.0)), keys.keyFor(order(4.0)))
    }

    @Test
    fun `after a successful booking the same details make a new booking`() {
        val keys = IdempotencyKeyHolder()
        val first = keys.keyFor(order())
        keys.clear()
        assertNotEquals(first, keys.keyFor(order()))
    }

    @Test
    fun `keys are UUIDs the server accepts`() {
        val key = IdempotencyKeyHolder().keyFor(order())
        assertTrue(key, Regex("^[A-Za-z0-9_.:-]{8,255}$").matches(key))
    }

    @Test
    fun `cancelling the same booking for the same reason always uses the same key`() {
        assertEquals(stableIdempotencyKey("cancel", "b-1", "Bad weather"), stableIdempotencyKey("cancel", "b-1", "Bad weather"))
        assertNotEquals(stableIdempotencyKey("cancel", "b-1", "Bad weather"), stableIdempotencyKey("cancel", "b-2", "Bad weather"))
        assertNotEquals(stableIdempotencyKey("cancel", "b-1", "Bad weather"), stableIdempotencyKey("cancel", "b-1", "Other"))
    }
}
