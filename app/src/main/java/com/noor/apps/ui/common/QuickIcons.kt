package com.noor.apps.ui.common

import androidx.compose.ui.graphics.Color
import com.noor.apps.R

/**
 * 1.1.3 (G): customizable Quick Access icons.
 *
 * Every module/feature that can appear as a Home Quick Access tile, in
 * the canonical display order. The user's choices are stored as a
 * comma-separated list of [QuickIconDef.key] in SettingsStore.QUICK_ICONS;
 * an empty value means the default set. Removing an icon only hides it —
 * it stays in this list, so it can always be added back from the
 * "কুইক আইকন সাজান" editor. Nothing is ever deleted permanently.
 *
 * Colours match the tiles Home already used (light tint background +
 * deep foreground), so a re-added icon looks exactly like before.
 */
data class QuickIconDef(
    val key: String,
    val route: String,
    val titleRes: Int,
    val actionRes: Int,
    val bg: Color,
    val fg: Color
)

val QUICK_ICON_DEFS: List<QuickIconDef> = listOf(
    QuickIconDef("prayer", "prayer", R.string.prayer_title, R.string.quick_open, Color(0xFFE6F4F1), Color(0xFF0B6B5B)),
    QuickIconDef("nafl", "nafl", R.string.nafl_title, R.string.quick_open, Color(0xFFF3E8F7), Color(0xFF6B4FA1)),
    QuickIconDef("tasbih", "tasbih_first", R.string.tasbih_title, R.string.quick_open, Color(0xFFFEF3C7), Color(0xFF8A6D1B)),
    QuickIconDef("dhikr", "dhikr", R.string.dhikr_title, R.string.quick_open, Color(0xFFFDF3E3), Color(0xFFB07D2B)),
    QuickIconDef("quran", "quran", R.string.quran_title, R.string.quick_read, Color(0xFFE9EEF7), Color(0xFF3B5B9E)),
    QuickIconDef("fasting", "fasting", R.string.fasting_title, R.string.quick_view, Color(0xFFE8F5E9), Color(0xFF15803D)),
    QuickIconDef("money", "money", R.string.money_title, R.string.quick_view, Color(0xFFE6F4F1), Color(0xFF0B6B5B)),
    QuickIconDef("notes", "notes", R.string.notes_title, R.string.quick_open, Color(0xFFE8EEF2), Color(0xFF5B6B7A)),
    QuickIconDef("tasks", "tasks", R.string.tasks_title, R.string.quick_view, Color(0xFFF3E8F7), Color(0xFF7A3B9E)),
    QuickIconDef("habits", "habits", R.string.habits_title, R.string.quick_view, Color(0xFFE8F3EE), Color(0xFF0E7A5F)),
    QuickIconDef("focus", "focus", R.string.focus_title, R.string.quick_open, Color(0xFFE0E7FF), Color(0xFF1E40AF)),
    QuickIconDef("goals", "goals", R.string.goals_title, R.string.quick_open, Color(0xFFFAE8FF), Color(0xFF86198F)),
    QuickIconDef("stats", "stats", R.string.stats_title, R.string.quick_view, Color(0xFFF1F5F9), Color(0xFF334155)),
    QuickIconDef("reports", "reports", R.string.reports_title, R.string.quick_view, Color(0xFFE0F2FE), Color(0xFF0369A1)),
    QuickIconDef("zakat", "zakat", R.string.zakat_title, R.string.quick_open, Color(0xFFFEF3C7), Color(0xFFB45309)),
    QuickIconDef("ruqyah", "ruqyah", R.string.ruqyah_title, R.string.quick_open, Color(0xFFF3E8FF), Color(0xFF7A3B9E))
)

/** The default Quick Access set (1.1.2's six tiles + Notes, 1.1.3 (H)). */
val DEFAULT_QUICK_ICONS: List<String> =
    listOf("dhikr", "quran", "fasting", "money", "notes", "tasks", "habits")

/** Parse the stored comma-separated keys into the visible set, in
 * canonical order. Unknown keys are dropped; an empty/invalid value
 * falls back to the default set. */
fun parseQuickIcons(stored: String): List<String> {
    if (stored.isBlank()) return DEFAULT_QUICK_ICONS
    val valid = stored.split(",").map { it.trim() }
        .filter { key -> QUICK_ICON_DEFS.any { it.key == key } }
        .distinct()
    return if (valid.isEmpty()) DEFAULT_QUICK_ICONS else valid
}
