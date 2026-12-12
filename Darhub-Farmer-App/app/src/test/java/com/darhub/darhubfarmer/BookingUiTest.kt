package com.darhub.darhubfarmer

import com.darhub.darhubfarmer.data.network.models.BookingDayLog
import com.darhub.darhubfarmer.utils.BookingUi
import org.junit.Assert.assertEquals
import org.junit.Test

class BookingUiTest {

    @Test fun uuidBecomesShortId() =
        assertEquals("#07CA5AAC", BookingUi.shortId("07ca5aac-0b5a-4a0a-9a6e-0123456789ab"))

    @Test fun shortLegacyIdsAreKept() = assertEquals("DRN-217-A", BookingUi.shortId("DRN-217-A"))

    @Test fun missingIdIsDash() = assertEquals("-", BookingUi.shortId(null))

    @Test fun oneDayBookingShowsOneDate() {
        assertEquals("05 Oct 2026", BookingUi.dateRange("2026-10-05", "2026-10-05", 1))
        assertEquals("1 working day", BookingUi.daysLabel(1))
    }

    @Test fun multiDayBookingShowsWindow() {
        assertEquals("04 Oct - 06 Oct 2026", BookingUi.dateRange("2026-10-04", "2026-10-06", 3))
        assertEquals("3 working days", BookingUi.daysLabel(3))
    }

    @Test fun timeIsTakenFromBackendTimestamp() =
        assertEquals("06:37 pm", BookingUi.timeOf("04 Oct 2026, 06:37 pm"))

    @Test fun productsAreCompacted() =
        assertEquals("Urea, NPK", BookingUi.compactProducts("Urea 50 Bottle (1 L), NPK 25 Bag (1 KG)"))

    @Test fun amountPrefersNumber() {
        assertEquals("8 Kg", BookingUi.amountOrText(8.0, "Kg", "Urea"))
        assertEquals("Urea", BookingUi.amountOrText(null, "Kg", "Urea"))
        assertEquals("-", BookingUi.amountOrText(null, "Kg", null))
    }

    @Test fun rupeesUseIndianGrouping() = assertEquals("₹1,00,000", BookingUi.rupees(100000.0))

    @Test fun currentDayIsRunningThenNextPending() {
        val logs = listOf(
            BookingDayLog(dayNumber = 1, dayStatus = "completed"),
            BookingDayLog(dayNumber = 2, dayStatus = "confirmed")
        )
        assertEquals(2, BookingUi.currentDay(logs))
        assertEquals(1, BookingUi.currentDay(emptyList()))
    }
}
