package com.noor.apps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.noor.apps.data.db.NaflPrayer
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.CategoryChipsRow
import com.noor.apps.ui.common.categoryChipOptions
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.CustomCountControl
import com.noor.apps.ui.common.EmptyState
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SummaryCard
import com.noor.apps.ui.common.TwoSidedSessionRow
import com.noor.apps.ui.common.timeCategoryLabel
import com.noor.apps.ui.common.timeCategoryLabelForId
import com.noor.apps.util.Formatters
import com.noor.apps.util.PdfHelper
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NaflScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val dateStr = LocalDate.now().toString()

    LaunchedEffect(Unit) {
        ui.repo.ensureNaflPresets()
        ui.repo.autoMarkTahajjudIfNeeded(dateStr)
    }

    val prayers by ui.repo.nafl.getVisiblePrayers().collectAsState(initial = emptyList())
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    var selectedId by remember { mutableStateOf<String?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    var editPrayer by remember { mutableStateOf<NaflPrayer?>(null) }
    var showTimeReport by remember { mutableStateOf(false) }
    // 1.0.9 (A): over-target tap counting asks once per prayer.
    var naflAllowOver by remember { mutableStateOf(false) }
    var showNaflOverDialog by remember { mutableStateOf(false) }

    val selected = prayers.firstOrNull { it.id == selectedId } ?: prayers.firstOrNull()
    LaunchedEffect(selected?.id) {
        if (selected != null && selectedId != selected.id) selectedId = selected.id
    }

    val todayRakah by ui.repo.nafl.getTodayRakah(selected?.id ?: "", dateStr).collectAsState(initial = 0)
    val totalRakah by ui.repo.nafl.getTotalRakah(selected?.id ?: "").collectAsState(initial = 0)
    val sessions by ui.repo.nafl.getSessions(selected?.id ?: "").collectAsState(initial = emptyList())

    // ---- Unit timer (2/4-rakah units; no counter) ----
    val addedUnits = remember { mutableStateListOf<Int>() }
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
    val sessionRakah = addedUnits.sum()
    // Reset the unit builder when switching prayers.
    LaunchedEffect(selected?.id) {
        addedUnits.clear()
        timerRunning = false
        accumulatedMs = 0L
        naflAllowOver = false
    }

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.nafl_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))

        // ---- 1.1.3 (E): ALL Nafl prayers as a vertical list — no slider
        // hiding them. One tile row per prayer (serial, name, target
        // rakah, time label); tap a row to select it. "+ নতুন যোগ করুন"
        // appears ONLY at the end of the list — not at the top, not
        // floating, not above the list.
        if (prayers.isEmpty()) {
            EmptyState(stringResource(R.string.nafl_no_prayers))
        } else {
            prayers.forEachIndexed { idx, prayer ->
                val isSel = prayer.id == selected?.id
                NoorCard(
                    goldBorder = isSel,
                    onClick = { selectedId = prayer.id }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SerialBadge(idx + 1, ui.bnDigits)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                prayer.name,
                                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                maxLines = 2, softWrap = true
                            )
                            Text(
                                "${stringResource(R.string.nafl_target_rakah)}: ${ui.num(prayer.targetRakah)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val timeLabel = timeCategoryLabelForId(timeCats, prayer.timeCategoryId)
                            if (timeLabel.isNotBlank()) {
                                Text(
                                    timeLabel,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isSel) {
                            Text("✓", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        // "+ নতুন যোগ করুন" — ONLY at the end of the list.
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(12.dp))

        if (selected != null) {
            NoorAnimatedEnter(0, ui.animationsOn) {
                // ---- N1 status card: today's status + ring ----
                NoorCard(goldBorder = true) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(selected.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(8.dp))
                        val target = selected.targetRakah.coerceAtLeast(1)
                        val progress = (todayRakah.toFloat() / target).coerceIn(0f, 1f)
                        ProgressRing(progress = progress, size = 160.dp, stroke = 12.dp, animated = ui.animationsOn) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${ui.num(todayRakah)}/${ui.num(target)}",
                                    fontSize = 32.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald
                                )
                                Text(stringResource(R.string.rakah), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (todayRakah == 0) stringResource(R.string.nafl_not_performed)
                            else "${stringResource(R.string.nafl_status_today)}: ${ui.num(todayRakah)} ${stringResource(R.string.rakah)}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (todayRakah == 0) NoorColors.NotPrayedRed else NoorColors.PrayedGreen
                        )
                        // 1.0.9 (A): BIG prayed / remaining counter with tap
                        // counting (+1 / −1 rakah; going past the target
                        // asks first, never silently).
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "${stringResource(R.string.rakah_prayed)} ${ui.num(todayRakah)} ${stringResource(R.string.rakah)} · ${stringResource(R.string.remaining)}: ${ui.num((target - todayRakah).coerceAtLeast(0))} ${stringResource(R.string.rakah)}",
                            fontSize = 18.sp, fontWeight = FontWeight.ExtraBold,
                            color = NoorColors.DeepEmerald, textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { scope.launch { ui.repo.adjustNaflRakah(selected.id, dateStr, -1) } },
                                enabled = todayRakah > 0,
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Text(
                                    "− ${ui.num(1)} ${stringResource(R.string.rakah)}",
                                    fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1
                                )
                            }
                            Button(
                                onClick = {
                                    if (selected.targetRakah > 0 && todayRakah + 1 > selected.targetRakah && !naflAllowOver) {
                                        showNaflOverDialog = true
                                    } else {
                                        scope.launch { ui.repo.adjustNaflRakah(selected.id, dateStr, 1) }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NoorColors.DeepEmerald),
                                modifier = Modifier.weight(1f).height(56.dp)
                            ) {
                                Text(
                                    "+ ${ui.num(1)} ${stringResource(R.string.rakah)}",
                                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1
                                )
                            }
                        }
                        if (showNaflOverDialog) {
                            AlertDialog(
                                onDismissRequest = { showNaflOverDialog = false },
                                title = { Text(stringResource(R.string.rakah_over_target_title), fontWeight = FontWeight.Bold) },
                                text = { Text(stringResource(R.string.rakah_over_target_msg)) },
                                confirmButton = {
                                    TextButton(onClick = {
                                        showNaflOverDialog = false
                                        naflAllowOver = true
                                        scope.launch { ui.repo.adjustNaflRakah(selected.id, dateStr, 1) }
                                    }) { Text(stringResource(R.string.rakah_count_more)) }
                                },
                                dismissButton = {
                                    TextButton(onClick = { showNaflOverDialog = false }) { Text(stringResource(R.string.cancel)) }
                                }
                            )
                        }
                        val selTimeLabel = timeCategoryLabelForId(timeCats, selected.timeCategoryId)
                        if (selTimeLabel.isNotBlank()) {
                            Text(
                                "${stringResource(R.string.preferred_time)}: $selTimeLabel",
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        // ---- Custom add/subtract rakah (20:32) ----
                        CustomCountControl(
                            label = stringResource(R.string.tasbih_custom_add),
                            onAdd = { n ->
                                scope.launch {
                                    ui.repo.adjustNaflRakah(selected.id, dateStr, n)
                                }
                            },
                            onSubtract = { n ->
                                scope.launch {
                                    ui.repo.adjustNaflRakah(selected.id, dateStr, -n)
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editPrayer = selected }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text(stringResource(R.string.edit))
                            }
                            OutlinedButton(onClick = { showTimeReport = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                                Text(stringResource(R.string.tasbih_time_report))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // ---- Unit timer: +2 / +4 rakah units, start/pause/save ----
            NoorCard {
                Text(stringResource(R.string.nafl_start_timer), fontWeight = FontWeight.Bold)
                Text(Formatters.duration(sessionMs, ui.bnDigits), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "${stringResource(R.string.nafl_units)}: ${ui.num(addedUnits.size)} · ${stringResource(R.string.rakah)}: ${ui.num(sessionRakah)}",
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { addedUnits.add(2) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(stringResource(R.string.nafl_add_unit_2)) }
                    OutlinedButton(
                        onClick = { addedUnits.add(4) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(stringResource(R.string.nafl_add_unit_4)) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (timerRunning) stringResource(R.string.nafl_pause) else stringResource(R.string.nafl_start_timer))
                    }
                    OutlinedButton(
                        onClick = { if (addedUnits.isNotEmpty()) addedUnits.removeAt(addedUnits.lastIndex) },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text(stringResource(R.string.nafl_cancel_last_unit)) }
                }
                Spacer(Modifier.height(8.dp))
                com.noor.apps.ui.common.PrimaryButton(
                    text = stringResource(R.string.nafl_save_session),
                    onClick = {
                        scope.launch {
                            if (sessionRakah > 0) {
                                ui.repo.saveNaflSession(
                                    selected.id, dateStr,
                                    if (timerStart > 0) timerStart else System.currentTimeMillis(),
                                    sessionRakah, addedUnits.size, sessionMs
                                )
                            }
                            addedUnits.clear()
                            timerRunning = false
                            accumulatedMs = 0L
                        }
                    }
                )
            }
            Spacer(Modifier.height(12.dp))

            // ---- N3 goal card: total target progress ----
            if (selected.totalTargetRakah > 0) {
                NoorCard {
                    Text(stringResource(R.string.nafl_goal_card), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${stringResource(R.string.total)}: ${ui.num(totalRakah)} / ${ui.num(selected.totalTargetRakah)} ${stringResource(R.string.rakah)}",
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (totalRakah.toFloat() / selected.totalTargetRakah).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = NoorColors.SoftGold, trackColor = NoorColors.Border
                    )
                }
                Spacer(Modifier.height(12.dp))
            }

            // ---- Today / total cards ----
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    SummaryCard(
                        title = stringResource(R.string.nafl_today),
                        items = listOf(
                            stringResource(R.string.rakah) to ui.num(todayRakah),
                            stringResource(R.string.sessions) to ui.num(sessions.count { it.date == dateStr && it.isAutoMarked == 0 })
                        )
                    )
                }
                Box(Modifier.weight(1f)) {
                    SummaryCard(
                        title = stringResource(R.string.nafl_total),
                        items = listOf(
                            stringResource(R.string.rakah) to ui.num(totalRakah),
                            stringResource(R.string.sessions) to ui.num(sessions.count { it.isAutoMarked == 0 })
                        )
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            // ---- Two-sided session list (1.0.9 C): LEFT serial + date +
            // time + timing, RIGHT the rakah number BIG (real sessions only).
            SectionTitle(stringResource(R.string.nafl_sessions))
            val realSessions = sessions.filter { it.isAutoMarked == 0 }
            if (realSessions.isEmpty()) {
                Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                realSessions.forEachIndexed { i, s ->
                    TwoSidedSessionRow(
                        serial = i + 1,
                        bnDigits = ui.bnDigits,
                        dateText = s.date,
                        timeText = ui.clockMillis(s.startTimeMillis),
                        timingText = timeCategoryLabelForId(timeCats, selected?.timeCategoryId ?: ""),
                        bigValue = ui.num(s.rakah),
                        bigUnit = stringResource(R.string.rakah),
                        extraText = Formatters.duration(s.durationMillis, ui.bnDigits),
                        onDelete = { scope.launch { ui.repo.nafl.deleteSession(s.id) } }
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
            Spacer(Modifier.height(12.dp))

            val naflReportsLabel = stringResource(R.string.nafl_reports)
            val naflTodayLabel = stringResource(R.string.nafl_today)
            val naflTotalLabel = stringResource(R.string.nafl_total)
            val rakahLabel = stringResource(R.string.rakah)
            // 1.0.9: timing label must be read in composable context —
            // it cannot be called inside the launch block below.
            val naflTiming = timeCategoryLabelForId(timeCats, selected?.timeCategoryId ?: "")
            ModuleGeneralReport { p ->
                scope.launch {
                    val (from, to) = naflReportRange(p)
                    val blocks = mutableListOf<PdfHelper.Block>()
                    blocks += PdfHelper.Block.Title("$naflReportsLabel — ${selected.name}")
                    blocks += PdfHelper.Block.Text("$from — $to")
                    blocks += PdfHelper.Block.BigNumber(naflTodayLabel, "${ui.num(todayRakah)} $rakahLabel")
                    blocks += PdfHelper.Block.BigNumber(naflTotalLabel, "${ui.num(totalRakah)} $rakahLabel")
                    // 1.0.9 (C): two-sided rows in the PDF — LEFT serial +
                    // date + time/timing, RIGHT the rakah number BIG.
                    realSessions.take(30).forEachIndexed { i, s ->
                        blocks += PdfHelper.Block.TwoSidedRow(
                            serial = i + 1,
                            leftTitle = s.date,
                            leftSub = "${ui.clockMillis(s.startTimeMillis)}${if (naflTiming.isNotBlank()) " · $naflTiming" else ""} · ${Formatters.duration(s.durationMillis, ui.bnDigits)}",
                            bigValue = ui.num(s.rakah),
                            bigUnit = rakahLabel
                        )
                    }
                    val uri = PdfHelper.buildAndSave(
                        context, ui.settings, "nafl-report-${selected.id}.pdf",
                        "$naflReportsLabel — ${selected.name}", blocks
                    )
                    if (uri != null) PdfHelper.sharePdf(context, uri, naflReportsLabel)
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (showAdd) {
            NaflFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { newId ->
                showAdd = false
                selectedId = newId
            })
        }
        editPrayer?.let { prayer ->
            NaflFormDialog(ui, prayer, onDismiss = { editPrayer = null }, onSaved = { editPrayer = null })
        }
        if (showTimeReport && selected != null) {
            NaflTimeReportDialog(ui, selected, todayRakah, totalRakah, sessions) { showTimeReport = false }
        }
    }
}

/**
 * Per-prayer time report (20:32, as in the demo): total time, today's time,
 * average time per session, average time per rakah, and the estimated time
 * to finish the remaining target rakah at the current pace.
 */
@Composable
private fun NaflTimeReportDialog(
    ui: NoorUi,
    prayer: NaflPrayer,
    todayRakah: Int,
    totalRakah: Int,
    sessions: List<com.noor.apps.data.db.NaflSession>,
    onDismiss: () -> Unit
) {
    val realSessions = sessions.filter { it.isAutoMarked == 0 }
    val totalMs = realSessions.sumOf { it.durationMillis }
    val todayMs = realSessions.filter { it.date == LocalDate.now().toString() }.sumOf { it.durationMillis }
    val avgPerSession = if (realSessions.isNotEmpty()) totalMs / realSessions.size else 0L
    val avgPerRakah = if (totalRakah > 0) totalMs / totalRakah else 0L
    val remaining = (prayer.targetRakah - todayRakah).coerceAtLeast(0)
    val estimated = if (avgPerRakah > 0 && remaining > 0) avgPerRakah * remaining else 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringResource(R.string.tasbih_time_report)} — ${prayer.name}", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                TimeReportRow(stringResource(R.string.dhikr_total_time), Formatters.duration(totalMs, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_today_time), Formatters.duration(todayMs, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_avg_session), Formatters.duration(avgPerSession, ui.bnDigits))
                TimeReportRow(stringResource(R.string.tasbih_avg_per_count), Formatters.duration(avgPerRakah, ui.bnDigits))
                TimeReportRow(
                    stringResource(R.string.tasbih_estimated_finish),
                    if (estimated > 0) Formatters.duration(estimated, ui.bnDigits) else "—"
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${stringResource(R.string.sessions)}: ${ui.num(realSessions.size)} · ${stringResource(R.string.rakah)}: ${ui.num(totalRakah)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) }
        }
    )
}

private fun naflReportRange(period: String): Pair<String, String> {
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
fun NaflFormDialog(
    ui: NoorUi,
    prayer: NaflPrayer?,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(prayer?.name ?: "") }
    var targetRakah by remember { mutableStateOf((prayer?.targetRakah ?: 4).toString()) }
    var totalTarget by remember { mutableStateOf((prayer?.totalTargetRakah ?: 0).toString()) }
    // Time of day is a CATEGORY (e.g. সকালে, ফজরের পর), never a clock time.
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    var timeCategoryId by remember { mutableStateOf(prayer?.timeCategoryId ?: "") }
    var showNewTimeCat by remember { mutableStateOf(false) }
    var newTimeCatName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (prayer == null) stringResource(R.string.nafl_add) else stringResource(R.string.nafl_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.nafl_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.daily_target), targetRakah, { targetRakah = it })
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.total_target), totalTarget, { totalTarget = it })
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.time_of_day), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — the label carries the
                // depth, the value is the id; a nested time category is
                // selectable at any depth.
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
                if (prayer != null) {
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
                        if (prayer == null) {
                            val p = ui.repo.addNaflPrayer(
                                name, targetRakah.toIntOrNull() ?: 4, timeCategoryId
                            )
                            // Total target saved right after creation.
                            val total = totalTarget.toIntOrNull() ?: 0
                            if (total > 0) ui.repo.nafl.updatePrayer(p.copy(totalTargetRakah = total))
                            onSaved(p.id)
                        } else {
                            ui.repo.nafl.updatePrayer(
                                prayer.copy(
                                    name = name.trim(),
                                    targetRakah = (targetRakah.toIntOrNull() ?: 4).coerceAtLeast(1),
                                    totalTargetRakah = totalTarget.toIntOrNull() ?: 0,
                                    timeCategoryId = timeCategoryId
                                )
                            )
                            onSaved(prayer.id)
                        }
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && prayer != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = prayer.name,
            onConfirm = {
                scope.launch {
                    ui.repo.nafl.deleteSessionsForPrayer(prayer.id)
                    ui.repo.nafl.deletePrayer(prayer.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}
