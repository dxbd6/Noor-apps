package com.noor.apps.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.noor.apps.data.SettingsStore
import com.noor.apps.util.PrayerCalc
import java.time.LocalDate

/**
 * Resolves the day's prayer times: computed from lat/lng when set, with any
 * manually entered times overriding the computed ones (manual precedence).
 * Returns null when neither location nor manual times are set — the UI then
 * shows the "set a location" hint instead of inventing times.
 */
@Composable
fun rememberPrayerTimes(settings: SettingsStore, date: LocalDate): PrayerCalc.Times? {
    val lat by settings.prayerLatFlow.collectAsState(initial = "")
    val lng by settings.prayerLngFlow.collectAsState(initial = "")
    val method by settings.prayerMethodFlow.collectAsState(initial = "dubai")
    val madhab by settings.asrMadhabFlow.collectAsState(initial = "hanafi")
    val manualFajr by settings.flow(SettingsStore.MANUAL_FAJR, "").collectAsState(initial = "")
    val manualSunrise by settings.flow(SettingsStore.MANUAL_SUNRISE, "").collectAsState(initial = "")
    val manualDhuhr by settings.flow(SettingsStore.MANUAL_DHUHR, "").collectAsState(initial = "")
    val manualAsr by settings.flow(SettingsStore.MANUAL_ASR, "").collectAsState(initial = "")
    val manualMaghrib by settings.flow(SettingsStore.MANUAL_MAGHRIB, "").collectAsState(initial = "")
    val manualIsha by settings.flow(SettingsStore.MANUAL_ISHA, "").collectAsState(initial = "")

    val latD = lat.toDoubleOrNull()
    val lngD = lng.toDoubleOrNull()
    var times: PrayerCalc.Times? = null
    if (latD != null && lngD != null) {
        times = PrayerCalc.compute(date, latD, lngD, method, madhab)
    }
    val manual = mapOf(
        "fajr" to manualFajr, "sunrise" to manualSunrise, "dhuhr" to manualDhuhr,
        "asr" to manualAsr, "maghrib" to manualMaghrib, "isha" to manualIsha
    )
    val hasManual = manual.values.any { it.isNotBlank() }
    if (hasManual) {
        if (times == null) {
            // Manual-only: usable only when all six are set.
            if (manual.values.all { it.isNotBlank() }) {
                fun h(key: String): Double {
                    val mins = PrayerCalc.parseMinutes(manual[key]!!) ?: 0
                    return PrayerCalc.minutesToHour(mins)
                }
                times = PrayerCalc.Times(h("fajr"), h("sunrise"), h("dhuhr"), h("asr"), h("maghrib"), h("isha"), h("maghrib"))
            }
        } else {
            fun override(field: Double, key: String): Double {
                val m = manual[key].orEmpty()
                if (m.isBlank()) return field
                val mins = PrayerCalc.parseMinutes(m) ?: return field
                return PrayerCalc.minutesToHour(mins)
            }
            times = PrayerCalc.Times(
                fajr = override(times.fajr, "fajr"),
                sunrise = override(times.sunrise, "sunrise"),
                dhuhr = override(times.dhuhr, "dhuhr"),
                asr = override(times.asr, "asr"),
                maghrib = override(times.maghrib, "maghrib"),
                isha = override(times.isha, "isha"),
                sunset = times.sunset
            )
        }
    }
    return times
}

/** "HH:mm" string for a computed hour value (used for the waqt card). */
fun hourToClock(hour: Double): String = PrayerCalc.formatHour(hour)
