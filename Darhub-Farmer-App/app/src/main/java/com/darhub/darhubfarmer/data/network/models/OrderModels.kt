package com.darhub.darhubfarmer.data.network.models

import com.darhub.darhubfarmer.data.repository.Order
import com.darhub.darhubfarmer.utils.BookingUi
import com.darhub.darhubfarmer.data.repository.OrderStatus
import com.google.gson.annotations.SerializedName

// --- Crops & Pricing ---

data class CropModel(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("price_per_acre") val pricePerAcre: Double
)

data class CropListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<CropModel>
)

// --- Drone Availability ---

data class DroneAvailabilityRequest(
    @SerializedName("state") val stateId: Int,
    @SerializedName("district") val districtId: Int,
    @SerializedName("block") val blockId: Int
)

data class DroneAvailabilityResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("total_drones") val totalDrones: Int,
    @SerializedName("calendar_data") val calendarData: Map<String, DayAvailability>
)

data class DayAvailability(
    @SerializedName("blocked") val blocked: Boolean,
    @SerializedName("available_count") val availableCount: Int,
    @SerializedName("total_drones") val totalDrones: Int
)

// --- Create Order ---

data class CreateOrderRequest(
    @SerializedName("start_date") val startDate: String,
    @SerializedName("crop_type_id") val cropTypeId: Int,
    @SerializedName("land_in_acers") val landInAcres: Double,
    // No price / tax / discount / user here on purpose: the server calculates the amount and knows who is logged in.
    @SerializedName("address") val address: OrderAddress
)

// --- Price quote (POST order/quote): the only source of the amounts the booking screens show ---

data class QuoteRequest(
    @SerializedName("crop_type_id") val cropTypeId: Int,
    @SerializedName("land_in_acers") val landInAcres: Double,
    @SerializedName("start_date") val startDate: String? = null
)

data class QuoteResponse(
    @SerializedName("rate_per_acre") val ratePerAcre: Double,
    @SerializedName("land_in_acers") val landInAcres: Double,
    @SerializedName("num_of_days") val numOfDays: Int,
    @SerializedName("price") val price: Double,
    @SerializedName("tax") val tax: Double,
    @SerializedName("discount") val discount: Double,
    @SerializedName("total_price") val totalPrice: Double,
    @SerializedName("tax_rate") val taxRate: Double,
    @SerializedName("start_date_problem") val startDateProblem: String? = null
)

data class OrderFarmerDetails(
    @SerializedName("name") val name: String,
    @SerializedName("mobile") val mobile: String,
    @SerializedName("email") val email: String
)

data class OrderAddress(
    @SerializedName("state") val state: Int,
    @SerializedName("district") val district: Int,
    @SerializedName("block") val block: Int,
    @SerializedName("village") val village: String,
    @SerializedName("address1") val address1: String,
    @SerializedName("address2") val address2: String?,
    @SerializedName("pincode") val pincode: String? = null
)

data class CreateOrderResponse(
    @SerializedName("message") val message: String,
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("order_status") val orderStatus: String? = null,
    // false: the booking is already confirmed (logged-in farmer), no OTP step. null: older server, assume OTP.
    @SerializedName("otp_required") val otpRequired: Boolean? = null,
    // what the server actually stored: these are the amounts the farmer is shown after booking
    @SerializedName("price") val price: Double? = null,
    @SerializedName("tax") val tax: Double? = null,
    @SerializedName("total_price") val totalPrice: Double? = null,
    @SerializedName("dev_otp") val devOtp: String? = null
)

// --- Verify Order OTP ---

data class VerifyOrderOtpRequest(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("otp") val otp: String
)

data class VerifyOrderOtpResponse(
    @SerializedName("message") val message: String,
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("order_status") val orderStatus: String
)

// --- Filter Order ---

data class FilterOrderRequest(
    @SerializedName("user_id") val userId: Int
)

data class FilterOrderResponse(
    @SerializedName("success") val success: Boolean? = true,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: List<BackendOrderItem>? = null,
    @SerializedName("orders") val orders: List<BackendOrderItem>? = null
)

data class BackendOrderItem(
    @SerializedName("id") val id: String? = null,
    @SerializedName("_id") val mongoId: String? = null,
    @SerializedName("booking_id") val bookingId: String? = null,
    @SerializedName("crop_type") val cropType: String? = null,
    @SerializedName("crop_name") val cropName: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("time") val time: String? = null,
    @SerializedName("land_in_acers") val landInAcres: Double? = null,
    @SerializedName("price") val price: Double? = null,
    @SerializedName("total_price") val totalPrice: Double? = null,
    @SerializedName("total_amount") val totalAmount: String? = null,
    @SerializedName("order_status") val orderStatus: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("payment_status") val paymentStatus: String? = null,
    @SerializedName("pilot_name") val pilotName: String? = null,
    @SerializedName("pilot_details") val pilotDetails: PilotDetailsModel? = null,
    @SerializedName("drone_name") val droneName: String? = null,
    @SerializedName("drone_details") val droneDetails: DroneDetailsModel? = null,
    @SerializedName("location") val location: String? = null
)

data class PilotDetailsModel(
    @SerializedName("name") val name: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null
)

data class DroneDetailsModel(
    @SerializedName("name") val name: String? = null,
    @SerializedName("model") val model: String? = null
)

fun BackendOrderItem.toOrder(): Order {
    val rawStatus = (orderStatus ?: status ?: "").uppercase()
    val statusEnum = when {
        rawStatus.contains("UPCOMING") -> OrderStatus.UPCOMING
        rawStatus.contains("ONGOING") -> OrderStatus.ONGOING
        rawStatus.contains("COMPLETED") -> OrderStatus.COMPLETED
        rawStatus.contains("CANCEL") -> OrderStatus.CANCELLED
        rawStatus.contains("PENDING") -> OrderStatus.PENDING
        else -> OrderStatus.UPCOMING
    }

    val displayPrice = when {
        totalPrice != null -> "₹${totalPrice.toInt()}"
        price != null -> "₹${price.toInt()}"
        !totalAmount.isNullOrEmpty() -> totalAmount
        else -> "₹0"
    }

    val displayTitle = cropType ?: cropName ?: title ?: "Drone Spraying"
    val displayLocation = when {
        !location.isNullOrEmpty() -> location
        landInAcres != null -> "Field • $landInAcres Acres"
        else -> "Field Location"
    }

    val formattedDate = formatDateString(startDate ?: date)

    val resolvedPilot = pilotName
        ?: pilotDetails?.name
        ?: pilotDetails?.firstName?.let { "$it ${pilotDetails.lastName ?: ""}".trim() }
        ?: "To be assigned"

    val resolvedDrone = droneName
        ?: droneDetails?.name
        ?: droneDetails?.model
        ?: "To be assigned"

    return Order(
        id = bookingId ?: id ?: mongoId ?: "",
        title = displayTitle,
        date = formattedDate,
        time = time ?: "",
        location = displayLocation,
        pilotName = resolvedPilot,
        droneName = resolvedDrone,
        totalAmount = displayPrice,
        paymentStatus = paymentStatus ?: "Pending",
        orderStatus = statusEnum
    )
}

// --- Farmer Bookings API Models (FARMER_BOOKINGS_API.md) ---

data class BookingStatusesResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: List<BookingStatusTabModel>
)

data class BookingStatusTabModel(
    @SerializedName("key") val key: String,
    @SerializedName("label") val label: String,
    @SerializedName("order") val order: Int
)

data class BookingSyncVersionResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("version") val version: String? = null
)

data class FarmerBookingsListResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("page") val page: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("total") val total: Int,
    @SerializedName("total_pages") val totalPages: Int,
    @SerializedName("data") val data: List<FarmerBookingCardItem>
)

data class BookingProgress(
    @SerializedName("total_days") val totalDays: Int = 1,
    @SerializedName("completed_days") val completedDays: Int = 0,
    @SerializedName("in_progress_days") val inProgressDays: Int = 0,
    @SerializedName("percentage") val percentage: Int = 0
)

data class FarmerBookingCardItem(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("status") val status: String,
    @SerializedName("scheduled_date") val scheduledDate: String?,
    @SerializedName("scheduled_time_window") val scheduledTimeWindow: String?,
    @SerializedName("location") val location: String?,
    @SerializedName("pilot_name") val pilotName: String?,
    @SerializedName("drone_name") val droneName: String?,
    @SerializedName("total_amount_formatted") val totalAmountFormatted: String?,
    @SerializedName("payment_status") val paymentStatus: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("status_updated_at") val statusUpdatedAt: String? = null,
    @SerializedName("start_date") val startDate: String? = null,   // YYYY-MM-DD, first working day
    @SerializedName("end_date") val endDate: String? = null,       // YYYY-MM-DD, last working day
    @SerializedName("num_of_days") val numOfDays: Int? = null,
    @SerializedName("progress") val progress: BookingProgress? = null,
    @SerializedName("total_acres") val totalAcres: Double? = null,
    @SerializedName("cancellation_reason") val cancellationReason: String? = null
)

fun FarmerBookingCardItem.toOrder(): Order {
    val mappedStatus = when (status.uppercase()) {
        "PENDING" -> OrderStatus.PENDING
        "UPCOMING" -> OrderStatus.UPCOMING
        "ONGOING" -> OrderStatus.ONGOING
        "COMPLETED" -> OrderStatus.COMPLETED
        "CANCELLED" -> OrderStatus.CANCELLED
        else -> OrderStatus.PENDING
    }
    val days = (numOfDays ?: progress?.totalDays ?: 1).coerceAtLeast(1)
    return Order(
        id = id,
        title = title,
        // a multi-day booking shows its whole window, a one-day booking just its date
        date = BookingUi.dateRange(startDate, endDate, days) ?: scheduledDate ?: "N/A",
        time = scheduledTimeWindow ?: BookingUi.daysLabel(days),
        location = location ?: "Field Location",
        pilotName = pilotName ?: "To be assigned",
        droneName = droneName ?: "To be assigned",
        totalAmount = totalAmountFormatted ?: "₹0",
        paymentStatus = paymentStatus ?: "Pending",
        orderStatus = mappedStatus,
        numOfDays = days,
        completedDays = progress?.completedDays ?: 0,
        progressPercent = progress?.percentage ?: 0,
        totalAcres = totalAcres,
        createdAt = createdAt,
        statusUpdatedAt = statusUpdatedAt,
        cancellationReason = cancellationReason
    )
}

// --- Action Request Payloads ---

data class CancelBookingRequest(
    @SerializedName("cancellation_reason") val cancellationReason: String
)

data class RescheduleBookingRequest(
    @SerializedName("new_date") val newDate: String,
    @SerializedName("new_time_window") val newTimeWindow: String
)

data class RateBookingRequest(
    @SerializedName("rating") val rating: Int
)

// --- Booking Detail Response (GET api/farmer/bookings/{id}) ---

data class FarmerBookingDetailResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("data") val data: FarmerBookingDetailData
)

data class FarmerBookingDetailData(
    @SerializedName("booking_id") val bookingId: String,
    @SerializedName("id") val orderNumber: String? = null,
    @SerializedName("status") val status: String = "PENDING",
    @SerializedName("order_status") val orderStatus: String? = null,
    @SerializedName("title") val serviceTitle: String? = null,
    @SerializedName("scheduled_date") val scheduledDate: String? = null,
    @SerializedName("scheduled_time_window") val scheduledTimeWindow: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    @SerializedName("date_range") val dateRange: String? = null,
    @SerializedName("num_of_days") val numOfDays: Int? = null,
    @SerializedName("progress") val progress: BookingProgress? = null,
    @SerializedName("schedule") val schedule: List<BookingScheduleDay>? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("total_amount_formatted") val totalAmountFormatted: String? = null,
    @SerializedName("pilot_assignment_status") val pilotAssignmentStatus: String? = null,
    @SerializedName("drone_assignment_status") val droneAssignmentStatus: String? = null,
    @SerializedName("cancellation_reason") val cancellationReason: String? = null,
    @SerializedName("farmer_rating") val farmerRating: Int? = null,
    @SerializedName("is_paid") val isPaid: Boolean = false,
    @SerializedName("payment_status") val paymentStatus: String? = null,
    @SerializedName("address") val address: BookingAddress? = null,
    @SerializedName("farm") val farm: BookingFarm? = null,
    @SerializedName("pilot") val pilot: BookingPilotInfo? = null,
    @SerializedName("payment") val payment: BookingPayment? = null,
    @SerializedName("service") val service: BookingService? = null,
    @SerializedName("timeline") val timeline: List<BookingTimelineEvent>? = null,
    @SerializedName("usage") val usage: BookingUsage? = null,
    @SerializedName("live_snapshot") val liveSnapshot: BookingLiveSnapshot? = null,
    @SerializedName("daily_work_logs") val dailyWorkLogs: List<BookingDayLog>? = null,
    @SerializedName("farmer") val farmer: BookingFarmer? = null,
    @SerializedName("company") val company: BookingCompany? = null
)

/** Mirrors the backend rule: a farmer can only cancel PENDING or UPCOMING bookings. */
fun FarmerBookingDetailData.isCancellableByFarmer(): Boolean =
    status.uppercase() in setOf("PENDING", "UPCOMING")

data class BookingScheduleDay(
    @SerializedName("day_number") val dayNumber: Int = 0,
    @SerializedName("date") val date: String? = null,
    @SerializedName("date_ymd") val dateYmd: String? = null,
    @SerializedName("status") val status: String = "scheduled",
    @SerializedName("status_label") val statusLabel: String? = null,
    @SerializedName("drone_name") val droneName: String? = null,
    @SerializedName("acres_completed") val acresCompleted: Double = 0.0
)

data class BookingDayLog(
    @SerializedName("day_number") val dayNumber: Int = 0,
    @SerializedName("date") val date: String? = null,
    @SerializedName("date_ymd") val dateYmd: String? = null,
    @SerializedName("day_status") val dayStatus: String = "scheduled",
    @SerializedName("acres_completed") val acresCompleted: Double = 0.0,
    @SerializedName("started_at") val startedAt: String? = null,
    @SerializedName("ended_at") val endedAt: String? = null,
    @SerializedName("fertilizer_used") val fertilizerUsed: String? = null,
    @SerializedName("fertilizer_kg") val fertilizerKg: Double? = null,
    @SerializedName("pesticide_used") val pesticideUsed: String? = null,
    @SerializedName("pesticide_ltr") val pesticideLtr: Double? = null,
    @SerializedName("water_used") val waterUsed: String? = null,
    @SerializedName("water_ltr") val waterLtr: Double? = null,
    @SerializedName("notes") val notes: String? = null
)

data class BookingUsage(
    @SerializedName("coverage_percentage") val coveragePercentage: Int = 0,
    @SerializedName("total_acres_covered") val totalAcresCovered: Double = 0.0,
    @SerializedName("fertilizer_used_kg") val fertilizerUsedKg: Double = 0.0,
    @SerializedName("pesticide_used_ltr") val pesticideUsedLtr: Double = 0.0,
    @SerializedName("water_used_ltr") val waterUsedLtr: Double = 0.0
)

data class BookingFarm(
    @SerializedName("field_name") val fieldName: String? = null,
    @SerializedName("total_acres") val totalAcres: Double? = null,
    @SerializedName("crop_name") val cropName: String? = null
)

data class BookingAddress(
    @SerializedName("village") val village: String? = null,
    @SerializedName("lane1") val lane1: String? = null,
    @SerializedName("state_name") val stateName: String? = null,
    @SerializedName("district_name") val districtName: String? = null,
    @SerializedName("block_name") val blockName: String? = null,
    @SerializedName("pincode") val pincode: String? = null
)

data class BookingPilotInfo(
    @SerializedName("pilot_id") val pilotId: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null,
    @SerializedName("rating") val rating: Double? = null,
    @SerializedName("review_count") val reviewCount: Int? = null,
    @SerializedName("experience_years") val experienceYears: Int? = null,
    @SerializedName("drone_id") val droneId: Int? = null,
    @SerializedName("drone_name") val droneName: String? = null,
    @SerializedName("drone_model") val droneModel: String? = null,
    @SerializedName("co_pilot") val coPilot: BookingCoPilot? = null
)

data class BookingCoPilot(
    @SerializedName("name") val name: String? = null,
    @SerializedName("phone_number") val phoneNumber: String? = null
)

data class BookingPayment(
    @SerializedName("invoice_no") val invoiceNo: String? = null,
    @SerializedName("invoice_date") val invoiceDate: String? = null,
    @SerializedName("payment_date") val paymentDate: String? = null,
    @SerializedName("status_label") val statusLabel: String? = null,
    @SerializedName("method") val method: String? = null,
    @SerializedName("base_amount") val baseAmount: Double = 0.0,
    @SerializedName("discount_amount") val discountAmount: Double = 0.0,
    @SerializedName("total_payable") val totalPayable: Double = 0.0,
    @SerializedName("online_amount_paid") val onlineAmountPaid: Double = 0.0,
    @SerializedName("online_txn_id") val onlineTxnId: String? = null,
    @SerializedName("cash_amount_paid") val cashAmountPaid: Double = 0.0,
    @SerializedName("cash_confirmation_code") val cashConfirmationCode: String? = null,
    @SerializedName("refund_amount") val refundAmount: Double? = null,
    @SerializedName("refund_status") val refundStatus: String? = null
)

data class BookingService(
    @SerializedName("sub_category") val subCategory: String? = null,
    @SerializedName("spray_solution") val spraySolution: String? = null,
    @SerializedName("application_rate") val applicationRate: String? = null,
    @SerializedName("rate_per_acre") val ratePerAcre: Double = 0.0,
    @SerializedName("duration_minutes") val durationMinutes: Int? = null
)

data class BookingLiveSnapshot(
    @SerializedName("progress_percentage") val progressPercentage: Int? = null,
    @SerializedName("est_completion_mins") val estCompletionMins: Int? = null,
    @SerializedName("area_completed_acres") val areaCompletedAcres: Double? = null,
    @SerializedName("remaining_area_acres") val remainingAreaAcres: Double? = null,
    @SerializedName("drone_distance_m") val droneDistanceM: Int? = null,
    @SerializedName("drone_speed_kmh") val droneSpeedKmh: Int? = null,
    @SerializedName("drone_altitude_m") val droneAltitudeM: Int? = null,
    @SerializedName("last_updated_time") val lastUpdatedTime: String? = null
)

data class BookingFarmer(
    @SerializedName("name") val name: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("billing_address") val billingAddress: String? = null
)

data class BookingCompany(
    @SerializedName("support_phone") val supportPhone: String? = null,
    @SerializedName("support_email") val supportEmail: String? = null
)

data class BookingTimelineEvent(
    @SerializedName("event") val title: String? = null,
    @SerializedName("occurred_at") val timestamp: String? = null,
    @SerializedName("note") val note: String? = null
)

private fun formatDateString(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) return "N/A"
    try {
        val cleanDateStr = if (rawDate.contains("T")) {
            rawDate.substringBefore("T")
        } else {
            rawDate
        }
        val parts = cleanDateStr.split("-")
        if (parts.size == 3) {
            val year = parts[0]
            val monthInt = parts[1].toIntOrNull() ?: 1
            val day = parts[2].padStart(2, '0')
            val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val monthName = if (monthInt in 1..12) monthNames[monthInt - 1] else "Jan"
            return "$day $monthName $year"
        }
    } catch (_: Exception) {
        // Fallback to raw string if parsing fails
    }
    return rawDate
}

// --- Home / Dashboard numbers (GET api/farmer/home-summary), counted by the server ---

data class HomeSummaryResponse(
    @SerializedName("data") val data: HomeSummary? = null
)

data class HomeSummary(
    @SerializedName("total_acres") val totalAcres: Double = 0.0,
    @SerializedName("active_crops") val activeCrops: Int = 0,
    @SerializedName("pending_bookings") val pendingBookings: Int = 0,
    @SerializedName("upcoming_bookings") val upcomingBookings: Int = 0,
    @SerializedName("ongoing_bookings") val ongoingBookings: Int = 0,
    @SerializedName("completed_bookings") val completedBookings: Int = 0
)
