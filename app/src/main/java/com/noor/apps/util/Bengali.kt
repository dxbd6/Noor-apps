package com.noor.apps.util

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Bengali digits, Bangla (Bangabda) calendar, Hijri date.
 * Bangabda uses Bangladesh's revised calendar (Bangla Academy 2019
 * revision, the official civil calendar of Bangladesh): the first six
 * months have 31 days, the next four have 30, Falgun has 29 days (30 in
 * a leap year), Choitro has 30. Month starts are therefore fixed:
 * Boishakh 14 Apr, Joishtho 15 May, Ashar 15 Jun, Srabon 16 Jul,
 * Bhadro 16 Aug, Ashwin 16 Sep, Kartik 17 Oct, Ogrohayon 16 Nov,
 * Poush 16 Dec, Magh 15 Jan, Falgun 14 Feb, Choitro 15 Mar.
 * Verified anchors (banglatools.com / bangladatetoday.com, Bangladesh
 * 2019 revised calendar — NOT the West Bengal panjika, which runs 1–2
 * days behind): 14 Apr 2026 = 1 Boishakh 1433; 21 Feb 2026 = 8 Falgun
 * 1432; 3 Dec 2026 = 18 Ogrohayon 1433; 6 Dec 2026 = 21 Ogrohayon 1433;
 * 16 Dec 2026 = 1 Poush 1433.
 * 1.1.1: the old table wrongly started Bhadro/Ashwin/Kartik/Ogrohayon
 * one day late (17 Aug / 17 Sep / 18 Oct / 17 Nov — Shrabon counted
 * as 32 days), so 6 Dec 2026 read as 20 Ogrohayon instead of the
 * correct 21. Fixed to the verified 2019 starts above.
 */
object Bengali {
    private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBnDigits(text: String): String {
        val sb = StringBuilder()
        for (c in text) {
            sb.append(if (c in '0'..'9') BN_DIGITS[c - '0'] else c)
        }
        return sb.toString()
    }

    fun toBnDigits(n: Int): String = toBnDigits(n.toString())
    fun toBnDigits(n: Long): String = toBnDigits(n.toString())

    fun toWesternDigits(text: String): String {
        val sb = StringBuilder()
        for (c in text) {
            val idx = BN_DIGITS.indexOf(c)
            sb.append(if (idx >= 0) ('0' + idx) else c)
        }
        return sb.toString()
    }

    fun money(amount: Long, useBengaliDigits: Boolean = true): String {
        val formatted = "%,d".format(amount)
        return "৳" + if (useBengaliDigits) toBnDigits(formatted) else formatted
    }

    val BANGLA_MONTHS = listOf(
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
    )
    val BANGLA_WEEKDAYS = listOf(
        "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার"
    )
    val ENGLISH_WEEKDAYS = listOf(
        "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    )
    val HIJRI_MONTHS_BN = listOf(
        "মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি", "জুমাদাল উলা",
        "জুমাদাল আখিরাহ", "রজব", "শাবান", "রমজান", "শাওয়াল",
        "জিলকদ", "জিলহজ্জ"
    )

    /** Bangabda month starts (2019 revised calendar) for 1432–1434. */
    private val BANGLA_MONTH_STARTS = listOf(
        // 1432 (2025–26)
        LocalDate.of(2025, 4, 14), LocalDate.of(2025, 5, 15), LocalDate.of(2025, 6, 15),
        LocalDate.of(2025, 7, 16), LocalDate.of(2025, 8, 16), LocalDate.of(2025, 9, 16),
        LocalDate.of(2025, 10, 17), LocalDate.of(2025, 11, 16), LocalDate.of(2025, 12, 16),
        LocalDate.of(2026, 1, 15), LocalDate.of(2026, 2, 14), LocalDate.of(2026, 3, 15),
        // 1433 (2026–27)
        LocalDate.of(2026, 4, 14), LocalDate.of(2026, 5, 15), LocalDate.of(2026, 6, 15),
        LocalDate.of(2026, 7, 16), LocalDate.of(2026, 8, 16), LocalDate.of(2026, 9, 16),
        LocalDate.of(2026, 10, 17), LocalDate.of(2026, 11, 16), LocalDate.of(2026, 12, 16),
        LocalDate.of(2027, 1, 15), LocalDate.of(2027, 2, 14), LocalDate.of(2027, 3, 15),
        // 1434 (2027–28)
        LocalDate.of(2027, 4, 14), LocalDate.of(2027, 5, 15), LocalDate.of(2027, 6, 15),
        LocalDate.of(2027, 7, 16), LocalDate.of(2027, 8, 16), LocalDate.of(2027, 9, 16),
        LocalDate.of(2027, 10, 17), LocalDate.of(2027, 11, 16), LocalDate.of(2027, 12, 16),
        LocalDate.of(2028, 1, 15), LocalDate.of(2028, 2, 14), LocalDate.of(2028, 3, 15)
    )
    private val BANGLA_YEAR_STARTS = listOf(1432, 1433, 1434)

    /** Returns Triple(day, monthName, year) in Bangabda, or null if out of range. */
    fun banglaDate(date: LocalDate): Triple<Int, String, Int>? {
        val idx = BANGLA_MONTH_STARTS.indexOfLast { !it.isAfter(date) }
        if (idx < 0) return null
        val year = BANGLA_YEAR_STARTS[idx / 12]
        val month = idx % 12
        val day = date.toEpochDay() - BANGLA_MONTH_STARTS[idx].toEpochDay() + 1
        return Triple(day.toInt(), BANGLA_MONTHS[month], year)
    }

    fun banglaDateLine(date: LocalDate): String {
        val weekday = BANGLA_WEEKDAYS[(date.dayOfWeek.value % 7)]
        val b = banglaDate(date)
        return if (b != null) {
            "$weekday, ${toBnDigits(b.first)} ${b.second}, ${toBnDigits(b.third)} বঙ্গাব্দ"
        } else {
            weekday
        }
    }

    /** Short Bangla date, e.g. "২১ অগ্রহায়ণ ১৪৩৩" — "" when out of range. */
    fun banglaDateShort(date: LocalDate): String {
        val b = banglaDate(date) ?: return ""
        return "${toBnDigits(b.first)} ${b.second} ${toBnDigits(b.third)}"
    }

    val GREGORIAN_MONTHS_BN = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    /** Gregorian date written in Bengali, e.g. "৬ ডিসেম্বর ২০২৬". */
    fun gregorianDateLineBn(date: LocalDate): String =
        "${toBnDigits(date.dayOfMonth)} ${GREGORIAN_MONTHS_BN[date.monthValue - 1]} ${toBnDigits(date.year)}"

    /** Bengali weekday name, e.g. "রবিবার". */
    fun banglaWeekday(date: LocalDate): String = BANGLA_WEEKDAYS[(date.dayOfWeek.value % 7)]

    /** Hijri date in Bengali, e.g. "২৫ জুমাদাল আখিরাহ, ১৪৪৮ হিজরি". */
    fun hijriDateLine(date: LocalDate): String {
        return try {
            val h = HijrahDate.from(date)
            val day = h.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
            val month = h.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
            val year = h.get(java.time.temporal.ChronoField.YEAR)
            "${toBnDigits(day)} ${HIJRI_MONTHS_BN[month - 1]}, ${toBnDigits(year)} হিজরি"
        } catch (e: Exception) {
            ""
        }
    }

    fun englishDateLine(date: LocalDate): String {
        val weekday = ENGLISH_WEEKDAYS[date.dayOfWeek.value % 7]
        val month = date.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        return "$weekday, $month ${date.dayOfMonth}, ${date.year}"
    }
}
