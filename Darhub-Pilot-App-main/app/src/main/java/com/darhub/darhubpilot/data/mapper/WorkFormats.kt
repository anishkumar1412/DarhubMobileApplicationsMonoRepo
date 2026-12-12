package com.darhub.darhubpilot.data.mapper

import com.darhub.darhubpilot.data.model.FertilizerInput
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Date/time helpers for the backend's `YYYY-MM-DD` dates and ISO timestamps. Plain JVM code (no java.time: minSdk 24). */
object WorkFormats {

    private val MONTHS = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    /** "2026-10-04" -> "04/10/2026" */
    fun ddMMyyyy(ymd: String?): String {
        val p = ymd?.split("-") ?: return "-"
        return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else (ymd)
    }

    /** "2026-10-04" -> "Oct 04, 2026" (the label the daily-log screens use as a key) */
    fun monthDayYear(ymd: String?): String {
        val p = ymd?.split("-") ?: return "-"
        val month = p.getOrNull(1)?.toIntOrNull()?.let { MONTHS.getOrNull(it - 1) } ?: return ymd
        return "$month ${p[2]}, ${p[0]}"
    }

    /** "2026-10-04" -> "04 Oct" */
    fun dayMonth(ymd: String?): String {
        val p = ymd?.split("-") ?: return "-"
        val month = p.getOrNull(1)?.toIntOrNull()?.let { MONTHS.getOrNull(it - 1) } ?: return ymd
        return "${p[2]} $month"
    }

    /** "2026-10-04T12:32:46.532Z" -> "06:02 PM" in India time */
    fun clockTimeIst(iso: String?): String? {
        if (iso.isNullOrBlank()) return null
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val out = SimpleDateFormat("hh:mm a", Locale.ENGLISH).apply { timeZone = TimeZone.getTimeZone("Asia/Kolkata") }
            out.format(parser.parse(iso)!!)
        } catch (_: Exception) {
            null
        }
    }

    /** Whole rupees, Indian digit grouping: 22500.0 -> "22,500" */
    fun rupees(amount: Double?): String =
        java.text.NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(amount ?: 0.0)
}

/**
 * The backend keeps the fertilizers of a day as one text field (`fertilizer_used`), so the app writes them in a
 * readable form an admin can also understand, and reads them back from it:
 *
 *     Urea 50 Bottle (1 L), NPK 25 Bag (1 KG)
 */
object ChemicalFormat {

    private val ITEM = Regex("""^(.+?)\s+(\d+(?:\.\d+)?)\s+(\S+)\s+\((.+)\)$""")

    fun encode(items: List<FertilizerInput>): String? =
        items.takeIf { it.isNotEmpty() }
            ?.joinToString(", ") { "${it.name.trim()} ${it.quantity.trim()} ${it.packaging.trim().ifEmpty { "-" }.replace(' ', '-')} (${it.unitSize.trim().ifEmpty { "-" }})" }

    fun decode(text: String?): List<FertilizerInput> {
        if (text.isNullOrBlank()) return emptyList()
        return text.split(", ").map { part ->
            val m = ITEM.matchEntire(part.trim())
            if (m != null) {
                FertilizerInput(m.groupValues[1], m.groupValues[2], m.groupValues[3].replace('-', ' '), m.groupValues[4])
            } else {
                FertilizerInput(part.trim(), "-", "-", "-") // written by someone else: show it as is
            }
        }
    }
}

/** The app has no cash field on the backend, so the amount the pilot collected travels in the day's notes. */
object CashNote {
    private val CASH = Regex("""Cash collected: ₹(\d+(?:\.\d+)?)""")

    fun encode(cash: Double): String? =
        if (cash > 0) "Cash collected: ₹${if (cash % 1.0 == 0.0) cash.toLong().toString() else cash.toString()}" else null

    fun decode(notes: String?): Double = CASH.find(notes.orEmpty())?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0
}
