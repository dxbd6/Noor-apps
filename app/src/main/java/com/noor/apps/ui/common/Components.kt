package com.noor.apps.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.NoorRepository
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.Category
import com.noor.apps.ui.theme.LocalDesignStyle
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Bengali
import com.noor.apps.util.Formatters
import java.time.LocalDate

/**
 * Shared UI state passed to every screen. All formatting goes through here so
 * the 12/24h setting and Bengali/Western digits apply everywhere.
 */
data class NoorUi(
    val repo: NoorRepository,
    val settings: SettingsStore,
    val lang: String, // bn | en
    val use24h: Boolean,
    val bnDigits: Boolean,
    val animationsOn: Boolean,
    val navigate: (String) -> Unit,
    val back: () -> Unit
) {
    fun num(n: Int): String = if (bnDigits) Bengali.toBnDigits(n) else n.toString()
    fun num(n: Long): String = if (bnDigits) Bengali.toBnDigits(n) else n.toString()
    fun money(amount: Long): String = Bengali.money(amount, bnDigits)
    fun clock(time24: String): String = Formatters.clockTime(time24, use24h, bnDigits)
    fun clockMillis(millis: Long): String = Formatters.clockTimeMillis(millis, use24h, bnDigits)
    fun duration(millis: Long): String = Formatters.duration(millis, bnDigits)
}

/** Avatar initials from a stored profile name ("Mohammad Omar Faruk" -> "MO"); "N" when blank. */
fun profileInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (parts.isEmpty()) return "N"
    val first = parts.first().first().toString()
    val second = if (parts.size > 1) parts[1].first().toString() else ""
    return (first + second).uppercase()
}

/** Staggered card entry, gated by the animations toggle (default ON).
 * Spring-based slide (bouncy, medium-low stiffness) + fade with the
 * caller's stagger delay — the delay now actually applies (it was
 * previously ignored). */
@Composable
fun NoorAnimatedEnter(delayMs: Int, animationsOn: Boolean, content: @Composable () -> Unit) {
    if (!animationsOn) {
        content()
    } else {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(animationSpec = tween(durationMillis = 350, delayMillis = delayMs)) +
                slideInVertically(
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = Spring.DampingRatioMediumBouncy
                    ),
                    initialOffsetY = { it / 4 }
                )
        ) { content() }
    }
}

@Composable
fun NoorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    goldBorder: Boolean = false,
    // 1.0.7: flat = lighter card for the Home feed (surface colour, no
    // border, no elevation) — the user asked for a lighter Home design.
    flat: Boolean = false,
    content: @Composable () -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    // 1.0.2: the card itself follows the design style — elevation and
    // border differ per style (classic bordered / minimal flat /
    // modern elevated borderless / dark gold-edged), so styles are
    // visibly different, not just radius/padding tweaks.
    val style = LocalDesignStyle.current
    Card(
        modifier = cardModifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (flat) MaterialTheme.colorScheme.surface
                else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = if (goldBorder) BorderStroke(1.5.dp, NoorColors.SoftGold)
            else if (flat) null
            else if (style.cardBorderWidthDp > 0f) BorderStroke(style.cardBorderWidthDp.dp, NoorColors.Border)
            else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (flat) 0.dp else style.cardElevationDp.dp)
    ) {
        Column(Modifier.padding(LocalDesignStyle.current.cardPaddingDp.dp)) { content() }
    }
}

/** Localized label for a category module key ("dhikr" -> "যিকির"). */
fun moduleLabelRes(module: String): Int = when (module) {
    "dhikr" -> R.string.module_dhikr
    "prayer" -> R.string.module_prayer
    "quran" -> R.string.module_quran
    "money" -> R.string.module_money
    "notes" -> R.string.module_notes
    "nafl" -> R.string.module_nafl
    "tasks" -> R.string.module_tasks
    "habits" -> R.string.module_habits
    "fasting" -> R.string.module_fasting
    "focus" -> R.string.module_focus
    "health" -> R.string.module_health
    "amal" -> R.string.module_amal
    "time" -> R.string.module_time
    else -> R.string.module_amal
}

/** Route a category tile opens: its module screen ("time"/"health" have no
 * own screen, so they open Category Management). */
fun moduleRoute(module: String): String = when (module) {
    "dhikr" -> "dhikr"
    "prayer" -> "prayer"
    "quran" -> "quran"
    "money" -> "money"
    "notes" -> "notes"
    "nafl" -> "nafl"
    "tasks" -> "tasks"
    "habits" -> "habits"
    "fasting" -> "fasting"
    "focus" -> "focus"
    "amal" -> "my_amals"
    else -> "categories"
}

/** Localized string for a prayer key ("fajr" -> "ফজর"). Shared by Home
 * (circles + bottom sheet) and the "নামাজের সময়" sub-page (1.1.3). */
fun prayerNameRes(key: String): Int = when (key) {
    "fajr" -> R.string.prayer_fajr
    "dhuhr" -> R.string.prayer_dhuhr
    "asr" -> R.string.prayer_asr
    "maghrib" -> R.string.prayer_maghrib
    "isha" -> R.string.prayer_isha
    "tahajjud" -> R.string.prayer_tahajjud
    "sunrise" -> R.string.sunrise
    else -> R.string.prayer_fajr
}

@Composable
fun SectionTitle(text: String) {
    Column {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontSize = LocalDesignStyle.current.sectionTitleSp.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        // 1.0.8 (pro): a short gold rule under every section title.
        Box(
            Modifier.width(28.dp).height(3.dp)
                .background(NoorColors.SoftGold, RoundedCornerShape(2.dp))
        )
        Spacer(Modifier.height(4.dp))
    }
}

/** Gold progress ring with centred content. The sweep animates with a
 * spring when [animated] is true (Settings animation toggle); off means
 * the ring jumps instantly to the value, no motion. */
@Composable
fun ProgressRing(
    progress: Float,
    size: Dp = 120.dp,
    stroke: Dp = 10.dp,
    color: Color = NoorColors.SoftGold,
    trackColor: Color = NoorColors.Border,
    animated: Boolean = true,
    center: @Composable () -> Unit
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            stiffness = Spring.StiffnessLow,
            dampingRatio = Spring.DampingRatioNoBouncy
        ),
        label = "ringProgress"
    )
    val shown = if (animated) animatedProgress else progress.coerceIn(0f, 1f)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val strokePx = stroke.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(strokePx / 2, strokePx / 2),
                size = Size(size.toPx() - strokePx, size.toPx() - strokePx),
                style = Stroke(strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * shown,
                useCenter = false,
                topLeft = Offset(strokePx / 2, strokePx / 2),
                size = Size(size.toPx() - strokePx, size.toPx() - strokePx),
                style = Stroke(strokePx, cap = StrokeCap.Round)
            )
        }
        center()
    }
}

/** Numbered serial badge (1, 2, 3 …) used in session/row lists.
 * 1.0.9: the badge previously had a white text colour but NO background
 * fill, so the number was invisible on light cards. It now has a solid
 * DeepEmerald fill. */
@Composable
fun SerialBadge(n: Int, bnDigits: Boolean, size: Dp = 28.dp, fontSize: TextUnit = 13.sp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(NoorColors.DeepEmerald, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (bnDigits) Bengali.toBnDigits(n) else n.toString(),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

/**
 * 1.0.9 (A) — BIG rakah counter for prayer-type amals with a rakah target.
 * Shows "পড়া হয়েছে X রাকাত" and "বাকি Y রাকাত" in large type, a progress
 * bar, and big − / + buttons (56dp tall). "+" adds [perTap] rakah; "−"
 * subtracts it, never below 0 (the caller clamps). When a tap would go
 * past [target] the user is asked first — over-target counting happens
 * only with explicit approval.
 */
@Composable
fun RakahCounter(
    prayed: Int,
    target: Int,
    perTap: Int,
    ui: NoorUi,
    onAdd: (Int) -> Unit,
    onSubtract: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var allowOver by remember { mutableStateOf(false) }
    var showOverDialog by remember { mutableStateOf(false) }
    val remaining = (target - prayed).coerceAtLeast(0)
    val fraction = if (target > 0) (prayed.toFloat() / target).coerceIn(0f, 1f) else 0f

    Column(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${stringResource(R.string.rakah_prayed)} ${ui.num(prayed)} ${stringResource(R.string.rakah)}",
                    fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                    color = NoorColors.DeepEmerald, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${stringResource(R.string.remaining)}: ${ui.num(remaining)} ${stringResource(R.string.rakah)}",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (target > 0) {
                Text(
                    "${ui.num(prayed)}/${ui.num(target)}",
                    fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                    color = NoorColors.DeepEmerald, maxLines = 1
                )
            }
        }
        if (target > 0) {
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
                color = NoorColors.DeepEmerald,
                trackColor = NoorColors.Border
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { onSubtract(perTap) },
                enabled = prayed > 0,
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Text(
                    "− ${ui.num(perTap)} ${stringResource(R.string.rakah)}",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
            Button(
                onClick = {
                    if (target > 0 && prayed + perTap > target && !allowOver) showOverDialog = true
                    else onAdd(perTap)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NoorColors.DeepEmerald),
                modifier = Modifier.weight(1f).height(56.dp)
            ) {
                Text(
                    "+ ${ui.num(perTap)} ${stringResource(R.string.rakah)}",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1
                )
            }
        }
    }
    if (showOverDialog) {
        AlertDialog(
            onDismissRequest = { showOverDialog = false },
            title = { Text(stringResource(R.string.rakah_over_target_title), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.rakah_over_target_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    showOverDialog = false
                    allowOver = true
                    onAdd(perTap)
                }) { Text(stringResource(R.string.rakah_count_more)) }
            },
            dismissButton = {
                TextButton(onClick = { showOverDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/**
 * 1.0.9 (C) — two-sided report/session row. LEFT: serial number, date,
 * time and timing (time-of-day category). RIGHT: the rakah / count number
 * shown BIG, with its unit below it. A small delete (✕) stays at the far
 * right so no existing function is lost.
 */
@Composable
fun TwoSidedSessionRow(
    serial: Int,
    bnDigits: Boolean,
    dateText: String,
    timeText: String,
    timingText: String,
    bigValue: String,
    bigUnit: String,
    extraText: String = "",
    onDelete: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SerialBadge(serial, bnDigits)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                dateText, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append(timeText)
                    if (timingText.isNotBlank()) append(" · $timingText")
                },
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            if (extraText.isNotBlank()) {
                Text(
                    extraText, fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                bigValue, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold,
                color = NoorColors.DeepEmerald, maxLines = 1
            )
            Text(
                bigUnit, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(4.dp))
        TextButton(
            onClick = onDelete,
            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
        ) {
            Text("✕", fontSize = 16.sp, color = NoorColors.NotPrayedRed)
        }
    }
}

@Composable
fun SummaryCard(
    title: String,
    items: List<Pair<String, String>>,
    goldBorder: Boolean = false
) {
    NoorCard(goldBorder = goldBorder) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        items.forEach { (label, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/**
 * VISIBLE fixed full-width "+ নতুন যোগ করুন" button — present in every module.
 * Min height 52dp (thumb-friendly, ≥48dp).
 */
@Composable
fun AddButton(text: String = stringResource(R.string.add_new), onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        border = BorderStroke(1.5.dp, NoorColors.DeepEmerald),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = NoorColors.DeepEmerald)
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = NoorColors.DeepEmerald,
            contentColor = Color.White
        )
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/**
 * Localized display name of a time-of-day category (module "time"). The 11
 * seeded defaults have bn+en strings; a custom category (added with
 * "+ নিজে যোগ করুন") shows its stored name.
 */
@Composable
fun timeCategoryLabel(cat: Category): String {
    return when (cat.id) {
        "seed-time-morning" -> stringResource(R.string.time_morning)
        "seed-time-before-fajr" -> stringResource(R.string.time_before_fajr)
        "seed-time-after-fajr" -> stringResource(R.string.time_after_fajr)
        "seed-time-noon" -> stringResource(R.string.time_noon)
        "seed-time-after-dhuhr" -> stringResource(R.string.time_after_dhuhr)
        "seed-time-afternoon" -> stringResource(R.string.time_afternoon)
        "seed-time-after-asr" -> stringResource(R.string.time_after_asr)
        "seed-time-after-maghrib" -> stringResource(R.string.time_after_maghrib)
        "seed-time-night" -> stringResource(R.string.time_night)
        "seed-time-before-sleep" -> stringResource(R.string.time_before_sleep)
        "seed-time-anytime" -> stringResource(R.string.time_anytime)
        else -> cat.name
    }
}

/** Localized label for a stored timeCategoryId, or "" when unset/unknown. */
@Composable
fun timeCategoryLabelForId(timeCats: List<Category>, id: String): String {
    if (id.isBlank()) return ""
    val cat = timeCats.firstOrNull { it.id == id } ?: return ""
    return timeCategoryLabel(cat)
}

/** Scrollable chip row ending with "+ নিজে যোগ করুন". */
@Composable
fun CategoryChipsRow(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onAddOwn: () -> Unit
) {
    CategoryChipsRow(
        options = options.map { it to it },
        selected = selected,
        onSelect = onSelect,
        onAddOwn = onAddOwn
    )
}

/**
 * Pair overload: (label, value) chips — the label is shown, the value is
 * what is selected/returned, so selection is by id (or stored name),
 * never by the displayed text. A sub-category shows its folder depth
 * ("— Sub") in the label while the stored value stays its id (or name,
 * for name-stored modules). Plain [options] above delegates here with
 * label == value.
 * @JvmName keeps this overload distinct from the String overload after
 * type erasure (both are List on the JVM).
 */
@JvmName("CategoryChipsRowWithValues")
@Composable
fun CategoryChipsRow(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onAddOwn: () -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { (label, value) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
        item {
            FilterChip(
                selected = false,
                onClick = onAddOwn,
                label = { Text(stringResource(R.string.add_own)) }
            )
        }
    }
}

/**
 * Flatten categories into folder (tree) order — parent first, then its
 * children depth-first, siblings by sortOrder — with the depth of each
 * row. A cycle (a category whose ancestor chain loops) is cut by the
 * guard set, so a bad parentId can never hang the UI. Orphaned rows
 * (parent missing from the list) are treated as top-level.
 */
fun flattenCategoryTree(cats: List<Category>): List<Pair<Category, Int>> {
    val byId = cats.associateBy { it.id }
    val out = mutableListOf<Pair<Category, Int>>()
    fun walk(parentId: String, depth: Int, guard: Set<String>) {
        val children = cats.filter {
            val p = if (it.parentId.isBlank() || !byId.containsKey(it.parentId)) "" else it.parentId
            p == parentId
        }.sortedBy { it.sortOrder }
        for (child in children) {
            if (child.id in guard) continue
            out.add(child to depth)
            walk(child.id, depth + 1, guard + child.id)
        }
    }
    walk("", 0, emptySet())
    return out
}

/**
 * Chip options for a category picker: display label carries the folder
 * depth ("— " per level, as in the demo's categoryOptions) while the
 * value is whatever the form stores (id or name). The input list is
 * expected to be the visible, hidden-cascade-filtered categories from
 * [com.noor.apps.data.NoorRepository.categoriesByModule].
 */
@Composable
fun categoryChipOptions(
    cats: List<Category>,
    valueOf: (Category) -> String
): List<Pair<String, String>> =
    categoryChipOptions(cats, valueOf) { it.name }

/**
 * Same as [categoryChipOptions] but with a custom label (used for the
 * time-of-day pickers, whose labels are localized by [timeCategoryLabel]
 * instead of the raw stored name).
 */
@Composable
fun categoryChipOptions(
    cats: List<Category>,
    valueOf: (Category) -> String,
    labelOf: @Composable (Category) -> String
): List<Pair<String, String>> =
    flattenCategoryTree(cats).map { (cat, depth) ->
        ("— ".repeat(depth) + labelOf(cat)) to valueOf(cat)
    }

/** Time field: shows the time in the chosen 12/24h format (or "no time set");
 * tap opens a 24-hour time picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerField(
    value: String, // "HH:mm" or ""
    onChange: (String) -> Unit,
    label: String = stringResource(R.string.preferred_time),
    ui: NoorUi
) {
    var showPicker by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Text(
            text = if (value.isBlank()) "$label — ${stringResource(R.string.no_time_set)}"
            else "$label: ${ui.clock(value)}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (showPicker) {
        val parts = value.split(":")
        val initH = parts.getOrNull(0)?.toIntOrNull() ?: 12
        val initM = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val state = rememberTimePickerState(initH, initM, is24Hour = true)
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    onChange("%02d:%02d".format(state.hour, state.minute))
                    showPicker = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
            text = { TimePicker(state = state) }
        )
    }
}

/**
 * Date field: shows the date (Bengali digits when enabled); tap opens a
 * native Material3 calendar picker. The stored value stays ISO
 * "YYYY-MM-DD". 1.1.1 (C): replaces the plain-text date fields on the
 * Quran report custom period and the Khatam start date — typing
 * YYYY-MM-DD by hand is gone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String, // ISO "YYYY-MM-DD" or ""
    onChange: (String) -> Unit,
    label: String = stringResource(R.string.pick_date),
    ui: NoorUi,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val shown = value.ifBlank { LocalDate.now().toString() }
    OutlinedButton(
        onClick = { showPicker = true },
        modifier = modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Text(
            text = "$label: ${if (ui.bnDigits) Bengali.toBnDigits(shown) else shown}",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
    if (showPicker) {
        val initialMillis = runCatching { LocalDate.parse(shown) }
            .getOrNull()?.atStartOfDay(java.time.ZoneId.systemDefault())
            ?.toInstant()?.toEpochMilli() ?: System.currentTimeMillis()
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val picked = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        onChange(picked.toString())
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> if (v.all { it.isDigit() }) onValueChange(v) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
fun EmptyState(text: String, buttonText: String? = null, onAdd: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (buttonText != null && onAdd != null) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(buttonText)
            }
        }
    }
}

/**
 * General-report buttons under a module page (INVENTORY.md §9): daily /
 * weekly / monthly / yearly / PDF — each opening ONLY that module's report.
 */
@Composable
fun ModuleGeneralReport(
    title: String = stringResource(R.string.report_general),
    onPeriod: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.padding(vertical = 8.dp))
        Text(stringResource(R.string.report_isolated_note), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                stringResource(R.string.daily) to "daily",
                stringResource(R.string.weekly) to "weekly",
                stringResource(R.string.monthly) to "monthly",
                stringResource(R.string.yearly) to "yearly"
            ).forEach { (label, period) ->
                OutlinedButton(
                    onClick = { onPeriod(period) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                ) {
                    Text(label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { onPeriod("pdf") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text(stringResource(R.string.pdf), fontWeight = FontWeight.Bold)
        }
    }
}

/** Weekday selector chips (Sat–Fri). Selected days as a Set of 1..7 (Sat=6? no:
 * 1=Mon..7=Sun ISO). Stored as comma-separated ISO numbers. */
@Composable
fun WeekdaySelector(selected: Set<Int>, onToggle: (Int) -> Unit, bnDigits: Boolean) {
    val days = listOf(
        6 to stringResource(R.string.weekday_sat),
        7 to stringResource(R.string.weekday_sun),
        1 to stringResource(R.string.weekday_mon),
        2 to stringResource(R.string.weekday_tue),
        3 to stringResource(R.string.weekday_wed),
        4 to stringResource(R.string.weekday_thu),
        5 to stringResource(R.string.weekday_fri)
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { (num, label) ->
            FilterChip(
                selected = selected.contains(num),
                onClick = { onToggle(num) },
                label = { Text(label, fontSize = 12.sp) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/**
 * Custom-number add/subtract control (20:32): a number field that accepts
 * Bengali and English digits, with "+ যোগ" and "− বিজোগ" buttons. The user
 * often counts by hand (fingers / physical tasbih) and adds that count
 * later. The caller saves immediately on each tap; the value never goes
 * below 0 (the caller enforces it) and the field clears after each tap.
 */
@Composable
fun CustomCountControl(
    label: String,
    onAdd: (Int) -> Unit,
    onSubtract: (Int) -> Unit
) {
    var text by remember { mutableStateOf("") }
    fun parse(): Int? {
        val western = Bengali.toWesternDigits(text.trim())
        return western.toIntOrNull()?.takeIf { it > 0 }
    }
    Column(Modifier.fillMaxWidth()) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        // 1.1.5: the number field used to share one row with both
        // buttons, so it was squeezed narrow and its label wrapped
        // syllable-by-syllable ("নিজে / সং / খ্যা / দিন"). The field
        // now has a full-width row of its own; the buttons sit below.
        OutlinedTextField(
            value = text,
            onValueChange = { v ->
                // Accept Bengali + English digits only.
                if (v.all { it.isDigit() || "০১২৩৪৫৬৭৮৯".contains(it) }) text = v
            },
            label = { Text(stringResource(R.string.dhikr_custom_amount)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { parse()?.let { onAdd(it); text = "" } },
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text(stringResource(R.string.tasbih_add_btn), fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { parse()?.let { onSubtract(it); text = "" } },
                modifier = Modifier.weight(1f).height(56.dp)
            ) { Text(stringResource(R.string.tasbih_sub_btn), fontWeight = FontWeight.Bold) }
        }
    }
}
