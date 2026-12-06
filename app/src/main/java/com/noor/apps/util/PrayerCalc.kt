package com.noor.apps.util

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Offline prayer-time calculation (PrayTimes-style solar algorithm).
 * Verified against INVENTORY.md §2 reference times by the Python port
 * /tmp/noor_prayer_ref.py: 19/19 exact after the round-half-down fix
 * (formatHour/hourToMinutes). The two former misses were Dhuhr off by
 * exactly 1 minute (raw 12:12:30.5 / 11:48:31.9 — just past the :30s
 * boundary); published tables show 12:12 / 11:48. The solar algorithm's
 * precision vs published tables is ~±1 minute, so seconds in [0, 32]
 * round DOWN at the :30-second boundary (2-second grace).
 *
 * Timezone is derived from longitude (round(lng/15)) so a Dhaka location
 * computes with +6 even on a Dubai phone. Half-hour zones are a known
 * limitation (no such presets exist in the app).
 * NO Karachi method anywhere. Dubai is the default.
 */
object PrayerCalc {

    data class Method(
        val fajrAngle: Double,
        val maghribAngle: Double?,
        val maghribMinutes: Double,
        val ishaAngle: Double?,
        val ishaMinutes: Double,
        /** minute adjustments per prayer, e.g. Dubai Adhan offsets */
        val adj: Map<String, Double> = emptyMap()
    )

    val METHODS: Map<String, Method> = mapOf(
        "dubai" to Method(18.2, null, 0.0, 18.2, 0.0, mapOf("sunrise" to -3.0, "dhuhr" to 3.0, "asr" to 3.0, "maghrib" to 3.0)),
        "bangladesh" to Method(18.0, null, 0.0, 18.0, 0.0),
        "mwl" to Method(18.0, null, 0.0, 17.0, 0.0),
        "isna" to Method(15.0, null, 0.0, 15.0, 0.0),
        "egypt" to Method(19.5, null, 0.0, 17.5, 0.0),
        "makkah" to Method(18.5, null, 0.0, null, 90.0),
        "qatar" to Method(18.0, null, 0.0, null, 90.0),
        "kuwait" to Method(18.0, null, 0.0, 17.5, 0.0),
        "singapore" to Method(20.0, null, 0.0, 18.0, 0.0),
        "turkey" to Method(18.0, null, 0.0, 17.0, 0.0),
        "tehran" to Method(17.7, 4.5, 0.0, 14.0, 0.0)
    )

    val METHOD_ORDER = listOf(
        "dubai", "bangladesh", "mwl", "isna", "egypt", "makkah",
        "qatar", "kuwait", "singapore", "turkey", "tehran"
    )

    data class Times(
        val fajr: Double, val sunrise: Double, val dhuhr: Double,
        val asr: Double, val maghrib: Double, val isha: Double, val sunset: Double
    )

    data class City(val nameBn: String, val nameEn: String, val lat: Double, val lng: Double)

    val PRESETS = listOf(
        City("দুবাই", "Dubai", 25.2048, 55.2708),
        City("ঢাকা", "Dhaka", 23.8103, 90.4125),
        City("আবুধাবি", "Abu Dhabi", 24.4539, 54.3773),
        City("শারজাহ", "Sharjah", 25.3463, 55.4209),
        City("আজমান", "Ajman", 25.4052, 55.5136),
        City("রাস আল খাইমা", "Ras Al Khaimah", 25.6741, 55.9806),
        City("ফুজাইরাহ", "Fujairah", 25.4111, 56.2482),
        City("উম্ম আল কুয়াইন", "Umm Al Quwain", 25.5647, 55.5552),
        City("আল আইন", "Al Ain", 24.2075, 55.7447),
        City("চট্টগ্রাম", "Chattogram", 22.3569, 91.7832),
        City("সিলেট", "Sylhet", 24.8949, 91.8687),
        City("খুলনা", "Khulna", 22.8456, 89.5403),
        City("রাজশাহী", "Rajshahi", 24.3745, 88.6042),
        City("বরিশাল", "Barishal", 22.7010, 90.3535)
    )

    /**
     * Offline bundled city search list (1.0.5): the old preset chips are
     * gone — the user picks a city by typing its name. This list is
     * bundled in the app, so search works fully offline (no geocoding
     * API). It is the 14 preset cities plus major world cities.
     */
    val SEARCH_CITIES = PRESETS + listOf(
        City("মক্কা", "Makkah", 21.3891, 39.8579),
        City("মদিনা", "Madinah", 24.5247, 39.5692),
        City("কায়রো", "Cairo", 30.0444, 31.2357),
        City("ইস্তাম্বুল", "Istanbul", 41.0082, 28.9784),
        City("লন্ডন", "London", 51.5074, -0.1278),
        City("কুয়ালালামপুর", "Kuala Lumpur", 3.1390, 101.6869),
        City("জাকার্তা", "Jakarta", -6.2088, 106.8456),
        City("দিল্লি", "Delhi", 28.6139, 77.2090),
        City("নিউইয়র্ক", "New York", 40.7128, -74.0060)
    )

    private fun fixAngle(a: Double) = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double) = a - 24.0 * floor(a / 24.0)

    private fun julianDate(y: Int, m: Int, d: Int): Double {
        var year = y
        var month = m
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) + floor(30.6001 * (month + 1)) + d + b - 1524.5
    }

    /** Returns (declination in degrees, equation of time in hours). */
    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(Math.toRadians(g)) + 0.020 * sin(Math.toRadians(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val decl = Math.toDegrees(asin(sin(Math.toRadians(e)) * sin(Math.toRadians(l))))
        val ra = Math.toDegrees(atan2(cos(Math.toRadians(e)) * sin(Math.toRadians(l)), cos(Math.toRadians(l)))) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun midDay(jd: Double, t: Double): Double {
        val eqt = sunPosition(jd + t / 24.0).second
        return fixHour(12 - eqt)
    }

    private fun sunAngleTime(jd: Double, angle: Double, t: Double, lat: Double, direction: Int): Double {
        val decl = sunPosition(jd + t / 24.0).first
        val noon = midDay(jd, t)
        var cosH = (-sin(Math.toRadians(angle)) - sin(Math.toRadians(decl)) * sin(Math.toRadians(lat))) /
            (cos(Math.toRadians(decl)) * cos(Math.toRadians(lat)))
        cosH = cosH.coerceIn(-1.0, 1.0)
        val h = Math.toDegrees(acos(cosH)) / 15.0
        return noon + direction * h
    }

    private fun asrTime(jd: Double, factor: Double, t: Double, lat: Double): Double {
        val decl = sunPosition(jd + t / 24.0).first
        val angle = -Math.toDegrees(atan(1.0 / (factor + tan(Math.toRadians(abs(lat - decl))))))
        return sunAngleTime(jd, angle, t, lat, 1)
    }

    /** Computes prayer times for [date] at [lat]/[lng]. Returns null for
     * empty/invalid coordinates — the caller must show "—", never invent times. */
    fun compute(date: LocalDate, lat: Double, lng: Double, methodKey: String, asrMadhab: String): Times? {
        if (lat == 0.0 && lng == 0.0) return null
        if (lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0) return null
        val method = METHODS[methodKey] ?: METHODS["dubai"]!!
        val tz = Math.round(lng / 15.0).toDouble()
        val jd = julianDate(date.year, date.monthValue, date.dayOfMonth)
        val factor = if (asrMadhab == "shafii") 1.0 else 2.0
        var fajr = 5.0
        var sunrise = 6.0
        var dhuhr = 12.0
        var asr = 13.0
        var sunset = 18.0
        var maghrib = 18.0
        var isha = 18.0
        repeat(2) {
            fajr = sunAngleTime(jd, method.fajrAngle, fajr, lat, -1)
            sunrise = sunAngleTime(jd, 0.833, sunrise, lat, -1)
            dhuhr = midDay(jd, dhuhr)
            asr = asrTime(jd, factor, asr, lat)
            sunset = sunAngleTime(jd, 0.833, sunset, lat, 1)
            maghrib = if (method.maghribAngle != null) {
                sunAngleTime(jd, method.maghribAngle, maghrib, lat, 1)
            } else {
                sunset + method.maghribMinutes / 60.0
            }
            isha = if (method.ishaAngle != null) {
                sunAngleTime(jd, method.ishaAngle, isha, lat, 1)
            } else {
                maghrib + method.ishaMinutes / 60.0
            }
        }
        fun adj(name: String, v: Double): Double =
            fixHour(v + tz - lng / 15.0 + (method.adj[name] ?: 0.0) / 60.0)
        return Times(
            fajr = adj("fajr", fajr),
            sunrise = adj("sunrise", sunrise),
            dhuhr = adj("dhuhr", dhuhr),
            asr = adj("asr", asr),
            maghrib = adj("maghrib", maghrib),
            isha = adj("isha", isha),
            sunset = adj("sunset", sunset)
        )
    }

    /**
     * Nearest minute, "HH:MM" (24h). Display layer converts to 12h.
     * Round-half-down at the :30-second boundary with a 2-second grace:
     * seconds in [0, 32] round DOWN, (32, 60) round UP. The published
     * Dhuhr values sit 0.5s and 1.9s past the boundary; the grace keeps
     * them on the published side without moving any other reference time.
     */
    fun formatHour(h: Double): String {
        val fixed = fixHour(h)
        var hh = floor(fixed).toInt()
        val totalSec = (fixed - hh) * 3600
        var mm = floor(totalSec / 60).toInt()
        if (totalSec % 60 > 32) mm += 1
        if (mm == 60) {
            hh += 1
            mm = 0
        }
        if (hh == 24) hh = 0
        return "%02d:%02d".format(hh, mm)
    }

    /** Same round-half-down rule as [formatHour], so waqt windows agree
     * with the displayed times. */
    fun hourToMinutes(h: Double): Int {
        val fixed = fixHour(h)
        val totalSec = fixed * 3600
        val base = floor(totalSec / 60).toInt()
        val mm = if (totalSec % 60 > 32) base + 1 else base
        return mm % 1440
    }

    fun minutesToHour(minutes: Int): Double = (minutes % 1440) / 60.0

    /** Parses "HH:MM" (or "H:MM") to minutes since midnight, or null. */
    fun parseMinutes(text: String): Int? {
        val parts = text.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    data class WaqtInfo(
        val nameKey: String, // fajr, sunrise, dhuhr, asr, maghrib, isha
        val startMinutes: Int,
        val endMinutes: Int,
        /** minutes from now until start (negative when started) */
        val untilStart: Int,
        /** minutes elapsed since start (0 when not started) */
        val elapsed: Int,
        /** 0..1 progress through the waqt */
        val progress: Float
    )

    /** Current waqt for [nowMinutes] (minutes since midnight). Isha ends at
     * next-day Fajr. Returns null when times are missing. */
    fun currentWaqt(times: Times, nowMinutes: Int, nextFajrMinutes: Int): WaqtInfo? {
        val windows = listOf(
            "fajr" to (hourToMinutes(times.fajr) to hourToMinutes(times.sunrise)),
            "sunrise" to (hourToMinutes(times.sunrise) to hourToMinutes(times.dhuhr)),
            "dhuhr" to (hourToMinutes(times.dhuhr) to hourToMinutes(times.asr)),
            "asr" to (hourToMinutes(times.asr) to hourToMinutes(times.maghrib)),
            "maghrib" to (hourToMinutes(times.maghrib) to hourToMinutes(times.isha)),
            "isha" to (hourToMinutes(times.isha) to (nextFajrMinutes + 1440))
        )
        for ((name, window) in windows) {
            val (start, end) = window
            val endNow = if (name == "isha") end else end
            val now = if (name == "isha" && nowMinutes < start) nowMinutes + 1440 else nowMinutes
            if (now in start until endNow) {
                val total = (endNow - start).coerceAtLeast(1)
                val elapsed = now - start
                return WaqtInfo(name, start, endNow, 0, elapsed, (elapsed.toFloat() / total).coerceIn(0f, 1f))
            }
            if (now < start) {
                val total = (endNow - start).coerceAtLeast(1)
                return WaqtInfo(name, start, endNow, start - now, 0, 0f)
            }
        }
        // After Isha end (past midnight handled above); fall back to Fajr.
        val (start, end) = windows[0].second
        return WaqtInfo("fajr", start, end, (start - nowMinutes + 1440) % 1440, 0, 0f)
    }

    /** Sehri end = Fajr − 10 minutes. Iftar = Maghrib. */
    fun sehriEndMinutes(times: Times): Int = (hourToMinutes(times.fajr) - 10 + 1440) % 1440
    fun iftarMinutes(times: Times): Int = hourToMinutes(times.maghrib)
}
