package com.noor.apps.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.prayerNameRes
import com.noor.apps.ui.common.rememberPrayerTimes
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Bengali
import com.noor.apps.util.Formatters
import com.noor.apps.util.PrayerCalc
import com.noor.apps.util.WeatherFetcher
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

/**
 * 1.1.3 (C): the dedicated "নামাজের সময়" sub-page. The sun-arc waqt
 * card and the prayer timetable card (with the Sahri/Iftar strip) used
 * to live on Home; they now live here, reachable from the More menu
 * and from the prayer section. Everything else is unchanged: the same
 * live countdown, sun position, Hijri/Bengali dates, mosque skyline
 * and real-weather effect, computed from the user's own location or
 * manual times. Today only — the prayer tracker keeps date navigation.
 */
@Composable
fun PrayerTimesScreen(ui: NoorUi) {
    val date = LocalDate.now()
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalTime.now()
        }
    }
    // Auto-refresh interval, artwork and weather-effect prefs (1.1.1),
    // and the location — the same sources Home used for these cards.
    val refreshHours by ui.settings.pageRefreshHoursFlow.collectAsState(initial = "24")
    val showArtwork by ui.settings.pageArtworkFlow.collectAsState(initial = true)
    val weatherEffectOn by ui.settings.pageWeatherEffectFlow.collectAsState(initial = true)
    val prayerLat by ui.settings.prayerLatFlow.collectAsState(initial = "")
    val prayerLng by ui.settings.prayerLngFlow.collectAsState(initial = "")
    var refreshKey by remember { mutableStateOf(0) }
    val refreshHoursInt = refreshHours.toIntOrNull()?.takeIf { it in setOf(1, 6, 12, 24) } ?: 24
    LaunchedEffect(refreshHoursInt) {
        while (true) {
            delay(refreshHoursInt * 3_600_000L)
            refreshKey++
        }
    }
    // Real weather (Open-Meteo, no key) for the dynamic effect — only
    // when the toggle is on and a location is set; null means "no
    // effect at all", never a faked one.
    var weather by remember { mutableStateOf<WeatherFetcher.Result?>(null) }
    LaunchedEffect(refreshKey, prayerLat, prayerLng, weatherEffectOn) {
        val latD = prayerLat.toDoubleOrNull()
        val lngD = prayerLng.toDoubleOrNull()
        weather = if (weatherEffectOn && latD != null && lngD != null) {
            WeatherFetcher.fetch(latD, lngD)
        } else null
    }
    val times = key(refreshKey) { rememberPrayerTimes(ui.settings, date) }
    val nextFajrMinutes = remember(times, date) {
        if (times != null) PrayerCalc.hourToMinutes(times.fajr) else null
    }
    val nowMinutes = now.hour * 60 + now.minute
    val currentWaqt = remember(times, nowMinutes, nextFajrMinutes) {
        if (times != null) {
            PrayerCalc.currentWaqt(times, nowMinutes, nextFajrMinutes ?: PrayerCalc.hourToMinutes(times.fajr))
        } else null
    }

    SettingsScaffold(stringResource(R.string.prayer_times_title), ui) {
        NoorAnimatedEnter(0, ui.animationsOn) {
            SunArcWaqtCard(
                ui = ui, date = date, now = now, times = times,
                currentWaqt = currentWaqt, showArtwork = showArtwork,
                weather = weather
            )
        }
        Spacer(Modifier.height(12.dp))
        if (times != null) {
            NoorAnimatedEnter(30, ui.animationsOn) {
                PrayerTimetableCard(ui = ui, times = times, currentWaqt = currentWaqt)
            }
        }
    }
}

/** 1.1.1 (B): sun-arc waqt card — the reference app's hero visual,
 * rebuilt fresh with drawn shapes (no copied assets). Sky-blue card:
 * sun arc with the sun at the live position, countdown to the end of
 * the current waqt, sunrise/sunset chips, weekday, Hijri pill,
 * Gregorian | Bengali dates, and (when the artwork toggle is on) a
 * drawn mosque-skyline strip. When the weather effect is on and
 * Open-Meteo reports real rain/snow/thunder, animated drops fall over
 * the arc — never faked: no location / no network / clear sky means
 * no effect at all. */
@Composable
private fun SunArcWaqtCard(
    ui: NoorUi,
    date: LocalDate,
    now: LocalTime,
    times: PrayerCalc.Times?,
    currentWaqt: PrayerCalc.WaqtInfo?,
    showArtwork: Boolean,
    weather: WeatherFetcher.Result?
) {
    val navy = Color(0xFF123A5C)
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF8FC8E8), Color(0xFFE3F2FA)))
            )
    ) {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (times != null && currentWaqt != null) {
                    val waqt = currentWaqt
                    val nowMin = now.hour * 60 + now.minute
                    val started = waqt.elapsed > 0
                    val remainingSeconds = if (started) {
                        (waqt.endMinutes - nowMin) * 60 - now.second
                    } else 0
                    val untilSeconds = if (!started) {
                        (waqt.startMinutes - nowMin) * 60 - now.second
                    } else 0
                    // Sun arc with the weather overlay on top.
                    Box(Modifier.fillMaxWidth().height(118.dp)) {
                        SunArc(
                            sunriseMin = PrayerCalc.hourToMinutes(times.sunrise),
                            sunsetMin = PrayerCalc.hourToMinutes(times.sunset),
                            nowMin = nowMin,
                            modifier = Modifier.fillMaxWidth().height(118.dp)
                        )
                        if (weather != null && weather.condition != WeatherFetcher.Condition.CLEAR) {
                            WeatherEffectOverlay(
                                condition = weather.condition,
                                modifier = Modifier.fillMaxWidth().height(118.dp)
                            )
                        }
                        // Waqt name + countdown chip, centred over the arc.
                        Column(
                            Modifier.fillMaxWidth().align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                stringResource(prayerNameRes(waqt.nameKey)),
                                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = navy,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier.clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.92f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        stringResource(
                                            if (started) R.string.home_waqt_ends_in
                                            else R.string.home_waqt_starts_in
                                        ),
                                        fontSize = 12.sp, color = navy.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        Formatters.duration(
                                            (if (started) remainingSeconds else untilSeconds)
                                                .coerceAtLeast(0) * 1000L,
                                            ui.bnDigits
                                        ),
                                        fontSize = 24.sp, fontWeight = FontWeight.Bold, color = navy,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        // Weather chip — the real condition label only.
                        if (weather != null && weather.condition != WeatherFetcher.Condition.CLEAR) {
                            Box(
                                Modifier.align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.92f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    stringResource(
                                        when (weather.condition) {
                                            WeatherFetcher.Condition.RAIN -> R.string.weather_rain
                                            WeatherFetcher.Condition.SNOW -> R.string.weather_snow
                                            else -> R.string.weather_thunder
                                        }
                                    ),
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold, color = navy,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    // Sunrise / sunset chips.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SunChip(stringResource(R.string.sunrise), times.sunrise, ui)
                        SunChip(stringResource(R.string.sunset), times.sunset, ui)
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    Text(stringResource(R.string.no_times_set), fontSize = 14.sp, color = navy)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.timetable),
                        color = navy, fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { ui.navigate("settings_timetable") }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                // Weekday + Hijri pill + Gregorian | Bengali dates.
                Text(
                    Bengali.banglaWeekday(date),
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, color = navy,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Box(
                        Modifier.clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.85f))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        val hijriLine = Bengali.hijriDateLine(date)
                        Text(
                            if (hijriLine.isNotBlank()) hijriLine else Bengali.englishDateLine(date),
                            fontSize = 13.sp, color = navy,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    val gregLine = if (ui.bnDigits) Bengali.gregorianDateLineBn(date)
                    else Bengali.englishDateLine(date)
                    Text(
                        gregLine, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = navy,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "|", fontSize = 14.sp, color = navy.copy(alpha = 0.5f),
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    val bnShort = Bengali.banglaDateShort(date)
                    Text(
                        if (bnShort.isNotBlank()) bnShort else "—",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold, color = navy,
                        modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { ui.navigate("prayer") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        border = BorderStroke(1.5.dp, navy),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = navy)
                    ) { Text(stringResource(R.string.details)) }
                    OutlinedButton(
                        onClick = { ui.navigate("settings_timetable") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        border = BorderStroke(1.5.dp, navy),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = navy)
                    ) { Text(stringResource(R.string.home_timetable_btn)) }
                }
            }
            // Mosque skyline strip along the bottom edge (artwork toggle).
            if (showArtwork) {
                MosqueSkyline(Modifier.fillMaxWidth().height(56.dp))
            }
        }
    }
}

/** Sun arc: a semicircle from sunrise (left horizon) to sunset (right
 * horizon) with the sun at the live position. Before sunrise / after
 * sunset the sun rests dimmed at the nearest horizon. */
@Composable
private fun SunArc(sunriseMin: Int, sunsetMin: Int, nowMin: Int, modifier: Modifier = Modifier) {
    val arcColor = Color(0xFF2E7FC2)
    val sunColor = Color(0xFFFFC93C)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h - 8.dp.toPx()
        val radius = (w / 2f - 16.dp.toPx()).coerceAtLeast(10f)
        // Arc (upper semicircle: 180° → 0° through the top).
        drawArc(
            color = arcColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(cx - radius, cy - radius),
            size = Size(radius * 2, radius * 2),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        // Horizon line.
        drawLine(
            color = arcColor.copy(alpha = 0.35f),
            start = Offset(8.dp.toPx(), cy),
            end = Offset(w - 8.dp.toPx(), cy),
            strokeWidth = 1.5.dp.toPx()
        )
        // Sun position: t=0 left horizon, t=0.5 top, t=1 right horizon.
        val span = (sunsetMin - sunriseMin).coerceAtLeast(1)
        val t = ((nowMin - sunriseMin).toFloat() / span).coerceIn(0f, 1f)
        val isDay = nowMin in sunriseMin..sunsetMin
        val angle = PI * (1.0 - t)
        val sx = cx + radius * cos(angle).toFloat()
        val sy = cy - radius * sin(angle).toFloat()
        drawCircle(color = sunColor.copy(alpha = 0.25f), radius = 22.dp.toPx(), center = Offset(sx, sy))
        drawCircle(
            color = if (isDay) sunColor else sunColor.copy(alpha = 0.45f),
            radius = 11.dp.toPx(), center = Offset(sx, sy)
        )
        // End dots (sunrise / sunset).
        drawCircle(color = arcColor, radius = 5.dp.toPx(), center = Offset(cx - radius, cy))
        drawCircle(color = arcColor, radius = 5.dp.toPx(), center = Offset(cx + radius, cy))
    }
}

@Composable
private fun SunChip(label: String, hour: Double, ui: NoorUi) {
    Box(
        Modifier.clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.9f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            "$label ${Formatters.clockTime(PrayerCalc.formatHour(hour), ui.use24h, ui.bnDigits)}",
            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF123A5C),
            maxLines = 1
        )
    }
}

/** Drawn mosque skyline strip (simple shapes — no copied image):
 * central dome, minarets, smaller domes, trees and a grass band. */
@Composable
private fun MosqueSkyline(modifier: Modifier = Modifier) {
    val mosque = Color(0xFF33565E)
    val mosqueDark = Color(0xFF27444C)
    val grass = Color(0xFF7CB342)
    val gold = Color(0xFFFFC93C)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val groundY = h * 0.78f
        // Grass band.
        drawRect(color = grass, topLeft = Offset(0f, groundY), size = Size(w, h - groundY))
        // Distant small domes row.
        val domeR = h * 0.10f
        var x = w * 0.06f
        while (x < w) {
            drawArc(
                color = mosque.copy(alpha = 0.55f),
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(x - domeR, groundY - domeR),
                size = Size(domeR * 2, domeR * 2)
            )
            x += domeR * 2.6f
        }
        // Minarets.
        val minW = w * 0.022f
        val minH = h * 0.62f
        listOf(w * 0.10f, w * 0.88f).forEach { mx ->
            drawRect(color = mosque, topLeft = Offset(mx, groundY - minH), size = Size(minW, minH))
            drawArc(
                color = mosque,
                startAngle = 180f, sweepAngle = 180f, useCenter = true,
                topLeft = Offset(mx - minW * 0.4f, groundY - minH - minW * 1.2f),
                size = Size(minW * 1.8f, minW * 1.8f)
            )
            drawCircle(
                color = gold, radius = 2.dp.toPx(),
                center = Offset(mx + minW / 2, groundY - minH - minW * 1.4f)
            )
        }
        // Central dome + drum.
        val cx = w / 2f
        val bigR = h * 0.26f
        drawRect(
            color = mosqueDark,
            topLeft = Offset(cx - bigR * 0.9f, groundY - bigR * 0.9f),
            size = Size(bigR * 1.8f, bigR * 0.9f)
        )
        drawArc(
            color = mosqueDark,
            startAngle = 180f, sweepAngle = 180f, useCenter = true,
            topLeft = Offset(cx - bigR, groundY - bigR * 0.9f - bigR),
            size = Size(bigR * 2, bigR * 2)
        )
        // Finial.
        drawLine(
            color = gold,
            start = Offset(cx, groundY - bigR * 1.9f - 6.dp.toPx()),
            end = Offset(cx, groundY - bigR * 1.9f + 2.dp.toPx()),
            strokeWidth = 2.dp.toPx()
        )
        drawCircle(
            color = gold, radius = 2.5.dp.toPx(),
            center = Offset(cx, groundY - bigR * 1.9f - 7.dp.toPx())
        )
        // Trees (simple triangles).
        listOf(w * 0.24f, w * 0.76f, w * 0.33f).forEach { tx ->
            val th = h * 0.22f
            val tw = w * 0.03f
            drawPath(
                path = Path().apply {
                    moveTo(tx, groundY - th)
                    lineTo(tx - tw, groundY)
                    lineTo(tx + tw, groundY)
                    close()
                },
                color = Color(0xFF2E7D32)
            )
        }
    }
}

/** Animated rain / snow over the waqt card, driven ONLY by the real
 * Open-Meteo condition. Drops are deterministic pseudo-random streaks;
 * the animation loops while the condition holds. */
@Composable
private fun WeatherEffectOverlay(condition: WeatherFetcher.Condition, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "weather")
    val progress by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "weatherProgress"
    )
    val drops = remember(condition) {
        val rnd = Random(condition.ordinal * 977 + 13)
        List(26) { Triple(rnd.nextFloat(), rnd.nextFloat(), 0.5f + rnd.nextFloat() * 0.9f) }
    }
    val isSnow = condition == WeatherFetcher.Condition.SNOW
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drops.forEach { (xFrac, y0, speed) ->
            val y = ((y0 + progress * speed) % 1f) * h
            val x = xFrac * w +
                if (isSnow) (sin((progress * 6.283f + y0 * 10f).toDouble()).toFloat() * 6.dp.toPx()) else 0f
            if (isSnow) {
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = 3.dp.toPx(), center = Offset(x, y))
            } else {
                drawLine(
                    color = Color(0xFF5B9BD5).copy(alpha = 0.75f),
                    start = Offset(x, y),
                    end = Offset(x - 3.dp.toPx(), y + 12.dp.toPx()),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round
                )
            }
        }
    }
}

/** 1.1.1 (B): prayer timetable card — current prayer highlighted,
 * all five prayers in a row, Sahri-ends / Iftar-starts strip. The
 * layout is weight-based with single-line texts, so nothing can
 * truncate mid-word like the reference app's "Magh…" / "05:3" bugs. */
@Composable
private fun PrayerTimetableCard(
    ui: NoorUi,
    times: PrayerCalc.Times,
    currentWaqt: PrayerCalc.WaqtInfo?
) {
    val five = listOf(
        "fajr" to times.fajr,
        "dhuhr" to times.dhuhr,
        "asr" to times.asr,
        "maghrib" to times.maghrib,
        "isha" to times.isha
    )
    NoorCard(flat = true) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.prayer_timetable_title),
                fontWeight = FontWeight.Bold, fontSize = 16.sp,
                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                "${stringResource(R.string.details)} ›",
                color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.clickable { ui.navigate("prayer") }
            )
        }
        Spacer(Modifier.height(10.dp))
        // Current prayer row.
        if (currentWaqt != null) {
            val startClock = Formatters.clockTime(
                LocalTime.of(currentWaqt.startMinutes / 60, currentWaqt.startMinutes % 60),
                ui.use24h, ui.bnDigits
            )
            val endClock = Formatters.clockTime(
                LocalTime.of((currentWaqt.endMinutes % 1440) / 60, (currentWaqt.endMinutes % 1440) % 60),
                ui.use24h, ui.bnDigits
            )
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NoorColors.SurfaceWarm)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(prayerNameRes(currentWaqt.nameKey)),
                    fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(NoorColors.SoftGold)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        "• ${stringResource(R.string.home_current)}",
                        fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "$startClock → $endClock",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        // Five prayer tiles.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            five.forEach { (key, hour) ->
                val isCurrent = currentWaqt?.nameKey == key
                Column(
                    Modifier.weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isCurrent) Color(0xFFE3F0EA)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .then(
                            if (isCurrent) Modifier.border(
                                1.5.dp, NoorColors.DeepEmerald, RoundedCornerShape(12.dp)
                            ) else Modifier
                        )
                        .padding(vertical = 10.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        Modifier.size(30.dp).clip(CircleShape)
                            .background(if (isCurrent) NoorColors.DeepEmerald else NoorColors.Border),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(prayerNameRes(key)).take(1),
                            color = if (isCurrent) Color.White else NoorColors.DeepEmerald,
                            fontWeight = FontWeight.Bold, fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(prayerNameRes(key)),
                        fontSize = 12.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        color = if (isCurrent) NoorColors.DeepEmerald else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Text(
                        Formatters.clockTime(PrayerCalc.formatHour(hour), ui.use24h, ui.bnDigits),
                        fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Sahri ends / Iftar starts strip.
        Row(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val sehriMin = PrayerCalc.sehriEndMinutes(times)
            val iftarMin = PrayerCalc.iftarMinutes(times)
            Text(
                "${stringResource(R.string.sahri_ends)} ${
                    Formatters.clockTime(
                        LocalTime.of(sehriMin / 60, sehriMin % 60), ui.use24h, ui.bnDigits
                    )
                }",
                fontSize = 12.sp, modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center, maxLines = 1
            )
            Box(Modifier.width(1.dp).height(18.dp).background(MaterialTheme.colorScheme.outline))
            Text(
                "${stringResource(R.string.iftar_starts)} ${
                    Formatters.clockTime(
                        LocalTime.of(iftarMin / 60, iftarMin % 60), ui.use24h, ui.bnDigits
                    )
                }",
                fontSize = 12.sp, modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center, maxLines = 1
            )
        }
    }
}
