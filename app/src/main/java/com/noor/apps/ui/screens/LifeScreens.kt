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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.GoalItem
import com.noor.apps.data.db.Habit
import com.noor.apps.data.db.Note
import com.noor.apps.data.db.TaskItem
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.CategoryChipsRow
import com.noor.apps.ui.common.categoryChipOptions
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
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Formatters
import com.noor.apps.util.PdfHelper
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ============================== NOTES ==============================

@Composable
fun NotesScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val notes by ui.repo.notes.getNotes().collectAsState(initial = emptyList())
    val templates by ui.repo.notes.getTemplates().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var editNote by remember { mutableStateOf<Note?>(null) }
    var templatePick by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.notes_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        AddButton(onClick = { templatePick = true })
        Spacer(Modifier.height(8.dp))
        notes.filter { it.archived == 0 && it.trashed == 0 }.forEachIndexed { i, note ->
            NoorCard(onClick = { editNote = note }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(i + 1, ui.bnDigits)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(note.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                        Text(
                            if (note.locked == 1) "🔒 ${stringResource(R.string.notes_lock)}" else note.body,
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2
                        )
                        Text(
                            "${note.category} · ${note.updatedAtMillis.let { Formatters.dateShort(LocalDate.ofEpochDay(it / 86400000), ui.bnDigits) }}",
                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                if (note.locked == 1) return@launch
                                val blocks = listOf<PdfHelper.Block>(
                                    PdfHelper.Block.Title(note.title),
                                    PdfHelper.Block.Text(note.body)
                                )
                                val uri = PdfHelper.buildAndSave(context, ui.settings, "note-${note.id}.pdf", note.title, blocks)
                                if (uri != null) PdfHelper.sharePdf(context, uri, note.title)
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text(stringResource(R.string.notes_pdf), fontSize = 12.sp) }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        ModuleGeneralReport { p ->
            scope.launch {
                val blocks = listOf<PdfHelper.Block>(
                    PdfHelper.Block.Title(context.getString(R.string.notes_title)),
                    PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.notes_title), context.getString(R.string.category)),
                        rows = notes.mapIndexed { i, n -> listOf(ui.num(i + 1), n.title, n.category) }
                    )
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "notes-report.pdf", context.getString(R.string.notes_title), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.notes_title))
            }
        }
        Spacer(Modifier.height(24.dp))
        if (templatePick) {
            AlertDialog(
                onDismissRequest = { templatePick = false },
                title = { Text(stringResource(R.string.notes_templates), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        // 1.0.9 (B): serial numbers on template rows.
                        templates.forEachIndexed { idx, t ->
                            Text(
                                "${ui.num(idx + 1)}. ${t.name}", fontSize = 15.sp, modifier = Modifier.fillMaxWidth().clickable {
                                    templatePick = false
                                    scope.launch {
                                        val n = Note(
                                            id = "note-" + UUID.randomUUID().toString().take(8),
                                            title = t.title, body = t.body, category = t.category,
                                            template = t.name,
                                            createdAtMillis = System.currentTimeMillis(),
                                            updatedAtMillis = System.currentTimeMillis()
                                        )
                                        ui.repo.saveNote(n)
                                        editNote = n
                                    }
                                }.padding(vertical = 8.dp)
                            )
                        }
                        Text(
                            stringResource(R.string.notes_template_blank), fontSize = 15.sp,
                            modifier = Modifier.fillMaxWidth().clickable {
                                templatePick = false
                                showAdd = true
                            }.padding(vertical = 8.dp)
                        )
                    }
                },
                confirmButton = {},
                dismissButton = { TextButton(onClick = { templatePick = false }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        if (showAdd) {
            NoteFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
        editNote?.let { n ->
            NoteFormDialog(ui, n, onDismiss = { editNote = null }, onSaved = { editNote = null })
        }
    }
}

@Composable
private fun NoteFormDialog(ui: NoorUi, note: Note?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var title by remember { mutableStateOf(note?.title ?: "") }
    var body by remember { mutableStateOf(note?.body ?: "") }
    var category by remember { mutableStateOf(note?.category ?: "") }
    var pinned by remember { mutableStateOf(note?.pinned == 1) }
    var locked by remember { mutableStateOf(note?.locked == 1) }
    val categories by ui.repo.categoriesByModule("notes").collectAsState(initial = emptyList())
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (note == null) stringResource(R.string.notes_add) else stringResource(R.string.notes_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.notes_title_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(stringResource(R.string.notes_body_hint)) }, modifier = Modifier.fillMaxWidth().height(140.dp), maxLines = 8)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.notes_category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — label carries the
                // depth, value is the stored name; any depth selectable.
                CategoryChipsRow(
                    options = categoryChipOptions(categories) { it.name },
                    selected = category,
                    onSelect = { category = it },
                    onAddOwn = { showNewCategory = true }
                )
                if (showNewCategory) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text(stringResource(R.string.categories_add)) }, singleLine = true, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("notes", newCategoryName)
                                category = cat.name
                                newCategoryName = ""
                                showNewCategory = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = pinned, onCheckedChange = { pinned = it }, modifier = Modifier.size(48.dp))
                        Text(stringResource(R.string.notes_pin))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = locked, onCheckedChange = { locked = it }, modifier = Modifier.size(48.dp))
                        Text(stringResource(R.string.notes_lock))
                    }
                }
                if (note != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    if (note.locked == 1) return@launch
                                    val blocks = listOf<PdfHelper.Block>(
                                        PdfHelper.Block.Title(note.title),
                                        PdfHelper.Block.Text(note.body)
                                    )
                                    val uri = PdfHelper.buildAndSave(context, ui.settings, "note-${note.id}.pdf", note.title, blocks)
                                    if (uri != null) PdfHelper.sharePdf(context, uri, note.title)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(stringResource(R.string.notes_pdf)) }
                        OutlinedButton(
                            onClick = { showDelete = true },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed) }
                    }
                    if (note.locked == 1) {
                        Text(stringResource(R.string.notes_locked_pdf_blocked), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    scope.launch {
                        val n = Note(
                            id = note?.id ?: "note-" + UUID.randomUUID().toString().take(8),
                            title = title.trim(), body = body, category = category.trim(),
                            template = note?.template ?: "",
                            createdAtMillis = note?.createdAtMillis ?: System.currentTimeMillis(),
                            updatedAtMillis = System.currentTimeMillis(),
                            pinned = if (pinned) 1 else 0,
                            locked = if (locked) 1 else 0,
                            archived = note?.archived ?: 0,
                            trashed = note?.trashed ?: 0
                        )
                        ui.repo.saveNote(n)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
    if (showDelete && note != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = note.title,
            onConfirm = {
                scope.launch {
                    ui.repo.notes.deleteNote(note.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

// ============================== TASKS ==============================

@Composable
fun TasksScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val tasks by ui.repo.misc.getTasks().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var editTask by remember { mutableStateOf<TaskItem?>(null) }
    val dateStr = LocalDate.now().toString()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.tasks_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every task row.
        tasks.forEachIndexed { i, task ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SerialBadge(i + 1, ui.bnDigits)
                Spacer(Modifier.width(8.dp))
                Checkbox(
                    checked = task.done == 1,
                    onCheckedChange = { checked ->
                        scope.launch { ui.repo.misc.updateTask(task.copy(done = if (checked) 1 else 0)) }
                    },
                    modifier = Modifier.size(48.dp)
                )
                Column(Modifier.weight(1f).clickable { editTask = task }) {
                    Text(task.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                    Text(
                        buildString {
                            if (task.category.isNotBlank()) append(task.category)
                            if (task.dueDate.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(task.dueDate)
                                if (task.dueDate < dateStr && task.done == 0) append(" (${stringResource(R.string.notes_overdue)})")
                            }
                            if (task.preferredTime.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(ui.clock(task.preferredTime))
                            }
                            if (task.target > 0) {
                                if (isNotEmpty()) append(" · ")
                                append("${stringResource(R.string.target)} ${ui.num(task.target)}")
                            }
                        },
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(task.priority, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        val context = LocalContext.current
        ModuleGeneralReport { _ ->
            scope.launch {
                val blocks = listOf<PdfHelper.Block>(
                    PdfHelper.Block.Title(context.getString(R.string.tasks_title)),
                    PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.tasks_title), context.getString(R.string.category), context.getString(R.string.tasks_due), context.getString(R.string.tasks_done)),
                        rows = tasks.mapIndexed { i, t ->
                            listOf(ui.num(i + 1), t.title, t.category, t.dueDate, if (t.done == 1) "✓" else "—")
                        }
                    )
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "tasks-report.pdf", context.getString(R.string.tasks_title), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.tasks_title))
            }
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            TaskFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
        editTask?.let { t ->
            TaskFormDialog(ui, t, onDismiss = { editTask = null }, onSaved = { editTask = null })
        }
    }
}

@Composable
private fun TaskFormDialog(ui: NoorUi, task: TaskItem?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(task?.title ?: "") }
    var category by remember { mutableStateOf(task?.category ?: "") }
    var priority by remember { mutableStateOf(task?.priority ?: "normal") }
    var dueDate by remember { mutableStateOf(task?.dueDate ?: "") }
    var target by remember { mutableStateOf((task?.target ?: 0).toString()) }
    var preferredTime by remember { mutableStateOf(task?.preferredTime ?: "") }
    var weekdays by remember { mutableStateOf(task?.weekdays?.split(",")?.filter { it.isNotBlank() }?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()) }
    val categories by ui.repo.categoriesByModule("tasks").collectAsState(initial = emptyList())
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) stringResource(R.string.tasks_add) else stringResource(R.string.edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.tasks_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — label carries the
                // depth, value is the stored name; any depth selectable.
                CategoryChipsRow(
                    options = categoryChipOptions(categories) { it.name },
                    selected = category,
                    onSelect = { category = it },
                    onAddOwn = { showNewCategory = true }
                )
                if (showNewCategory) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text(stringResource(R.string.categories_add)) }, singleLine = true, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("tasks", newCategoryName)
                                category = cat.name
                                newCategoryName = ""
                                showNewCategory = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.tasks_priority), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("low", "normal", "high").forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text(stringResource(R.string.tasks_due)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.target), target, { target = it })
                Spacer(Modifier.height(8.dp))
                TimePickerField(preferredTime, { preferredTime = it }, ui = ui)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.weekdays), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                WeekdaySelector(weekdays, { day ->
                    weekdays = if (weekdays.contains(day)) weekdays - day else weekdays + day
                }, ui.bnDigits)
                if (task != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    scope.launch {
                        val t = TaskItem(
                            id = task?.id ?: "task-" + UUID.randomUUID().toString().take(8),
                            title = title.trim(), category = category.trim(),
                            priority = priority, dueDate = dueDate.trim(),
                            target = target.toIntOrNull() ?: 0,
                            preferredTime = preferredTime,
                            weekdays = weekdays.sorted().joinToString(","),
                            done = task?.done ?: 0,
                            createdAtMillis = task?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        ui.repo.saveTask(t)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
    if (showDelete && task != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = task.title,
            onConfirm = {
                scope.launch {
                    ui.repo.misc.deleteTask(task.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

// ============================== HABITS ==============================

@Composable
fun HabitsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val habits by ui.repo.misc.getHabits().collectAsState(initial = emptyList())
    val dateStr = LocalDate.now().toString()
    var showAdd by remember { mutableStateOf(false) }
    var editHabit by remember { mutableStateOf<Habit?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.habits_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every habit row.
        habits.forEachIndexed { idx, habit ->
            var doneToday by remember(habit.id) { mutableStateOf(false) }
            var streak by remember(habit.id) { mutableStateOf(0) }
            LaunchedEffect(habit.id) {
                doneToday = (ui.repo.misc.getHabitLog(habit.id, dateStr)?.done ?: 0) == 1
                var s = 0
                var d = LocalDate.now()
                while (true) {
                    val log = ui.repo.misc.getHabitLog(habit.id, d.toString())
                    if ((log?.done ?: 0) == 1) {
                        s++
                        d = d.minusDays(1)
                    } else break
                }
                streak = s
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SerialBadge(idx + 1, ui.bnDigits)
                Spacer(Modifier.width(8.dp))
                Checkbox(
                    checked = doneToday,
                    onCheckedChange = { checked ->
                        scope.launch {
                            ui.repo.setHabitDone(habit.id, dateStr, checked)
                            doneToday = checked
                        }
                    },
                    modifier = Modifier.size(48.dp)
                )
                Column(Modifier.weight(1f).clickable { editHabit = habit }) {
                    Text(habit.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                    Text(
                        "${stringResource(R.string.habits_target)}: ${ui.num(habit.target)} · ${stringResource(R.string.fasting_streak)}: ${ui.num(streak)}" +
                            (if (habit.preferredTime.isNotBlank()) " · ${ui.clock(habit.preferredTime)}" else ""),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val context = LocalContext.current
        ModuleGeneralReport { _ ->
            scope.launch {
                val blocks = listOf<PdfHelper.Block>(
                    PdfHelper.Block.Title(context.getString(R.string.habits_title)),
                    PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.habits_title), context.getString(R.string.category), context.getString(R.string.habits_target)),
                        rows = habits.mapIndexed { i, h ->
                            listOf(ui.num(i + 1), h.name, h.category, ui.num(h.target))
                        }
                    )
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "habits-report.pdf", context.getString(R.string.habits_title), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.habits_title))
            }
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            HabitFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
        editHabit?.let { h ->
            HabitFormDialog(ui, h, onDismiss = { editHabit = null }, onSaved = { editHabit = null })
        }
    }
}

@Composable
private fun HabitFormDialog(ui: NoorUi, habit: Habit?, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(habit?.name ?: "") }
    var category by remember { mutableStateOf(habit?.category ?: "") }
    var target by remember { mutableStateOf((habit?.target ?: 1).toString()) }
    var preferredTime by remember { mutableStateOf(habit?.preferredTime ?: "") }
    var weekdays by remember { mutableStateOf(habit?.weekdays?.split(",")?.filter { it.isNotBlank() }?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()) }
    val categories by ui.repo.categoriesByModule("habits").collectAsState(initial = emptyList())
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (habit == null) stringResource(R.string.habits_add) else stringResource(R.string.edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.habits_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — label carries the
                // depth, value is the stored name; any depth selectable.
                CategoryChipsRow(
                    options = categoryChipOptions(categories) { it.name },
                    selected = category,
                    onSelect = { category = it },
                    onAddOwn = { showNewCategory = true }
                )
                if (showNewCategory) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newCategoryName, onValueChange = { newCategoryName = it }, label = { Text(stringResource(R.string.categories_add)) }, singleLine = true, modifier = Modifier.weight(1f))
                        androidx.compose.material3.Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("habits", newCategoryName)
                                category = cat.name
                                newCategoryName = ""
                                showNewCategory = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.habits_target), target, { target = it })
                Spacer(Modifier.height(8.dp))
                TimePickerField(preferredTime, { preferredTime = it }, ui = ui)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.weekdays), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                WeekdaySelector(weekdays, { day ->
                    weekdays = if (weekdays.contains(day)) weekdays - day else weekdays + day
                }, ui.bnDigits)
                if (habit != null) {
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
                        val h = Habit(
                            id = habit?.id ?: "habit-" + UUID.randomUUID().toString().take(8),
                            name = name.trim(), category = category.trim(),
                            target = target.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            preferredTime = preferredTime,
                            weekdays = weekdays.sorted().joinToString(","),
                            createdAtMillis = habit?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        ui.repo.saveHabit(h)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
    if (showDelete && habit != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = habit.name,
            onConfirm = {
                scope.launch {
                    ui.repo.misc.deleteHabit(habit.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

// ============================== FOCUS ==============================

@Composable
fun FocusScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val sessions by ui.repo.misc.getFocusSessions().collectAsState(initial = emptyList())
    var minutes by remember { mutableStateOf(25) }
    var type by remember { mutableStateOf("work") }
    var running by remember { mutableStateOf(false) }
    var remainingMs by remember { mutableStateOf(25 * 60 * 1000L) }
    var startMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    val dateStr = LocalDate.now().toString()

    LaunchedEffect(running) {
        while (running) {
            delay(1000)
            nowMs = System.currentTimeMillis()
            if (nowMs - startMs >= remainingMs) {
                running = false
                scope.launch {
                    ui.repo.saveFocusSession(remainingMs, type, true)
                }
                remainingMs = minutes * 60 * 1000L
            }
        }
    }
    val displayMs = if (running) (remainingMs - (nowMs - startMs)).coerceAtLeast(0) else remainingMs
    val todayTotal = sessions.filter { it.date == dateStr }.sumOf { it.durationMillis }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.focus_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(15, 25, 45, 60).forEach { m ->
                FilterChip(selected = minutes == m, onClick = { minutes = m; if (!running) remainingMs = m * 60 * 1000L }, label = { Text("${ui.num(m)}") })
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = type == "work", onClick = { type = "work" }, label = { Text(stringResource(R.string.focus_work)) })
            FilterChip(selected = type == "break", onClick = { type = "break" }, label = { Text(stringResource(R.string.focus_break)) })
        }
        Spacer(Modifier.height(16.dp))
        NoorCard(goldBorder = true) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(Formatters.duration(displayMs, ui.bnDigits), fontSize = 44.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (running) {
                                remainingMs = displayMs
                                running = false
                            } else {
                                startMs = System.currentTimeMillis()
                                nowMs = startMs
                                running = true
                            }
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text(if (running) stringResource(R.string.dhikr_pause) else stringResource(R.string.focus_start)) }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val done = displayMs
                                if (done > 0) ui.repo.saveFocusSession(done, type, false)
                            }
                            running = false
                            remainingMs = minutes * 60 * 1000L
                        },
                        modifier = Modifier.height(52.dp)
                    ) { Text(stringResource(R.string.focus_stop)) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.focus_today),
                    items = listOf(
                        stringResource(R.string.time) to Formatters.duration(todayTotal, ui.bnDigits),
                        stringResource(R.string.sessions) to ui.num(sessions.count { it.date == dateStr })
                    )
                )
            }
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.total),
                    items = listOf(
                        stringResource(R.string.time) to Formatters.duration(sessions.sumOf { it.durationMillis }, ui.bnDigits),
                        stringResource(R.string.sessions) to ui.num(sessions.size)
                    )
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.focus_sessions))
        sessions.take(20).forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                SerialBadge(i + 1, ui.bnDigits)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("${s.date} · ${ui.clockMillis(s.startTimeMillis)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(
                        "${s.type} · ${Formatters.duration(s.durationMillis, ui.bnDigits)}",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val context = LocalContext.current
        ModuleGeneralReport { _ ->
            scope.launch {
                val blocks = listOf<PdfHelper.Block>(
                    PdfHelper.Block.Title(context.getString(R.string.focus_title)),
                    PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.date), context.getString(R.string.focus_work), context.getString(R.string.time)),
                        rows = sessions.take(50).mapIndexed { i, s ->
                            listOf(ui.num(i + 1), s.date, s.type, Formatters.duration(s.durationMillis, ui.bnDigits))
                        }
                    )
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "focus-report.pdf", context.getString(R.string.focus_title), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.focus_title))
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ============================== GOALS ==============================

@Composable
fun GoalsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val goals by ui.repo.misc.getGoals().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.goals_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every goal card.
        goals.forEachIndexed { idx, goal ->
            NoorCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(goal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "${ui.num(goal.current)} / ${ui.num(goal.target)}" + (if (goal.deadline.isNotBlank()) " · ${goal.deadline}" else ""),
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { scope.launch { ui.repo.misc.insertGoal(goal.copy(current = goal.current + 1)) } },
                        modifier = Modifier.height(48.dp)
                    ) { Text("+1") }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { if (goal.target > 0) (goal.current.toFloat() / goal.target).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    color = NoorColors.SoftGold, trackColor = NoorColors.Border
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { scope.launch { ui.repo.misc.deleteGoal(goal.id) } }) {
                    Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            GoalFormDialog(ui, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
    }
}

@Composable
private fun GoalFormDialog(ui: NoorUi, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("counter") }
    var target by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.goals_add), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.goals_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("counter", "total", "streak").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.target), target, { target = it })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = deadline, onValueChange = { deadline = it }, label = { Text(stringResource(R.string.end_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = {
                    scope.launch {
                        ui.repo.saveGoal(
                            GoalItem(
                                id = "goal-" + UUID.randomUUID().toString().take(8),
                                title = title.trim(), type = type,
                                target = target.toIntOrNull() ?: 0, current = 0,
                                deadline = deadline.trim(),
                                createdAtMillis = System.currentTimeMillis()
                            )
                        )
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

// ============================== STATISTICS ==============================

@Composable
fun StatsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    var range by remember { mutableStateOf(30) }
    val today = LocalDate.now()
    val from = today.minusDays((range - 1).toLong()).toString()
    var prayerDone by remember { mutableStateOf(0) }
    var prayerTotal by remember { mutableStateOf(0) }
    var dhikrTotal by remember { mutableStateOf(0) }
    var quranAyahs by remember { mutableStateOf(0) }
    var fastsKept by remember { mutableStateOf(0) }
    var heatmap by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }

    LaunchedEffect(range) {
        val records = ui.repo.prayer.getRecordsInRange(from, today.toString())
        prayerDone = records.count { it.fardOption == "jamat" || it.fardOption == "takbir" || it.fardOption == "alone" }
        prayerTotal = records.size
        dhikrTotal = ui.repo.dhikr.getTotalCountInRange(from, today.toString())
        val sessions = ui.repo.quran.getSessionsInRange(from, today.toString())
        quranAyahs = sessions.sumOf { it.ayahCount }
        val fasts = ui.repo.fasting.getFastsInRange(from, today.toString()).first()
        fastsKept = fasts.count { it.status == "kept" }
        // Heatmap: prayer records saved per day over the last 365 days.
        val yearFrom = today.minusDays(364).toString()
        val yearRecords = ui.repo.prayer.getRecordsInRange(yearFrom, today.toString())
        heatmap = yearRecords.groupBy { it.date }.mapValues { it.value.size }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.stats_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(7 to R.string.stats_7, 30 to R.string.stats_30, 90 to R.string.stats_90).forEach { (days, res) ->
                FilterChip(selected = range == days, onClick = { range = days }, label = { Text(stringResource(res)) })
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.prayer_title),
                    items = listOf(stringResource(R.string.done) to "${ui.num(prayerDone)}/${ui.num(prayerTotal)}")
                )
            }
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.quran_title),
                    items = listOf(stringResource(R.string.quran_ayah) to ui.num(quranAyahs))
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.fasting_title),
                    items = listOf(stringResource(R.string.fasting_kept) to ui.num(fastsKept))
                )
            }
            Box(Modifier.weight(1f)) {
                SummaryCard(
                    title = stringResource(R.string.dhikr_title),
                    items = listOf(stringResource(R.string.total) to ui.num(dhikrTotal))
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        // ---- Yearly heatmap (365 small cells, 7 per row) ----
        SectionTitle(stringResource(R.string.heatmap_title))
        val cells = (0..364).map { today.minusDays(it.toLong()) }.reversed()
        Column(Modifier.fillMaxWidth()) {
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    week.forEach { day ->
                        val v = heatmap[day.toString()] ?: 0
                        val color = when {
                            v >= 5 -> NoorColors.DeepEmerald
                            v >= 3 -> Color(0xFF2E7D5B)
                            v >= 1 -> Color(0xFFA5D6A7)
                            else -> NoorColors.Border
                        }
                        Box(
                            Modifier.size(16.dp).clip(androidx.compose.foundation.shape.CircleShape).background(color)
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
        Text(
            stringResource(R.string.report_isolated_note),
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}

// ============================== ZAKAT ==============================

@Composable
fun ZakatScreen(ui: NoorUi) {
    var goldPrice by remember { mutableStateOf("") }
    var silverPrice by remember { mutableStateOf("") }
    var cash by remember { mutableStateOf("") }
    var goldGrams by remember { mutableStateOf("") }
    var silverGrams by remember { mutableStateOf("") }
    var other by remember { mutableStateOf("") }

    val goldNisab = (goldPrice.toDoubleOrNull() ?: 0.0) * 87.48
    val silverNisab = (silverPrice.toDoubleOrNull() ?: 0.0) * 612.36
    val nisab = when {
        goldNisab > 0 && silverNisab > 0 -> minOf(goldNisab, silverNisab)
        goldNisab > 0 -> goldNisab
        silverNisab > 0 -> silverNisab
        else -> 0.0
    }
    val totalWealth = (cash.toDoubleOrNull() ?: 0.0) +
        (goldGrams.toDoubleOrNull() ?: 0.0) * (goldPrice.toDoubleOrNull() ?: 0.0) +
        (silverGrams.toDoubleOrNull() ?: 0.0) * (silverPrice.toDoubleOrNull() ?: 0.0) +
        (other.toDoubleOrNull() ?: 0.0)
    val due = if (nisab > 0 && totalWealth >= nisab) totalWealth * 0.025 else 0.0

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.zakat_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.zakat_no_fatwa), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        NumberField(stringResource(R.string.zakat_gold_price), goldPrice, { goldPrice = it })
        Spacer(Modifier.height(8.dp))
        NumberField(stringResource(R.string.zakat_silver_price), silverPrice, { silverPrice = it })
        Spacer(Modifier.height(8.dp))
        NumberField(stringResource(R.string.money_balance), cash, { cash = it })
        Spacer(Modifier.height(8.dp))
        NumberField("Gold (g)", goldGrams, { goldGrams = it })
        Spacer(Modifier.height(8.dp))
        NumberField("Silver (g)", silverGrams, { silverGrams = it })
        Spacer(Modifier.height(8.dp))
        NumberField(stringResource(R.string.amount), other, { other = it })
        Spacer(Modifier.height(16.dp))
        NoorCard(goldBorder = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.zakat_nisab), fontWeight = FontWeight.Bold)
                Text(ui.money(nisab.toLong()), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.total), fontWeight = FontWeight.Bold)
                Text(ui.money(totalWealth.toLong()), fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.zakat_due), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(ui.money(due.toLong()), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = NoorColors.DeepEmerald)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
