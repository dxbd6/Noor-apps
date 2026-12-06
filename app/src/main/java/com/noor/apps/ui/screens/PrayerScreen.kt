package com.noor.apps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.RakahConfig
import com.noor.apps.data.RakahParts
import com.noor.apps.data.db.PrayerRecord
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.hourToClock
import com.noor.apps.ui.common.rememberPrayerTimes
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.PdfHelper
import com.noor.apps.util.PrayerCalc
import java.time.LocalDate
import kotlinx.coroutines.launch

private val PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "tahajjud")
private val REPORT_COLUMNS = listOf("fard", "muakkadah", "sunnat", "wajib", "nafl")

private fun prayerNameRes(key: String): Int = when (key) {
    "fajr" -> R.string.prayer_fajr
    "dhuhr" -> R.string.prayer_dhuhr
    "asr" -> R.string.prayer_asr
    "maghrib" -> R.string.prayer_maghrib
    "isha" -> R.string.prayer_isha
    "tahajjud" -> R.string.prayer_tahajjud
    else -> R.string.prayer_fajr
}

private fun columnNameRes(column: String): Int = when (column) {
    "fard" -> R.string.fard
    "muakkadah" -> R.string.sunnat_muakkadah
    "sunnat" -> R.string.sunnat
    "wajib" -> R.string.wajib
    "nafl" -> R.string.nafl
    else -> R.string.fard
}

private fun partLabelRes(part: String): Int = when (part) {
    "fard" -> R.string.fard
    "sunnat_muakkadah_before" -> R.string.sunnat_muakkadah
    "sunnat_muakkadah_after" -> R.string.sunnat_muakkadah
    "sunnat" -> R.string.sunnat
    "wajib" -> R.string.wajib
    "nafl" -> R.string.nafl
    else -> R.string.fard
}

@Composable
fun PrayerScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var date by remember { mutableStateOf(LocalDate.now()) }
    var period by remember { mutableStateOf("daily") }
    var customFrom by remember { mutableStateOf("") }
    var customTo by remember { mutableStateOf("") }
    var reportKey by remember { mutableStateOf(0) }
    val dateStr = date.toString()

    val rakahJson by ui.settings.rakahConfigFlow.collectAsState(initial = "")
    val (_, rakahParts) = remember(rakahJson) { RakahConfig.parse(rakahJson) }

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("‹", fontSize = 28.sp, modifier = Modifier.clickable { date = date.minusDays(1) }.padding(8.dp))
            Text(stringResource(R.string.prayer_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("›", fontSize = 28.sp, modifier = Modifier.clickable { date = date.plusDays(1) }.padding(8.dp))
        }
        Text(
            dateStr,
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Spacer(Modifier.height(8.dp))

        // 1.1.3 (C): the prayer times live on their own sub-page now.
        OutlinedButton(
            onClick = { ui.navigate("prayer_times") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.prayer_times_title), fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp))

        // 1.0.9 (B): serial numbers on every prayer card.
        PRAYERS.forEachIndexed { idx, prayerKey ->
            NoorAnimatedEnter(idx * 40, ui.animationsOn) {
                if (prayerKey == "tahajjud") {
                    // Tahajjud lives in the Nafl & Tahajjud screen; this card links there.
                    NoorCard(onClick = { ui.navigate("nafl") }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SerialBadge(idx + 1, ui.bnDigits)
                                Spacer(Modifier.width(10.dp))
                                Text(stringResource(R.string.prayer_tahajjud), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(stringResource(R.string.nafl_title), color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            stringResource(R.string.nafl_today),
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    PrayerCard(ui, dateStr, prayerKey, rakahParts[prayerKey], idx + 1)
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        // ---- Timetable (Sehri-end green card, Iftar gold card) ----
        SectionTitle(stringResource(R.string.timetable))
        val times = rememberPrayerTimes(ui.settings, date)
        if (times != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NoorCard(Modifier.weight(1f)) {
                    Text(stringResource(R.string.sehri_end), fontSize = 13.sp, color = NoorColors.PrayedGreen)
                    Text(
                        ui.clock(hourToClock(PrayerCalc.minutesToHour(PrayerCalc.sehriEndMinutes(times)))),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                }
                NoorCard(Modifier.weight(1f), goldBorder = true) {
                    Text(stringResource(R.string.iftar), fontSize = 13.sp, color = NoorColors.SoftGold)
                    Text(
                        ui.clock(hourToClock(PrayerCalc.minutesToHour(PrayerCalc.iftarMinutes(times)))),
                        fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            NoorCard {
                listOf(
                    "fajr" to times.fajr, "sunrise" to times.sunrise, "dhuhr" to times.dhuhr,
                    "asr" to times.asr, "maghrib" to times.maghrib, "isha" to times.isha
                ).forEach { (key, hour) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(if (key == "sunrise") R.string.sunrise else prayerNameRes(key)))
                        Text(ui.clock(hourToClock(hour)), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        } else {
            NoorCard {
                Text(stringResource(R.string.no_times_set), fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_title) + " → " + stringResource(R.string.timetable),
            color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable { ui.navigate("settings_timetable") }
        )

        // ---- Detailed report ----
        Spacer(Modifier.height(16.dp))
        SectionTitle(stringResource(R.string.detailed_report))
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                stringResource(R.string.daily) to "daily",
                stringResource(R.string.weekly) to "weekly",
                stringResource(R.string.monthly) to "monthly",
                stringResource(R.string.yearly) to "yearly",
                stringResource(R.string.custom) to "custom"
            ).forEach { (label, p) ->
                FilterChip(
                    selected = period == p,
                    onClick = { period = p; reportKey++ },
                    label = { Text(label) }
                )
            }
        }
        if (period == "custom") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customFrom, onValueChange = { customFrom = it },
                    label = { Text(stringResource(R.string.start_date)) },
                    singleLine = true, modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customTo, onValueChange = { customTo = it },
                    label = { Text(stringResource(R.string.end_date)) },
                    singleLine = true, modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        PrayerReportTable(ui, period, date, customFrom, customTo, reportKey, rakahParts)

        // ---- PDF export of the report ----
        Spacer(Modifier.height(8.dp))
        val prayerReportTitle = stringResource(R.string.prayer_report_title)
        AddButton(text = stringResource(R.string.download_pdf)) {
            scope.launch {
                val (from, to) = reportRange(period, date, customFrom, customTo)
                val records = ui.repo.prayer.getRecordsInRange(from, to)
                val parts = ui.repo.prayer.getPartsInRange(from, to)
                val qaza = context.getString(R.string.qaza_label)
                val pending = context.getString(R.string.pending_label)
                val totalLabel = context.getString(R.string.total)
                val rows = buildReportRows(records, parts, from, to, rakahParts, qaza, pending, totalLabel)
                val blocks = mutableListOf<PdfHelper.Block>()
                blocks += PdfHelper.Block.Title(prayerReportTitle)
                blocks += PdfHelper.Block.Text("$from — $to")
                blocks += PdfHelper.Block.Table(
                    headers = listOf("") + REPORT_COLUMNS.map { context.getString(columnNameRes(it)) },
                    rows = rows.map { (label, cells) ->
                        listOf(if (label == totalLabel) totalLabel else context.getString(prayerNameRes(label))) + cells
                    },
                    totalsRow = null
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "prayer-report-$from.pdf", prayerReportTitle, blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, prayerReportTitle)
            }
        }

        Spacer(Modifier.height(16.dp))
        ModuleGeneralReport { p ->
            when (p) {
                "pdf" -> scope.launch {
                    val (from, to) = reportRange(period, date, customFrom, customTo)
                    val records = ui.repo.prayer.getRecordsInRange(from, to)
                    val parts = ui.repo.prayer.getPartsInRange(from, to)
                    val qaza = context.getString(R.string.qaza_label)
                    val pending = context.getString(R.string.pending_label)
                    val totalLabel = context.getString(R.string.total)
                    val rows = buildReportRows(records, parts, from, to, rakahParts, qaza, pending, totalLabel)
                    val blocks = listOf<PdfHelper.Block>(
                        PdfHelper.Block.Title(context.getString(R.string.prayer_report_title)),
                        PdfHelper.Block.Text("$from — $to"),
                        PdfHelper.Block.Table(
                            headers = listOf("") + REPORT_COLUMNS.map { context.getString(columnNameRes(it)) },
                            rows = rows.map { (label, cells) ->
                                listOf(if (label == totalLabel) totalLabel else context.getString(prayerNameRes(label))) + cells
                            }
                        )
                    )
                    val uri = PdfHelper.buildAndSave(context, ui.settings, "prayer-report-$from.pdf", context.getString(R.string.prayer_report_title), blocks)
                    if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.prayer_report_title))
                }
                else -> { period = p; reportKey++ }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** (from, to) date range for a report period. */
private fun reportRange(period: String, date: LocalDate, customFrom: String, customTo: String): Pair<String, String> {
    return when (period) {
        "daily" -> date.toString() to date.toString()
        "weekly" -> date.minusDays(6).toString() to date.toString()
        "monthly" -> date.withDayOfMonth(1).toString() to date.toString()
        "yearly" -> date.withDayOfYear(1).toString() to date.toString()
        "custom" -> {
            val from = runCatching { LocalDate.parse(customFrom) }.getOrNull() ?: date.minusDays(6)
            val to = runCatching { LocalDate.parse(customTo) }.getOrNull() ?: date
            from.toString() to to.toString()
        }
        else -> date.toString() to date.toString()
    }
}

private data class ReportRow(val label: String, val cells: List<String>)

/**
 * Report rows: one row per prayer + a totals row.
 * Daily cells follow the demo's exact rules: Fard red 'ক্বাযা' if Qaza/Not
 * prayed, green 'N ✓' if Jamat/Takbir-e-Ula; other parts green only if EVERY
 * part in the column is ticked; '—' if no parts; 'বাকি' for pending.
 * Totals row: daily column sums = 17/12/8/3/6 when everything is done.
 * Longer periods show done/total day counts per column.
 */
private fun buildReportRows(
    records: List<PrayerRecord>,
    parts: List<com.noor.apps.data.db.PrayerPartRecord>,
    from: String,
    to: String,
    rakahParts: Map<String, RakahParts>,
    qaza: String,
    pending: String,
    totalLabel: String
): List<ReportRow> {
    val daily = from == to
    val rows = mutableListOf<ReportRow>()
    val totals = IntArray(REPORT_COLUMNS.size)
    for (prayer in listOf("fajr", "dhuhr", "asr", "maghrib", "isha")) {
        val cfg = rakahParts[prayer] ?: RakahParts(0, 0, 0, 0, 0)
        val cells = REPORT_COLUMNS.mapIndexed { colIdx, col ->
            val colRakah = RakahConfig.columnRakah(col, cfg)
            if (colRakah == 0) return@mapIndexed "—"
            if (daily) {
                val rec = records.firstOrNull { it.prayer == prayer }
                if (rec == null) return@mapIndexed pending
                if (col == "fard") {
                    return@mapIndexed when (rec.fardOption) {
                        // 1.0.7: "alone" (একা) counts as prayed, like jamat.
                        "jamat", "takbir", "alone" -> "${colRakah} ✓"
                        "qaza", "not_prayed" -> qaza
                        else -> pending
                    }
                }
                val partKeys = RakahConfig.columnParts(col)
                val doneParts = parts.filter { it.prayer == prayer && it.part in partKeys }
                val allDone = partKeys.all { k -> doneParts.any { it.part == k && it.done } }
                if (allDone) {
                    totals[colIdx] += colRakah
                    "${colRakah} ✓"
                } else pending
            } else {
                // Period: count days where the whole column was done.
                val dayList = records.filter { it.prayer == prayer }.map { it.date }.distinct()
                var doneDays = 0
                var totalDays = 0
                var d = LocalDate.parse(from)
                val end = LocalDate.parse(to)
                while (!d.isAfter(end)) {
                    totalDays++
                    val rec = records.firstOrNull { it.prayer == prayer && it.date == d.toString() }
                    if (rec != null) {
                        val ok = if (col == "fard") rec.fardOption == "jamat" || rec.fardOption == "takbir" || rec.fardOption == "alone"
                        else RakahConfig.columnParts(col).all { k ->
                            parts.any { it.prayer == prayer && it.date == d.toString() && it.part == k && it.done }
                        }
                        if (ok) doneDays++
                    }
                    d = d.plusDays(1)
                }
                totals[colIdx] += doneDays
                "$doneDays/$totalDays"
            }
        }
        // Fard column contributes to totals for daily too.
        if (daily) {
            val rec = records.firstOrNull { it.prayer == prayer }
            if (rec?.fardOption == "jamat" || rec?.fardOption == "takbir" || rec?.fardOption == "alone") {
                totals[0] += (rakahParts[prayer]?.fard ?: 0)
            }
        }
        rows += ReportRow(prayer, cells)
    }
    rows += ReportRow(totalLabel, totals.map { it.toString() })
    return rows
}

@Composable
private fun PrayerReportTable(
    ui: NoorUi,
    period: String,
    date: LocalDate,
    customFrom: String,
    customTo: String,
    reportKey: Int,
    rakahParts: Map<String, RakahParts>
) {
    var rows by remember { mutableStateOf<List<ReportRow>>(emptyList()) }
    val qazaLabel = stringResource(R.string.qaza_label)
    val pendingLabel = stringResource(R.string.pending_label)
    val totalLabel = stringResource(R.string.total)
    LaunchedEffect(period, customFrom, customTo, reportKey, qazaLabel, pendingLabel, totalLabel) {
        val (from, to) = reportRange(period, date, customFrom, customTo)
        val records = ui.repo.prayer.getRecordsInRange(from, to)
        val parts = ui.repo.prayer.getPartsInRange(from, to)
        rows = buildReportRows(records, parts, from, to, rakahParts, qazaLabel, pendingLabel, totalLabel)
    }
    Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
        // Header (1.0.9: serial "#" column added).
        Row(Modifier.fillMaxWidth()) {
            Text("#", Modifier.width(28.dp), fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text("", Modifier.width(64.dp))
            REPORT_COLUMNS.forEach { col ->
                Text(
                    stringResource(columnNameRes(col)),
                    fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    modifier = Modifier.width(64.dp), textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        rows.forEachIndexed { idx, row ->
            val isTotal = idx == rows.lastIndex
            Row(
                Modifier.fillMaxWidth().background(
                    if (isTotal) NoorColors.SoftGold.copy(alpha = 0.15f) else Color.Transparent
                ).padding(vertical = 6.dp)
            ) {
                Text(
                    if (isTotal) "" else ui.num(idx + 1),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = NoorColors.DeepEmerald,
                    modifier = Modifier.width(28.dp), textAlign = TextAlign.Center
                )
                Text(
                    if (isTotal) row.label else stringResource(prayerNameRes(row.label)),
                    fontWeight = if (isTotal) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 13.sp, modifier = Modifier.width(64.dp)
                )
                row.cells.forEach { cell ->
                    val color = when {
                        cell.contains("✓") -> NoorColors.PrayedGreen
                        cell == qazaLabel -> NoorColors.NotPrayedRed
                        cell == pendingLabel -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onBackground
                    }
                    Text(
                        cell, fontSize = 13.sp, fontWeight = if (cell.contains("✓")) FontWeight.Bold else FontWeight.Normal,
                        color = color, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerCard(ui: NoorUi, dateStr: String, prayerKey: String, partsCfg: RakahParts?, serial: Int = 0) {
    val scope = rememberCoroutineScope()
    val cfg = partsCfg ?: RakahParts(0, 0, 0, 0, 0)
    val record by ui.repo.prayer.getRecordsForDate(dateStr).collectAsState(initial = emptyList())
    val rec = record.firstOrNull { it.prayer == prayerKey }
    val savedParts by ui.repo.prayer.getParts(dateStr, prayerKey).collectAsState(initial = emptyList())
    val locked = rec?.locked == true

    var fardOption by remember(rec) { mutableStateOf(rec?.fardOption ?: "") }
    val ticks = remember { mutableStateMapOf<String, Boolean>() }
    var wudu by remember(rec) { mutableStateOf(rec?.tahiyatulWudu ?: false) }
    var masjid by remember(rec) { mutableStateOf(rec?.duhululMasjid ?: false) }
    LaunchedEffect(savedParts) {
        savedParts.forEach { ticks[it.part] = it.done }
    }

    NoorCard(goldBorder = locked) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 1.0.9 (B): serial number on every prayer card.
                SerialBadge(serial, ui.bnDigits)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(prayerNameRes(prayerKey)), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            if (locked) {
                Text(
                    stringResource(R.string.record_locked),
                    color = NoorColors.PrayedGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
            } else {
                Text(
                    stringResource(R.string.record_not_done),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // Serial prayer list with per-part ticks.
        RakahConfig.serialSteps(prayerKey, cfg).forEachIndexed { i, step ->
            val label = when (step.part) {
                "sunnat_muakkadah_before" -> "${stringResource(R.string.sunnat_muakkadah)} (${stringResource(R.string.before_fard)})"
                "sunnat_muakkadah_after" -> "${stringResource(R.string.sunnat_muakkadah)} (${stringResource(R.string.after_fard)})"
                else -> stringResource(partLabelRes(step.part))
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    ui.num(i + 1),
                    fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald,
                    modifier = Modifier.width(28.dp)
                )
                Text("$label — ${ui.num(step.rakah)} ${stringResource(R.string.rakah)}", Modifier.weight(1f), fontSize = 14.sp)
                Checkbox(
                    checked = ticks[step.part] == true,
                    onCheckedChange = { if (!locked) ticks[step.part] = it },
                    enabled = !locked,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
        if (prayerKey != "tahajjud") {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.fard), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    stringResource(R.string.how_jamat) to "jamat",
                    stringResource(R.string.how_takbir) to "takbir",
                    // 1.0.7: prayed alone at home.
                    stringResource(R.string.how_alone) to "alone",
                    stringResource(R.string.how_qaza) to "qaza",
                    stringResource(R.string.how_not_prayed) to "not_prayed"
                ).forEach { (label, value) ->
                    FilterChip(
                        selected = fardOption == value,
                        onClick = { if (!locked) fardOption = value },
                        label = { Text(label) },
                        enabled = !locked
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = wudu, onCheckedChange = { if (!locked) wudu = it }, enabled = !locked, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.tahiyatul_wudu), fontSize = 14.sp)
                Spacer(Modifier.width(12.dp))
                Checkbox(checked = masjid, onCheckedChange = { if (!locked) masjid = it }, enabled = !locked, modifier = Modifier.size(48.dp))
                Text(stringResource(R.string.duhulul_masjid), fontSize = 14.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (locked) {
            Text(stringResource(R.string.already_saved), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            com.noor.apps.ui.common.PrimaryButton(
                text = stringResource(R.string.save_record),
                onClick = {
                    scope.launch {
                        val partMap = mutableMapOf<String, Boolean>()
                        RakahConfig.serialSteps(prayerKey, cfg).forEach { step ->
                            partMap[step.part] = ticks[step.part] == true
                        }
                        ui.repo.savePrayerRecord(dateStr, prayerKey, fardOption, wudu, masjid, partMap)
                    }
                }
            )
        }
    }
}
