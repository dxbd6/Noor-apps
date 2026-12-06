package com.noor.apps.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.AmalDayProgress
import com.noor.apps.data.db.AmalItem
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.CategoryChipsRow
import com.noor.apps.ui.common.categoryChipOptions
import com.noor.apps.ui.common.EmptyState
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.PrimaryButton
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.RakahCounter
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.TimePickerField
import com.noor.apps.ui.common.WeekdaySelector
import com.noor.apps.ui.theme.NoorColors
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.launch

// ============================== MY AMALS (list tab) ==============================

@Composable
fun MyAmalsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val amals by ui.repo.amal.getAmals().collectAsState(initial = emptyList())
    val today = LocalDate.now().toString()
    var progressVersion by remember { mutableStateOf(0) }
    var progress by remember { mutableStateOf<List<AmalDayProgress>>(emptyList()) }
    LaunchedEffect(progressVersion) {
        progress = ui.repo.amal.getAllProgress()
    }
    val todayMap = remember(progress) {
        progress.filter { it.date == today }.associateBy { it.amalId }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.amal_my_amals), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        AddButton(
            text = stringResource(R.string.amal_add_title),
            onClick = { ui.navigate("add_amal") }
        )
        Spacer(Modifier.height(12.dp))
        if (amals.isEmpty()) {
            EmptyState(stringResource(R.string.no_data))
        }
        // 1.0.9 (A+B): serial numbers on every row; prayer-type amals
        // count RAKAH on "+" (per-session rakah, else 1) — this resolves
        // the 1.0.8 open question. Rakah and session accounting stay
        // strictly separate.
        amals.forEachIndexed { idx, item ->
            val todayCount = todayMap[item.id]?.count ?: 0
            val todayDone = (todayMap[item.id]?.done ?: 0) == 1
            val isPrayerAmal = item.amalType == "prayer" || item.amalType == "nafl"
            val hasRakahTarget = isPrayerAmal && (item.dailyTarget > 0 || item.rakah > 0)
            val rakahStep = item.rakah.coerceAtLeast(1)
            NoorCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        if (item.arabic.isNotBlank()) {
                            Text(item.arabic, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val meta = buildString {
                            if (item.dailyTarget > 0) append("${ui.num(todayCount)}/${ui.num(item.dailyTarget)} ")
                            if (item.totalTarget > 0) append("${stringResource(R.string.amal_total_target)} ${ui.num(item.totalTarget)} ")
                            if (item.rakah > 0) append("${stringResource(R.string.amal_rakah_short)} ${ui.num(item.rakah)} ")
                            if (item.timeLimit.isNotBlank()) append(ui.clock(item.timeLimit))
                        }
                        if (meta.isNotBlank()) {
                            Text(meta.trim(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    when (item.goalType) {
                        "checkmark" -> Switch(
                            checked = todayDone,
                            onCheckedChange = {
                                scope.launch {
                                    ui.repo.tickAmalDone(item.id, today, it)
                                    progressVersion++
                                }
                            }
                        )
                        else -> {
                            val frac = if (item.dailyTarget > 0) (todayCount.toFloat() / item.dailyTarget).coerceIn(0f, 1f) else 0f
                            ProgressRing(progress = frac, size = 56.dp, stroke = 6.dp, animated = ui.animationsOn) {
                                Text(ui.num(todayCount), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                // 1.0.9 (A): BIG rakah counter on the prayer amal's card.
                if (hasRakahTarget) {
                    Spacer(Modifier.height(12.dp))
                    RakahCounter(
                        prayed = todayCount,
                        target = item.dailyTarget,
                        perTap = rakahStep,
                        ui = ui,
                        onAdd = { step ->
                            scope.launch {
                                ui.repo.countAmal(item.id, today, step)
                                progressVersion++
                            }
                        },
                        onSubtract = { step ->
                            scope.launch {
                                ui.repo.countAmal(item.id, today, -step)
                                progressVersion++
                            }
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { ui.navigate("add_amal?edit=${item.id}") }) {
                        Text(stringResource(R.string.edit))
                    }
                    if (item.goalType != "checkmark") {
                        OutlinedButton(onClick = {
                            scope.launch {
                                ui.repo.countAmal(
                                    item.id, today,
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
                    OutlinedButton(onClick = { scope.launch { ui.repo.amal.deleteAmal(item.id) } }) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ============================== ADD / EDIT AMAL — full v22 form ==============================

@Composable
fun AddAmalScreen(ui: NoorUi, editId: String? = null) {
    val scope = rememberCoroutineScope()
    val categories by ui.repo.categoriesByModule("amal").collectAsState(initial = emptyList())

    var title by remember { mutableStateOf("") }
    var arabic by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var howMany by remember { mutableStateOf("1") }
    var rakah by remember { mutableStateOf("") }
    var showBothFields by remember { mutableStateOf(false) }
    var amalType by remember { mutableStateOf("dhikr") }
    var durationKind by remember { mutableStateOf("indefinite") }
    var durationDays by remember { mutableStateOf(0) }
    var weekdays by remember { mutableStateOf(setOf<Int>()) }
    var startDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var endDate by remember { mutableStateOf("") }
    var dailyTarget by remember { mutableStateOf("") }
    var totalTarget by remember { mutableStateOf("") }
    var goalType by remember { mutableStateOf("counter") }
    var steps by remember { mutableStateOf("") }
    var importance by remember { mutableStateOf("normal") }
    var challenge30 by remember { mutableStateOf(false) }
    var place by remember { mutableStateOf("") }
    var companion by remember { mutableStateOf("") }
    var separateReport by remember { mutableStateOf(false) }
    var showOnHome by remember { mutableStateOf(true) }
    var missNotification by remember { mutableStateOf(false) }
    var dailyNote by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("") }
    var colorHex by remember { mutableStateOf("114B3A") }
    var categoryId by remember { mutableStateOf("") }
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    var existing by remember { mutableStateOf<AmalItem?>(null) }

    LaunchedEffect(editId) {
        if (editId != null) {
            existing = ui.repo.amal.getAmal(editId)
        }
    }

    if (existing != null && !loaded) {
        val e = existing!!
        loaded = true
        title = e.title
        arabic = e.arabic
        meaning = e.meaning
        purpose = e.purpose
        reference = e.reference
        howMany = e.countPerSession.toString()
        rakah = if (e.rakah > 0) e.rakah.toString() else ""
        amalType = e.amalType
        durationKind = e.durationKind
        durationDays = e.durationDays
        weekdays = e.weekdays.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        startDate = e.startDate
        endDate = e.endDate
        dailyTarget = if (e.dailyTarget > 0) e.dailyTarget.toString() else ""
        totalTarget = if (e.totalTarget > 0) e.totalTarget.toString() else ""
        goalType = e.goalType
        steps = e.steps
        importance = e.importance
        challenge30 = e.challenge30 == 1
        place = e.place
        companion = e.companion
        separateReport = e.separateReport == 1
        showOnHome = e.showOnHome == 1
        missNotification = e.missNotification == 1
        dailyNote = e.dailyNote
        reminderTime = e.reminderTime
        icon = e.icon
        colorHex = "%06X".format(e.color and 0xFFFFFF)
        categoryId = e.categoryId
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            stringResource(if (editId != null) R.string.edit else R.string.amal_add_title),
            fontSize = 20.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.amal_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = arabic, onValueChange = { arabic = it }, label = { Text(stringResource(R.string.amal_arabic)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = meaning, onValueChange = { meaning = it }, label = { Text(stringResource(R.string.amal_meaning)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = purpose, onValueChange = { purpose = it }, label = { Text(stringResource(R.string.amal_purpose)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text(stringResource(R.string.amal_reference)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        // (C) 1.0.8 dynamic fields: prayer types (নামাজ / নফল নামাজ) show
        // the রাকাত option; dhikr/dua show the বার (count) option; the
        // toggle below shows BOTH fields so the user can choose freely.
        val isPrayerType = amalType == "prayer" || amalType == "nafl"
        if (isPrayerType || showBothFields) {
            NumberField(stringResource(R.string.amal_rakah), rakah, { rakah = it }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        if (!isPrayerType || showBothFields) {
            NumberField(stringResource(R.string.amal_how_many), howMany, { howMany = it }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = showBothFields, onCheckedChange = { showBothFields = it })
            Text(stringResource(R.string.amal_show_both_fields), modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(12.dp))

        SectionTitle(stringResource(R.string.amal_type))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                stringResource(R.string.amal_type_dhikr) to "dhikr",
                stringResource(R.string.amal_type_nafl) to "nafl",
                stringResource(R.string.amal_type_dua) to "dua",
                stringResource(R.string.amal_type_prayer) to "prayer"
            ).forEach { (label, key) ->
                FilterChip(selected = amalType == key, onClick = { amalType = key }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionTitle(stringResource(R.string.amal_duration))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                stringResource(R.string.amal_duration_daily) to "daily",
                stringResource(R.string.amal_duration_weekly) to "weekly",
                stringResource(R.string.amal_duration_set_days) to "set_days",
                stringResource(R.string.amal_duration_indefinite) to "indefinite"
            ).forEach { (label, key) ->
                FilterChip(selected = durationKind == key, onClick = { durationKind = key }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        if (durationKind == "set_days") {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 15, 21, 30, 40).forEach { d ->
                    FilterChip(
                        selected = durationDays == d,
                        onClick = { durationDays = d },
                        label = { Text(ui.num(d)) }
                    )
                }
            }
        }
        if (durationKind == "weekly" || durationKind == "set_days") {
            Spacer(Modifier.height(8.dp))
            WeekdaySelector(weekdays, { day ->
                weekdays = if (weekdays.contains(day)) weekdays - day else weekdays + day
            }, ui.bnDigits)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text(stringResource(R.string.start_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text(stringResource(R.string.end_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))

        NumberField(stringResource(R.string.amal_daily_target), dailyTarget, { dailyTarget = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        NumberField(stringResource(R.string.amal_total_target), totalTarget, { totalTarget = it }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))

        SectionTitle(stringResource(R.string.amal_goal_type))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                stringResource(R.string.amal_goal_checkmark) to "checkmark",
                stringResource(R.string.amal_goal_counter) to "counter",
                stringResource(R.string.amal_goal_total) to "total",
                stringResource(R.string.amal_goal_streak) to "streak"
            ).forEach { (label, key) ->
                FilterChip(selected = goalType == key, onClick = { goalType = key }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text(stringResource(R.string.amal_steps)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("normal" to stringResource(R.string.importance_normal), "high" to stringResource(R.string.importance_high), "low" to stringResource(R.string.importance_low)).forEach { (key, label) ->
                FilterChip(selected = importance == key, onClick = { importance = key }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        Spacer(Modifier.height(12.dp))

        SectionTitle(stringResource(R.string.amal_time_limit))
        TimePickerField(reminderTime, { reminderTime = it }, stringResource(R.string.amal_reminder), ui)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = place, onValueChange = { place = it }, label = { Text(stringResource(R.string.amal_place)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = companion, onValueChange = { companion = it }, label = { Text(stringResource(R.string.amal_companion)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = dailyNote, onValueChange = { dailyNote = it }, label = { Text(stringResource(R.string.amal_daily_note)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = icon, onValueChange = { icon = it }, label = { Text(stringResource(R.string.amal_icon)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = colorHex, onValueChange = { colorHex = it }, label = { Text(stringResource(R.string.amal_color)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))

        Text(stringResource(R.string.category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        // 1.1.2 (5): folder-ordered chips — the label carries the depth,
        // the value is the category id; a sub-category at any depth is
        // selectable, and a newly created one appears immediately.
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
                        val cat = ui.repo.addCategory("amal", newCategoryName)
                        categoryId = cat.id
                        newCategoryName = ""
                        showNewCategory = false
                    }
                }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = challenge30, onCheckedChange = { challenge30 = it })
            Text(stringResource(R.string.amal_challenge), modifier = Modifier.padding(start = 8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = separateReport, onCheckedChange = { separateReport = it })
            Text(stringResource(R.string.amal_separate_report), modifier = Modifier.padding(start = 8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = showOnHome, onCheckedChange = { showOnHome = it })
            Text(stringResource(R.string.amal_home_card), modifier = Modifier.padding(start = 8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = missNotification, onCheckedChange = { missNotification = it })
            Text(stringResource(R.string.amal_miss_notification), modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(16.dp))

        PrimaryButton(
            text = stringResource(R.string.save),
            onClick = {
                if (title.isBlank()) return@PrimaryButton
                scope.launch {
                    val item = AmalItem(
                        id = editId ?: UUID.randomUUID().toString(),
                        title = title.trim(),
                        arabic = arabic.trim(),
                        meaning = meaning.trim(),
                        purpose = purpose.trim(),
                        reference = reference.trim(),
                        countPerSession = howMany.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        rakah = rakah.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                        amalType = amalType,
                        durationKind = durationKind,
                        durationDays = durationDays,
                        startDate = startDate,
                        endDate = endDate,
                        weekdays = weekdays.sorted().joinToString(","),
                        timeLimit = reminderTime,
                        dailyTarget = dailyTarget.toIntOrNull() ?: 0,
                        totalTarget = totalTarget.toIntOrNull() ?: 0,
                        goalType = goalType,
                        steps = steps.trim(),
                        importance = importance,
                        challenge30 = if (challenge30) 1 else 0,
                        place = place.trim(),
                        companion = companion.trim(),
                        separateReport = if (separateReport) 1 else 0,
                        showOnHome = if (showOnHome) 1 else 0,
                        missNotification = if (missNotification) 1 else 0,
                        dailyNote = dailyNote.trim(),
                        reminderTime = reminderTime,
                        icon = icon.trim(),
                        color = runCatching { ("FF" + colorHex.trim()).toLong(16) }.getOrDefault(0xFF114B3AL),
                        categoryId = categoryId,
                        createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis()
                    )
                    ui.repo.saveAmal(item)
                    saved = true
                    ui.back()
                }
            }
        )
        if (saved) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.saved), color = NoorColors.PrayedGreen)
        }
        Spacer(Modifier.height(24.dp))
    }
}
