package com.noor.apps.util

import android.util.Base64
import com.noor.apps.data.NoorRepository
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Backup & Restore, format v24-compatible (INVENTORY.md §11).
 * Envelope: {formatVersion: 24, app: "Noor Apps", exportedAt, checksum
 * (SHA-256 of the data bytes), encrypted: bool, data: JSONObject-or-base64}.
 * Checksum is verified BEFORE any import. Restore modes: replace (wipe the
 * module tables, then insert) or merge (insert-or-replace by id).
 * Password encryption: AES-256-GCM, PBKDF2-HMAC-SHA256 (65,536 iterations).
 */
object BackupManager {
    const val FORMAT_VERSION = 24

    data class ExportResult(val json: String, val checksum: String, val sizeBytes: Int)
    data class ImportPreview(val modules: Map<String, Int>, val checksumOk: Boolean, val encrypted: Boolean)

    fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    fun sha256(text: String): String = sha256(text.toByteArray(Charsets.UTF_8))

    // ---------------- Export ----------------
    suspend fun export(
        repo: NoorRepository,
        scope: String,
        modules: Set<String> = emptySet(),
        password: String? = null,
        qazaTotal: Int = 0,
        settingsJson: JSONObject? = null
    ): ExportResult {
        val data = JSONObject()
        val all = scope == "complete" || scope == "records"
        fun want(m: String) = all || modules.contains(m)
        if (scope == "settings" || scope == "complete") {
            if (settingsJson != null) data.put("settings", settingsJson)
        }

        if (want("prayer")) {
            data.put("prayerRecords", JSONArray())
            // Records are exported via one-shot flow reads below.
            val records = repo.prayer.getRecordsInRangeFlow().first()
            val arr = JSONArray()
            records.forEach { r ->
                arr.put(JSONObject().apply {
                    put("date", r.date); put("prayer", r.prayer); put("fardOption", r.fardOption)
                    put("tahiyatulWudu", r.tahiyatulWudu); put("duhululMasjid", r.duhululMasjid)
                    put("locked", r.locked); put("savedAtMillis", r.savedAtMillis)
                })
            }
            data.put("prayerRecords", arr)
            val parts = repo.prayer.getPartsInRange("0000-01-01", "9999-12-31")
            val parr = JSONArray()
            parts.forEach { p ->
                parr.put(JSONObject().apply {
                    put("date", p.date); put("prayer", p.prayer); put("part", p.part); put("done", p.done)
                })
            }
            data.put("prayerParts", parr)
        }
        if (want("dhikr")) {
            val entries = repo.dhikr.getEntries().first()
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(JSONObject().apply {
                    put("id", e.id); put("name", e.name); put("arabic", e.arabic); put("meaning", e.meaning)
                    put("target", e.target); put("totalTarget", e.totalTarget); put("categoryId", e.categoryId)
                    put("timeCategoryId", e.timeCategoryId)
                    put("preferredTime", e.preferredTime); put("sortOrder", e.sortOrder); put("isVisible", e.isVisible)
                })
            }
            data.put("dhikrEntries", arr)
            val dayCounts = repo.dhikr.getAllDayCounts()
            val dcarr = JSONArray()
            dayCounts.forEach { d ->
                dcarr.put(JSONObject().apply {
                    put("entryId", d.entryId); put("date", d.date); put("count", d.count)
                })
            }
            data.put("dhikrDayCounts", dcarr)
            val dhikrSessions = repo.dhikr.getAllSessions()
            val dsarr = JSONArray()
            dhikrSessions.forEach { s ->
                dsarr.put(JSONObject().apply {
                    put("id", s.id); put("entryId", s.entryId); put("date", s.date)
                    put("startTimeMillis", s.startTimeMillis); put("durationMillis", s.durationMillis)
                    put("count", s.count)
                })
            }
            data.put("dhikrSessions", dsarr)
        }
        if (want("nafl")) {
            val prayers = repo.nafl.getPrayers().first()
            val arr = JSONArray()
            prayers.forEach { p ->
                arr.put(JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("targetRakah", p.targetRakah)
                    put("totalTargetRakah", p.totalTargetRakah); put("timeCategoryId", p.timeCategoryId)
                    put("preferredTime", p.preferredTime)
                    put("sortOrder", p.sortOrder); put("isVisible", p.isVisible)
                })
            }
            data.put("naflPrayers", arr)
            val sessions = repo.nafl.getAllSessions().first()
            val sarr = JSONArray()
            sessions.forEach { s ->
                sarr.put(JSONObject().apply {
                    put("id", s.id); put("prayerId", s.prayerId); put("date", s.date)
                    put("startTimeMillis", s.startTimeMillis); put("rakah", s.rakah); put("units", s.units)
                    put("durationMillis", s.durationMillis); put("note", s.note); put("isAutoMarked", s.isAutoMarked)
                })
            }
            data.put("naflSessions", sarr)
        }
        if (want("quran")) {
            val sessions = repo.quran.getSessions().first()
            val arr = JSONArray()
            sessions.forEach { s ->
                arr.put(JSONObject().apply {
                    put("id", s.id); put("date", s.date); put("surah", s.surah)
                    put("startAyah", s.startAyah); put("endAyah", s.endAyah); put("ayahCount", s.ayahCount)
                    put("durationMillis", s.durationMillis); put("startTimeMillis", s.startTimeMillis)
                })
            }
            data.put("quranSessions", arr)
            val plans = repo.quran.getPlans().first()
            val parr = JSONArray()
            plans.forEach { p ->
                parr.put(JSONObject().apply {
                    put("id", p.id); put("name", p.name); put("surah", p.surah)
                    put("startAyah", p.startAyah); put("endAyah", p.endAyah)
                    put("dailyTarget", p.dailyTarget); put("totalTarget", p.totalTarget)
                    put("todayCount", p.todayCount); put("totalCount", p.totalCount)
                    put("lastCountDate", p.lastCountDate); put("preferredTime", p.preferredTime)
                    put("archived", p.archived); put("createdAtMillis", p.createdAtMillis)
                })
            }
            data.put("quranPlans", parr)
            val khatam = repo.quran.getKhatamPlans().first()
            val karr = JSONArray()
            khatam.forEach { k ->
                karr.put(JSONObject().apply {
                    put("id", k.id); put("name", k.name); put("totalDays", k.totalDays)
                    put("dailyTarget", k.dailyTarget); put("startDate", k.startDate)
                    put("currentSurah", k.currentSurah); put("currentAyah", k.currentAyah)
                    put("completed", k.completed); put("createdAtMillis", k.createdAtMillis)
                })
            }
            data.put("khatamPlans", karr)
            val hifz = repo.quran.getHifzEntries().first()
            val harr = JSONArray()
            hifz.forEach { h ->
                harr.put(JSONObject().apply {
                    put("id", h.id); put("type", h.type); put("surah", h.surah)
                    put("startAyah", h.startAyah); put("endAyah", h.endAyah)
                    put("ayahCount", h.ayahCount); put("date", h.date); put("status", h.status)
                })
            }
            data.put("hifzEntries", harr)
        }
        if (want("fasting")) {
            val fasts = repo.fasting.getAllFasts().first()
            val arr = JSONArray()
            fasts.forEach { f ->
                arr.put(JSONObject().apply {
                    put("date", f.date); put("status", f.status); put("type", f.type)
                })
            }
            data.put("fastRecords", arr)
            val targets = repo.fasting.getAllTargets().first()
            val tarr = JSONArray()
            targets.forEach { t ->
                tarr.put(JSONObject().apply {
                    put("id", t.id); put("type", t.type); put("days", t.days)
                    put("period", t.period); put("weekdays", t.weekdays)
                    put("startDate", t.startDate); put("endDate", t.endDate)
                    put("sehriReminder", t.sehriReminder); put("iftarReminder", t.iftarReminder)
                    put("active", t.active)
                })
            }
            data.put("fastTargets", tarr)
            // Qaza total lives in settings; exported here so a restore brings it back.
            data.put("qazaTotal", qazaTotal)
        }
        if (want("money")) {
            val entries = repo.money.getEntries().first()
            val arr = JSONArray()
            entries.forEach { e ->
                arr.put(JSONObject().apply {
                    put("id", e.id); put("kind", e.kind); put("type", e.type)
                    put("amount", e.amount); put("category", e.category); put("date", e.date)
                    put("note", e.note); put("createdAtMillis", e.createdAtMillis)
                })
            }
            data.put("moneyEntries", arr)
            val rem = repo.money.getRemittance().first()
            val rarr = JSONArray()
            rem.forEach { r ->
                rarr.put(JSONObject().apply {
                    put("id", r.id); put("date", r.date); put("recipient", r.recipient)
                    put("reason", r.reason); put("medium", r.medium); put("account", r.account)
                    put("amount", r.amount); put("note", r.note); put("createdAtMillis", r.createdAtMillis)
                })
            }
            data.put("remittanceEntries", rarr)
        }
        if (want("notes")) {
            val allNotes = repo.notes.getNotes().first()
            val arr = JSONArray()
            allNotes.forEach { n ->
                arr.put(JSONObject().apply {
                    put("id", n.id); put("title", n.title); put("body", n.body)
                    put("category", n.category); put("template", n.template)
                    put("createdAtMillis", n.createdAtMillis); put("updatedAtMillis", n.updatedAtMillis)
                    put("pinned", n.pinned); put("locked", n.locked)
                    put("archived", n.archived); put("trashed", n.trashed)
                })
            }
            data.put("notes", arr)
            val templates = repo.notes.getTemplates().first()
            val tparr = JSONArray()
            templates.forEach { t ->
                tparr.put(JSONObject().apply {
                    put("id", t.id); put("name", t.name); put("icon", t.icon)
                    put("title", t.title); put("category", t.category); put("body", t.body)
                    put("isDefault", t.isDefault)
                })
            }
            data.put("noteTemplates", tparr)
        }
        if (want("tasks")) {
            val tasks = repo.misc.getTasks().first()
            val arr = JSONArray()
            tasks.forEach { t ->
                arr.put(JSONObject().apply {
                    put("id", t.id); put("title", t.title); put("category", t.category)
                    put("priority", t.priority); put("dueDate", t.dueDate)
                    put("target", t.target); put("preferredTime", t.preferredTime)
                    put("weekdays", t.weekdays); put("done", t.done)
                    put("createdAtMillis", t.createdAtMillis)
                })
            }
            data.put("tasks", arr)
        }
        if (want("habits")) {
            val habits = repo.misc.getHabits().first()
            val arr = JSONArray()
            habits.forEach { h ->
                arr.put(JSONObject().apply {
                    put("id", h.id); put("name", h.name); put("category", h.category)
                    put("target", h.target); put("preferredTime", h.preferredTime)
                    put("weekdays", h.weekdays); put("createdAtMillis", h.createdAtMillis)
                })
            }
            data.put("habits", arr)
            val habitLogs = repo.misc.getAllHabitLogs()
            val hlarr = JSONArray()
            habitLogs.forEach { l ->
                hlarr.put(JSONObject().apply {
                    put("habitId", l.habitId); put("date", l.date); put("done", l.done)
                })
            }
            data.put("habitLogs", hlarr)
            val focusSessions = repo.misc.getFocusSessions().first()
            val fsarr = JSONArray()
            focusSessions.forEach { f ->
                fsarr.put(JSONObject().apply {
                    put("id", f.id); put("date", f.date); put("startTimeMillis", f.startTimeMillis)
                    put("durationMillis", f.durationMillis); put("type", f.type); put("completed", f.completed)
                })
            }
            data.put("focusSessions", fsarr)
            val goals = repo.misc.getGoals().first()
            val garr = JSONArray()
            goals.forEach { g ->
                garr.put(JSONObject().apply {
                    put("id", g.id); put("title", g.title); put("type", g.type)
                    put("target", g.target); put("current", g.current)
                    put("deadline", g.deadline); put("createdAtMillis", g.createdAtMillis)
                })
            }
            data.put("goals", garr)
        }
        if (want("categories")) {
            val cats = repo.categories.getAll().first()
            val arr = JSONArray()
            cats.forEach { c ->
                arr.put(JSONObject().apply {
                    put("id", c.id); put("module", c.module); put("name", c.name)
                    put("parentId", c.parentId); put("icon", c.icon); put("color", c.color)
                    put("sortOrder", c.sortOrder); put("visible", c.visible); put("isDefault", c.isDefault)
                })
            }
            data.put("categories", arr)
        }
        if (want("amals")) {
            val amals = repo.amal.getAmals().first()
            val arr = JSONArray()
            amals.forEach { a ->
                arr.put(JSONObject().apply {
                    put("id", a.id); put("title", a.title); put("arabic", a.arabic)
                    put("meaning", a.meaning); put("purpose", a.purpose); put("reference", a.reference)
                    put("countPerSession", a.countPerSession); put("amalType", a.amalType)
                    put("durationKind", a.durationKind); put("durationDays", a.durationDays)
                    put("subCategory", a.subCategory); put("startDate", a.startDate)
                    put("endDate", a.endDate); put("weekdays", a.weekdays)
                    put("timeLimit", a.timeLimit); put("dailyTarget", a.dailyTarget)
                    put("totalTarget", a.totalTarget); put("goalType", a.goalType)
                    put("steps", a.steps); put("importance", a.importance)
                    put("challenge30", a.challenge30); put("place", a.place)
                    put("companion", a.companion); put("separateReport", a.separateReport)
                    put("showOnHome", a.showOnHome); put("missNotification", a.missNotification)
                    put("dailyNote", a.dailyNote); put("reminderTime", a.reminderTime)
                    put("icon", a.icon); put("color", a.color); put("categoryId", a.categoryId)
                    put("archived", a.archived); put("createdAtMillis", a.createdAtMillis)
                })
            }
            data.put("amalItems", arr)
            val amalProgress = repo.amal.getAllProgress()
            val aparr = JSONArray()
            amalProgress.forEach { p ->
                aparr.put(JSONObject().apply {
                    put("amalId", p.amalId); put("date", p.date); put("count", p.count); put("done", p.done)
                })
            }
            data.put("amalDayProgress", aparr)
            val bookmarks = repo.quran.getBookmarks().first()
            val bmarr = JSONArray()
            bookmarks.forEach { b ->
                bmarr.put(JSONObject().apply {
                    put("id", b.id); put("surah", b.surah); put("ayah", b.ayah)
                    put("note", b.note); put("createdAtMillis", b.createdAtMillis)
                })
            }
            data.put("quranBookmarks", bmarr)
            val reportTemplates = repo.misc.getReportTemplates().first()
            val rtarr = JSONArray()
            reportTemplates.forEach { t ->
                rtarr.put(JSONObject().apply {
                    put("id", t.id); put("name", t.name); put("type", t.type)
                    put("modules", t.modules); put("design", t.design); put("pageSize", t.pageSize)
                    put("isDefault", t.isDefault); put("createdAtMillis", t.createdAtMillis)
                })
            }
            data.put("reportTemplates", rtarr)
            val generated = repo.misc.getGeneratedReports().first()
            val grarr = JSONArray()
            generated.forEach { g ->
                grarr.put(JSONObject().apply {
                    put("id", g.id); put("name", g.name); put("type", g.type)
                    put("createdAtMillis", g.createdAtMillis); put("filePath", g.filePath)
                })
            }
            data.put("generatedReports", grarr)
        }

        val dataBytes = data.toString().toByteArray(Charsets.UTF_8)
        val checksum = sha256(dataBytes)
        val envelope = JSONObject().apply {
            put("formatVersion", FORMAT_VERSION)
            put("app", "Noor Apps")
            put("exportedAt", System.currentTimeMillis())
            put("scope", scope)
            put("checksum", checksum)
            if (password.isNullOrBlank()) {
                put("encrypted", false)
                put("data", data)
            } else {
                put("encrypted", true)
                put("data", encrypt(dataBytes, password))
            }
        }
        val json = envelope.toString()
        return ExportResult(json, checksum, json.toByteArray(Charsets.UTF_8).size)
    }

    // ---------------- Import (preview only verifies; restore applies) ----------------
    fun previewImport(json: String, password: String? = null): ImportPreview? {
        return try {
            val envelope = JSONObject(json)
            val version = envelope.optInt("formatVersion", 0)
            if (version > FORMAT_VERSION) return null
            val encrypted = envelope.optBoolean("encrypted", false)
            val dataBytes: ByteArray = if (encrypted) {
                if (password.isNullOrBlank()) return ImportPreview(emptyMap(), false, true)
                decrypt(envelope.getString("data"), password) ?: return ImportPreview(emptyMap(), false, true)
            } else {
                envelope.getJSONObject("data").toString().toByteArray(Charsets.UTF_8)
            }
            val checksumOk = sha256(dataBytes) == envelope.optString("checksum", "")
            val data = JSONObject(String(dataBytes, Charsets.UTF_8))
            val modules = mutableMapOf<String, Int>()
            data.keys().forEach { key ->
                val arr = data.optJSONArray(key)
                if (arr != null) modules[key] = arr.length()
            }
            ImportPreview(modules, checksumOk, encrypted)
        } catch (e: Exception) {
            null
        }
    }

    /** Qaza total + settings object carried in a backup file (if any), after
     * checksum verification. The Backup screen applies them to SettingsStore. */
    data class BackupExtras(val qazaTotal: Int, val settings: JSONObject?)

    fun extrasFrom(json: String, password: String? = null): BackupExtras? {
        return try {
            val envelope = JSONObject(json)
            val encrypted = envelope.optBoolean("encrypted", false)
            val dataBytes: ByteArray = if (encrypted) {
                if (password.isNullOrBlank()) return null
                decrypt(envelope.getString("data"), password) ?: return null
            } else {
                envelope.getJSONObject("data").toString().toByteArray(Charsets.UTF_8)
            }
            if (sha256(dataBytes) != envelope.optString("checksum", "")) return null
            val data = JSONObject(String(dataBytes, Charsets.UTF_8))
            BackupExtras(data.optInt("qazaTotal", 0), data.optJSONObject("settings"))
        } catch (e: Exception) {
            null
        }
    }

    /** Short verification ticket (first 8 checksum chars) for phone-to-phone transfer. */
    fun verificationTicket(checksum: String): String = checksum.take(8).uppercase()

    /**
     * Restore a backup file into [repo]. Returns the number of rows inserted,
     * or -1 when the file is invalid (bad checksum / wrong password / bad JSON).
     * The checksum is verified BEFORE anything is written.
     * mode = "replace": wipe the module tables first (FK-safe order), then
     * insert. mode = "merge": insert-or-replace by id, existing rows kept.
     * Accepts both this app's key names and the demo's snake_case variants
     * where they differ (best-effort compatibility with demo backup files).
     */
    suspend fun restore(
        repo: NoorRepository,
        json: String,
        password: String? = null,
        mode: String = "replace"
    ): Int {
        return try {
            val envelope = JSONObject(json)
            val encrypted = envelope.optBoolean("encrypted", false)
            val dataBytes: ByteArray = if (encrypted) {
                if (password.isNullOrBlank()) return -1
                decrypt(envelope.getString("data"), password) ?: return -1
            } else {
                envelope.getJSONObject("data").toString().toByteArray(Charsets.UTF_8)
            }
            if (sha256(dataBytes) != envelope.optString("checksum", "")) return -1
            val data = JSONObject(String(dataBytes, Charsets.UTF_8))
            var inserted = 0

            fun arr(vararg keys: String): JSONArray? {
                for (k in keys) {
                    val a = data.optJSONArray(k)
                    if (a != null) return a
                }
                return null
            }
            fun optStr(o: JSONObject, vararg keys: String, default: String = ""): String {
                for (k in keys) if (o.has(k)) return o.optString(k, default)
                return default
            }
            fun optInt(o: JSONObject, vararg keys: String, default: Int = 0): Int {
                for (k in keys) if (o.has(k)) return o.optInt(k, default)
                return default
            }
            fun optLong(o: JSONObject, vararg keys: String, default: Long = 0L): Long {
                for (k in keys) if (o.has(k)) return o.optLong(k, default)
                return default
            }
            fun optBool(o: JSONObject, vararg keys: String, default: Boolean = false): Boolean {
                for (k in keys) if (o.has(k)) return o.optBoolean(k, default)
                return default
            }

            if (mode == "replace") {
                // FK-safe wipe order: children first, categories last.
                repo.misc.wipeDhikrCounts(); repo.misc.wipeDhikrSessions(); repo.misc.wipeDhikrEntries()
                repo.misc.wipePrayerParts(); repo.misc.wipePrayerRecords()
                repo.misc.wipeNaflSessions(); repo.misc.wipeNaflPrayers()
                repo.misc.wipeQuranSessions(); repo.misc.wipeQuranPlans(); repo.misc.wipeKhatamPlans(); repo.misc.wipeHifz()
                repo.misc.wipeFastRecords()
                repo.misc.wipeMoneyEntries(); repo.misc.wipeRemittance()
                repo.misc.wipeNotes(); repo.misc.wipeNoteTemplates()
                repo.misc.wipeTasks(); repo.misc.wipeHabitLogs(); repo.misc.wipeHabits()
                repo.misc.wipeFocusSessions(); repo.misc.wipeGoals()
                repo.misc.wipeAmalProgress(); repo.misc.wipeAmals()
                repo.misc.wipeReportTemplates(); repo.misc.wipeGeneratedReports()
                repo.misc.wipeCategories()
            }

            // Categories FIRST (dhikr entries reference them by FK).
            arr("categories")?.let { a ->
                val list = mutableListOf<com.noor.apps.data.db.Category>()
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    list += com.noor.apps.data.db.Category(
                        id = optStr(o, "id"), module = optStr(o, "module"),
                        name = optStr(o, "name"), parentId = optStr(o, "parentId", "parent_id"),
                        icon = optStr(o, "icon"), color = optLong(o, "color", default = 0xFF114B3AL),
                        sortOrder = optInt(o, "sortOrder", "sort_order"),
                        visible = optInt(o, "visible", default = 1),
                        isDefault = optInt(o, "isDefault", "is_default")
                    )
                }
                repo.categories.insertAll(list)
                inserted += list.size
            }
            arr("dhikrEntries", "dhikr_entries")?.let { a ->
                val list = mutableListOf<com.noor.apps.data.db.DhikrEntry>()
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    list += com.noor.apps.data.db.DhikrEntry(
                        id = optStr(o, "id"), name = optStr(o, "name"),
                        arabic = optStr(o, "arabic"), meaning = optStr(o, "meaning"),
                        target = optInt(o, "target", default = 100),
                        totalTarget = optInt(o, "totalTarget", "total_target"),
                        categoryId = optStr(o, "categoryId", "category_id"),
                        timeCategoryId = optStr(o, "timeCategoryId", "time_category_id"),
                        preferredTime = optStr(o, "preferredTime", "preferred_time"),
                        sortOrder = optInt(o, "sortOrder", "sort_order"),
                        isVisible = optInt(o, "isVisible", "is_visible", default = 1)
                    )
                }
                repo.dhikr.insertEntries(list)
                inserted += list.size
            }
            arr("dhikrDayCounts", "dhikr_day_counts")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.dhikr.upsertDayCount(
                        com.noor.apps.data.db.DhikrDayCount(
                            optStr(o, "entryId", "entry_id"), optStr(o, "date"), optInt(o, "count")
                        )
                    )
                    inserted++
                }
            }
            arr("dhikrSessions", "dhikr_sessions")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.dhikr.insertSession(
                        com.noor.apps.data.db.DhikrSession(
                            optStr(o, "id"), optStr(o, "entryId", "entry_id"), optStr(o, "date"),
                            optLong(o, "startTimeMillis", "start_time_millis"),
                            optLong(o, "durationMillis", "duration_millis"),
                            optInt(o, "count")
                        )
                    )
                    inserted++
                }
            }
            arr("prayerRecords", "prayer_records")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.prayer.insertRecord(
                        com.noor.apps.data.db.PrayerRecord(
                            optStr(o, "date"), optStr(o, "prayer"),
                            optStr(o, "fardOption", "fard_option"),
                            optBool(o, "tahiyatulWudu", "tahiyatul_wudu"),
                            optBool(o, "duhululMasjid", "duhulul_masjid"),
                            optBool(o, "locked"),
                            optLong(o, "savedAtMillis", "saved_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("prayerPartRecords", "prayer_part_records")?.let { a ->
                val list = mutableListOf<com.noor.apps.data.db.PrayerPartRecord>()
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    list += com.noor.apps.data.db.PrayerPartRecord(
                        optStr(o, "date"), optStr(o, "prayer"), optStr(o, "part"),
                        optBool(o, "done")
                    )
                }
                repo.prayer.insertParts(list)
                inserted += list.size
            }
            arr("naflPrayers", "nafl_prayers")?.let { a ->
                val list = mutableListOf<com.noor.apps.data.db.NaflPrayer>()
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    list += com.noor.apps.data.db.NaflPrayer(
                        id = optStr(o, "id"), name = optStr(o, "name"),
                        targetRakah = optInt(o, "targetRakah", "target_rakah", default = 4),
                        totalTargetRakah = optInt(o, "totalTargetRakah", "total_target_rakah"),
                        timeCategoryId = optStr(o, "timeCategoryId", "time_category_id"),
                        preferredTime = optStr(o, "preferredTime", "preferred_time"),
                        sortOrder = optInt(o, "sortOrder", "sort_order"),
                        isVisible = optInt(o, "isVisible", "is_visible", default = 1)
                    )
                }
                repo.nafl.insertPrayers(list)
                inserted += list.size
            }
            arr("naflSessions", "nafl_sessions")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.nafl.insertSession(
                        com.noor.apps.data.db.NaflSession(
                            optStr(o, "id"), optStr(o, "prayerId", "prayer_id"), optStr(o, "date"),
                            optLong(o, "startTimeMillis", "start_time_millis"),
                            optInt(o, "rakah"), optInt(o, "units"),
                            optLong(o, "durationMillis", "duration_millis"),
                            optStr(o, "note"),
                            optInt(o, "isAutoMarked", "is_auto_marked")
                        )
                    )
                    inserted++
                }
            }
            arr("quranSessions", "quran_sessions")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.quran.insertSession(
                        com.noor.apps.data.db.QuranSession(
                            optStr(o, "id"), optStr(o, "date"), optInt(o, "surah"),
                            optInt(o, "startAyah", "start_ayah"), optInt(o, "endAyah", "end_ayah"),
                            optInt(o, "ayahCount", "ayah_count"),
                            optLong(o, "durationMillis", "duration_millis"),
                            optLong(o, "startTimeMillis", "start_time_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("quranAmalPlans", "quran_amal_plans")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.quran.insertPlan(
                        com.noor.apps.data.db.QuranAmalPlan(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            surah = optInt(o, "surah", default = 1),
                            startAyah = optInt(o, "startAyah", "start_ayah", default = 1),
                            endAyah = optInt(o, "endAyah", "end_ayah", default = 7),
                            dailyTarget = optInt(o, "dailyTarget", "daily_target", default = 10),
                            totalTarget = optInt(o, "totalTarget", "total_target", default = 100),
                            todayCount = optInt(o, "todayCount", "today_count"),
                            totalCount = optInt(o, "totalCount", "total_count"),
                            lastCountDate = optStr(o, "lastCountDate", "last_count_date"),
                            preferredTime = optStr(o, "preferredTime", "preferred_time"),
                            archived = optInt(o, "archived"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("khatamPlans", "khatam_plans")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.quran.insertKhatamPlan(
                        com.noor.apps.data.db.KhatamPlan(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            totalDays = optInt(o, "totalDays", "total_days", default = 30),
                            dailyTarget = optInt(o, "dailyTarget", "daily_target", default = 208),
                            startDate = optStr(o, "startDate", "start_date"),
                            currentSurah = optInt(o, "currentSurah", "current_surah", default = 1),
                            currentAyah = optInt(o, "currentAyah", "current_ayah", default = 1),
                            completed = optInt(o, "completed"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("hifzEntries", "hifz_entries")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.quran.insertHifz(
                        com.noor.apps.data.db.HifzEntry(
                            id = optStr(o, "id"), type = optStr(o, "type"),
                            surah = optInt(o, "surah"),
                            startAyah = optInt(o, "startAyah", "start_ayah"),
                            endAyah = optInt(o, "endAyah", "end_ayah"),
                            ayahCount = optInt(o, "ayahCount", "ayah_count"),
                            date = optStr(o, "date"), status = optStr(o, "status", default = "done")
                        )
                    )
                    inserted++
                }
            }
            arr("fastRecords", "fast_records")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    // Validate the date: a non-ISO date would later throw on the
                    // Fasting screen's target-weekday check. Skip bad rows.
                    val date = optStr(o, "date")
                    if (runCatching { LocalDate.parse(date) }.isFailure) continue
                    repo.fasting.upsertFast(
                        com.noor.apps.data.db.FastRecord(
                            date, optStr(o, "status"), optStr(o, "type", default = "nafl")
                        )
                    )
                    inserted++
                }
            }
            arr("fastTargets", "fast_targets")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.fasting.insertTarget(
                        com.noor.apps.data.db.FastTarget(
                            id = optStr(o, "id"), type = optStr(o, "type"),
                            days = optInt(o, "days"),
                            period = optStr(o, "period"),
                            weekdays = optStr(o, "weekdays"),
                            startDate = optStr(o, "startDate", "start_date"),
                            endDate = optStr(o, "endDate", "end_date"),
                            sehriReminder = optStr(o, "sehriReminder", "sehri_reminder"),
                            iftarReminder = optStr(o, "iftarReminder", "iftar_reminder"),
                            active = optInt(o, "active", default = 1)
                        )
                    )
                    inserted++
                }
            }
            arr("moneyEntries", "money_entries")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.money.insertEntry(
                        com.noor.apps.data.db.MoneyEntry(
                            id = optStr(o, "id"), kind = optStr(o, "kind"),
                            type = optStr(o, "type"), amount = optLong(o, "amount"),
                            category = optStr(o, "category"), date = optStr(o, "date"),
                            note = optStr(o, "note"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("remittanceEntries", "remittance_entries")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.money.insertRemittance(
                        com.noor.apps.data.db.RemittanceEntry(
                            id = optStr(o, "id"), date = optStr(o, "date"),
                            recipient = optStr(o, "recipient"), reason = optStr(o, "reason"),
                            medium = optStr(o, "medium"), account = optStr(o, "account"),
                            amount = optLong(o, "amount"), note = optStr(o, "note"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("notes")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.notes.insertNote(
                        com.noor.apps.data.db.Note(
                            id = optStr(o, "id"), title = optStr(o, "title"),
                            body = optStr(o, "body"), category = optStr(o, "category"),
                            template = optStr(o, "template"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis"),
                            updatedAtMillis = optLong(o, "updatedAtMillis", "updated_at_millis"),
                            pinned = optInt(o, "pinned"), locked = optInt(o, "locked"),
                            archived = optInt(o, "archived"), trashed = optInt(o, "trashed")
                        )
                    )
                    inserted++
                }
            }
            arr("noteTemplates", "note_templates")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.notes.insertTemplate(
                        com.noor.apps.data.db.NoteTemplate(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            icon = optStr(o, "icon"), title = optStr(o, "title"),
                            category = optStr(o, "category"), body = optStr(o, "body"),
                            isDefault = optInt(o, "isDefault", "is_default")
                        )
                    )
                    inserted++
                }
            }
            arr("tasks")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertTask(
                        com.noor.apps.data.db.TaskItem(
                            id = optStr(o, "id"), title = optStr(o, "title"),
                            category = optStr(o, "category"),
                            priority = optStr(o, "priority", default = "normal"),
                            dueDate = optStr(o, "dueDate", "due_date"),
                            target = optInt(o, "target"),
                            preferredTime = optStr(o, "preferredTime", "preferred_time"),
                            weekdays = optStr(o, "weekdays"),
                            done = optInt(o, "done"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("habits")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertHabit(
                        com.noor.apps.data.db.Habit(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            category = optStr(o, "category"),
                            target = optInt(o, "target", default = 1),
                            preferredTime = optStr(o, "preferredTime", "preferred_time"),
                            weekdays = optStr(o, "weekdays"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("habitLogs", "habit_logs")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.upsertHabitLog(
                        com.noor.apps.data.db.HabitLog(
                            optStr(o, "habitId", "habit_id"), optStr(o, "date"), optInt(o, "done")
                        )
                    )
                    inserted++
                }
            }
            arr("focusSessions", "focus_sessions")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertFocusSession(
                        com.noor.apps.data.db.FocusSession(
                            id = optStr(o, "id"), date = optStr(o, "date"),
                            startTimeMillis = optLong(o, "startTimeMillis", "start_time_millis"),
                            durationMillis = optLong(o, "durationMillis", "duration_millis"),
                            type = optStr(o, "type", default = "work"),
                            completed = optInt(o, "completed")
                        )
                    )
                    inserted++
                }
            }
            arr("goals")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertGoal(
                        com.noor.apps.data.db.GoalItem(
                            id = optStr(o, "id"), title = optStr(o, "title"),
                            type = optStr(o, "type", default = "counter"),
                            target = optInt(o, "target"), current = optInt(o, "current"),
                            deadline = optStr(o, "deadline"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("amalItems", "amal_items")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.amal.insertAmal(
                        com.noor.apps.data.db.AmalItem(
                            id = optStr(o, "id"), title = optStr(o, "title"),
                            arabic = optStr(o, "arabic"), meaning = optStr(o, "meaning"),
                            purpose = optStr(o, "purpose"), reference = optStr(o, "reference"),
                            countPerSession = optInt(o, "countPerSession", "count_per_session", default = 1),
                            amalType = optStr(o, "amalType", "amal_type", default = "dhikr"),
                            durationKind = optStr(o, "durationKind", "duration_kind", default = "indefinite"),
                            durationDays = optInt(o, "durationDays", "duration_days"),
                            subCategory = optStr(o, "subCategory", "sub_category"),
                            startDate = optStr(o, "startDate", "start_date"),
                            endDate = optStr(o, "endDate", "end_date"),
                            weekdays = optStr(o, "weekdays"),
                            timeLimit = optStr(o, "timeLimit", "time_limit"),
                            dailyTarget = optInt(o, "dailyTarget", "daily_target"),
                            totalTarget = optInt(o, "totalTarget", "total_target"),
                            goalType = optStr(o, "goalType", "goal_type", default = "counter"),
                            steps = optStr(o, "steps"),
                            importance = optStr(o, "importance", default = "normal"),
                            challenge30 = optInt(o, "challenge30", "challenge_30"),
                            place = optStr(o, "place"), companion = optStr(o, "companion"),
                            separateReport = optInt(o, "separateReport", "separate_report"),
                            showOnHome = optInt(o, "showOnHome", "show_on_home"),
                            missNotification = optInt(o, "missNotification", "miss_notification"),
                            dailyNote = optStr(o, "dailyNote", "daily_note"),
                            reminderTime = optStr(o, "reminderTime", "reminder_time"),
                            icon = optStr(o, "icon"), color = optLong(o, "color", default = 0xFF114B3AL),
                            categoryId = optStr(o, "categoryId", "category_id"),
                            archived = optInt(o, "archived"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("amalDayProgress", "amal_day_progress")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.amal.upsertDayProgress(
                        com.noor.apps.data.db.AmalDayProgress(
                            optStr(o, "amalId", "amal_id"), optStr(o, "date"),
                            optInt(o, "count"), optInt(o, "done")
                        )
                    )
                    inserted++
                }
            }
            arr("quranBookmarks", "quran_bookmarks")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.quran.insertBookmark(
                        com.noor.apps.data.db.QuranBookmark(
                            optStr(o, "id"), optInt(o, "surah"), optInt(o, "ayah"),
                            optStr(o, "note"),
                            optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("reportTemplates", "report_templates")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertReportTemplate(
                        com.noor.apps.data.db.ReportTemplate(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            type = optStr(o, "type"), modules = optStr(o, "modules"),
                            design = optStr(o, "design", default = "emerald"),
                            pageSize = optStr(o, "pageSize", "page_size", default = "A4"),
                            isDefault = optInt(o, "isDefault", "is_default"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis")
                        )
                    )
                    inserted++
                }
            }
            arr("generatedReports", "generated_reports")?.let { a ->
                for (i in 0 until a.length()) {
                    val o = a.getJSONObject(i)
                    repo.misc.insertGeneratedReport(
                        com.noor.apps.data.db.GeneratedReport(
                            id = optStr(o, "id"), name = optStr(o, "name"),
                            type = optStr(o, "type"),
                            createdAtMillis = optLong(o, "createdAtMillis", "created_at_millis"),
                            filePath = optStr(o, "filePath", "file_path")
                        )
                    )
                    inserted++
                }
            }
            // Presets must never be left wiped: re-seed after a replace restore.
            if (mode == "replace") {
                repo.ensureNaflPresets()
                repo.ensureDhikrSeeds()
            }
            inserted
        } catch (e: Exception) {
            -1
        }
    }

    // ---------------- Crypto ----------------
    private fun encrypt(plain: ByteArray, password: String): String {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val iv = ByteArray(12).also { rnd.nextBytes(it) }
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plain)
        val out = salt + iv + cipherText
        return Base64.encodeToString(out, Base64.NO_WRAP)
    }

    private fun decrypt(base64: String, password: String): ByteArray? {
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            val salt = bytes.copyOfRange(0, 16)
            val iv = bytes.copyOfRange(16, 28)
            val cipherText = bytes.copyOfRange(28, bytes.size)
            val key = deriveKey(password, salt)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(cipherText)
        } catch (e: Exception) {
            null
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, 65536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}
