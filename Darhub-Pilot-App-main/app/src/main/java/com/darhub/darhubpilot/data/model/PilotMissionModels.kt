package com.darhub.darhubpilot.data.model

enum class MissionState {
    UPCOMING,
    IN_PROGRESS,
    PENDING_VERIFICATION,
    COMPLETED,
    CANCELLED
}

data class PastDailyLogSummary(
    val dateLabel: String,
    val cropName: String,
    val acresCovered: Double
)

data class PilotMissionDetail(
    val missionId: String,
    val cropName: String,
    val totalAreaAcres: Double,
    val completedAreaAcres: Double,
    val serviceLocation: String,
    val pilotName: String,
    val coPilotName: String?,
    val droneId: String,
    val bookingDate: String,
    val completionDate: String,
    val durationDays: Int,
    val totalAmount: Double,
    val outstandingBalance: Double,
    val missionState: MissionState,
    val todayWorkspace: ActiveDailyLog?,
    val pastLogs: List<PastDailyLogSummary>
)