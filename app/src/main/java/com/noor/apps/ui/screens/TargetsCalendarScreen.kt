package com.noor.apps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.AmalDayProgress
import com.noor.apps.data.db.AmalItem
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.theme.NoorColors
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.launch

// ============================== DAILY TARGETS CALENDAR (1.0.8) ==============================
// Which amals/targets fall on each day of the month. Reuses the plain
// Column+Row calendar grid from FastingScreen (no lazy layout inside a
// scrolling Column — the construct that can crash on some devices).

/**
 * Shared "is this amal due on this date" rule, following the amal's own
 * duration system: daily/indefinite = every day; weekly = the picked
 * weekdays; set_days = startDate + durationDays (and the picked
 * weekdays, if any); startDate/endDate bound the range when set.
 * Weekdays use java.time DayOfWeek values (1 = Monday … 7 = Sunday),
 * the same numbering the add-amal form stores.
 */
internal fun amalDueOn(item: AmalItem, date: LocalDate): Boolean {
    val start = item.startDate.takeIf { it.isNotBlank() }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = item.endDate.takeIf { it.isNotBlank() }
        ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    if (start != null && date < start) return false
    if (end != null && date > end) return false
    val days = item.weekdays.split(",").mapNotNull { it.toIntOrNull() }.toSet()
    return when (item.durationKind) {
        "weekly" -> days.isEmpty() || days.contains(date.dayOfWeek.value)
        "set_days" -> {
            if (start != null && item.durationDays > 0 &&
                date > start.plusDays(item.durationDays.toLong())
            ) return false
            days.isEmpty() || days.contains(date.dayOfWeek.value)
        }
        else -> true // "daily" / "indefinite" (and anything unknown): every day.
    }
}

@Composable
fun TargetsCalendarScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    val amals by ui.repo.amal.getAmals().collectAsState(initial = emptyList())
    var progressVersion by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<List<AmalDayProgress>>(emptyList()) }
    LaunchedEffect(progressVersion) {
        progress = ui.repo.amal.getAllProgress()
    }
    val progressMap = remember(progress) {
        progress.associateBy { it.amalId to it.date }
    }
    // Only amals that actually carry a target belong on this calendar.
    val targets = remember(amals) {
        amals.filter { it.archived == 0 && (it.dailyTarget > 0 || it.totalTarget > 0) }
    }

    fun isDone(item: AmalItem, date: LocalDate): Boolean {
        val p = progressMap[item.id to date.toString()] ?: return false
        return if (item.goalType == "checkmark") p.done == 1
        else if (item.dailyTarget > 0) p.count >= item.dailyTarget
        else p.count > 0
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.targets_calendar_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.targets_calendar_note),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("‹", fontSize = 28.sp, modifier = Modifier.clickable { month = month.minusMonths(1) }.padding(8.dp))
            Text(
                "${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ui.num(month.year)}",
                fontWeight = FontWeight.Bold
            )
            Text("›", fontSize = 28.sp, modifier = Modifier.clickable { month = month.plusMonths(1) }.padding(8.dp))
        }
        // Weekday header (Saturday first, Bangladesh convention).
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            listOf(
                R.string.weekday_sat, R.string.weekday_sun, R.string.weekday_mon,
                R.string.weekday_tue, R.string.weekday_wed, R.string.weekday_thu,
                R.string.weekday_fri
            ).forEach { res ->
                Text(
                    stringResource(res), fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f), textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        val firstDay = month.atDay(1)
        // Week starts Saturday: offset = (dayOfWeek + 1) % 7.
        val offset = (firstDay.dayOfWeek.value + 1) % 7
        val cells = mutableListOf<LocalDate?>()
        repeat(offset) { cells += null }
        for (d in 1..month.lengthOfMonth()) cells += month.atDay(d)
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            cells.chunked(7).forEach { rowCells ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    rowCells.forEach { day ->
                        if (day == null) {
                            Box(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val due = targets.filter { amalDueOn(it, day) }
                            val done = due.count { isDone(it, day) }
                            val isToday = day == LocalDate.now()
                            val isSelected = day == selected
                            val onColoredBg = isSelected ||
                                (due.isNotEmpty() && done == due.size)
                            val bg = when {
                                isSelected -> NoorColors.SoftGold
                                due.isNotEmpty() && done == due.size -> NoorColors.PrayedGreen
                                due.isNotEmpty() -> NoorColors.Border
                                else -> Color.Transparent
                            }
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                                    .background(bg)
                                    .clickable { selected = day },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        ui.num(day.dayOfMonth), fontSize = 13.sp,
                                        color = if (onColoredBg) Color.White
                                        else MaterialTheme.colorScheme.onBackground,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (due.isNotEmpty()) {
                                        Text(
                                            "${ui.num(done)}/${ui.num(due.size)}", fontSize = 9.sp,
                                            color = if (onColoredBg) Color.White
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // ---- Selected day's targets ----
        SectionTitle(
            "${stringResource(R.string.targets_due_day)} · " +
                "${ui.num(selected.dayOfMonth)} " +
                selected.month.name.lowercase().replaceFirstChar { it.uppercase() }
        )
        val dueToday = targets.filter { amalDueOn(it, selected) }
        if (dueToday.isEmpty()) {
            Text(
                stringResource(R.string.targets_no_due),
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
            )
        }
        // 1.0.9 (B+A): serial numbers on every due-today row; the "+"
        // button counts RAKAH for prayer-type amals (per-session rakah,
        // else 1) — same rule as My Amals.
        dueToday.forEachIndexed { idx, item ->
            val p = progressMap[item.id to selected.toString()]
            val count = p?.count ?: 0
            val done = (p?.done ?: 0) == 1
            val isPrayerAmal = item.amalType == "prayer" || item.amalType == "nafl"
            val rakahStep = item.rakah.coerceAtLeast(1)
            NoorCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            if (item.dailyTarget > 0) append(
                                "${stringResource(R.string.amal_daily_target)} " +
                                    "${ui.num(count)}/${ui.num(item.dailyTarget)} "
                            ) else append("${stringResource(R.string.dhikr_today)}: ${ui.num(count)} ")
                            if (item.totalTarget > 0) append(
                                "${stringResource(R.string.amal_total_target)} " +
                                    ui.num(item.totalTarget)
                            )
                        }
                        Text(
                            meta.trim(), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when (item.goalType) {
                        "checkmark" -> Switch(
                            checked = done,
                            onCheckedChange = {
                                scope.launch {
                                    ui.repo.tickAmalDone(item.id, selected.toString(), it)
                                    progressVersion++
                                }
                            }
                        )
                        else -> OutlinedButton(onClick = {
                            scope.launch {
                                ui.repo.countAmal(
                                    item.id, selected.toString(),
                                    if (isPrayerAmal) rakahStep else item.countPerSession
                                )
                                progressVersion++
                            }
                        }) {
                            Text(
                                if (isPrayerAmal) "+ ${ui.num(rakahStep)} ${stringResource(R.string.rakah)}"
                                else "+ ${ui.num(item.countPerSession)}"
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}
