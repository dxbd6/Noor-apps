package com.noor.apps.util

import java.time.LocalDate
import java.time.LocalTime

/**
 * ONE shared time formatter (INVENTORY.md §10): the 12/24h setting applies to
 * EVERY clock time shown in the app. Durations are NOT clock times and never
 * go through here.
 */
object Formatters {
    /** "HH:mm" (24h) or epoch millis -> display string in the chosen format. */
    fun clockTime(time24: String, use24h: Boolean, useBengaliDigits: Boolean = true): String {
        // Guarded: a malformed stored time (e.g. from an old backup) must show
        // as-is, never throw on the render path.
        val t = runCatching { LocalTime.parse(time24) }.getOrNull() ?: return time24
        return clockTime(t, use24h, useBengaliDigits)
    }

    fun clockTime(time: LocalTime, use24h: Boolean, useBengaliDigits: Boolean = true): String {
        val raw = if (use24h) {
            "%02d:%02d".format(time.hour, time.minute)
        } else {
            val h12 = when (time.hour % 12) {
                0 -> 12
                else -> time.hour % 12
            }
            val ampm = if (time.hour < 12) "AM" else "PM"
            "%02d:%02d %s".format(h12, time.minute, ampm)
        }
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    fun clockTimeMillis(millis: Long, use24h: Boolean, useBengaliDigits: Boolean = true): String {
        val t = java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault()).toLocalTime()
        return clockTime(t, use24h, useBengaliDigits)
    }

    /** Live clock with seconds, e.g. "০৩:০৪:১৯ PM" or "১৫:০৪:১৯". */
    fun clockWithSeconds(time: LocalTime, use24h: Boolean, useBengaliDigits: Boolean = true): String {
        val raw = if (use24h) {
            "%02d:%02d:%02d".format(time.hour, time.minute, time.second)
        } else {
            val h12 = when (time.hour % 12) {
                0 -> 12
                else -> time.hour % 12
            }
            val ampm = if (time.hour < 12) "AM" else "PM"
            "%02d:%02d:%02d %s".format(h12, time.minute, time.second, ampm)
        }
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    /** "HH:MM:SS" duration (never converted to 12h). */
    fun duration(totalMillis: Long, useBengaliDigits: Boolean = true): String {
        val s = (totalMillis / 1000).toInt()
        val raw = "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    fun durationShort(totalMillis: Long, useBengaliDigits: Boolean = true): String {
        val m = (totalMillis / 60000).toInt()
        val raw = if (m >= 60) "%d ঘ %02d ম".format(m / 60, m % 60) else "%d মিনিট".format(m)
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    /** Signed waqt timer: +HH:MM:SS elapsed or −HH:MM:SS remaining. */
    fun signedDuration(totalSeconds: Int, useBengaliDigits: Boolean = true): String {
        val sign = if (totalSeconds < 0) "−" else "+"
        val s = kotlin.math.abs(totalSeconds)
        val raw = "$sign%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    fun dateShort(date: LocalDate, useBengaliDigits: Boolean = true): String {
        val raw = "%02d/%02d/%02d".format(date.dayOfMonth, date.monthValue, date.year % 100)
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }

    fun dateLong(date: LocalDate, useBengaliDigits: Boolean = true): String {
        val raw = "${date.dayOfMonth} ${date.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${date.year}"
        return if (useBengaliDigits) Bengali.toBnDigits(raw) else raw
    }
}
