package com.noor.apps.util

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Real weather for the dynamic weather effect (1.1.1, Settings → পেইজ ও
 * ডিসপ্লে → ডায়নামিক আবহাওয়া ইফেক্ট).
 *
 * Source: Open-Meteo (https://open-meteo.com) — free, no API key, no
 * account. Only the WMO weather code + temperature are read, using the
 * latitude/longitude the user already set for prayer times. NOTHING is
 * invented: when there is no location, no network, or the request
 * fails, fetch() returns null and Home shows NO weather effect at all.
 * Results are cached in memory for 30 minutes so Home does not hammer
 * the API on every recomposition.
 */
object WeatherFetcher {
    enum class Condition { RAIN, SNOW, THUNDER, CLEAR }

    data class Result(val condition: Condition, val tempC: Double?)

    private var cachedAt = 0L
    private var cached: Result? = null
    private const val CACHE_MS = 30 * 60 * 1000L

    /** WMO weather codes → our three effect conditions. */
    fun conditionForCode(code: Int): Condition = when (code) {
        // Drizzle / rain / freezing rain / rain showers.
        in 51..67, in 80..82 -> Condition.RAIN
        // Snow fall / snow grains / snow showers.
        in 71..77, 85, 86 -> Condition.SNOW
        // Thunderstorm (with or without hail).
        in 95..99 -> Condition.THUNDER
        else -> Condition.CLEAR
    }

    suspend fun fetch(lat: Double, lng: Double): Result? = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (now - cachedAt < CACHE_MS) return@withContext cached
        val result: Result? = try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lng" +
                    "&current=weather_code,temperature_2m&timezone=auto"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                null
            } else {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val current = JSONObject(body).optJSONObject("current")
                val code = current?.optInt("weather_code", -1) ?: -1
                if (code < 0) {
                    null
                } else {
                    val temp = current.optDouble("temperature_2m", Double.NaN)
                        .takeIf { it.isFinite() }
                    Result(conditionForCode(code), temp)
                }
            }
        } catch (e: Exception) {
            null
        }
        cachedAt = now
        cached = result
        result
    }
}
