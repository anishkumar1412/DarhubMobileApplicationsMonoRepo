package com.darhub.darhubpilot.data.mapper

import com.darhub.darhubpilot.data.model.*
import org.junit.Assert.*
import org.junit.Test

class AssignmentMapperTest {

    private fun day(n: Int, date: String, status: String, canStart: Boolean = false, canEnd: Boolean = false, acres: Double = 0.0, work: WorkDetails? = null) =
        AssignmentDay(logId = 100 + n, dayNumber = n, date = date, dayStatus = status, canStart = canStart, canEnd = canEnd, acresCompleted = acres, workDetails = work)

    private fun assignment(
        request: String = "PENDING", mission: String? = null, days: List<AssignmentDay> = listOf(day(1, "2026-10-04", "scheduled"), day(2, "2026-10-05", "scheduled")),
        paid: Boolean = false, decline: String? = null
    ) = Assignment(
        bookingId = "07ca5aac-7002-4b30-8b66-2f012ab34a32", orderStatus = "WAITING_FOR_CONFIRMATION",
        requestStatus = request, missionState = mission, cropName = "Cotton", landInAcres = 10.0, totalPrice = 20000.0, isPaid = paid,
        startDate = days.firstOrNull()?.date, endDate = days.lastOrNull()?.date, numOfDays = days.size,
        farmer = AssignmentFarmer("Ravi Kumar", "9876543210"),
        address = AssignmentAddress(village = "Hingna", districtName = "Nagpur", full = "Main Road, Hingna, Nagpur, Maharashtra, 440016"),
        drone = AssignmentDrone(7, "Agras T40", "T40"), declineReason = decline, days = days
    )

    // ---------- requests ----------

    @Test fun `pending request maps with crop, acres, price, dates and address`() {
        val r = AssignmentMapper.toRequest(assignment())!!
        assertEquals(RequestState.PENDING, r.state)
        assertEquals("Cotton", r.cropName)
        assertEquals(10.0, r.farmAreaAcres, 0.0)
        assertEquals(20000.0, r.totalCost, 0.0)
        assertEquals("04/10/2026 - 05/10/2026", r.scheduledDate)
        assertEquals("2 working days", r.timeSlot)
        assertEquals("Ravi Kumar", r.farmerName)
        assertTrue(r.fullAddress.contains("Hingna"))
        assertEquals("📍 Hingna, Nagpur", r.distance)
    }

    @Test fun `single day request shows one date`() {
        val r = AssignmentMapper.toRequest(assignment(days = listOf(day(1, "2026-10-04", "scheduled"))))!!
        assertEquals("04/10/2026", r.scheduledDate)
        assertEquals("1 working day", r.timeSlot)
    }

    @Test fun `request states follow the pilot's answer`() {
        assertEquals(RequestState.ACCEPTED, AssignmentMapper.toRequest(assignment("ACCEPTED", "UPCOMING"))!!.state)
        val declined = AssignmentMapper.toRequest(assignment("DECLINED", decline = "Drone under maintenance"))!!
        assertEquals(RequestState.DECLINED, declined.state)
        assertEquals("Drone under maintenance", declined.declineReason)
    }

    @Test fun `a cancelled booking is not a request any more`() {
        assertNull(AssignmentMapper.toRequest(assignment("CANCELLED", "CANCELLED")))
    }

    // ---------- orders ----------

    @Test fun `a new unanswered day on an accepted booking is both a request and an order the pilot can still start`() {
        // the admin added day 3 after the pilot accepted days 1-2: the backend reports PENDING + UPCOMING
        val a = assignment(
            request = "PENDING", mission = "UPCOMING",
            days = listOf(day(1, "2026-10-04", "confirmed", canStart = true), day(2, "2026-10-05", "confirmed"), day(3, "2026-10-06", "scheduled"))
        )
        assertEquals(RequestState.PENDING, AssignmentMapper.toRequest(a)!!.state)
        assertEquals(OrderType.UPCOMING, AssignmentMapper.toOrder(a)!!.cardType)
        assertEquals("2026-10-04", AssignmentMapper.startableDay(a)!!.date)
    }

    @Test fun `a running day stays endable while another day is awaiting an answer`() {
        val a = assignment(
            request = "PENDING", mission = "ACTIVE",
            days = listOf(day(1, "2026-10-04", "started", canEnd = true), day(2, "2026-10-05", "scheduled"))
        )
        assertEquals(OrderType.ACTIVE, AssignmentMapper.toOrder(a)!!.cardType)
        assertEquals(101, AssignmentMapper.runningDay(a)!!.logId)
    }

    @Test fun `a request that is not accepted yet is not an order`() {
        assertNull(AssignmentMapper.toOrder(assignment("PENDING")))
        assertNull(AssignmentMapper.toOrder(assignment("DECLINED")))
    }

    @Test fun `mission states map to order tabs`() {
        fun type(m: String) = AssignmentMapper.toOrder(assignment("ACCEPTED", m))!!.cardType
        assertEquals(OrderType.UPCOMING, type("UPCOMING"))
        assertEquals(OrderType.ACTIVE, type("ACTIVE"))
        assertEquals(OrderType.PENDING, type("PENDING_VERIFICATION"))
        assertEquals(OrderType.COMPLETED, type("COMPLETED"))
        assertEquals(OrderType.CANCELLED, type("CANCELLED"))
    }

    @Test fun `order card carries title, client, area and payout`() {
        val o = AssignmentMapper.toOrder(assignment("ACCEPTED", "UPCOMING"))!!
        assertEquals("Cotton Spraying", o.categoryTitle)
        assertEquals("Ravi Kumar", o.clientName)
        assertEquals("10 Acres", o.fieldArea)
        assertEquals("₹20,000", o.payoutAmount)
        assertEquals("Hingna, Nagpur", o.location)
    }

    @Test fun `cancelled orders pay nothing`() {
        assertEquals("₹0", AssignmentMapper.toOrder(assignment("CANCELLED", "CANCELLED"))!!.payoutAmount)
    }

    @Test fun `status text explains what is next`() {
        val ready = assignment("ACCEPTED", "UPCOMING", listOf(day(1, "2026-10-04", "confirmed", canStart = true), day(2, "2026-10-05", "confirmed")))
        assertEquals("Ready to start today", AssignmentMapper.toOrder(ready)!!.detailedStatus)

        val later = assignment("ACCEPTED", "UPCOMING", listOf(day(1, "2026-10-09", "confirmed")))
        assertEquals("Next work day: 09 Oct", AssignmentMapper.toOrder(later)!!.detailedStatus)

        val active = assignment("ACCEPTED", "ACTIVE", listOf(day(1, "2026-10-04", "completed"), day(2, "2026-10-05", "started", canEnd = true)))
        assertEquals("Spraying in progress (Day 2 of 2)", AssignmentMapper.toOrder(active)!!.detailedStatus)
    }

    // ---------- mission briefing ----------

    @Test fun `mission detail aggregates finished days`() {
        val a = assignment("ACCEPTED", "UPCOMING", listOf(day(1, "2026-10-04", "completed", acres = 6.0), day(2, "2026-10-05", "confirmed")))
        val m = AssignmentMapper.toMissionDetail(a, "Anil Kumar")
        assertEquals(MissionState.UPCOMING, m.missionState)
        assertEquals(10.0, m.totalAreaAcres, 0.0)
        assertEquals(6.0, m.completedAreaAcres, 0.0)
        assertEquals("Anil Kumar", m.pilotName)
        assertEquals("Agras T40", m.droneId)
        assertEquals(20000.0, m.outstandingBalance, 0.0)
        assertEquals(listOf(PastDailyLogSummary("Oct 04, 2026", "Cotton", 6.0)), m.pastLogs)
    }

    @Test fun `nothing is outstanding once paid or completed`() {
        assertEquals(0.0, AssignmentMapper.toMissionDetail(assignment("ACCEPTED", "UPCOMING", paid = true), "p").outstandingBalance, 0.0)
        assertEquals(0.0, AssignmentMapper.toMissionDetail(assignment("ACCEPTED", "COMPLETED"), "p").outstandingBalance, 0.0)
    }

    @Test fun `active mission exposes today's workspace`() {
        val a = assignment("ACCEPTED", "ACTIVE", listOf(day(1, "2026-10-04", "started", canEnd = true)))
        val m = AssignmentMapper.toMissionDetail(a, "p")
        assertEquals(MissionState.IN_PROGRESS, m.missionState)
        assertNotNull(m.todayWorkspace)
    }

    @Test fun `startable and running days are found`() {
        val a = assignment("ACCEPTED", "UPCOMING", listOf(day(1, "2026-10-04", "completed"), day(2, "2026-10-05", "confirmed", canStart = true), day(3, "2026-10-06", "confirmed")))
        assertEquals(102, AssignmentMapper.startableDay(a)?.logId)
        assertNull(AssignmentMapper.runningDay(a))

        val running = assignment("ACCEPTED", "ACTIVE", listOf(day(1, "2026-10-04", "started", canEnd = true)))
        assertEquals(101, AssignmentMapper.runningDay(running)?.logId)
        assertNull(AssignmentMapper.startableDay(running))
    }

    @Test fun `a finished day becomes a read-only log with chemicals and cash`() {
        val d = day(1, "2026-10-04", "completed", acres = 5.0, work = WorkDetails("5", "Urea 50 Bottle (1 L)", null, "40", "Cash collected: ₹600"))
        val log = AssignmentMapper.toDailyLog(d)
        assertEquals("Oct 04, 2026", log.logDate)
        assertEquals(TimelineStep.LOG_SUBMITTED, log.currentTimelineStep)
        assertEquals(5.0, log.acresCoveredToday, 0.0)
        assertEquals("Urea", log.fertilizersAdded.single().name)
        assertEquals(600.0, log.cashCollectedToday, 0.0)
    }

    @Test fun `day timeline is built from the recorded times`() {
        val d = day(1, "2026-10-04", "completed").copy(startedAt = "2026-10-04T03:30:00.000Z", endedAt = "2026-10-04T06:00:00.000Z")
        val events = AssignmentMapper.timelineOf(d)
        assertEquals(listOf("09:00 AM", "11:30 AM"), events.map { it.first })
        assertTrue(AssignmentMapper.timelineOf(day(1, "2026-10-04", "confirmed")).isEmpty())
    }

    // ---------- home numbers ----------

    @Test fun `summary counts finished days that match, sharing the booking value per day`() {
        val a = assignment("ACCEPTED", "UPCOMING", listOf(day(1, "2026-10-04", "completed", acres = 5.0), day(2, "2026-10-05", "confirmed")))
        val today = AssignmentMapper.summary(listOf(a)) { it == "2026-10-04" }
        assertEquals(1, today.completedCount)
        assertEquals(5.0, today.acreage, 0.0)
        assertEquals(10000.0, today.totalAmount, 0.0)                         // 20000 over 2 days

        val none = AssignmentMapper.summary(listOf(a)) { it == "2026-10-05" }  // not finished yet
        assertEquals(0, none.completedCount)
    }
}
