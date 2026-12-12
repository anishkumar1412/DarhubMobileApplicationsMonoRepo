package com.darhub.darhubfarmer.utils

import java.text.SimpleDateFormat
import java.util.*

object ProfileDataUtils {

    /**
     * Formats backend ISO dates (e.g. 2024-03-12T10:00:00.000Z or 2024-03-12) 
     * to user-friendly format (e.g. 12 Mar 2024).
     */
    fun formatBackendDate(dateString: String?): String {
        if (dateString.isNullOrEmpty()) return "N/A"
        
        // Try various formats
        val formats = arrayOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd"
        )
        
        for (format in formats) {
            try {
                val parser = SimpleDateFormat(format, Locale.getDefault())
                parser.timeZone = TimeZone.getTimeZone("UTC")
                val date = parser.parse(dateString)
                
                if (date != null) {
                    val formatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    return formatter.format(date)
                }
            } catch (e: Exception) {
                // Try next format
            }
        }
        
        return dateString // Fallback to original
    }
}
