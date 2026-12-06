package com.noor.apps.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Noor Apps database v1 — fresh install only, no migrations.
 * ONE unified categories table (INVENTORY.md §10): every module's categories
 * live here. A category created anywhere appears in every picker.
 */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey val id: String,
    /** module kind: dhikr, prayer, quran, money, notes, nafl, tasks, habits, fasting, focus, health */
    val module: String,
    val name: String,
    /** "" = top-level category */
    val parentId: String = "",
    val icon: String = "",
    /** ARGB colour as Long */
    val color: Long = 0xFF114B3AL,
    val sortOrder: Int = 0,
    /** 1 = visible, 0 = hidden (hidden never deletes data) */
    val visible: Int = 1,
    /** 1 = seeded default (no delete button) */
    val isDefault: Int = 0
)

@Entity(
    tableName = "dhikr_entries",
    foreignKeys = [ForeignKey(
        entity = Category::class,
        parentColumns = ["id"],
        childColumns = ["categoryId"],
        onDelete = ForeignKey.NO_ACTION
    )],
    indices = [Index("categoryId")]
)
data class DhikrEntry(
    @PrimaryKey val id: String,
    val name: String,
    val arabic: String = "",
    val meaning: String = "",
    /** daily target (drives today's bar) */
    val target: Int = 100,
    /** total target (drives overall progress; 0 = not set) */
    val totalTarget: Int = 0,
    val categoryId: String,
    /** time-of-day category id (module "time", e.g. seed-time-morning); "" = not set.
     * Replaces the old clock-time preferredTime for Nafl/Dhikr. */
    val timeCategoryId: String = "",
    /** optional "HH:mm", "" = unset — kept for old data, no longer edited/shown for Nafl/Dhikr */
    val preferredTime: String = "",
    val sortOrder: Int = 0,
    val isVisible: Int = 1
)

@Entity(
    tableName = "dhikr_day_counts",
    primaryKeys = ["entryId", "date"]
)
data class DhikrDayCount(
    val entryId: String,
    /** yyyy-MM-dd */
    val date: String,
    val count: Int = 0
)

@Entity(tableName = "dhikr_sessions")
data class DhikrSession(
    @PrimaryKey val id: String,
    val entryId: String,
    val date: String,
    val startTimeMillis: Long,
    val durationMillis: Long = 0,
    val count: Int = 0
)

@Entity(
    tableName = "prayer_records",
    primaryKeys = ["date", "prayer"]
)
data class PrayerRecord(
    /** yyyy-MM-dd */
    val date: String,
    /** fajr, dhuhr, asr, maghrib, isha, tahajjud */
    val prayer: String,
    /** jamat, takbir, qaza, not_prayed, "" = not set */
    val fardOption: String = "",
    val tahiyatulWudu: Boolean = false,
    val duhululMasjid: Boolean = false,
    /** once saved, locked forever */
    val locked: Boolean = false,
    val savedAtMillis: Long = 0
)

@Entity(
    tableName = "prayer_part_records",
    primaryKeys = ["date", "prayer", "part"]
)
data class PrayerPartRecord(
    val date: String,
    val prayer: String,
    /** e.g. fard, sunnat_muakkadah_before, sunnat_muakkadah_after, sunnat, wajib, nafl */
    val part: String,
    val done: Boolean = false
)

@Entity(tableName = "nafl_prayers")
data class NaflPrayer(
    @PrimaryKey val id: String,
    val name: String,
    /** rakah target for the day (drives the ring) */
    val targetRakah: Int = 4,
    /** total rakah target (drives overall progress; 0 = not set) */
    val totalTargetRakah: Int = 0,
    /** time-of-day category id (module "time", e.g. seed-time-morning); "" = not set.
     * Replaces the old clock-time preferredTime for Nafl/Dhikr. */
    val timeCategoryId: String = "",
    /** optional "HH:mm", "" = unset — kept for old data, no longer edited/shown for Nafl/Dhikr */
    val preferredTime: String = "",
    val sortOrder: Int = 0,
    val isVisible: Int = 1
)

@Entity(tableName = "nafl_sessions")
data class NaflSession(
    @PrimaryKey val id: String,
    val prayerId: String,
    val date: String,
    val startTimeMillis: Long,
    val rakah: Int = 0,
    val units: Int = 0,
    val durationMillis: Long = 0,
    val note: String = "",
    /** 1 = silent 7 AM auto-mark (excluded from real-session counts) */
    val isAutoMarked: Int = 0
)

@Entity(tableName = "quran_sessions")
data class QuranSession(
    @PrimaryKey val id: String,
    val date: String,
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
    val ayahCount: Int,
    val durationMillis: Long = 0,
    val startTimeMillis: Long
)

@Entity(tableName = "quran_bookmarks")
data class QuranBookmark(
    @PrimaryKey val id: String,
    val surah: Int,
    val ayah: Int,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "quran_amal_plans")
data class QuranAmalPlan(
    @PrimaryKey val id: String,
    val name: String,
    val surah: Int = 1,
    val startAyah: Int = 1,
    val endAyah: Int = 7,
    val dailyTarget: Int = 10,
    val totalTarget: Int = 100,
    val todayCount: Int = 0,
    val totalCount: Int = 0,
    val lastCountDate: String = "",
    /** optional "HH:mm", "" = unset */
    val preferredTime: String = "",
    val archived: Int = 0,
    val createdAtMillis: Long
)

@Entity(tableName = "khatam_plans")
data class KhatamPlan(
    @PrimaryKey val id: String,
    val name: String,
    val totalDays: Int = 30,
    val dailyTarget: Int = 208,
    val startDate: String,
    /** current position: surah 1..114, ayah 1..N */
    val currentSurah: Int = 1,
    val currentAyah: Int = 1,
    val completed: Int = 0,
    val createdAtMillis: Long
)

@Entity(tableName = "hifz_entries")
data class HifzEntry(
    @PrimaryKey val id: String,
    /** sabak, sabqi, manzil */
    val type: String,
    val surah: Int,
    val startAyah: Int,
    val endAyah: Int,
    val ayahCount: Int,
    val date: String,
    val status: String = "done"
)

@Entity(
    tableName = "fast_records",
    primaryKeys = ["date"]
)
data class FastRecord(
    /** yyyy-MM-dd */
    val date: String,
    /** kept, not_kept, broken */
    val status: String,
    /** ramadan, qaza, nafl, special */
    val type: String = "nafl"
)

@Entity(tableName = "fast_targets")
data class FastTarget(
    @PrimaryKey val id: String,
    val type: String,
    val days: Int,
    val period: String = "",
    /** comma-separated weekday numbers 1..7, "" = any */
    val weekdays: String = "",
    val startDate: String,
    val endDate: String = "",
    /** optional "HH:mm" reminders, "" = off */
    val sehriReminder: String = "",
    val iftarReminder: String = "",
    val active: Int = 1
)

@Entity(tableName = "money_entries")
data class MoneyEntry(
    @PrimaryKey val id: String,
    /** personal, sadaqah */
    val kind: String,
    /** income, expense */
    val type: String,
    val amount: Long,
    val category: String = "",
    val date: String,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "remittance_entries")
data class RemittanceEntry(
    @PrimaryKey val id: String,
    val date: String,
    val recipient: String,
    val reason: String,
    val medium: String,
    /** full account number stored; only last 4 ever shown */
    val account: String = "",
    val amount: Long,
    val note: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey val id: String,
    val title: String,
    val body: String = "",
    val category: String = "",
    val template: String = "",
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val pinned: Int = 0,
    val locked: Int = 0,
    val archived: Int = 0,
    val trashed: Int = 0
)

@Entity(tableName = "note_templates")
data class NoteTemplate(
    @PrimaryKey val id: String,
    val name: String,
    val icon: String = "",
    val title: String = "",
    val category: String = "",
    val body: String = "",
    val isDefault: Int = 0
)

@Entity(tableName = "tasks")
data class TaskItem(
    @PrimaryKey val id: String,
    val title: String,
    val category: String = "",
    val priority: String = "normal",
    val dueDate: String = "",
    /** target count (0 = no target) */
    val target: Int = 0,
    /** optional "HH:mm", "" = unset */
    val preferredTime: String = "",
    /** comma-separated weekday numbers 1..7, "" = any day */
    val weekdays: String = "",
    val done: Int = 0,
    val createdAtMillis: Long
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey val id: String,
    val name: String,
    val category: String = "",
    val target: Int = 1,
    /** optional "HH:mm", "" = unset */
    val preferredTime: String = "",
    /** comma-separated weekday numbers 1..7, "" = any day */
    val weekdays: String = "",
    val createdAtMillis: Long
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habitId", "date"]
)
data class HabitLog(
    val habitId: String,
    val date: String,
    val done: Int = 0
)

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey val id: String,
    val date: String,
    val startTimeMillis: Long,
    val durationMillis: Long,
    /** work, break */
    val type: String = "work",
    val completed: Int = 0
)

@Entity(tableName = "goals")
data class GoalItem(
    @PrimaryKey val id: String,
    val title: String,
    val type: String = "counter",
    val target: Int = 0,
    val current: Int = 0,
    val deadline: String = "",
    val createdAtMillis: Long
)

@Entity(tableName = "report_templates")
data class ReportTemplate(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    /** comma-separated module keys */
    val modules: String,
    val design: String = "emerald",
    val pageSize: String = "A4",
    val isDefault: Int = 0,
    val createdAtMillis: Long
)

@Entity(tableName = "generated_reports")
data class GeneratedReport(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    val createdAtMillis: Long,
    val filePath: String = ""
)

@Entity(tableName = "backup_history")
data class BackupHistory(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtMillis: Long,
    val sizeBytes: Long = 0,
    val checksum: String = "",
    val scope: String = "complete"
)

/**
 * Custom amal created from the full v22 add-new-amal form (INVENTORY.md §15).
 * amalType: nafl | dhikr | dua. durationKind: daily | weekly | set_days |
 * indefinite. dailyTarget = 0 means "not set" — no daily bar is shown then.
 * goalType: checkmark | counter | total | streak.
 */
@Entity(tableName = "amal_items")
data class AmalItem(
    @PrimaryKey val id: String,
    val title: String,
    val arabic: String = "",
    val meaning: String = "",
    val purpose: String = "",
    val reference: String = "",
    val countPerSession: Int = 1,
    /** Rakah per session for prayer-type amals (1.0.8, v3). 0 = not set. */
    val rakah: Int = 0,
    val amalType: String = "dhikr",
    val durationKind: String = "indefinite",
    val durationDays: Int = 0,
    val subCategory: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val weekdays: String = "",
    val timeLimit: String = "",
    val dailyTarget: Int = 0,
    val totalTarget: Int = 0,
    val goalType: String = "counter",
    val steps: String = "",
    val importance: String = "normal",
    val challenge30: Int = 0,
    val place: String = "",
    val companion: String = "",
    val separateReport: Int = 0,
    val showOnHome: Int = 0,
    val missNotification: Int = 0,
    val dailyNote: String = "",
    val reminderTime: String = "",
    val icon: String = "",
    val color: Long = 0xFF114B3AL,
    val categoryId: String = "",
    val archived: Int = 0,
    val createdAtMillis: Long
)

@Entity(
    tableName = "amal_day_progress",
    primaryKeys = ["amalId", "date"]
)
data class AmalDayProgress(
    val amalId: String,
    val date: String,
    val count: Int = 0,
    val done: Int = 0
)
