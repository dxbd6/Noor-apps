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
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.FastRecord
import com.noor.apps.data.db.FastTarget
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.SummaryCard
import com.noor.apps.ui.common.TimePickerField
import com.noor.apps.ui.common.WeekdaySelector
import com.noor.apps.ui.common.hourToClock
import com.noor.apps.ui.common.rememberPrayerTimes
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Formatters
import com.noor.apps.util.PdfHelper
import com.noor.apps.util.PrayerCalc
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.launch

private val FAST_TYPES = listOf("ramadan", "qaza", "nafl", "special")

private fun fastTypeRes(type: String): Int = when (type) {
    "ramadan" -> R.string.fasting_type_ramadan
    "qaza" -> R.string.fasting_type_qaza
    "nafl" -> R.string.fasting_type_nafl
    "special" -> R.string.fasting_type_special
    else -> R.string.fasting_type_nafl
}

private fun fastStatusRes(status: String): Int = when (status) {
    "kept" -> R.string.fasting_kept
    "not_kept" -> R.string.fasting_not_kept
    "broken" -> R.string.fasting_broken
    else -> R.string.not_done
}

@Composable
fun FastingScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var showTargetForm by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<FastTarget?>(null) }
    var showQazaEdit by remember { mutableStateOf(false) }
    val dateStr = date.toString()

    val allFasts by ui.repo.fasting.getAllFasts().collectAsState(initial = emptyList())
    val targets by ui.repo.fasting.getAllTargets().collectAsState(initial = emptyList())
    val qazaTotal by ui.settings.flow(SettingsStore.QAZA_TOTAL, 0).collectAsState(initial = 0)

    var todayFast by remember { mutableStateOf<FastRecord?>(null) }
    LaunchedEffect(dateStr) { todayFast = ui.repo.fasting.getFast(dateStr) }
    var markType by remember(todayFast) { mutableStateOf(todayFast?.type ?: "nafl") }
    var markStatus by remember(todayFast) { mutableStateOf(todayFast?.status ?: "kept") }

    val times = rememberPrayerTimes(ui.settings, date)

    val kept = allFasts.filter { it.status == "kept" }
    val keptQaza = kept.count { it.type == "qaza" }
    val qazaRemaining = (qazaTotal - keptQaza).coerceAtLeast(0)
    val monthStr = dateStr.substring(0, 7)
    val yearStr = dateStr.substring(0, 4)
    val thisMonthKept = kept.count { it.date.startsWith(monthStr) }
    val thisYearKept = kept.count { it.date.startsWith(yearStr) }
    // Streak: consecutive kept days ending today.
    var streak = 0
    run {
        var d = LocalDate.now()
        val keptDates = kept.map { it.date }.toSet()
        while (keptDates.contains(d.toString())) {
            streak++
            d = d.minusDays(1)
        }
    }

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("‹", fontSize = 28.sp, modifier = Modifier.clickable { date = date.minusDays(1) }.padding(8.dp))
            Text(stringResource(R.string.fasting_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("›", fontSize = 28.sp, modifier = Modifier.clickable { date = date.plusDays(1) }.padding(8.dp))
        }
        Text(dateStr, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(8.dp))

        // ---- Sehri / Iftar + duration ----
        if (times != null) {
            val sehriMin = PrayerCalc.sehriEndMinutes(times)
            val iftarMin = PrayerCalc.iftarMinutes(times)
            val durMin = (iftarMin - sehriMin + 1440) % 1440
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoorCard(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fasting_sehri), fontSize = 13.sp, color = NoorColors.PrayedGreen)
                    Text(ui.clock(hourToClock(PrayerCalc.minutesToHour(sehriMin))), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                NoorCard(Modifier.weight(1f), goldBorder = true) {
                    Text(stringResource(R.string.fasting_iftar), fontSize = 13.sp, color = NoorColors.SoftGold)
                    Text(ui.clock(hourToClock(PrayerCalc.minutesToHour(iftarMin))), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${stringResource(R.string.fasting_duration)}: ${Formatters.duration(durMin * 60L * 1000L, ui.bnDigits)}",
                fontSize = 14.sp, fontWeight = FontWeight.Bold
            )
        } else {
            NoorCard {
                Text(stringResource(R.string.fasting_set_location_hint), fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Mark today's fast (type + status, one tap to save) ----
        NoorCard(goldBorder = true) {
            Text(stringResource(R.string.fasting_mark_title), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.fasting_target_type), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FAST_TYPES.forEach { t ->
                    FilterChip(
                        selected = markType == t,
                        onClick = { markType = t },
                        label = { Text(stringResource(fastTypeRes(t)), fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.fasting_status_label), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("kept", "not_kept", "broken").forEach { s ->
                    FilterChip(
                        selected = markStatus == s,
                        onClick = { markStatus = s },
                        label = { Text(stringResource(fastStatusRes(s)), fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            com.noor.apps.ui.common.PrimaryButton(
                text = stringResource(R.string.fasting_mark),
                onClick = {
                    scope.launch {
                        ui.repo.markFast(dateStr, markStatus, markType)
                        todayFast = FastRecord(dateStr, markStatus, markType)
                    }
                }
            )
            if (todayFast != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "${stringResource(fastTypeRes(todayFast!!.type))} · ${stringResource(fastStatusRes(todayFast!!.status))} — ${stringResource(R.string.fasting_saved)}",
                    fontSize = 13.sp, color = NoorColors.PrayedGreen
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Per-type counts + breakdown ----
        SectionTitle(stringResource(R.string.fasting_counts))
        FAST_TYPES.forEach { t ->
            val total = kept.count { it.type == t }
            val thisMonth = kept.count { it.type == t && it.date.startsWith(monthStr) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(fastTypeRes(t)), fontSize = 14.sp)
                Text(
                    "${stringResource(R.string.total)} ${ui.num(total)} · ${stringResource(R.string.monthly)} ${ui.num(thisMonth)}",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(8.dp))

        // ---- Qaza remaining ----
        NoorCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.fasting_qaza_remaining), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "${stringResource(R.string.fasting_qaza_total)}: ${ui.num(qazaTotal)} · " +
                            "${stringResource(R.string.fasting_qaza_done)}: ${ui.num(keptQaza)}",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    ui.num(qazaRemaining),
                    fontSize = 28.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { showQazaEdit = true }, modifier = Modifier.height(48.dp)) {
                Text(stringResource(R.string.fasting_qaza_total))
            }
        }
        if (showQazaEdit) {
            var value by remember { mutableStateOf(qazaTotal.toString()) }
            AlertDialog(
                onDismissRequest = { showQazaEdit = false },
                title = { Text(stringResource(R.string.fasting_qaza_total), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(stringResource(R.string.fasting_set_qaza_hint), fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        NumberField(stringResource(R.string.fasting_qaza_total), value, { value = it })
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            ui.settings.set(SettingsStore.QAZA_TOTAL, value.toIntOrNull() ?: 0)
                            showQazaEdit = false
                        }
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = {
                    TextButton(onClick = { showQazaEdit = false }) { Text(stringResource(R.string.cancel)) }
                }
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---- Counts + streak ----
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.fasting_this_month),
                    items = listOf(stringResource(R.string.fasting_kept) to ui.num(thisMonthKept))
                )
            }
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.fasting_this_year),
                    items = listOf(
                        stringResource(R.string.fasting_kept) to ui.num(thisYearKept),
                        stringResource(R.string.fasting_streak) to ui.num(streak)
                    )
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Fasting targets (live progress, editable, deletable) ----
        SectionTitle(stringResource(R.string.fasting_targets))
        AddButton(onClick = { showTargetForm = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every fasting target card.
        targets.forEachIndexed { idx, target ->
            val done = kept.count { f ->
                f.type == target.type &&
                    f.date >= target.startDate &&
                    (target.endDate.isBlank() || f.date <= target.endDate) &&
                    (target.weekdays.isBlank() || runCatching { LocalDate.parse(f.date) }.getOrNull()
                        ?.dayOfWeek?.value?.toString()?.let { target.weekdays.split(",").contains(it) } == true)
            }
            val progress = if (target.days > 0) (done.toFloat() / target.days).coerceIn(0f, 1f) else 0f
            NoorCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(fastTypeRes(target.type)), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "${stringResource(R.string.fasting_target_days)}: ${ui.num(target.days)} · ${stringResource(R.string.fasting_target_progress)}: ${ui.num(done)}/${ui.num(target.days)}",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (target.period.isNotBlank()) {
                            Text(target.period, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (target.sehriReminder.isNotBlank() || target.iftarReminder.isNotBlank()) {
                            Text(
                                "${stringResource(R.string.fasting_target_sehri_reminder)}: ${if (target.sehriReminder.isBlank()) "—" else ui.clock(target.sehriReminder)} · " +
                                    "${stringResource(R.string.fasting_target_iftar_reminder)}: ${if (target.iftarReminder.isBlank()) "—" else ui.clock(target.iftarReminder)}",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(onClick = { editTarget = target }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.edit))
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = NoorColors.SoftGold, trackColor = NoorColors.Border
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // ---- Calendar (marks per type) ----
        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.fasting_calendar))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("‹", fontSize = 28.sp, modifier = Modifier.clickable { month = month.minusMonths(1) }.padding(8.dp))
            Text(
                "${month.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ui.num(month.year)}",
                fontWeight = FontWeight.Bold
            )
            Text("›", fontSize = 28.sp, modifier = Modifier.clickable { month = month.plusMonths(1) }.padding(8.dp))
        }
        val firstDay = month.atDay(1)
        // Week starts Saturday (Bangladesh convention): offset = (dayOfWeek+1)%7.
        val offset = (firstDay.dayOfWeek.value + 1) % 7
        val cells = mutableListOf<LocalDate?>()
        repeat(offset) { cells += null }
        for (d in 1..month.lengthOfMonth()) cells += month.atDay(d)
        // Plain Column+Row grid (NOT a LazyVerticalGrid): a lazy layout nested
        // inside this screen's vertically scrolling Column is the one
        // construct on the Fasting path that can throw the "measured with an
        // infinity maximum height" crash on some devices. 42 cells max —
        // laziness buys nothing here.
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            cells.chunked(7).forEach { rowCells ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    rowCells.forEach { day ->
                        if (day == null) {
                            Box(Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val rec = allFasts.firstOrNull { it.date == day.toString() }
                            val bg = when (rec?.status) {
                                "kept" -> NoorColors.PrayedGreen
                                "broken" -> NoorColors.NotPrayedRed
                                "not_kept" -> NoorColors.Border
                                else -> Color.Transparent
                            }
                            Box(
                                Modifier.weight(1f).aspectRatio(1f).clip(CircleShape).background(bg)
                                    .clickable { date = day },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    ui.num(day.dayOfMonth),
                                    fontSize = 13.sp,
                                    color = if (rec != null) Color.White else MaterialTheme.colorScheme.onBackground,
                                    fontWeight = if (day == LocalDate.now()) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- This month's fasts, serial-numbered ----
        SectionTitle(stringResource(R.string.fasting_month_list))
        val monthFasts = allFasts.filter { it.date.startsWith(month.toString()) }.sortedBy { it.date }
        if (monthFasts.isEmpty()) {
            Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        } else {
            monthFasts.forEachIndexed { i, f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(i + 1, ui.bnDigits)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(f.date, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(
                            "${stringResource(fastTypeRes(f.type))} · ${stringResource(fastStatusRes(f.status))}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Fasting-only report + PDF ----
        ModuleGeneralReport { p ->
            scope.launch {
                val (from, to) = fastingReportRange(p, date)
                val inRange = allFasts.filter { it.date in from..to }
                val blocks = mutableListOf<PdfHelper.Block>()
                blocks += PdfHelper.Block.Title(context.getString(R.string.fasting_report))
                blocks += PdfHelper.Block.Text("$from — $to")
                blocks += PdfHelper.Block.BigNumber(
                    context.getString(R.string.fasting_kept), ui.num(inRange.count { it.status == "kept" })
                )
                FAST_TYPES.forEach { t ->
                    blocks += PdfHelper.Block.Text(
                        "${context.getString(fastTypeRes(t))}: ${ui.num(inRange.count { it.type == t && it.status == "kept" })}"
                    )
                }
                // 1.0.9 (B): serial "#" column on the fasting PDF table.
                blocks += PdfHelper.Block.Table(
                    headers = listOf("#", context.getString(R.string.date), context.getString(R.string.fasting_target_type), context.getString(R.string.fasting_status_label)),
                    rows = inRange.sortedBy { it.date }.mapIndexed { i, f ->
                        listOf(ui.num(i + 1), f.date, context.getString(fastTypeRes(f.type)), context.getString(fastStatusRes(f.status)))
                    }
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "fasting-report-$from.pdf", context.getString(R.string.fasting_report), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.fasting_report))
            }
        }
        Spacer(Modifier.height(24.dp))

        if (showTargetForm) {
            FastTargetFormDialog(ui, null, onDismiss = { showTargetForm = false }, onSaved = { showTargetForm = false })
        }
        editTarget?.let { t ->
            FastTargetFormDialog(ui, t, onDismiss = { editTarget = null }, onSaved = { editTarget = null })
        }
    }
}

private fun fastingReportRange(period: String, date: LocalDate): Pair<String, String> {
    return when (period) {
        "daily" -> date.toString() to date.toString()
        "weekly" -> date.minusDays(6).toString() to date.toString()
        "monthly" -> date.withDayOfMonth(1).toString() to date.toString()
        "yearly" -> date.withDayOfYear(1).toString() to date.toString()
        else -> date.withDayOfMonth(1).toString() to date.toString()
    }
}

@Composable
private fun FastTargetFormDialog(
    ui: NoorUi,
    target: FastTarget?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(target?.type ?: "nafl") }
    var daysPick by remember { mutableStateOf(target?.days?.toString() ?: "7") }
    var customDays by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(target?.period ?: "") }
    var weekdays by remember { mutableStateOf(target?.weekdays?.split(",")?.filter { it.isNotBlank() }?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()) }
    var startDate by remember { mutableStateOf(target?.startDate ?: LocalDate.now().toString()) }
    var endDate by remember { mutableStateOf(target?.endDate ?: "") }
    var sehriReminder by remember { mutableStateOf(target?.sehriReminder ?: "") }
    var iftarReminder by remember { mutableStateOf(target?.iftarReminder ?: "") }
    var showDelete by remember { mutableStateOf(false) }
    var monThu by remember { mutableStateOf(target?.weekdays == "1,4") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (target == null) stringResource(R.string.fasting_add_target) else stringResource(R.string.fasting_target_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.fasting_target_type), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FAST_TYPES.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(stringResource(fastTypeRes(t)), fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                // Mon–Thu preset.
                FilterChip(
                    selected = monThu,
                    onClick = {
                        monThu = !monThu
                        weekdays = if (monThu) setOf(1, 4) else emptySet()
                    },
                    label = { Text(stringResource(R.string.fasting_target_mon_thu)) }
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.fasting_target_days), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("3", "7", "10", "30").forEach { d ->
                        FilterChip(
                            selected = daysPick == d,
                            onClick = { daysPick = d },
                            label = { Text(d) }
                        )
                    }
                    FilterChip(
                        selected = daysPick == "custom",
                        onClick = { daysPick = "custom" },
                        label = { Text(stringResource(R.string.fasting_target_custom_days)) }
                    )
                }
                if (daysPick == "custom") {
                    Spacer(Modifier.height(8.dp))
                    NumberField(stringResource(R.string.fasting_target_days), customDays, { customDays = it })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = period, onValueChange = { period = it }, label = { Text(stringResource(R.string.fasting_target_period)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.fasting_target_weekdays), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                WeekdaySelector(weekdays, { day ->
                    weekdays = if (weekdays.contains(day)) weekdays - day else weekdays + day
                }, ui.bnDigits)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text(stringResource(R.string.start_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text(stringResource(R.string.end_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.fasting_target_sehri_reminder), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TimePickerField(sehriReminder, { sehriReminder = it }, ui = ui)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.fasting_target_iftar_reminder), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                TimePickerField(iftarReminder, { iftarReminder = it }, ui = ui)
                if (target != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    scope.launch {
                        val days = if (daysPick == "custom") customDays.toIntOrNull() ?: 7 else daysPick.toIntOrNull() ?: 7
                        val id = target?.id ?: "ftarget-" + UUID.randomUUID().toString().take(8)
                        val t = FastTarget(
                            id = id, type = type, days = days.coerceAtLeast(1),
                            period = period.trim(),
                            weekdays = weekdays.sorted().joinToString(","),
                            startDate = startDate.ifBlank { LocalDate.now().toString() },
                            endDate = endDate.trim(),
                            sehriReminder = sehriReminder,
                            iftarReminder = iftarReminder,
                            active = target?.active ?: 1
                        )
                        ui.repo.fasting.insertTarget(t)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && target != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = stringResource(fastTypeRes(target.type)),
            onConfirm = {
                scope.launch {
                    ui.repo.fasting.deleteTarget(target.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}
