package com.noor.apps.data

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import com.noor.apps.data.db.AmalDayProgress
import com.noor.apps.data.db.AmalItem
import com.noor.apps.data.db.Category
import com.noor.apps.data.db.DhikrDayCount
import com.noor.apps.data.db.DhikrEntry
import com.noor.apps.data.db.DhikrSession
import com.noor.apps.data.db.FastRecord
import com.noor.apps.data.db.FastTarget
import com.noor.apps.data.db.GoalItem
import com.noor.apps.data.db.Habit
import com.noor.apps.data.db.HabitLog
import com.noor.apps.data.db.HifzEntry
import com.noor.apps.data.db.KhatamPlan
import com.noor.apps.data.db.MoneyEntry
import com.noor.apps.data.db.NaflPrayer
import com.noor.apps.data.db.NaflSession
import com.noor.apps.data.db.NoorDatabase
import com.noor.apps.data.db.Note
import com.noor.apps.data.db.NoteTemplate
import com.noor.apps.data.db.PrayerPartRecord
import com.noor.apps.data.db.PrayerRecord
import com.noor.apps.data.db.QuranAmalPlan
import com.noor.apps.data.db.QuranBookmark
import com.noor.apps.data.db.QuranSession
import com.noor.apps.data.db.RemittanceEntry
import com.noor.apps.data.db.ReportTemplate
import com.noor.apps.data.db.TaskItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID

/**
 * Single repository for all modules. Business rules from INVENTORY.md live
 * here, not in the UI: locked prayer records, count-only dhikr updates,
 * rakah/session goal separation, silent 7 AM Tahajjud auto-mark, unified
 * categories with move/keep delete.
 */
class NoorRepository(context: Context) {
    private val db = NoorDatabase.getInstance(context)
    private val appContext = context.applicationContext
    val categories = db.categoryDao()
    val dhikr = db.dhikrDao()
    val prayer = db.prayerDao()
    val nafl = db.naflDao()
    val quran = db.quranDao()
    val fasting = db.fastingDao()
    val money = db.moneyDao()
    val notes = db.notesDao()
    val amal = db.amalDao()
    val misc = db.miscDao()

    fun today(): String = LocalDate.now().toString()

    // ---------------- Categories (unified, one source) ----------------
    /**
     * Visible categories for pickers. A hidden parent hides its whole
     * subtree (as in the demo's categoryOptions cascade): a child is
     * shown only when it AND every ancestor are visible. The returned
     * order is the stored sortOrder; pickers re-order into folder order
     * with [com.noor.apps.ui.common.flattenCategoryTree].
     */
    fun categoriesByModule(module: String): Flow<List<Category>> =
        categories.getByModuleAll(module).map { all ->
            val byId = all.associateBy { it.id }
            fun ancestorsVisible(cat: Category): Boolean {
                var cur: Category? = cat
                val seen = mutableSetOf<String>()
                while (cur != null) {
                    if (cur.visible != 1) return false
                    val pid = cur.parentId
                    if (pid.isBlank() || pid !in byId || !seen.add(pid)) return pid.isBlank()
                    cur = byId[pid]
                }
                return true
            }
            all.filter { it.visible == 1 && ancestorsVisible(it) }
        }
    fun categoriesByModuleAll(module: String) = categories.getByModuleAll(module)

    suspend fun addCategory(module: String, name: String, parentId: String = "", icon: String = "", color: Long = 0xFF114B3AL): Category {
        val cat = Category(
            id = "cat-" + UUID.randomUUID().toString().take(8),
            module = module, name = name.trim(), parentId = parentId,
            icon = icon, color = color, sortOrder = 0, visible = 1, isDefault = 0
        )
        categories.insert(cat)
        return cat
    }

    suspend fun renameCategory(id: String, newName: String) {
        val cat = categories.getById(id) ?: return
        categories.update(cat.copy(name = newName.trim()))
    }

    /**
     * Reorder a set of sibling categories (same module, same parent) into
     * the given order. sortOrder is rewritten as index * 10 for every
     * sibling, so moving works even when several rows share sortOrder 0
     * (new rows) — swapping equal values would change nothing.
     */
    suspend fun reorderCategorySiblings(orderedIds: List<String>) {
        orderedIds.forEachIndexed { idx, id ->
            categories.setSortOrder(id, (idx + 1) * 10)
        }
    }

    /**
     * Delete a category. Entries are NEVER deleted with it: either moved to
     * [moveToId] or kept under the hidden repair row 'seed-uncategorized'
     * (dhikr) / left with an empty category string (other modules).
     * Returns the number of affected dhikr entries.
     */
    suspend fun deleteCategoryWithMove(id: String, moveToId: String?): Int {
        val cat = categories.getById(id) ?: return 0
        var affected = 0
        if (cat.module == "dhikr") {
            val target = moveToId ?: "seed-uncategorized"
            db.openHelper.writableDatabase.execSQL(
                "UPDATE dhikr_entries SET categoryId = ? WHERE categoryId = ?",
                arrayOf<Any>(target, id)
            )
            affected = 1
        }
        if (cat.module == "time") {
            // Time-of-day categories: Nafl/Dhikr rows pointing at a deleted
            // category go back to "not set" (never left dangling).
            db.openHelper.writableDatabase.execSQL(
                "UPDATE nafl_prayers SET timeCategoryId = '' WHERE timeCategoryId = ?",
                arrayOf<Any>(id)
            )
            db.openHelper.writableDatabase.execSQL(
                "UPDATE dhikr_entries SET timeCategoryId = '' WHERE timeCategoryId = ?",
                arrayOf<Any>(id)
            )
            affected = 1
        }
        // Sub-categories move up one level.
        db.openHelper.writableDatabase.execSQL(
            "UPDATE categories SET parentId = ? WHERE parentId = ?",
            arrayOf<Any>(cat.parentId, id)
        )
        categories.deleteById(id)
        return affected
    }

    // ---------------- Dhikr ----------------
    /** Tap +1 (or +amount). Count-only: the day-count row is upserted and the
     * entry row is never rewritten, so a tap can never fail on a category FK. */
    suspend fun incrementDhikr(entryId: String, date: String, amount: Int = 1): Int {
        val cur = dhikr.getDayCount(entryId, date)?.count ?: 0
        val next = (cur + amount).coerceAtLeast(0)
        dhikr.upsertDayCount(DhikrDayCount(entryId, date, next))
        return next
    }

    suspend fun decrementDhikr(entryId: String, date: String, amount: Int = 1): Int =
        incrementDhikr(entryId, date, -amount)

    suspend fun resetDhikrToday(entryId: String, date: String) {
        dhikr.upsertDayCount(DhikrDayCount(entryId, date, 0))
    }

    suspend fun saveDhikrSession(entryId: String, date: String, startMillis: Long, durationMillis: Long, count: Int) {
        dhikr.insertSession(DhikrSession(UUID.randomUUID().toString(), entryId, date, startMillis, durationMillis, count))
    }

    // ---------------- Prayer ----------------
    /** Saves a prayer record + its parts. Refuses when the record is locked. */
    suspend fun savePrayerRecord(date: String, prayerName: String, fardOption: String, tahiyatulWudu: Boolean, duhululMasjid: Boolean, parts: Map<String, Boolean>): Boolean {
        val existing = prayer.getRecord(date, prayerName)
        if (existing?.locked == true) return false
        prayer.insertRecord(
            PrayerRecord(date, prayerName, fardOption, tahiyatulWudu, duhululMasjid, locked = true, savedAtMillis = System.currentTimeMillis())
        )
        prayer.deleteParts(date, prayerName)
        prayer.insertParts(parts.map { (part, done) -> PrayerPartRecord(date, prayerName, part, done) })
        return true
    }

    // ---------------- Nafl / Tahajjud ----------------
    suspend fun ensureNaflPresets() {
        if (nafl.countPrayers() == 0) {
            NoorDatabase.ensureDefaults(
                db.openHelper.writableDatabase,
                appContext
            )
        }
        // 1.1.3 (D): Tahajjud is BEFORE FAJR, 12 RAKATS — the user's own
        // configuration. Repair for existing DBs: the 'ফজরের পূর্বে' time
        // category did not exist before, and the Tahajjud preset had no
        // time category at all (blank) while its target was already 12
        // from the seed. Set both explicitly, as the user ordered; only
        // the 'nafl-tahajjud' preset row is touched — no user-created
        // prayer and no other preset is changed.
        val wdb = db.openHelper.writableDatabase
        wdb.execSQL(
            "INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) " +
                "VALUES ('seed-time-before-fajr', 'time', 'ফজরের পূর্বে', '', '🌙', 4279323450, 0, 1, 1)"
        )
        wdb.execSQL(
            "UPDATE nafl_prayers SET targetRakah = 12, timeCategoryId = 'seed-time-before-fajr' " +
                "WHERE id = 'nafl-tahajjud'"
        )
    }

    suspend fun ensureDhikrSeeds() {
        if (dhikr.countEntries() == 0) {
            NoorDatabase.ensureDefaults(db.openHelper.writableDatabase, appContext)
        }
        // Repair: any dhikr entry whose category row is missing is re-filed
        // under the hidden repair row (never left dangling).
        db.openHelper.writableDatabase.execSQL(
            "UPDATE dhikr_entries SET categoryId = 'seed-uncategorized' " +
                "WHERE categoryId NOT IN (SELECT id FROM categories)"
        )
    }

    suspend fun addNaflPrayer(name: String, targetRakah: Int, timeCategoryId: String = "", preferredTime: String = ""): NaflPrayer {
        val p = NaflPrayer(
            id = "nafl-" + UUID.randomUUID().toString().take(8),
            name = name.trim(), targetRakah = targetRakah.coerceAtLeast(1),
            timeCategoryId = timeCategoryId, preferredTime = preferredTime, sortOrder = 99, isVisible = 1
        )
        nafl.insertPrayer(p)
        return p
    }

    suspend fun saveNaflSession(prayerId: String, date: String, startMillis: Long, rakah: Int, units: Int, durationMillis: Long, note: String = "") {
        nafl.insertSession(
            NaflSession(UUID.randomUUID().toString(), prayerId, date, startMillis, rakah, units, durationMillis, note, 0)
        )
    }

    /**
     * Custom add/subtract of rakah for a Nafl prayer (Tasbih custom control,
     * 20:32). Add → a "custom" session row is saved immediately. Subtract →
     * today's newest real sessions are reduced (deleted when they reach 0),
     * never below a 0 total for the day. Returns today's rakah total.
     */
    suspend fun adjustNaflRakah(prayerId: String, date: String, delta: Int): Int {
        if (delta > 0) {
            saveNaflSession(prayerId, date, System.currentTimeMillis(), delta, 0, 0, "custom")
        } else if (delta < 0) {
            var remaining = -delta
            val sessions = nafl.getSessionsForDate(date, prayerId)
                .filter { it.isAutoMarked == 0 }
                .sortedByDescending { it.startTimeMillis }
            for (s in sessions) {
                if (remaining <= 0) break
                val take = minOf(remaining, s.rakah)
                val newRakah = s.rakah - take
                if (newRakah == 0) nafl.deleteSession(s.id)
                else nafl.insertSession(s.copy(rakah = newRakah))
                remaining -= take
            }
        }
        return nafl.getSessionsForDate(date, prayerId)
            .filter { it.isAutoMarked == 0 }.sumOf { it.rakah }
    }

    /** Silent 7 AM auto-mark: if Tahajjud has no record/session for [date],
     * save an auto-marked zero-rakah session. No message is shown. */
    suspend fun autoMarkTahajjudIfNeeded(date: String) {
        val tahajjud = nafl.getPrayer("nafl-tahajjud") ?: return
        val sessions = nafl.getSessionsForDate(date, tahajjud.id)
        val record = prayer.getRecord(date, "tahajjud")
        if (sessions.isEmpty() && record == null) {
            nafl.insertSession(
                NaflSession(
                    id = "auto-$date", prayerId = tahajjud.id, date = date,
                    startTimeMillis = System.currentTimeMillis(), rakah = 0,
                    units = 0, durationMillis = 0, note = "", isAutoMarked = 1
                )
            )
        }
    }

    // ---------------- Fasting ----------------
    suspend fun markFast(date: String, status: String, type: String) {
        fasting.upsertFast(FastRecord(date, status, type))
    }

    // ---------------- Money ----------------
    fun remittanceSearch(query: String): Flow<List<RemittanceEntry>> = money.getRemittance()

    suspend fun saveMoneyEntry(entry: MoneyEntry) = money.insertEntry(entry)
    suspend fun saveRemittance(entry: RemittanceEntry) = money.insertRemittance(entry)

    // ---------------- Quran ----------------
    suspend fun saveQuranSession(surah: Int, startAyah: Int, endAyah: Int, durationMillis: Long, startMillis: Long) {
        val date = today()
        val count = (endAyah - startAyah + 1).coerceAtLeast(0)
        quran.insertSession(
            QuranSession(UUID.randomUUID().toString(), date, surah, startAyah, endAyah, count, durationMillis, startMillis)
        )
        advanceKhatamPlans(surah, endAyah)
    }

    /**
     * Tilawat drives Khatam progress: after a session ends at (surah, endAyah),
     * every open plan whose position is behind that ayah moves forward to the
     * next unread ayah. Forward-only — a session behind the plan changes nothing.
     * A plan that reaches the last ayah of surah 114 is marked completed.
     */
    private suspend fun advanceKhatamPlans(surah: Int, endAyah: Int) {
        val plans = quran.getKhatamPlans().first()
        if (plans.isEmpty()) return
        // The 1.5MB Tanzil JSON is parsed on IO (same as the Quran screen load).
        val surahs = withContext(Dispatchers.IO) { runCatching { QuranData.load(appContext) }.getOrNull() } ?: return
        val absOf: (Int, Int) -> Int = { s, a ->
            surahs.filter { it.id < s }.sumOf { it.verses.size } + a
        }
        val ayahCountOf: (Int) -> Int = { id -> surahs.firstOrNull { it.id == id }?.verses?.size ?: 0 }
        for (plan in plans) {
            if (plan.completed == 1) continue
            if (absOf(surah, endAyah) <= absOf(plan.currentSurah, plan.currentAyah)) continue
            val count = ayahCountOf(surah)
            val finished = surah == 114 && endAyah >= count
            val (ns, na) = when {
                finished -> surah to count
                endAyah < count -> surah to endAyah + 1
                surah < 114 -> surah + 1 to 1
                else -> surah to count
            }
            quran.updateKhatamPlan(plan.copy(currentSurah = ns, currentAyah = na, completed = if (finished) 1 else 0))
        }
    }

    suspend fun addQuranPlan(name: String, surah: Int, startAyah: Int, endAyah: Int, dailyTarget: Int, totalTarget: Int): QuranAmalPlan {
        val plan = QuranAmalPlan(
            id = "qplan-" + UUID.randomUUID().toString().take(8),
            name = name.trim(), surah = surah, startAyah = startAyah, endAyah = endAyah,
            dailyTarget = dailyTarget, totalTarget = totalTarget,
            todayCount = 0, totalCount = 0, lastCountDate = "",
            archived = 0, createdAtMillis = System.currentTimeMillis()
        )
        quran.insertPlan(plan)
        return plan
    }

    suspend fun bumpQuranPlan(plan: QuranAmalPlan, delta: Int) {
        val date = today()
        val todayCount = if (plan.lastCountDate == date) plan.todayCount else 0
        val next = (todayCount + delta).coerceAtLeast(0)
        val total = (plan.totalCount + delta).coerceAtLeast(0)
        quran.updatePlan(plan.copy(todayCount = next, totalCount = total, lastCountDate = date))
    }

    suspend fun saveHifz(type: String, surah: Int, startAyah: Int, endAyah: Int) {
        quran.insertHifz(
            HifzEntry(
                id = "hifz-" + UUID.randomUUID().toString().take(8),
                type = type, surah = surah, startAyah = startAyah, endAyah = endAyah,
                ayahCount = (endAyah - startAyah + 1).coerceAtLeast(0),
                date = today(), status = "done"
            )
        )
    }

    // ---------------- Custom amals (v22 full form) ----------------
    suspend fun saveAmal(item: AmalItem) = amal.insertAmal(item)

    /** Tap/count for a custom amal. Dhikr-type amals count by tapping; nafl/dua
     * amals mark done with a tick. Daily target 0 = not set (no daily bar). */
    suspend fun countAmal(amalId: String, date: String, amount: Int = 1): Int {
        val cur = amal.getDayProgress(amalId, date)?.count ?: 0
        val next = (cur + amount).coerceAtLeast(0)
        amal.upsertDayProgress(AmalDayProgress(amalId, date, next, if (next > 0) 1 else 0))
        return next
    }

    suspend fun tickAmalDone(amalId: String, date: String, done: Boolean) {
        val cur = amal.getDayProgress(amalId, date)?.count ?: 0
        amal.upsertDayProgress(AmalDayProgress(amalId, date, cur, if (done) 1 else 0))
    }

    // ---------------- Notes / Tasks / Habits / Focus / Goals ----------------
    suspend fun saveNote(note: Note) = notes.insertNote(note)
    suspend fun saveTask(task: TaskItem) = misc.insertTask(task)
    suspend fun saveHabit(habit: Habit) = misc.insertHabit(habit)
    suspend fun setHabitDone(habitId: String, date: String, done: Boolean) {
        misc.upsertHabitLog(HabitLog(habitId, date, if (done) 1 else 0))
    }
    suspend fun saveGoal(goal: GoalItem) = misc.insertGoal(goal)
    suspend fun saveFocusSession(durationMillis: Long, type: String, completed: Boolean) {
        misc.insertFocusSession(
            com.noor.apps.data.db.FocusSession(
                id = "focus-" + UUID.randomUUID().toString().take(8),
                date = today(), startTimeMillis = System.currentTimeMillis(),
                durationMillis = durationMillis, type = type, completed = if (completed) 1 else 0
            )
        )
    }

    // ---------------- Global search (Home) ----------------
    suspend fun searchAll(query: String): SearchResults {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return SearchResults(emptyList(), emptyList(), emptyList())
        val allNotes = notes.getNotes().first()
        val allTasks = misc.getTasks().first()
        val allDhikr = dhikr.getEntries().first()
        return SearchResults(
            notes = allNotes.filter { it.title.lowercase().contains(q) || it.body.lowercase().contains(q) },
            tasks = allTasks.filter { it.title.lowercase().contains(q) },
            dhikr = allDhikr.filter { it.name.lowercase().contains(q) }
        )
    }

    data class SearchResults(
        val notes: List<Note>,
        val tasks: List<TaskItem>,
        val dhikr: List<DhikrEntry>
    )

    // ---------------- Wipe (Settings → Data management) ----------------
    suspend fun wipeModule(module: String) {
        when (module) {
            "prayer" -> { misc.wipePrayerRecords(); misc.wipePrayerParts() }
            "dhikr" -> { misc.wipeDhikrEntries(); misc.wipeDhikrCounts(); misc.wipeDhikrSessions() }
            "nafl" -> { misc.wipeNaflPrayers(); misc.wipeNaflSessions() }
            "quran" -> { misc.wipeQuranSessions(); misc.wipeQuranPlans(); misc.wipeKhatamPlans() }
            "fasting" -> misc.wipeFastRecords()
            "money" -> { misc.wipeMoneyEntries(); misc.wipeRemittance() }
            "notes" -> misc.wipeNotes()
            "tasks" -> misc.wipeTasks()
            "habits" -> { misc.wipeHabits(); misc.wipeHabitLogs() }
            "focus" -> misc.wipeFocusSessions()
            "hifz" -> misc.wipeHifz()
        }
        // Presets are never left wiped: re-seed them right away.
        ensureNaflPresets()
        ensureDhikrSeeds()
    }
}
