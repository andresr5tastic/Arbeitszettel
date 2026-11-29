package com.example.arbeitszettel.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object TimeUtils {
    val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
    val DATE_SHORT_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.")
    val ISO_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    private val TIME_REGEX = Regex("""(\d{1,2})(?:[:.,h]?(\d{2}))?""")

    /**
     * Parses time string to total minutes since midnight (0..1440).
     * Returns null if text is empty/blank.
     * Throws IllegalArgumentException if text is invalid.
     */
    fun parseTime(text: String): Int? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        val match = TIME_REGEX.matchEntire(trimmed) ?: throw IllegalArgumentException("Invalid time: $text")
        val (hStr, mStr) = match.destructured
        val h = hStr.toInt()
        val m = if (mStr.isNotEmpty()) mStr.toInt() else 0

        if (h > 24 || m > 59 || (h == 24 && m > 0)) {
            throw IllegalArgumentException("Out of bounds time: $text")
        }
        return h * 60 + m
    }

    /**
     * Normalizes time string to "HH:mm" format. Returns original string if invalid or blank.
     */
    fun formatTime(text: String): String {
        return try {
            val minutes = parseTime(text) ?: return ""
            val h = minutes / 60
            val m = minutes % 60
            "%02d:%02d".format(Locale.ROOT, h, m)
        } catch (_: IllegalArgumentException) {
            text.trim()
        }
    }

    /**
     * Returns Pair(minutesWorked, isValid) for a start and end time pair.
     * Empty pair returns Pair(0, true).
     */
    fun pairStatus(start: String, end: String): Pair<Int, Boolean> {
        val startTrimmed = start.trim()
        val endTrimmed = end.trim()

        if (startTrimmed.isEmpty() && endTrimmed.isEmpty()) {
            return Pair(0, true)
        }

        val aMinutes = try { parseTime(startTrimmed) } catch (_: IllegalArgumentException) { return Pair(0, false) }
        val bMinutes = try { parseTime(endTrimmed) } catch (_: IllegalArgumentException) { return Pair(0, false) }

        if (aMinutes == null || bMinutes == null || bMinutes < aMinutes) {
            return Pair(0, false)
        }

        return Pair(bMinutes - aMinutes, true)
    }

    fun parseGermanFloat(text: String): Double {
        val cleaned = text.trim().replace(',', '.')
        if (cleaned.isEmpty()) return 0.0
        return cleaned.toDoubleOrNull() ?: 0.0
    }

    fun fmtHours(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale.GERMAN).apply {
            decimalSeparator = ','
        }
        val df = DecimalFormat("0.00", symbols)
        return df.format(value)
    }

    fun mondayOf(date: LocalDate): LocalDate {
        return date.with(DayOfWeek.MONDAY)
    }

    fun parseDate(text: String): LocalDate? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        return try {
            LocalDate.parse(trimmed, DATE_FORMATTER)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun formatDate(date: LocalDate): String {
        return date.format(DATE_FORMATTER)
    }

    fun formatIsoDate(date: LocalDate): String {
        return date.format(ISO_DATE_FORMATTER)
    }

    fun toCamelCase(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "Name"

        val words = trimmed.split(Regex("""[\s_\-]+""")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return "Name"

        return words.joinToString("") { word ->
            word.lowercase(Locale.ROOT).replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString()
            }
        }
    }

    fun generateExportFileName(name: String, startDate: LocalDate, extension: String): String {
        val camelName = toCamelCase(name)
        val startIso = formatIsoDate(startDate)
        val endDate = startDate.plusWeeks(4).minusDays(1)
        val endIso = formatIsoDate(endDate)
        val ext = extension.lowercase().removePrefix(".")
        return "AZ_${camelName}_${startIso}_${endIso}.$ext"
    }
}
