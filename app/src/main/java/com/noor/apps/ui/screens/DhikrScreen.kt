package com.noor.apps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.DhikrEntry
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.CategoryChipsRow
import com.noor.apps.ui.common.categoryChipOptions
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.CustomCountControl
import com.noor.apps.ui.common.EmptyState
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.TwoSidedSessionRow
import com.noor.apps.ui.common.SummaryCard
import com.noor.apps.ui.common.timeCategoryLabel
import com.noor.apps.ui.common.timeCategoryLabelForId
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Formatters
import com.noor.apps.util.PdfHelper
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DhikrScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dateStr = LocalDate.now().toString()

    LaunchedEffect(Unit) { ui.repo.ensureDhikrSeeds() }

    val entries by ui.repo.dhikr.getVisibleEntries().collectAsState(initial = emptyList())
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    val dayCounts by ui.repo.dhikr.getDayCounts(dateStr).collectAsState(initial = emptyList())
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editEntry by remember { mutableStateOf<DhikrEntry?>(null) }
    var showTimeReport by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var pendingRetry by remember { mutableStateOf(0) }

    val selected = entries.firstOrNull { it.id == selectedId } ?: entries.firstOrNull()
    LaunchedEffect(selected?.id) {
        if (selected != null && selectedId != selected.id) selectedId = selected.id
    }
    val todayCount = dayCounts.firstOrNull { it.entryId == selected?.id }?.count ?: 0

    // ---- Session timer (paused time excluded) ----
    var timerRunning by remember { mutableStateOf(false) }
    var timerStart by remember { mutableStateOf(0L) }
    var accumulatedMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000)
            nowMs = System.currentTimeMillis()
        }
    }
    val sessionMs = accumulatedMs + if (timerRunning) nowMs - timerStart else 0L

    // Auto-finish the running session when switching dhikr.
    val prevSelectedId = remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selected?.id) {
        val prev = prevSelectedId.value
        if (prev != null && prev != selected?.id) {
            val prevCount = dayCounts.firstOrNull { it.entryId == prev }?.count ?: 0
            if (sessionMs > 0) {
                ui.repo.saveDhikrSession(prev, dateStr, timerStart, sessionMs, prevCount)
            }
            timerRunning = false
            accumulatedMs = 0L
        }
        prevSelectedId.value = selected?.id
    }

    val sessions by ui.repo.dhikr.getSessions(selected?.id ?: "").collectAsState(initial = emptyList())
    val totalCount by ui.repo.dhikr.getTotalCount(selected?.id ?: "").collectAsState(initial = 0)

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.dhikr_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        // ---- Slider of dhikr entries ----
        if (entries.isEmpty()) {
            EmptyState(stringResource(R.string.no_data))
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(entries) { idx, entry ->
                    val isSel = entry.id == selected?.id
                    val count = dayCounts.firstOrNull { it.entryId == entry.id }?.count ?: 0
                    Box(
                        Modifier
                            .width(200.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(if (isSel) NoorColors.DeepEmerald else NoorColors.Border)
                            .clickable { selectedId = entry.id }
                            .padding(12.dp)
                    ) {
                        Column {
                            // 1.0.9 (B): serial number prefix (the emerald
                            // SerialBadge would be invisible on the selected
                            // emerald card, so the number rides with the name).
                            Text(
                                "${ui.num(idx + 1)}. ${entry.name}",
                                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                color = if (isSel) Color.White else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1
                            )
                            Text(
                                "${stringResource(R.string.dhikr_today)}: ${ui.num(count)}",
                                fontSize = 12.sp,
                                color = if (isSel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${stringResource(R.string.dhikr_target)}: ${ui.num(entry.target)}",
                                fontSize = 12.sp,
                                color = if (isSel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // ---- VISIBLE fixed full-width add button (not at the slider's end) ----
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(12.dp))

        if (selected != null) {
            NoorAnimatedEnter(0, ui.animationsOn) {
                // ---- Big tap card with gold ring ----
                NoorCard(goldBorder = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(selected.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        if (selected.arabic.isNotBlank()) {
                            Text(selected.arabic, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 4.dp))
                        }
                        if (selected.meaning.isNotBlank()) {
                            Text(selected.meaning, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(12.dp))
                        val progress = if (selected.target > 0) todayCount.toFloat() / selected.target else 0f
                        ProgressRing(progress = progress, size = 180.dp, stroke = 12.dp, animated = ui.animationsOn) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    ui.num(todayCount),
                                    fontSize = 44.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald
                                )
                                Text(
                                    "${stringResource(R.string.dhikr_target)} ${ui.num(selected.target)}",
                                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        val remaining = (selected.target - todayCount).coerceAtLeast(0)
                        Text(
                            "${stringResource(R.string.dhikr_remaining)}: ${ui.num(remaining)}",
                            fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                        val selTimeLabel = timeCategoryLabelForId(timeCats, selected.timeCategoryId)
                        if (selTimeLabel.isNotBlank()) {
                            Text(
                                "${stringResource(R.string.preferred_time)}: $selTimeLabel",
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        // ---- Custom add/subtract (20:32): hand-counted amounts ----
                        CustomCountControl(
                            label = stringResource(R.string.tasbih_custom_add),
                            onAdd = { n ->
                                scope.launch {
                                    try {
                                        ui.repo.incrementDhikr(selected.id, dateStr, n)
                                        saveFailed = false
                                    } catch (e: Exception) {
                                        saveFailed = true
                                        pendingRetry = n
                                    }
                                }
                            },
                            onSubtract = { n ->
                                scope.launch {
                                    try {
                                        ui.repo.decrementDhikr(selected.id, dateStr, n)
                                        saveFailed = false
                                    } catch (e: Exception) {
                                        saveFailed = true
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.height(12.dp))
                        // Tap to count — large, thumb-friendly.
                        Button(
                            onClick = {
                                scope.launch {
                                    try {
                                        ui.repo.incrementDhikr(selected.id, dateStr, 1)
                                        saveFailed = false
                                    } catch (e: Exception) {
                                        saveFailed = true
                                        pendingRetry = 1
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = NoorColors.DeepEmerald, contentColor = Color.White
                            )
                        ) {
                            Text(stringResource(R.string.dhikr_tap_to_count), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        if (saveFailed) {
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.dhikr_save_failed), color = NoorColors.NotPrayedRed, fontSize = 13.sp)
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            ui.repo.incrementDhikr(selected.id, dateStr, pendingRetry)
                                            saveFailed = false
                                        } catch (e: Exception) {
                                            saveFailed = true
                                        }
                                    }
                                },
                                modifier = Modifier.height(48.dp)
                            ) { Text(stringResource(R.string.dhikr_retry_save)) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { scope.launch { ui.repo.incrementDhikr(selected.id, dateStr, 10) } },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(stringResource(R.string.dhikr_add_10)) }
                            OutlinedButton(
                                onClick = { scope.launch { ui.repo.decrementDhikr(selected.id, dateStr, 1) } },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(stringResource(R.string.dhikr_undo)) }
                            OutlinedButton(
                                onClick = { editEntry = selected },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(stringResource(R.string.edit)) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { ui.navigate("tasbih/${selected.id}") },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(stringResource(R.string.tasbih_open)) }
                            OutlinedButton(
                                onClick = { showTimeReport = true },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(stringResource(R.string.tasbih_time_report)) }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // ---- Session timer ----
            NoorCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(stringResource(R.string.dhikr_timing), fontWeight = FontWeight.Bold)
                        Text(Formatters.duration(sessionMs, ui.bnDigits), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (timerRunning) {
                                    accumulatedMs = sessionMs
                                    timerRunning = false
                                } else {
                                    timerStart = System.currentTimeMillis()
                                    nowMs = timerStart
                                    timerRunning = true
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(if (timerRunning) stringResource(R.string.dhikr_pause) else stringResource(R.string.dhikr_start_timer))
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    if (sessionMs > 0) {
                                        ui.repo.saveDhikrSession(selected.id, dateStr, timerStart, sessionMs, todayCount)
                                    }
                                    timerRunning = false
                                    accumulatedMs = 0L
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text(stringResource(R.string.dhikr_finish_save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { scope.launch { ui.repo.resetDhikrToday(selected.id, dateStr) } }) {
                    Text(stringResource(R.string.dhikr_reset_today), color = NoorColors.NotPrayedRed)
                }
            }
            Spacer(Modifier.height(12.dp))

            // ---- Two summary cards ----
            // 1.1.2 (2): the two totals are labelled by source, as in the
            // demo — the tap total (ALL days, including counts never saved
            // as a session) AND the subtotal from saved sessions only.
            // The two stores keep their semantics: deleting a session
            // never changes the day's tap total.
            val savedTotal = sessions.sumOf { it.count }
            val timesUnit = stringResource(R.string.unit_times)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    SummaryCard(
                        title = stringResource(R.string.dhikr_today),
                        items = listOf(
                            stringResource(R.string.count) to ui.num(todayCount),
                            stringResource(R.string.dhikr_total_time) to Formatters.duration(sessions.sumOf { it.durationMillis }, ui.bnDigits)
                        )
                    )
                }
                Box(Modifier.weight(1f)) {
                    SummaryCard(
                        title = stringResource(R.string.dhikr_total),
                        items = listOf(
                            "${stringResource(R.string.dhikr_total_count)} $timesUnit" to "${ui.num(totalCount)} $timesUnit",
                            stringResource(R.string.dhikr_saved_from_sessions) to "${ui.num(savedTotal)} $timesUnit",
                            stringResource(R.string.sessions) to ui.num(sessions.size)
                        )
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.dhikr_total_tap_note),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            // ---- Two-sided session list (1.0.9 C): LEFT serial + date +
            // time + timing, RIGHT the count number BIG ----
            SectionTitle(stringResource(R.string.dhikr_sessions))
            if (sessions.isEmpty()) {
                Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                sessions.forEachIndexed { i, s ->
                    TwoSidedSessionRow(
                        serial = i + 1,
                        bnDigits = ui.bnDigits,
                        dateText = s.date,
                        timeText = ui.clockMillis(s.startTimeMillis),
                        timingText = timeCategoryLabelForId(timeCats, selected?.timeCategoryId ?: ""),
                        bigValue = ui.num(s.count),
                        bigUnit = stringResource(R.string.unit_times),
                        extraText = Formatters.duration(s.durationMillis, ui.bnDigits),
                        onDelete = { scope.launch { ui.repo.dhikr.deleteSession(s.id) } }
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
            // 1.1.2 (2): why the history total can be smaller than the
            // "মোট হিসাব" total — only saved sessions are listed here.
            Text(
                stringResource(R.string.dhikr_history_note, ui.num(savedTotal)),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))

            // ---- Per-dhikr reports ----
            val dhikrReportLabel = stringResource(R.string.dhikr_report)
            val dhikrTodayLabel = stringResource(R.string.dhikr_today)
            val dhikrTotalLabel = stringResource(R.string.dhikr_total)
            val countUnitLabel = stringResource(R.string.unit_times)
            // 1.0.9: timing label must be read in composable context —
            // it cannot be called inside the launch block below.
            val dhikrTiming = timeCategoryLabelForId(timeCats, selected?.timeCategoryId ?: "")
            ModuleGeneralReport { p ->
                scope.launch {
                    val (from, to) = dhikrReportRange(p)
                    // Use the session list + today's count for the PDF summary.
                    val blocks = mutableListOf<PdfHelper.Block>()
                    blocks += PdfHelper.Block.Title("$dhikrReportLabel — ${selected.name}")
                    blocks += PdfHelper.Block.Text("$from — $to")
                    blocks += PdfHelper.Block.BigNumber(dhikrTodayLabel, ui.num(todayCount))
                    blocks += PdfHelper.Block.BigNumber(dhikrTotalLabel, ui.num(totalCount))
                    // 1.0.9 (C): two-sided rows in the PDF — LEFT serial +
                    // date + time/timing, RIGHT the count number BIG.
                    sessions.take(30).forEachIndexed { i, s ->
                        blocks += PdfHelper.Block.TwoSidedRow(
                            serial = i + 1,
                            leftTitle = s.date,
                            leftSub = "${ui.clockMillis(s.startTimeMillis)}${if (dhikrTiming.isNotBlank()) " · $dhikrTiming" else ""} · ${Formatters.duration(s.durationMillis, ui.bnDigits)}",
                            bigValue = ui.num(s.count),
                            bigUnit = countUnitLabel
                        )
                    }
                    val uri = PdfHelper.buildAndSave(
                        context, ui.settings, "dhikr-report-${selected.id}.pdf",
                        "$dhikrReportLabel — ${selected.name}", blocks
                    )
                    if (uri != null) PdfHelper.sharePdf(context, uri, dhikrReportLabel)
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (showAdd) {
            DhikrFormDialog(
                ui = ui,
                entry = null,
                onDismiss = { showAdd = false },
                onSaved = { newId ->
                    showAdd = false
                    selectedId = newId // auto-select the newly added item
                }
            )
        }
        editEntry?.let { entry ->
            DhikrFormDialog(
                ui = ui,
                entry = entry,
                onDismiss = { editEntry = null },
                onSaved = { editEntry = null }
            )
        }
        if (showTimeReport && selected != null) {
            DhikrTimeReportDialog(ui, selected, todayCount, totalCount, sessions.sumOf { it.count }) { showTimeReport = false }
        }
    }
}

/**
 * Per-amal time report (20:32, as in the demo): total time spent, today's
 * time, average time per session, average time per count, and the estimated
 * time to finish the remaining target at the current pace.
 *
 * 1.1.2 (1): the "বাকি আছে" row is part of this report — and it reads the
 * SAME entry.target and todayCount as the ring above, so the ring, the ring
 * text and this card can never disagree (the demo bug was the timing card
 * keeping the old target 100 while the ring showed the edited 500).
 */
@Composable
private fun DhikrTimeReportDialog(ui: NoorUi, entry: DhikrEntry, todayCount: Int, totalCount: Int, savedTotal: Int, onDismiss: () -> Unit) {
    var totalMs by remember { mutableStateOf(0L) }
    var todayMs by remember { mutableStateOf(0L) }
    var sessionCount by remember { mutableStateOf(0) }
    LaunchedEffect(entry.id) {
        totalMs = ui.repo.dhikr.getTotalDuration(entry.id)
        todayMs = ui.repo.dhikr.getTodayDuration(entry.id, LocalDate.now().toString())
        sessionCount = ui.repo.dhikr.getSessionCount(entry.id)
    }
    val avgPerSession = if (sessionCount > 0) totalMs / sessionCount else 0L
    val avgPerCount = if (totalCount > 0) totalMs / totalCount else 0L
    // Same formula as the ring: (target − today), never below 0.
    val remaining = (entry.target - todayCount).coerceAtLeast(0)
    val pct = if (entry.target > 0) (todayCount * 100 / entry.target).coerceIn(0, 100) else 0
    val estimated = if (avgPerCount > 0 && remaining > 0) avgPerCount * remaining else 0L
    val timesUnit = stringResource(R.string.unit_times)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringResource(R.string.tasbih_time_report)} — ${entry.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                // 1.1.2: today's count + remaining, from the same values
                // as the ring — single source, no second target anywhere.
                TimeReportRow(stringResource(R.string.dhikr_read_today), "${ui.num(todayCount)} $timesUnit")
                Text(
                    "${stringResource(R.string.dhikr_target)} ${ui.num(entry.target)} $timesUnit · $pct%",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                TimeReportRow(stringResource(R.string.dhikr_remaining_full), "${ui.num(remaining)} $timesUnit")
                Text(
                    if (remaining > 0) stringResource(R.string.dhikr_target_remaining, ui.num(entry.target))
                    else stringResource(R.string.dhikr_target_done),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                TimeReportRow(stringResource(R.string.dhikr_total_time), Formatters.duration(totalMs, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_today_time), Formatters.duration(todayMs, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_avg_session), Formatters.duration(avgPerSession, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_avg_per_count), Formatters.duration(avgPerCount, ui.bnDigits))
                TimeReportRow(
                    stringResource(R.string.tasbih_estimated_finish),
                    if (estimated > 0) Formatters.duration(estimated, ui.bnDigits) else "—"
                )
                Spacer(Modifier.height(4.dp))
                // 1.1.2 (2): the two totals, labelled by source.
                TimeReportRow(stringResource(R.string.dhikr_total_since_start), "${ui.num(totalCount)} $timesUnit")
                Text(
                    "${stringResource(R.string.dhikr_saved_from_sessions)} ${ui.num(savedTotal)} $timesUnit",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${stringResource(R.string.sessions)}: ${ui.num(sessionCount)} · ${stringResource(R.string.count)}: ${ui.num(totalCount)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

@Composable
internal fun TimeReportRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 14.sp)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
    Spacer(Modifier.height(6.dp))
}

private fun dhikrReportRange(period: String): Pair<String, String> {
    val today = LocalDate.now()
    return when (period) {
        "daily" -> today.toString() to today.toString()
        "weekly" -> today.minusDays(6).toString() to today.toString()
        "monthly" -> today.withDayOfMonth(1).toString() to today.toString()
        "yearly" -> today.withDayOfYear(1).toString() to today.toString()
        else -> today.toString() to today.toString()
    }
}

@Composable
fun DhikrFormDialog(
    ui: NoorUi,
    entry: DhikrEntry?,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(entry?.name ?: "") }
    var arabic by remember { mutableStateOf(entry?.arabic ?: "") }
    var meaning by remember { mutableStateOf(entry?.meaning ?: "") }
    var dailyTarget by remember { mutableStateOf((entry?.target ?: 100).toString()) }
    var totalTarget by remember { mutableStateOf((entry?.totalTarget ?: 0).toString()) }
    // Time of day is a CATEGORY (e.g. সকালে, ফজরের পর), never a clock time.
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    var timeCategoryId by remember { mutableStateOf(entry?.timeCategoryId ?: "") }
    var showNewTimeCat by remember { mutableStateOf(false) }
    var newTimeCatName by remember { mutableStateOf("") }
    val categories by ui.repo.categoriesByModule("dhikr").collectAsState(initial = emptyList())
    var categoryId by remember { mutableStateOf(entry?.categoryId ?: categories.firstOrNull()?.id ?: "") }
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entry == null) stringResource(R.string.dhikr_new) else stringResource(R.string.dhikr_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.dhikr_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = arabic, onValueChange = { arabic = it }, label = { Text(stringResource(R.string.dhikr_arabic)) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = meaning, onValueChange = { meaning = it }, label = { Text(stringResource(R.string.dhikr_meaning)) }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.daily_target), dailyTarget, { dailyTarget = it })
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.total_target), totalTarget, { totalTarget = it })
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.time_of_day), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): chips carry (label, id) — selection is by id,
                // never by name, so two time categories with the same
                // label can never be confused; the label carries the
                // folder depth, so a nested time category is selectable
                // at any depth.
                CategoryChipsRow(
                    options = categoryChipOptions(timeCats, { it.id }) { timeCategoryLabel(it) },
                    selected = timeCategoryId,
                    onSelect = { timeCategoryId = it },
                    onAddOwn = { showNewTimeCat = true }
                )
                if (showNewTimeCat) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTimeCatName, onValueChange = { newTimeCatName = it },
                            label = { Text(stringResource(R.string.categories_add)) },
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("time", newTimeCatName)
                                timeCategoryId = cat.id // appears immediately in the picker
                                newTimeCatName = ""
                                showNewTimeCat = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — a sub-category shows
                // its depth ("— Sub") and the value is its id; new
                // categories appear here immediately via the Flow.
                CategoryChipsRow(
                    options = categoryChipOptions(categories) { it.id },
                    selected = categoryId,
                    onSelect = { categoryId = it },
                    onAddOwn = { showNewCategory = true }
                )
                if (showNewCategory) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newCategoryName, onValueChange = { newCategoryName = it },
                            label = { Text(stringResource(R.string.categories_add)) },
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("dhikr", newCategoryName)
                                categoryId = cat.id // appears immediately in the picker
                                newCategoryName = ""
                                showNewCategory = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                if (entry != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    scope.launch {
                        val cat = categoryId.ifBlank { categories.firstOrNull()?.id ?: "seed-uncategorized" }
                        val id = entry?.id ?: "dhikr-" + UUID.randomUUID().toString().take(8)
                        val e = DhikrEntry(
                            id = id, name = name.trim(), arabic = arabic.trim(), meaning = meaning.trim(),
                            target = dailyTarget.toIntOrNull() ?: 100,
                            totalTarget = totalTarget.toIntOrNull() ?: 0,
                            categoryId = cat, timeCategoryId = timeCategoryId,
                            preferredTime = entry?.preferredTime ?: "",
                            sortOrder = entry?.sortOrder ?: 99, isVisible = 1
                        )
                        ui.repo.dhikr.insertEntry(e)
                        onSaved(id)
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && entry != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = entry.name,
            onConfirm = {
                scope.launch {
                    ui.repo.dhikr.deleteDayCountsForEntry(entry.id)
                    ui.repo.dhikr.deleteSessionsForEntry(entry.id)
                    ui.repo.dhikr.deleteEntry(entry.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}
