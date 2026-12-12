package com.darhub.darhubpilot.data.model

import com.google.gson.annotations.SerializedName

/**
 * Shapes of the backend's pilot work endpoints (api/pilot/work/...).
 * One [Assignment] is one booking as seen by the logged-in pilot.
 */

// GET api/pilot/work/assignments
data class AssignmentsResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("assignments") val assignments: List<Assignment> = emptyList()
)

// GET api/pilot/work/assignments/{booking_id}
data class AssignmentDetailResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("assignment") val assignment: Assignment? = null
)

data class Assignment(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("order_status") val orderStatus: String? = null,
    /** What the pilot has answered: PENDING | ACCEPTED | DECLINED | CANCELLED */
    @SerializedName("request_status") val requestStatus: String = "PENDING",
    /** Only once accepted: UPCOMING | ACTIVE | PENDING_VERIFICATION | COMPLETED | CANCELLED */
    @SerializedName("mission_state") val missionState: String? = null,
    /** Work can only be accepted on its own day: true when a day dated today still waits for the pilot's answer */
    @SerializedName("can_accept_today") val canAcceptToday: Boolean = false,
    @SerializedName("next_accept_date") val nextAcceptDate: String? = null,
    @SerializedName("crop_name") val cropName: String? = null,
    @SerializedName("land_in_acers") val landInAcres: Double = 0.0,
    @SerializedName("total_price") val totalPrice: Double? = null,
    @SerializedName("is_paid") val isPaid: Boolean = false,
    @SerializedName("start_date") val startDate: String? = null,   // YYYY-MM-DD
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("num_of_days") val numOfDays: Int = 0,
    @SerializedName("farmer") val farmer: AssignmentFarmer = AssignmentFarmer(),
    @SerializedName("address") val address: AssignmentAddress? = null,
    @SerializedName("drone") val drone: AssignmentDrone? = null,
    @SerializedName("co_pilot") val coPilot: AssignmentPerson? = null,
    @SerializedName("decline_reason") val declineReason: String? = null,
    @SerializedName("counts") val counts: AssignmentCounts = AssignmentCounts(),
    @SerializedName("days") val days: List<AssignmentDay> = emptyList(),
    @SerializedName("timeline") val timeline: List<TimelineEntry>? = null
)

data class AssignmentFarmer(
    @SerializedName("name") val name: String? = null,
    /** Shared by the backend only after the pilot has accepted. */
    @SerializedName("phone") val phone: String? = null
)

data class AssignmentAddress(
    @SerializedName("lane_1") val lane1: String? = null,
    @SerializedName("lane_2") val lane2: String? = null,
    @SerializedName("village") val village: String? = null,
    @SerializedName("pincode") val pincode: String? = null,
    @SerializedName("state_name") val stateName: String? = null,
    @SerializedName("district_name") val districtName: String? = null,
    @SerializedName("block_name") val blockName: String? = null,
    @SerializedName("full") val full: String? = null
)

data class AssignmentDrone(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("model") val model: String? = null
)

data class AssignmentPerson(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("name") val name: String? = null,
    @SerializedName("phone") val phone: String? = null
)

data class AssignmentCounts(
    @SerializedName("total_days") val totalDays: Int = 0,
    @SerializedName("pending_days") val pendingDays: Int = 0,
    @SerializedName("confirmed_days") val confirmedDays: Int = 0,
    @SerializedName("started_days") val startedDays: Int = 0,
    @SerializedName("completed_days") val completedDays: Int = 0,
    @SerializedName("declined_days") val declinedDays: Int = 0
)

data class AssignmentDay(
    @SerializedName("log_id") val logId: Int = 0,
    @SerializedName("day_number") val dayNumber: Int = 0,
    @SerializedName("date") val date: String = "",                  // YYYY-MM-DD
    /** scheduled | confirmed | started | completed | declined */
    @SerializedName("day_status") val dayStatus: String = "scheduled",
    @SerializedName("is_today") val isToday: Boolean = false,
    @SerializedName("can_start") val canStart: Boolean = false,
    @SerializedName("can_end") val canEnd: Boolean = false,
    @SerializedName("acres_completed") val acresCompleted: Double = 0.0,
    @SerializedName("started_at") val startedAt: String? = null,
    @SerializedName("ended_at") val endedAt: String? = null,
    @SerializedName("decline_reason") val declineReason: String? = null,
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("work_details") val workDetails: WorkDetails? = null,
    @SerializedName("land_image_url") val landImageUrl: String? = null
)

data class WorkDetails(
    @SerializedName("completed_acres") val completedAcres: String? = null,
    @SerializedName("fertilizer_used") val fertilizerUsed: String? = null,
    @SerializedName("pesticide_used") val pesticideUsed: String? = null,
    @SerializedName("water_used") val waterUsed: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("cash_collected") val cashCollected: Double? = null
)

data class TimelineEntry(
    @SerializedName("status") val status: String? = null,
    @SerializedName("remarks") val remarks: String? = null,
    @SerializedName("at") val at: String? = null
)

// POST api/pilot/work/confirm-assignment
data class AcceptRequest(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("accept_all") val acceptAll: Boolean = true
)

// POST api/pilot/work/reject-assignment
data class RejectRequest(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("dates") val dates: List<String>? = null
)

// POST api/pilot/work/start-day
data class StartDayRequest(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("working_date") val workingDate: String
)

// POST api/pilot/work/update-work  and  api/pilot/work/end-day (same fields)
data class WorkDayRequest(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("working_date") val workingDate: String,
    @SerializedName("completed_acres") val completedAcres: Double? = null,
    @SerializedName("fertilizer_used") val fertilizerUsed: String? = null,
    @SerializedName("pesticide_used") val pesticideUsed: String? = null,
    @SerializedName("water_used") val waterUsed: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("cash_collected") val cashCollected: Double? = null
)

/** Generic answer of the action endpoints: {"success":..,"message":..} (extra fields are ignored). */
data class WorkActionResponse(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null
)
