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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.AmalDayProgress
import com.noor.apps.data.db.AmalItem
import com.noor.apps.ui.common.EmptyState
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.PrimaryButton
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.theme.NoorColors
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch

// ============================== AMAL LIST (1.0.7) ==============================
// The "আমল" tab is now a list of EVERY amal type; each row opens its own
// sub-page. Nothing here navigates to the 5-waqt tracker by accident:
// the prayer row goes to "prayer", Tahajjud/Nafl to "nafl".

@Composable
fun AmalListScreen(ui: NoorUi) {
    val today = LocalDate.now().toString()
    val records by ui.repo.prayer.getRecordsForDate(today).collectAsState(initial = emptyList())
    val tahajjudRakah by ui.repo.nafl.getTodayRakah("nafl-tahajjud", today).collectAsState(initial = 0)
    val dhikrToday by ui.repo.dhikr.getTotalCountForDate(today).collectAsState(initial = 0)
    val quranToday by ui.repo.quran.getAyahsForDate(today).collectAsState(initial = 0)
    val ruqyahItems by ui.repo.amal.getAmals().collectAsState(initial = emptyList())
    var fastToday by remember(today) { mutableStateOf<com.noor.apps.data.db.FastRecord?>(null) }
    LaunchedEffect(today) { fastToday = ui.repo.fasting.getFast(today) }

    val doneCount = records.count {
        it.fardOption == "jamat" || it.fardOption == "takbir" || it.fardOption == "alone"
    }
    val ruqyahCount = ruqyahItems.count { it.amalType == "ruqyah" }
    // (E) 1.0.8: today's due targets, for the calendar row subtitle.
    val targetsToday = ruqyahItems.count {
        it.archived == 0 && (it.dailyTarget > 0 || it.totalTarget > 0) &&
            amalDueOn(it, LocalDate.now())
    }
    val fastStatus = when (fastToday?.status) {
        "kept" -> stringResource(R.string.fasting_kept)
        "broken" -> stringResource(R.string.fasting_broken)
        "not_kept" -> stringResource(R.string.fasting_not_kept)
        else -> stringResource(R.string.not_done)
    }

    val rows = listOf(
        AmalRow(
            titleRes = R.string.prayer_title,
            subtitle = "${ui.num(doneCount)}/${ui.num(6)} · ${stringResource(R.string.amal_sub_prayer)}",
            color = NoorColors.DeepEmerald, route = "prayer"
        ),
        AmalRow(
            titleRes = R.string.prayer_tahajjud,
            subtitle = "${ui.num(tahajjudRakah)}/${ui.num(12)} · ${stringResource(R.string.amal_sub_tahajjud)}",
            color = Color(0xFF3B2F6B), route = "nafl"
        ),
        AmalRow(
            titleRes = R.string.nafl_title,
            subtitle = stringResource(R.string.amal_sub_nafl),
            color = Color(0xFF6B4FA1), route = "nafl"
        ),
        AmalRow(
            titleRes = R.string.fasting_title,
            subtitle = "$fastStatus · ${stringResource(R.string.amal_sub_fasting)}",
            color = Color(0xFF14532D), route = "fasting"
        ),
        AmalRow(
            titleRes = R.string.dhikr_title,
            subtitle = "${stringResource(R.string.dhikr_today)}: ${ui.num(dhikrToday)}",
            color = Color(0xFFB07D2B), route = "dhikr"
        ),
        AmalRow(
            titleRes = R.string.ruqyah_title,
            subtitle = if (ruqyahCount > 0) "${ui.num(ruqyahCount)} · ${stringResource(R.string.amal_sub_ruqyah)}"
                else stringResource(R.string.amal_sub_ruqyah),
            color = Color(0xFF7A3B9E), route = "ruqyah"
        ),
        AmalRow(
            titleRes = R.string.tasbih_title,
            subtitle = stringResource(R.string.amal_sub_tasbih),
            color = Color(0xFF8A6D1B), route = "tasbih_first"
        ),
        AmalRow(
            titleRes = R.string.quran_title,
            subtitle = "${stringResource(R.string.quran_today)}: ${ui.num(quranToday)} · ${stringResource(R.string.amal_sub_quran)}",
            color = Color(0xFF3B5B9E), route = "quran"
        ),
        AmalRow(
            titleRes = R.string.money_sadaqah,
            subtitle = stringResource(R.string.amal_sub_sadaqah),
            color = Color(0xFF0B4F5C), route = "money"
        ),
        AmalRow(
            titleRes = R.string.notes_title,
            subtitle = stringResource(R.string.amal_sub_notes),
            color = Color(0xFF5B6B7A), route = "notes"
        ),
        AmalRow(
            titleRes = R.string.tasks_title,
            subtitle = stringResource(R.string.amal_sub_tasks),
            color = Color(0xFF3F6212), route = "tasks"
        ),
        AmalRow(
            titleRes = R.string.habits_title,
            subtitle = stringResource(R.string.amal_sub_habits),
            color = Color(0xFF9A3412), route = "habits"
        ),
        AmalRow(
            titleRes = R.string.focus_title,
            subtitle = stringResource(R.string.amal_sub_focus),
            color = Color(0xFF1E40AF), route = "focus"
        ),
        AmalRow(
            titleRes = R.string.goals_title,
            subtitle = stringResource(R.string.amal_sub_goals),
            color = Color(0xFF86198F), route = "goals"
        ),
        AmalRow(
            titleRes = R.string.stats_title,
            subtitle = stringResource(R.string.amal_sub_stats),
            color = Color(0xFF334155), route = "stats"
        ),
        AmalRow(
            titleRes = R.string.zakat_title,
            subtitle = stringResource(R.string.amal_sub_zakat),
            color = Color(0xFFB45309), route = "zakat"
        ),
        AmalRow(
            titleRes = R.string.amal_my_amals,
            subtitle = stringResource(R.string.amal_sub_my_amals),
            color = NoorColors.SoftGold, route = "my_amals"
        ),
        AmalRow(
            titleRes = R.string.targets_calendar_title,
            subtitle = "${stringResource(R.string.targets_today)}: ${ui.num(targetsToday)}",
            color = Color(0xFF0E7A5F), route = "targets_calendar"
        )
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.amal_list_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        // 1.0.9 (B): serial numbers on every amal list row.
        rows.forEachIndexed { idx, row ->
            NoorCard(onClick = { ui.navigate(row.route) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(row.color.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(row.titleRes).take(1),
                            color = row.color, fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(row.titleRes),
                            fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            row.subtitle, fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

private data class AmalRow(
    val titleRes: Int,
    val subtitle: String,
    val color: Color,
    val route: String
)
// ============================== RUQYAH (1.0.7 + 1.0.8) ==============================
// STRUCTURE ONLY: the page has the six sections the user asked for, in
// order — শিরোনাম, দোয়া, কাউন্টার/চেকিং, নিয়ম, ফজিলত, প্রতিবেদন —
// and every content field starts EMPTY. Nothing is seeded or invented
// here: the list holds only AmalItems the user typed in themselves, and
// the dua/rules/virtues text is the user's own typing (stored in the
// AmalItem's arabic/meaning/steps/purpose fields). No dua, rule or
// virtue text exists anywhere in this file.

@Composable
fun RuqyahScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val today = LocalDate.now().toString()
    val allAmals by ui.repo.amal.getAmals().collectAsState(initial = emptyList())
    val items = allAmals.filter { it.amalType == "ruqyah" }
    var progressVersion by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<List<AmalDayProgress>>(emptyList()) }
    LaunchedEffect(progressVersion) {
        progress = ui.repo.amal.getAllProgress()
    }
    val todayMap = remember(progress) {
        progress.filter { it.date == today }.associateBy { it.amalId }
    }

    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.ruqyah_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ruqyah_note),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        // Inline add form (always visible, no dialog needed).
        NoorCard {
            Text(stringResource(R.string.ruqyah_add), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text(stringResource(R.string.ruqyah_name)) },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            NumberField(
                stringResource(R.string.quran_khatam_daily_target),
                target, { target = it }, Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(
                text = stringResource(R.string.save),
                onClick = {
                    if (name.isBlank()) return@PrimaryButton
                    scope.launch {
                        ui.repo.saveAmal(
                            AmalItem(
                                id = "ruqyah-" + UUID.randomUUID().toString().take(8),
                                title = name.trim(),
                                amalType = "ruqyah",
                                goalType = "counter",
                                countPerSession = 1,
                                dailyTarget = target.toIntOrNull() ?: 0,
                                showOnHome = 0,
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                        name = ""
                        target = ""
                    }
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            EmptyState(stringResource(R.string.no_data))
        }
        // 1.0.9 (B): serial numbers on every Ruqyah item row.
        items.forEachIndexed { idx, item ->
            RuqyahItemCard(
                ui = ui,
                item = item,
                serial = idx + 1,
                todayCount = todayMap[item.id]?.count ?: 0,
                todayDone = (todayMap[item.id]?.done ?: 0) == 1,
                progress = progress.filter { it.amalId == item.id },
                onCount = {
                    scope.launch {
                        ui.repo.countAmal(item.id, today, 1)
                        progressVersion++
                    }
                },
                onToggleDone = { done ->
                    scope.launch {
                        ui.repo.tickAmalDone(item.id, today, done)
                        progressVersion++
                    }
                },
                onDelete = {
                    scope.launch { ui.repo.amal.deleteAmal(item.id) }
                }
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RuqyahItemCard(
    ui: NoorUi,
    item: AmalItem,
    serial: Int = 0,
    todayCount: Int,
    todayDone: Boolean,
    progress: List<AmalDayProgress>,
    onCount: () -> Unit,
    onToggleDone: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    // Detail fields — the user's own text only. They start from the
    // stored values (empty for a new item) and are never pre-filled
    // with any dua, rule or virtue text.
    var dua by remember(item.id) { mutableStateOf(item.arabic) }
    var meaning by remember(item.id) { mutableStateOf(item.meaning) }
    var rules by remember(item.id) { mutableStateOf(item.steps) }
    var virtues by remember(item.id) { mutableStateOf(item.purpose) }
    var savedTick by remember { mutableStateOf(false) }

    val total = progress.sumOf { it.count }
    val weekAgo = LocalDate.now().minusDays(6).toString()
    val thisWeek = progress.filter { it.date >= weekAgo }.sumOf { it.count }
    val last7 = (6 downTo 0).map { back ->
        val d = LocalDate.now().minusDays(back.toLong())
        d to (progress.firstOrNull { it.date == d.toString() }?.count ?: 0)
    }

    NoorCard {
        // 1. শিরোনাম (title).
        Row(verticalAlignment = Alignment.CenterVertically) {
            SerialBadge(serial, ui.bnDigits)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (item.dailyTarget > 0) "${stringResource(R.string.dhikr_today)}: ${ui.num(todayCount)}/${ui.num(item.dailyTarget)}"
                    else "${stringResource(R.string.dhikr_today)}: ${ui.num(todayCount)}",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = onCount,
                modifier = Modifier.size(48.dp).clip(CircleShape).background(NoorColors.SoftGold)
            ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White) }
        }
        Spacer(Modifier.height(8.dp))
        // 2. দোয়া (dua) — shown only when the user has typed one.
        if (item.arabic.isNotBlank() || item.meaning.isNotBlank()) {
            Text(stringResource(R.string.ruqyah_dua), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            if (item.arabic.isNotBlank()) Text(item.arabic, fontSize = 15.sp)
            if (item.meaning.isNotBlank()) {
                Text(
                    "${stringResource(R.string.ruqyah_meaning)}: ${item.meaning}",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        // 3. কাউন্টার / চেকিং (counter / checking).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${stringResource(R.string.ruqyah_counter)}: ${ui.num(todayCount)}",
                fontSize = 13.sp, modifier = Modifier.weight(1f)
            )
            Text(stringResource(R.string.ruqyah_checking), fontSize = 13.sp)
            Spacer(Modifier.width(8.dp))
            Switch(checked = todayDone, onCheckedChange = onToggleDone)
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    if (expanded) stringResource(R.string.hide)
                    else stringResource(R.string.ruqyah_details)
                )
            }
            TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
            }
        }
        if (expanded) {
            OutlinedTextField(
                value = dua, onValueChange = { dua = it; savedTick = false },
                label = { Text(stringResource(R.string.ruqyah_dua)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = meaning, onValueChange = { meaning = it; savedTick = false },
                label = { Text(stringResource(R.string.ruqyah_meaning)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            // 4. নিয়ম (rules) — the user's own text.
            OutlinedTextField(
                value = rules, onValueChange = { rules = it; savedTick = false },
                label = { Text(stringResource(R.string.ruqyah_rules)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            // 5. ফজিলত (virtues) — the user's own text.
            OutlinedTextField(
                value = virtues, onValueChange = { virtues = it; savedTick = false },
                label = { Text(stringResource(R.string.ruqyah_virtues)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton(
                text = stringResource(R.string.save),
                onClick = {
                    scope.launch {
                        ui.repo.saveAmal(
                            item.copy(
                                arabic = dua.trim(), meaning = meaning.trim(),
                                steps = rules.trim(), purpose = virtues.trim()
                            )
                        )
                        savedTick = true
                    }
                }
            )
            if (savedTick) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.saved), color = NoorColors.PrayedGreen, fontSize = 13.sp)
            }
            Spacer(Modifier.height(8.dp))
        }
        // 4. নিয়ম (rules) — shown only when the user has typed them.
        if (item.steps.isNotBlank()) {
            Text(stringResource(R.string.ruqyah_rules), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(item.steps, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
        // 5. ফজিলত (virtues) — shown only when the user has typed them.
        if (item.purpose.isNotBlank()) {
            Text(stringResource(R.string.ruqyah_virtues), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(item.purpose, fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
        // 6. প্রতিবেদন (report, like the other amals).
        Text(stringResource(R.string.ruqyah_report), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(
            "${stringResource(R.string.ruqyah_total)}: ${ui.num(total)} · ${stringResource(R.string.ruqyah_this_week)}: ${ui.num(thisWeek)}",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.ruqyah_last_7_days),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            last7.forEach { (d, c) ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        ui.num(d.dayOfMonth), fontSize = 12.sp,
                        fontWeight = if (d == LocalDate.now()) FontWeight.Bold else FontWeight.Normal
                    )
                    Text(
                        ui.num(c), fontSize = 12.sp,
                        color = if (c > 0) NoorColors.PrayedGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
