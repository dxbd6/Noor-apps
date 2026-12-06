package com.noor.apps.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Noor Apps database v3 — v1→v2 adds timeCategoryId to nafl_prayers and
 * dhikr_entries (time-of-day category for Nafl/Dhikr, replacing the old
 * clock-time preferredTime) and seeds the 10 default time categories.
 * v2→v3 adds rakah to amal_items (rakah per session for prayer-type
 * custom amals; 0 = not set, no existing row is changed).
 * Seeds come from assets/seeds.sql (ONE source of truth, also executed by the
 * sqlite3 simulation with foreign keys ON). Categories are seeded BEFORE the
 * dhikr entries that reference them, so no dangling categoryId can exist.
 */
@Database(
    entities = [
        Category::class,
        DhikrEntry::class, DhikrDayCount::class, DhikrSession::class,
        PrayerRecord::class, PrayerPartRecord::class,
        NaflPrayer::class, NaflSession::class,
        QuranSession::class, QuranBookmark::class, QuranAmalPlan::class,
        KhatamPlan::class, HifzEntry::class,
        FastRecord::class, FastTarget::class,
        MoneyEntry::class, RemittanceEntry::class,
        Note::class, NoteTemplate::class,
        TaskItem::class, Habit::class, HabitLog::class,
        FocusSession::class, GoalItem::class,
        ReportTemplate::class, GeneratedReport::class, BackupHistory::class,
        AmalItem::class, AmalDayProgress::class
    ],
    version = 3,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun dhikrDao(): DhikrDao
    abstract fun prayerDao(): PrayerDao
    abstract fun naflDao(): NaflDao
    abstract fun quranDao(): QuranDao
    abstract fun fastingDao(): FastingDao
    abstract fun moneyDao(): MoneyDao
    abstract fun notesDao(): NotesDao
    abstract fun amalDao(): AmalDao
    abstract fun miscDao(): MiscDao

    companion object {
        @Volatile
        private var INSTANCE: NoorDatabase? = null

        fun getInstance(context: Context): NoorDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }

        private fun build(context: Context): NoorDatabase {
            val appContext = context.applicationContext
            return Room.databaseBuilder(appContext, NoorDatabase::class.java, "noor-apps.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        runSeeds(db, appContext)
                    }
                })
                .build()
        }

        /**
         * v1 → v2: time-of-day category for Nafl/Dhikr. Old clock-time
         * preferredTime values are left untouched in the DB (never deleted);
         * the UI simply stops showing/editing them — a blank category until
         * the user re-picks, never an invented time.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE nafl_prayers ADD COLUMN timeCategoryId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dhikr_entries ADD COLUMN timeCategoryId TEXT NOT NULL DEFAULT ''")
                // Default time-of-day categories (same rows as seeds.sql).
                // 1.1.3 (D): 'ফজরের পূর্বে' (before Fajr) — Tahajjud's time.
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-before-fajr', 'time', 'ফজরের পূর্বে', '', '🌙', 4279323450, 0, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-morning', 'time', 'সকালে', '', '🌅', 4279323450, 1, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-fajr', 'time', 'ফজরের পর', '', '🌄', 4279323450, 2, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-noon', 'time', 'দুপুরে', '', '☀️', 4279323450, 3, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-dhuhr', 'time', 'যোহরের পর', '', '🌞', 4279323450, 4, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-afternoon', 'time', 'বিকেলে', '', '🌤️', 4279323450, 5, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-asr', 'time', 'আসরের পর', '', '🌇', 4279323450, 6, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-after-maghrib', 'time', 'মাগরিবের পর', '', '🌆', 4279323450, 7, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-night', 'time', 'রাতে', '', '🌙', 4279323450, 8, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-before-sleep', 'time', 'ঘুমের আগে', '', '😴', 4279323450, 9, 1, 1)")
                db.execSQL("INSERT OR IGNORE INTO categories (id, module, name, parentId, icon, color, sortOrder, visible, isDefault) VALUES ('seed-time-anytime', 'time', 'যেকোনো সময়', '', '🕐', 4279323450, 10, 1, 1)")
            }
        }

        /**
         * v2 → v3 (1.0.8): rakah per session for prayer-type custom amals.
         * A plain ADD COLUMN with DEFAULT 0 — every existing row keeps its
         * values; no row is rewritten and no reference is touched.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE amal_items ADD COLUMN rakah INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * Executes assets/seeds.sql statement by statement inside one
         * transaction. Statements are split on ";\n" — the seed file contains
         * no semicolons inside string literals.
         */
        fun runSeeds(db: SupportSQLiteDatabase, context: Context) {
            val sql = context.assets.open("seeds.sql").bufferedReader().use { it.readText() }
            db.beginTransaction()
            try {
                sql.split(";\n").map { it.trim() }.filter { it.isNotEmpty() }.forEach { stmt ->
                    db.execSQL(stmt)
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        /** Re-seeds presets after a wipe (Settings → Data management) or a
         * restore whose backup lacks them. INSERT OR IGNORE: never resets a
         * user-edited target or a renamed default. */
        fun ensureDefaults(db: SupportSQLiteDatabase, context: Context) {
            runSeeds(db, context)
        }
    }
}
