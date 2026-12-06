package com.noor.apps.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY module, sortOrder")
    fun getAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE module = :module ORDER BY sortOrder")
    fun getByModuleAll(module: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE module = :module AND visible = 1 ORDER BY sortOrder")
    fun getVisibleByModule(module: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): Category?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(list: List<Category>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: Category)

    @Update
    suspend fun update(category: Category)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE categories SET sortOrder = :order WHERE id = :id")
    suspend fun setSortOrder(id: String, order: Int)
}

@Dao
interface DhikrDao {
    @Query("SELECT * FROM dhikr_entries ORDER BY sortOrder")
    fun getEntries(): Flow<List<DhikrEntry>>

    @Query("SELECT * FROM dhikr_entries WHERE isVisible = 1 ORDER BY sortOrder")
    fun getVisibleEntries(): Flow<List<DhikrEntry>>

    @Query("SELECT * FROM dhikr_entries WHERE id = :id")
    suspend fun getEntry(id: String): DhikrEntry?

    @Query("SELECT id FROM dhikr_entries WHERE isVisible = 1 ORDER BY sortOrder LIMIT 1")
    fun getFirstEntryId(): kotlinx.coroutines.flow.Flow<String?>

    @Query("SELECT COUNT(*) FROM dhikr_entries")
    suspend fun countEntries(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntries(list: List<DhikrEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: DhikrEntry)

    @Update
    suspend fun updateEntry(entry: DhikrEntry)

    /** Count-only update: never rewrites categoryId, so a tap can never fail on a category FK. */
    @Query("UPDATE dhikr_entries SET target = :target WHERE id = :id")
    suspend fun updateEntryTarget(id: String, target: Int)

    @Query("DELETE FROM dhikr_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("SELECT * FROM dhikr_day_counts WHERE date = :date")
    fun getDayCounts(date: String): Flow<List<DhikrDayCount>>

    @Query("SELECT * FROM dhikr_day_counts")
    suspend fun getAllDayCounts(): List<DhikrDayCount>

    @Query("SELECT * FROM dhikr_day_counts WHERE entryId = :entryId AND date = :date")
    suspend fun getDayCount(entryId: String, date: String): DhikrDayCount?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayCount(row: DhikrDayCount)

    @Query("SELECT COALESCE(SUM(count),0) FROM dhikr_day_counts WHERE entryId = :entryId")
    fun getTotalCount(entryId: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(count),0) FROM dhikr_day_counts WHERE date BETWEEN :from AND :to")
    suspend fun getTotalCountInRange(from: String, to: String): Int

    @Query("SELECT COALESCE(SUM(durationMillis),0) FROM dhikr_sessions WHERE entryId = :entryId")
    suspend fun getTotalDuration(entryId: String): Long

    @Query("SELECT COALESCE(SUM(durationMillis),0) FROM dhikr_sessions WHERE entryId = :entryId AND date = :date")
    suspend fun getTodayDuration(entryId: String, date: String): Long

    @Query("SELECT COUNT(*) FROM dhikr_sessions WHERE entryId = :entryId")
    suspend fun getSessionCount(entryId: String): Int

    @Query("SELECT COALESCE(SUM(count),0) FROM dhikr_day_counts WHERE date = :date")
    fun getTotalCountForDate(date: String): Flow<Int>

    @Query("SELECT * FROM dhikr_sessions WHERE entryId = :entryId ORDER BY startTimeMillis DESC LIMIT 30")
    fun getSessions(entryId: String): Flow<List<DhikrSession>>

    @Query("SELECT * FROM dhikr_sessions ORDER BY startTimeMillis DESC")
    suspend fun getAllSessions(): List<DhikrSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: DhikrSession)

    @Query("DELETE FROM dhikr_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("DELETE FROM dhikr_sessions WHERE entryId = :entryId")
    suspend fun deleteSessionsForEntry(entryId: String)

    @Query("DELETE FROM dhikr_day_counts WHERE entryId = :entryId")
    suspend fun deleteDayCountsForEntry(entryId: String)
}

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_records WHERE date = :date")
    fun getRecordsForDate(date: String): Flow<List<PrayerRecord>>

    @Query("SELECT * FROM prayer_records WHERE date = :date AND prayer = :prayer")
    suspend fun getRecord(date: String, prayer: String): PrayerRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: PrayerRecord)

    @Query("SELECT * FROM prayer_part_records WHERE date = :date AND prayer = :prayer")
    fun getParts(date: String, prayer: String): Flow<List<PrayerPartRecord>>

    @Query("SELECT * FROM prayer_part_records WHERE date BETWEEN :from AND :to")
    suspend fun getPartsInRange(from: String, to: String): List<PrayerPartRecord>

    @Query("SELECT * FROM prayer_records WHERE date BETWEEN :from AND :to")
    suspend fun getRecordsInRange(from: String, to: String): List<PrayerRecord>

    @Query("SELECT * FROM prayer_records ORDER BY date DESC")
    fun getRecordsInRangeFlow(): Flow<List<PrayerRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParts(parts: List<PrayerPartRecord>)

    @Query("DELETE FROM prayer_part_records WHERE date = :date AND prayer = :prayer")
    suspend fun deleteParts(date: String, prayer: String)

    @Query("DELETE FROM prayer_records WHERE date = :date AND prayer = :prayer")
    suspend fun deleteRecord(date: String, prayer: String)
}

@Dao
interface NaflDao {
    @Query("SELECT * FROM nafl_prayers ORDER BY sortOrder")
    fun getPrayers(): Flow<List<NaflPrayer>>

    @Query("SELECT * FROM nafl_prayers WHERE isVisible = 1 ORDER BY sortOrder")
    fun getVisiblePrayers(): Flow<List<NaflPrayer>>

    @Query("SELECT * FROM nafl_prayers WHERE id = :id")
    suspend fun getPrayer(id: String): NaflPrayer?

    @Query("SELECT COUNT(*) FROM nafl_prayers")
    suspend fun countPrayers(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPrayers(list: List<NaflPrayer>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayer(prayer: NaflPrayer)

    @Update
    suspend fun updatePrayer(prayer: NaflPrayer)

    @Query("DELETE FROM nafl_prayers WHERE id = :id")
    suspend fun deletePrayer(id: String)

    @Query("SELECT * FROM nafl_sessions ORDER BY startTimeMillis DESC")
    fun getAllSessions(): Flow<List<NaflSession>>

    @Query("SELECT * FROM nafl_sessions WHERE prayerId = :prayerId ORDER BY startTimeMillis DESC")
    fun getSessions(prayerId: String): Flow<List<NaflSession>>

    @Query("SELECT * FROM nafl_sessions WHERE date = :date AND prayerId = :prayerId")
    suspend fun getSessionsForDate(date: String, prayerId: String): List<NaflSession>

    @Query("SELECT COALESCE(SUM(rakah),0) FROM nafl_sessions WHERE prayerId = :prayerId AND date = :date AND isAutoMarked = 0")
    fun getTodayRakah(prayerId: String, date: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(rakah),0) FROM nafl_sessions WHERE prayerId = :prayerId AND isAutoMarked = 0")
    fun getTotalRakah(prayerId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: NaflSession)

    @Query("DELETE FROM nafl_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("DELETE FROM nafl_sessions WHERE prayerId = :prayerId")
    suspend fun deleteSessionsForPrayer(prayerId: String)
}

@Dao
interface QuranDao {
    @Query("SELECT * FROM quran_sessions ORDER BY startTimeMillis DESC")
    fun getSessions(): Flow<List<QuranSession>>

    @Query("SELECT * FROM quran_sessions WHERE date BETWEEN :from AND :to ORDER BY startTimeMillis DESC")
    suspend fun getSessionsInRange(from: String, to: String): List<QuranSession>

    @Query("SELECT COALESCE(SUM(ayahCount),0) FROM quran_sessions WHERE date = :date")
    fun getAyahsForDate(date: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(ayahCount),0) FROM quran_sessions")
    fun getTotalAyahs(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: QuranSession)

    @Query("SELECT * FROM quran_bookmarks ORDER BY createdAtMillis DESC")
    fun getBookmarks(): Flow<List<QuranBookmark>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: QuranBookmark)

    @Query("DELETE FROM quran_bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    @Query("SELECT * FROM quran_amal_plans ORDER BY createdAtMillis")
    fun getPlans(): Flow<List<QuranAmalPlan>>

    @Query("SELECT * FROM quran_amal_plans WHERE id = :id")
    suspend fun getPlan(id: String): QuranAmalPlan?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlan(plan: QuranAmalPlan)

    @Update
    suspend fun updatePlan(plan: QuranAmalPlan)

    @Query("DELETE FROM quran_amal_plans WHERE id = :id")
    suspend fun deletePlan(id: String)

    @Query("SELECT * FROM khatam_plans ORDER BY createdAtMillis")
    fun getKhatamPlans(): Flow<List<KhatamPlan>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKhatamPlan(plan: KhatamPlan)

    @Update
    suspend fun updateKhatamPlan(plan: KhatamPlan)

    @Query("DELETE FROM khatam_plans WHERE id = :id")
    suspend fun deleteKhatamPlan(id: String)

    @Query("SELECT * FROM hifz_entries ORDER BY date DESC, id DESC")
    fun getHifzEntries(): Flow<List<HifzEntry>>

    @Query("SELECT COALESCE(SUM(ayahCount),0) FROM hifz_entries")
    fun getHifzTotalAyahs(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHifz(entry: HifzEntry)

    @Query("DELETE FROM hifz_entries WHERE id = :id")
    suspend fun deleteHifz(id: String)
}

@Dao
interface FastingDao {
    @Query("SELECT * FROM fast_records WHERE date = :date")
    suspend fun getFast(date: String): FastRecord?

    @Query("SELECT * FROM fast_records WHERE date BETWEEN :from AND :to ORDER BY date DESC")
    fun getFastsInRange(from: String, to: String): Flow<List<FastRecord>>

    @Query("SELECT * FROM fast_records ORDER BY date DESC")
    fun getAllFasts(): Flow<List<FastRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFast(record: FastRecord)

    @Query("SELECT * FROM fast_targets WHERE active = 1 ORDER BY startDate DESC")
    fun getActiveTargets(): Flow<List<FastTarget>>

    @Query("SELECT * FROM fast_targets ORDER BY startDate DESC")
    fun getAllTargets(): Flow<List<FastTarget>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTarget(target: FastTarget)

    @Update
    suspend fun updateTarget(target: FastTarget)

    @Query("DELETE FROM fast_targets WHERE id = :id")
    suspend fun deleteTarget(id: String)
}

@Dao
interface MoneyDao {
    @Query("SELECT * FROM money_entries ORDER BY date DESC, createdAtMillis DESC")
    fun getEntries(): Flow<List<MoneyEntry>>

    @Query("SELECT * FROM money_entries WHERE kind = :kind ORDER BY date DESC, createdAtMillis DESC")
    fun getEntriesByKind(kind: String): Flow<List<MoneyEntry>>

    @Query("SELECT * FROM money_entries WHERE id = :id")
    suspend fun getEntry(id: String): MoneyEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: MoneyEntry)

    @Query("DELETE FROM money_entries WHERE id = :id")
    suspend fun deleteEntry(id: String)

    @Query("SELECT * FROM remittance_entries ORDER BY date DESC, createdAtMillis DESC")
    fun getRemittance(): Flow<List<RemittanceEntry>>

    @Query("SELECT * FROM remittance_entries WHERE id = :id")
    suspend fun getRemittanceEntry(id: String): RemittanceEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRemittance(entry: RemittanceEntry)

    @Query("DELETE FROM remittance_entries WHERE id = :id")
    suspend fun deleteRemittance(id: String)
}

@Dao
interface NotesDao {
    @Query("SELECT * FROM notes WHERE trashed = 0 ORDER BY pinned DESC, updatedAtMillis DESC")
    fun getNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNote(id: String): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note)

    @Update
    suspend fun updateNote(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    @Query("SELECT * FROM note_templates ORDER BY isDefault DESC, name")
    fun getTemplates(): Flow<List<NoteTemplate>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTemplates(list: List<NoteTemplate>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: NoteTemplate)

    @Query("DELETE FROM note_templates WHERE id = :id")
    suspend fun deleteTemplate(id: String)

    @Query("SELECT COUNT(*) FROM note_templates")
    suspend fun countTemplates(): Int
}

@Dao
interface AmalDao {
    @Query("SELECT * FROM amal_items WHERE archived = 0 ORDER BY createdAtMillis DESC")
    fun getAmals(): Flow<List<AmalItem>>

    @Query("SELECT * FROM amal_items WHERE showOnHome = 1 AND archived = 0 ORDER BY createdAtMillis DESC")
    fun getHomeAmals(): Flow<List<AmalItem>>

    @Query("SELECT * FROM amal_items WHERE id = :id")
    suspend fun getAmal(id: String): AmalItem?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAmal(item: AmalItem)

    @Update
    suspend fun updateAmal(item: AmalItem)

    @Query("DELETE FROM amal_items WHERE id = :id")
    suspend fun deleteAmal(id: String)

    @Query("SELECT * FROM amal_day_progress WHERE amalId = :amalId AND date = :date")
    suspend fun getDayProgress(amalId: String, date: String): AmalDayProgress?

    @Query("SELECT * FROM amal_day_progress")
    suspend fun getAllProgress(): List<AmalDayProgress>

    @Query("SELECT COALESCE(SUM(count),0) FROM amal_day_progress WHERE amalId = :amalId")
    fun getTotalProgress(amalId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayProgress(row: AmalDayProgress)

    @Query("DELETE FROM amal_day_progress WHERE amalId = :amalId")
    suspend fun deleteProgressForAmal(amalId: String)
}

@Dao
interface MiscDao {
    @Query("SELECT * FROM tasks ORDER BY done, createdAtMillis DESC")
    fun getTasks(): Flow<List<TaskItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskItem)

    @Update
    suspend fun updateTask(task: TaskItem)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("SELECT * FROM habits ORDER BY createdAtMillis")
    fun getHabits(): Flow<List<Habit>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: Habit)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun getHabitLog(habitId: String, date: String): HabitLog?

    @Query("SELECT * FROM habit_logs")
    suspend fun getAllHabitLogs(): List<HabitLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabitLog(log: HabitLog)

    @Query("SELECT * FROM focus_sessions ORDER BY startTimeMillis DESC")
    fun getFocusSessions(): Flow<List<FocusSession>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSession)

    @Query("SELECT * FROM goals ORDER BY createdAtMillis")
    fun getGoals(): Flow<List<GoalItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: GoalItem)

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteGoal(id: String)

    @Query("SELECT * FROM report_templates ORDER BY createdAtMillis")
    fun getReportTemplates(): Flow<List<ReportTemplate>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportTemplate(template: ReportTemplate)

    @Query("DELETE FROM report_templates WHERE id = :id")
    suspend fun deleteReportTemplate(id: String)

    @Query("SELECT * FROM generated_reports ORDER BY createdAtMillis DESC")
    fun getGeneratedReports(): Flow<List<GeneratedReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneratedReport(report: GeneratedReport)

    @Query("DELETE FROM generated_reports WHERE id = :id")
    suspend fun deleteGeneratedReport(id: String)

    @Query("SELECT * FROM backup_history ORDER BY createdAtMillis DESC")
    fun getBackupHistory(): Flow<List<BackupHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBackupHistory(entry: BackupHistory)

    @Query("DELETE FROM backup_history WHERE id = :id")
    suspend fun deleteBackupHistory(id: String)

    // ---- wipe helpers for Settings → Data management (per-module delete) ----
    @Query("DELETE FROM prayer_records")
    suspend fun wipePrayerRecords()

    @Query("DELETE FROM prayer_part_records")
    suspend fun wipePrayerParts()

    @Query("DELETE FROM dhikr_entries")
    suspend fun wipeDhikrEntries()

    @Query("DELETE FROM dhikr_day_counts")
    suspend fun wipeDhikrCounts()

    @Query("DELETE FROM dhikr_sessions")
    suspend fun wipeDhikrSessions()

    @Query("DELETE FROM nafl_prayers")
    suspend fun wipeNaflPrayers()

    @Query("DELETE FROM nafl_sessions")
    suspend fun wipeNaflSessions()

    @Query("DELETE FROM quran_sessions")
    suspend fun wipeQuranSessions()

    @Query("DELETE FROM fast_records")
    suspend fun wipeFastRecords()

    @Query("DELETE FROM money_entries")
    suspend fun wipeMoneyEntries()

    @Query("DELETE FROM remittance_entries")
    suspend fun wipeRemittance()

    @Query("DELETE FROM notes")
    suspend fun wipeNotes()

    @Query("DELETE FROM tasks")
    suspend fun wipeTasks()

    @Query("DELETE FROM habits")
    suspend fun wipeHabits()

    @Query("DELETE FROM habit_logs")
    suspend fun wipeHabitLogs()

    @Query("DELETE FROM focus_sessions")
    suspend fun wipeFocusSessions()

    @Query("DELETE FROM hifz_entries")
    suspend fun wipeHifz()

    @Query("DELETE FROM quran_amal_plans")
    suspend fun wipeQuranPlans()

    @Query("DELETE FROM khatam_plans")
    suspend fun wipeKhatamPlans()

    @Query("DELETE FROM categories")
    suspend fun wipeCategories()

    @Query("DELETE FROM amal_items")
    suspend fun wipeAmals()

    @Query("DELETE FROM amal_day_progress")
    suspend fun wipeAmalProgress()

    @Query("DELETE FROM goals")
    suspend fun wipeGoals()

    @Query("DELETE FROM report_templates")
    suspend fun wipeReportTemplates()

    @Query("DELETE FROM generated_reports")
    suspend fun wipeGeneratedReports()

    @Query("DELETE FROM note_templates")
    suspend fun wipeNoteTemplates()
}
