package com.darhub.darhubpilot.data.model

enum class TimelineStep {
    NOT_STARTED,
    ARRIVED,
    FLIGHT_STARTED,
    FLIGHT_COMPLETED,
    LOG_SUBMITTED
}

data class FertilizerInput(
    val name: String,
    val quantity: String,
    val packaging: String,
    val unitSize: String
)

data class ActiveDailyLog(
    val logDate: String,
    var currentTimelineStep: TimelineStep,
    var acresCoveredToday: Double,
    val fertilizersAdded: MutableList<FertilizerInput>,
    var cashCollectedToday: Double,
    var fieldImageProofPath: String?,
    var isLocationShared: Boolean
)