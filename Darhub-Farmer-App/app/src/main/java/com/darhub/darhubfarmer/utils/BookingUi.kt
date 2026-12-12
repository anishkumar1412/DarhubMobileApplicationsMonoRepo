package com.darhub.darhubfarmer.utils

import com.darhub.darhubfarmer.data.network.models.BookingDayLog
import com.darhub.darhubfarmer.data.network.models.BookingTimelineEvent
import com.darhub.darhubfarmer.data.network.models.FarmerBookingDetailData

/**
 * Small, pure helpers the booking screens share, so every screen shows the same thing the same way.
 * (No Android classes here: they run in plain JVM unit tests.)
 */
object BookingUi {

    private val MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /**
     * Real booking ids are 36-character UUIDs, far too wide for the cards and headers that were designed for
     * ids like "DRN-217-A". They are shown as "#07CA5AAC"; the full id is what gets copied and sent to the API.
     */
    fun shortId(id: String?): String = when {
        id.isNullOrBlank() -> "-"
        id.length > 12 -> "#" + id.take(8).uppercase()
        else -> id
    }

    fun daysLabel(days: Int): String = if (days <= 1) "1 working day" else "$days working days"

    /** "2026-10-04" -> "04 Oct 2026" */
    fun ymdLabel(ymd: String?): String? {
        val p = ymd?.substringBefore("T")?.split("-") ?: return null
        if (p.size != 3) return null
        val month = p[1].toIntOrNull()?.let { MONTHS.getOrNull(it - 1) } ?: return null
        return "${p[2]} $month ${p[0]}"
    }

    /** One working day shows its date; several show the whole window ("04 Oct - 06 Oct 2026"). */
    fun dateRange(startYmd: String?, endYmd: String?, days: Int): String? {
        val start = ymdLabel(startYmd) ?: return null
        val end = ymdLabel(endYmd)
        if (days <= 1 || end == null || end == start) return start
        return "${start.substringBeforeLast(' ')} - $end"
    }

    /** "04 Oct 2026, 06:37 pm" -> "06:37 pm" */
    fun timeOf(timestamp: String?): String? =
        timestamp?.substringAfter(", ", "")?.takeIf { it.isNotBlank() }

    /** When the first of the given events happened, as the backend formatted it. */
    fun eventAt(timeline: List<BookingTimelineEvent>?, vararg events: String): String? =
        timeline?.firstOrNull { it.title in events }?.timestamp

    /** The crop being sprayed ("Cotton"), the same name the order cards show; falls back to the service title. */
    fun cropTitle(d: FarmerBookingDetailData): String =
        d.farm?.cropName?.takeIf { it.isNotBlank() && !it.equals("Spraying", ignoreCase = true) }
            ?: orDash(d.serviceTitle)

    fun acres(value: Double?): String =
        if (value == null) "-" else "${trimNumber(value)} Acres"

    fun rupees(value: Double?): String =
        if (value == null) "-" else "₹" + groupIndian(Math.round(value))

    fun orDash(text: String?): String = text?.takeIf { it.isNotBlank() } ?: "-"

    /** Fertilizer/pesticide/water of one day for a narrow table cell: the number with its unit, else the text, else a dash. */
    fun amountOrText(number: Double?, unit: String, text: String?): String = when {
        number != null -> "${trimNumber(number)} $unit"
        !text.isNullOrBlank() -> compactProducts(text)
        else -> "-"
    }

    /** "Urea 50 Bottle (1 L), NPK 25 Bag (1 KG)" -> "Urea, NPK" */
    fun compactProducts(text: String): String =
        text.split(", ").joinToString(", ") { part ->
            Regex("""^(.+?)\s+\d+(?:\.\d+)?\s+\S+\s+\(.+\)$""").matchEntire(part.trim())?.groupValues?.get(1) ?: part.trim()
        }

    /** Which day of the booking the pilot is on: the one running, else the next one to do, else the last. */
    fun currentDay(logs: List<BookingDayLog>?): Int {
        val days = logs.orEmpty()
        if (days.isEmpty()) return 1
        return (days.firstOrNull { it.dayStatus == "started" }
            ?: days.firstOrNull { it.dayStatus != "completed" }
            ?: days.last()).dayNumber.coerceAtLeast(1)
    }

    fun trimNumber(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else "%.1f".format(java.util.Locale.ENGLISH, v)

    private fun groupIndian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        return "$rest,$last3"
    }
}
