package com.darhub.darhubpilot.data.mapper

import com.darhub.darhubpilot.data.model.FertilizerInput
import org.junit.Assert.*
import org.junit.Test

class WorkFormatsTest {

    @Test fun `date formats`() {
        assertEquals("04/10/2026", WorkFormats.ddMMyyyy("2026-10-04"))
        assertEquals("Oct 04, 2026", WorkFormats.monthDayYear("2026-10-04"))
        assertEquals("04 Oct", WorkFormats.dayMonth("2026-10-04"))
        assertEquals("-", WorkFormats.ddMMyyyy(null))
    }

    @Test fun `clock time is shown in India time`() {
        // 12:32 UTC is 18:02 in India
        assertEquals("06:02 PM", WorkFormats.clockTimeIst("2026-10-04T12:32:46.532Z"))
        assertNull(WorkFormats.clockTimeIst(null))
        assertNull(WorkFormats.clockTimeIst("garbage"))
    }

    @Test fun `rupees are grouped and whole`() {
        // (lakh grouping such as 1,00,000 comes from Android's locale data; a desktop JVM prints 100,000, so it is not asserted here)
        assertEquals("22,500", WorkFormats.rupees(22500.0))
        assertEquals("20,000", WorkFormats.rupees(20000.0))
        assertEquals("0", WorkFormats.rupees(null))
    }

    @Test fun `short booking id`() {
        assertEquals("#07CA5AAC", displayId("07ca5aac-7002-4b30-8b66-2f012ab34a32"))
        assertEquals("DRN-115", displayId("DRN-115"))
    }

    // ---- fertilizers travel in one backend text field ----

    @Test fun `chemicals round-trip through the backend text field`() {
        val items = listOf(FertilizerInput("Urea", "50", "Bottle", "1 L"), FertilizerInput("NPK 19:19:19", "25.5", "Bag", "1 KG"))
        val text = ChemicalFormat.encode(items)
        assertEquals("Urea 50 Bottle (1 L), NPK 19:19:19 25.5 Bag (1 KG)", text)
        assertEquals(items, ChemicalFormat.decode(text))
    }

    @Test fun `empty chemicals encode to null and decode to empty`() {
        assertNull(ChemicalFormat.encode(emptyList()))
        assertTrue(ChemicalFormat.decode(null).isEmpty())
        assertTrue(ChemicalFormat.decode("  ").isEmpty())
    }

    @Test fun `text written by someone else is still shown`() {
        val decoded = ChemicalFormat.decode("2 bags of urea")
        assertEquals("2 bags of urea", decoded.single().name)
    }

    @Test fun `packaging with spaces survives`() {
        val items = listOf(FertilizerInput("Neem oil", "3", "Spray bottle", "500 ml"))
        assertEquals(items, ChemicalFormat.decode(ChemicalFormat.encode(items)))
    }

    @Test fun `cash note round-trips and is absent when zero`() {
        assertEquals("Cash collected: ₹600", CashNote.encode(600.0))
        assertEquals(600.0, CashNote.decode("Cash collected: ₹600"), 0.0)
        assertEquals(450.5, CashNote.decode(CashNote.encode(450.5)), 0.0)
        assertNull(CashNote.encode(0.0))
        assertEquals(0.0, CashNote.decode("wind picked up"), 0.0)
        assertEquals(0.0, CashNote.decode(null), 0.0)
    }
}
