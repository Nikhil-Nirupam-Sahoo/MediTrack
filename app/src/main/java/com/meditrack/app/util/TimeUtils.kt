package com.meditrack.app.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object TimeUtils {
    private val timeFormatter12 = DateTimeFormatter.ofPattern("h:mm")
    private val amPmFormatter = DateTimeFormatter.ofPattern("a")
    private val dateHeaderFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, d MMM")

    val allDays = listOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY,
        DayOfWeek.SUNDAY
    )

    fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

    fun todayMask(date: LocalDate = LocalDate.now()): Int = dayBit(date.dayOfWeek)

    fun timeText(minutes: Int): String = LocalTime.of(minutes / 60, minutes % 60).format(timeFormatter12)

    fun amPm(minutes: Int): String = LocalTime.of(minutes / 60, minutes % 60).format(amPmFormatter)

    fun fullTimeText(minutes: Int): String =
        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofPattern("h:mm a"))

    fun dateHeader(date: LocalDate): String = date.format(dateHeaderFormatter)

    fun shortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun relativeDate(dateString: String): String {
        val date = runCatching { LocalDate.parse(dateString) }.getOrNull() ?: return dateString
        val today = LocalDate.now()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> shortDate(date)
        }
    }

    fun dayNames(mask: Int): String {
        if (mask == 0) return "No days"
        if (mask == 0b1111111) return "Every day"
        if (mask == 0b0011111) return "Weekdays"
        if (mask == 0b1100000) return "Weekends"
        return allDays.filter { (mask and dayBit(it)) != 0 }
            .joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }
    }

    fun allDaysText(): String =
        allDays.joinToString(", ") { it.getDisplayName(TextStyle.SHORT, Locale.getDefault()) }

    fun greeting(): String {
        val hour = LocalTime.now().hour
        return when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun nowMinutes(): Int = LocalTime.now().let { it.hour * 60 + it.minute }

    fun isOverdue(date: String, minutes: Int): Boolean {
        val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return false
        val today = LocalDate.now()
        return parsed.isBefore(today) || (parsed == today && minutes < nowMinutes())
    }

    /**
     * Next time this schedule fires, strictly after [now].
     */
    fun nextTrigger(schedule: com.meditrack.app.data.Schedule, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
        val target = LocalTime.of(schedule.timeMinutes / 60, schedule.timeMinutes % 60)
        for (offset in 0..7) {
            val date = now.toLocalDate().plusDays(offset.toLong())
            if ((schedule.daysMask and dayBit(date.dayOfWeek)) == 0) continue
            val candidate = date.atTime(target).atZone(now.zone)
            if (candidate.isAfter(now.plusSeconds(3))) return candidate
        }
        // Fallback: next week at the same time.
        return now.plusWeeks(1).toLocalDate().atTime(target).atZone(now.zone)
    }
}
