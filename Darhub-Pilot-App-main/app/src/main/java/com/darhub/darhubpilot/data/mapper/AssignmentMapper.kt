package com.darhub.darhubpilot.data.mapper

import com.darhub.darhubpilot.data.model.ActiveDailyLog
import com.darhub.darhubpilot.data.model.Assignment
import com.darhub.darhubpilot.data.model.AssignmentDay
import com.darhub.darhubpilot.data.model.AvailableRequest
import com.darhub.darhubpilot.data.model.MissionOrder
import com.darhub.darhubpilot.data.model.MissionState
import com.darhub.darhubpilot.data.model.OrderType
import com.darhub.darhubpilot.data.model.PastDailyLogSummary
import com.darhub.darhubpilot.data.model.PilotMissionDetail
import com.darhub.darhubpilot.data.model.RequestState
import com.darhub.darhubpilot.data.model.TimelineStep

/** A short, readable id for a booking (the real id is a 36-character UUID). */
fun displayId(bookingId: String): String =
    if (bookingId.length > 12) "#" + bookingId.take(8).uppercase() else bookingId

/**
 * Turns what the backend sends ([Assignment]) into the models the existing screens already draw.
 * Pure functions: no Android, no network.
 */
object AssignmentMapper {

    // ── Requests: the pilot's answer to a booking (New / Accepted / Declined tabs) ──

    fun toRequest(a: Assignment): AvailableRequest? {
        val state = when (a.requestStatus) {
            "PENDING" -> RequestState.PENDING
            "ACCEPTED" -> RequestState.ACCEPTED
            "DECLINED" -> RequestState.DECLINED
            else -> return null // CANCELLED bookings are not requests any more
        }
        val crop = a.cropName ?: "Crop"
        return AvailableRequest(
            requestId = a.bookingId,
            cropName = crop,
            farmAreaAcres = a.landInAcres,
            scheduledDate = dateRange(a),
            timeSlot = daysSummary(a),
            fullAddress = a.address?.full?.takeIf { it.isNotBlank() } ?: "Address not available",
            totalCost = a.totalPrice ?: 0.0,
            farmerName = a.farmer.name ?: "Farmer",
            distance = "📍 " + (listOfNotNull(a.address?.village, a.address?.districtName).joinToString(", ").ifEmpty { "Location not available" }),
            state = state,
            declineReason = a.declineReason,
            canAcceptToday = a.canAcceptToday,
            nextAcceptDate = a.nextAcceptDate
        )
    }

    // ── Orders: accepted work (Upcoming / Ongoing / Pending / Completed / Cancelled tabs) ──

    fun toOrder(a: Assignment): MissionOrder? {
        val type = when (a.missionState) {
            "UPCOMING" -> OrderType.UPCOMING
            "ACTIVE" -> OrderType.ACTIVE
            "PENDING_VERIFICATION" -> OrderType.PENDING
            "COMPLETED" -> OrderType.COMPLETED
            "CANCELLED" -> OrderType.CANCELLED
            else -> return null // not accepted yet: it is still a request
        }
        val crop = a.cropName ?: "Crop"
        val price = "₹" + WorkFormats.rupees(a.totalPrice)
        return MissionOrder(
            orderId = a.bookingId,
            date = WorkFormats.ddMMyyyy(a.startDate),
            categoryTitle = "$crop Spraying",
            clientName = a.farmer.name ?: "Farmer",
            location = listOfNotNull(a.address?.village, a.address?.districtName).joinToString(", ").ifEmpty { "-" },
            cropDetails = "$crop • $price",
            fieldArea = "${trim(a.landInAcres)} Acres",
            droneStatus = a.drone?.name,
            detailedStatus = statusText(a, type),
            payoutAmount = if (type == OrderType.CANCELLED) "₹0" else price,
            cardType = type
        )
    }

    private fun statusText(a: Assignment, type: OrderType): String = when (type) {
        OrderType.ACTIVE -> {
            val day = a.days.firstOrNull { it.dayStatus == "started" }
            "Spraying in progress (Day ${day?.dayNumber ?: 1} of ${a.numOfDays})"
        }
        OrderType.UPCOMING -> {
            val next = a.days.firstOrNull { it.dayStatus == "confirmed" }
            when {
                next == null -> "Accepted"
                next.canStart -> "Ready to start today"
                else -> "Next work day: ${WorkFormats.dayMonth(next.date)}"
            }
        }
        OrderType.PENDING -> "Work finished - awaiting verification"
        OrderType.COMPLETED -> "Mission completed"
        OrderType.CANCELLED -> "Cancelled"
    }

    // ── Mission briefing screen ─────────────────────────────────────────────────

    fun toMissionDetail(a: Assignment, pilotName: String): PilotMissionDetail {
        val state = when (a.missionState) {
            "ACTIVE" -> MissionState.IN_PROGRESS
            "PENDING_VERIFICATION" -> MissionState.PENDING_VERIFICATION
            "COMPLETED" -> MissionState.COMPLETED
            "CANCELLED" -> MissionState.CANCELLED
            else -> MissionState.UPCOMING
        }
        val crop = a.cropName ?: "Crop"
        val completedAcres = a.days.filter { it.dayStatus == "completed" }.sumOf { it.acresCompleted }
        val total = a.totalPrice ?: 0.0
        val startedDay = a.days.firstOrNull { it.dayStatus == "started" }

        return PilotMissionDetail(
            missionId = a.bookingId,
            cropName = crop,
            totalAreaAcres = a.landInAcres,
            completedAreaAcres = completedAcres,
            serviceLocation = a.address?.full ?: "-",
            pilotName = pilotName,
            coPilotName = a.coPilot?.name,
            droneId = a.drone?.name ?: a.drone?.let { "#${it.id}" } ?: "-",
            bookingDate = WorkFormats.ddMMyyyy(a.startDate),
            completionDate = WorkFormats.ddMMyyyy(a.endDate),
            durationDays = a.numOfDays,
            totalAmount = total,
            outstandingBalance = if (a.isPaid || state == MissionState.COMPLETED) 0.0 else total,
            missionState = state,
            todayWorkspace = if (state == MissionState.IN_PROGRESS && startedDay != null) toDailyLog(startedDay, step = TimelineStep.NOT_STARTED) else null,
            pastLogs = a.days.filter { it.dayStatus == "completed" }
                .map { PastDailyLogSummary(WorkFormats.monthDayYear(it.date), crop, it.acresCompleted) }
        )
    }

    /** The day the pilot can start right now (confirmed, and today or earlier), if any. */
    fun startableDay(a: Assignment): AssignmentDay? = a.days.firstOrNull { it.canStart }

    /** The day currently running, if any. */
    fun runningDay(a: Assignment): AssignmentDay? = a.days.firstOrNull { it.canEnd }

    // ── One working day ─────────────────────────────────────────────────────────

    fun toDailyLog(day: AssignmentDay, step: TimelineStep = TimelineStep.LOG_SUBMITTED): ActiveDailyLog =
        ActiveDailyLog(
            logDate = WorkFormats.monthDayYear(day.date),
            currentTimelineStep = step,
            acresCoveredToday = day.acresCompleted,
            fertilizersAdded = ChemicalFormat.decode(day.workDetails?.fertilizerUsed).toMutableList(),
            cashCollectedToday = CashNote.decode(day.workDetails?.notes),
            fieldImageProofPath = day.landImageUrl,
            isLocationShared = false
        )

    /** Clock events of one day, taken from the times the backend recorded. */
    fun timelineOf(day: AssignmentDay): List<Pair<String, String>> = buildList {
        WorkFormats.clockTimeIst(day.startedAt)?.let { add(it to "Pilot started the working day.") }
        WorkFormats.clockTimeIst(day.endedAt)?.let { add(it to "Work finished. Daily log submitted.") }
    }

    // ── Home screen numbers ─────────────────────────────────────────────────────

    data class Summary(val completedCount: Int, val acreage: Double, val totalAmount: Double)

    /**
     * Finished working days on [date] (YYYY-MM-DD) or in the month that starts with [monthPrefix] (YYYY-MM).
     * The amount is the booking value shared out per working day: the backend has no per-day earnings.
     */
    fun summary(assignments: List<Assignment>, matches: (String) -> Boolean): Summary {
        var count = 0
        var acres = 0.0
        var amount = 0.0
        for (a in assignments) {
            val perDay = (a.totalPrice ?: 0.0) / a.numOfDays.coerceAtLeast(1)
            for (d in a.days) {
                if (d.dayStatus == "completed" && matches(d.date)) {
                    count++
                    acres += d.acresCompleted
                    amount += perDay
                }
            }
        }
        return Summary(count, acres, amount)
    }

    // ── helpers ────────────────────────────────────────────────────────────────

    private fun dateRange(a: Assignment): String =
        if (a.startDate == a.endDate || a.endDate == null) WorkFormats.ddMMyyyy(a.startDate)
        else "${WorkFormats.ddMMyyyy(a.startDate)} - ${WorkFormats.ddMMyyyy(a.endDate)}"

    private fun daysSummary(a: Assignment): String =
        if (a.numOfDays <= 1) "1 working day" else "${a.numOfDays} working days"

    private fun trim(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
}
