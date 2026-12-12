package com.example.util

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.floor

data class SimpleDate(val year: Int, val month: Int, val day: Int) : Comparable<SimpleDate> {
    override fun compareTo(other: SimpleDate): Int {
        if (year != other.year) return year - other.year
        if (month != other.month) return month - other.month
        return day - other.day
    }

    fun toIso(): String = "%04d-%02d-%02d".format(year, month, day)

    fun toDisplay(): String {
        val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = months.getOrElse(month - 1) { "Jan" }
        return "$day $m $year"
    }

    fun toCalendar(): Calendar = Calendar.getInstance().apply {
        set(year, month - 1, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    fun toUtcMillis(): Long = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(year, month - 1, day, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun plusDays(days: Int): SimpleDate {
        val cal = toCalendar()
        cal.add(Calendar.DAY_OF_MONTH, days)
        return fromCalendar(cal)
    }

    fun isSunday(): Boolean = toCalendar().get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY

    fun isSecondSaturday(): Boolean {
        val cal = toCalendar()
        if (cal.get(Calendar.DAY_OF_WEEK) != Calendar.SATURDAY) return false
        val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        return dayOfMonth in 8..14
    }

    fun isAutoLockedHoliday(): Boolean = isSunday() || isSecondSaturday()

    companion object {
        fun today(): SimpleDate = fromCalendar(Calendar.getInstance())

        fun fromCalendar(cal: Calendar): SimpleDate = SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )

        fun fromUtcMillis(utcMillis: Long): SimpleDate {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                timeInMillis = utcMillis
            }
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }

        fun parseIso(iso: String): SimpleDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..31) return null
            return SimpleDate(y, m, d)
        }

        fun daysBetween(start: SimpleDate, end: SimpleDate): Int {
            val msPerDay = 24L * 60L * 60L * 1000L
            val diff = end.toCalendar().timeInMillis - start.toCalendar().timeInMillis
            return (diff / msPerDay).toInt()
        }

        fun daysInMonth(year: Int, month: Int): Int {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun firstDayOfWeekOffset(year: Int, month: Int): Int {
            // Sunday = 0 .. Saturday = 6
            val cal = Calendar.getInstance().apply {
                set(year, month - 1, 1, 0, 0, 0)
            }
            return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        }
    }
}

object AttendanceMath {
    fun canEditDate(recordIso: String, today: SimpleDate = SimpleDate.today()): Boolean {
        val rec = SimpleDate.parseIso(recordIso) ?: return false
        if (rec.isAutoLockedHoliday()) return false
        if (rec > today) return false
        val diff = SimpleDate.daysBetween(rec, today)
        return diff in 0..3
    }

    fun classesNeededFor75(present: Int, total: Int): Int {
        if (total == 0) return 0
        if (present * 100 >= total * 75) return 0
        // Solve (present + x) / (total + x) >= 0.75 => x >= 3*total - 4*present
        val needed = 3 * total - 4 * present
        return needed.coerceAtLeast(0)
    }

    fun classesCanMissSafely(present: Int, total: Int): Int {
        if (total == 0) return 0
        if (present * 100 < total * 75) return 0
        // Solve present / (total + x) >= 0.75 => 4*present >= 3*total + 3*x => x <= (4*present - 3*total) / 3
        return ((4 * present - 3 * total) / 3).coerceAtLeast(0)
    }
}
