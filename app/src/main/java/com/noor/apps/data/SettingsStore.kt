package com.noor.apps.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "noor_settings")

/**
 * All user settings (DataStore Preferences). Defaults match the demo:
 * language bn, 12-hour clock, Dubai prayer method, Hanafi Asr, animations ON.
 * Prayer times are NEVER invented: lat/lng empty until the user sets them.
 */
class SettingsStore(private val context: Context) {
    private val store = context.settingsDataStore

    companion object {
        val LANGUAGE = stringPreferencesKey("language") // bn | en
        val NUMBER_DIGITS = stringPreferencesKey("number_digits") // bengali | western
        val TIME_FORMAT = stringPreferencesKey("time_format") // 12 | 24
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val WEEK_START = stringPreferencesKey("week_start")
        val THEME_NAME = stringPreferencesKey("theme_name") // emerald, minimal, midnight, ocean, desert, rosewood, system
        val DESIGN_STYLE = stringPreferencesKey("design_style") // classic, minimal, modern, dark
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val FONT_SIZE = stringPreferencesKey("font_size") // small, normal, large

        val PRAYER_LAT = stringPreferencesKey("prayer_lat")
        val PRAYER_LNG = stringPreferencesKey("prayer_lng")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val ASR_MADHAB = stringPreferencesKey("asr_madhab") // hanafi | shafii
        val MANUAL_FAJR = stringPreferencesKey("manual_fajr")
        val MANUAL_SUNRISE = stringPreferencesKey("manual_sunrise")
        val MANUAL_DHUHR = stringPreferencesKey("manual_dhuhr")
        val MANUAL_ASR = stringPreferencesKey("manual_asr")
        val MANUAL_MAGHRIB = stringPreferencesKey("manual_maghrib")
        val MANUAL_ISHA = stringPreferencesKey("manual_isha")
        val RAKAH_CONFIG = stringPreferencesKey("rakah_config")

        val PROFILE_NAME = stringPreferencesKey("profile_name")
        val PROFILE_PHONES = stringPreferencesKey("profile_phones")
        val PROFILE_EMAIL = stringPreferencesKey("profile_email")
        val PROFILE_INTRO = stringPreferencesKey("profile_intro")
        val PROFILE_WEBSITES = stringPreferencesKey("profile_websites")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock")
        val HIDE_SENSITIVE = booleanPreferencesKey("hide_sensitive")

        val REMINDER_PRAYER = booleanPreferencesKey("reminder_prayer")
        val REMINDER_DHIKR = booleanPreferencesKey("reminder_dhikr")
        val REMINDER_FASTING = booleanPreferencesKey("reminder_fasting")
        val REMINDER_TAHAJJUD = booleanPreferencesKey("reminder_tahajjud")
        val QUIET_START = stringPreferencesKey("quiet_start")
        val QUIET_END = stringPreferencesKey("quiet_end")

        val UPDATE_SOURCE = stringPreferencesKey("update_source") // github | vercel | website
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check")
        val UPDATE_LAST_CHECK = stringPreferencesKey("update_last_check")
        val UPDATE_WEBSITE_URL = stringPreferencesKey("update_website_url")
        val UPDATE_PENDING = stringPreferencesKey("update_pending")

        val QAZA_TOTAL = intPreferencesKey("qaza_total")
        val TASBIH_NIGHT_MODE = booleanPreferencesKey("tasbih_night_mode")
        val TASBIH_VIBRATION = booleanPreferencesKey("tasbih_vibration")
        val TASBIH_SOUND = booleanPreferencesKey("tasbih_sound")
        val TASBIH_KEEP_SCREEN_ON = booleanPreferencesKey("tasbih_keep_screen_on")
        val MONTH_COLORS = stringPreferencesKey("month_colors")
        val POSTER_SECTIONS = stringPreferencesKey("poster_sections")
        val YEARLY_DESIGN = stringPreferencesKey("yearly_design")
        val POSTER_TEMPLATE = stringPreferencesKey("poster_template")
        val AUTO_BACKUP = stringPreferencesKey("auto_backup")
        val BACKUP_RETENTION = intPreferencesKey("backup_retention")
        val HOME_TILES = stringPreferencesKey("home_tiles")
        val PDF_DEFAULT_THEME = stringPreferencesKey("pdf_default_theme")
        val PDF_DEFAULT_PAGE = stringPreferencesKey("pdf_default_page")

        // ---- Pro report (1.0.8) ----
        // Header/footer text the user writes for the top/bottom of the
        // professional PDF report; persisted so it survives restarts.
        val REPORT_HEADER = stringPreferencesKey("report_header")
        val REPORT_FOOTER = stringPreferencesKey("report_footer")
        // Border style of the report pages: wave | black_gold | gold_frame | corners.
        val REPORT_BORDER_STYLE = stringPreferencesKey("report_border_style")

        // ---- Home sections (1.1.0) ----
        // Each Home section can be shown or hidden from Settings →
        // হোম সাজান. All default to shown (true).
        val HOME_SHOW_WAQT = booleanPreferencesKey("home_show_waqt")
        val HOME_SHOW_STORIES = booleanPreferencesKey("home_show_stories")
        val HOME_SHOW_FEED = booleanPreferencesKey("home_show_feed")
        val HOME_SHOW_QUICK_ACCESS = booleanPreferencesKey("home_show_quick_access")
        val HOME_SHOW_MY_AMALS = booleanPreferencesKey("home_show_my_amals")
        val HOME_SHOW_CATEGORIES = booleanPreferencesKey("home_show_categories")
        // 1.1.3 (G): the user's chosen Quick Access icons, stored as a
        // comma-separated list of keys (see QuickIcons.kt). Empty means
        // the default set; a removed icon stays available to re-add.
        val QUICK_ICONS = stringPreferencesKey("quick_icons")

        // ---- Page & Display (1.1.1) ----
        // Settings → পেইজ ও ডিসপ্লে. Refresh interval in hours ("1" |
        // "6" | "12" | "24", default "24"); artwork / Jumu'ah mode /
        // dhikr banner / weather effect all default ON.
        val PAGE_REFRESH_HOURS = stringPreferencesKey("page_refresh_hours")
        val PAGE_ARTWORK = booleanPreferencesKey("page_artwork")
        val PAGE_JUMUAH = booleanPreferencesKey("page_jumuah")
        val PAGE_DHIKR_BANNER = booleanPreferencesKey("page_dhikr_banner")
        val PAGE_WEATHER_EFFECT = booleanPreferencesKey("page_weather_effect")

        // ---- 1.1.4 ----
        // Last-selected module tab in CategoriesScreen ("dhikr" | "money" |
        // "notes" ...), so reopening management lands on the module the
        // user was actually managing instead of always resetting to dhikr.
        val CATEGORIES_LAST_MODULE = stringPreferencesKey("categories_last_module")
        // Notification inbox read state: comma-separated ids of items the
        // user has seen (see NotificationsScreen). Empty = nothing read.
        val NOTIF_READ = stringPreferencesKey("notifications_read")
        // 1.1.4 (D): manual Tilawat pointer override, "surah:ayah" (the
        // NEXT ayah to read) or "" for none. It sets the reading position
        // ONLY — it never creates session history and progress still counts
        // saved sessions only. Cleared when a Tilawat session is saved.
        val QURAN_MANUAL_POINTER = stringPreferencesKey("quran_manual_pointer")

        // ---- Language mirror (1.0.2) ----
        // Tiny SharedPreferences copy of the language, so MainActivity can
        // apply the locale in attachBaseContext WITHOUT runBlocking on the
        // DataStore (a disk read on the main thread on every start — an
        // ANR risk that can look like "kicked out on open"). DataStore
        // stays the source of truth; this is only a fast read cache,
        // refreshed on every language emission.
        private const val LANG_CACHE_PREFS = "noor_lang_cache"
        private const val LANG_CACHE_KEY = "language"

        fun readCachedLanguage(context: Context): String =
            context.getSharedPreferences(LANG_CACHE_PREFS, Context.MODE_PRIVATE)
                .getString(LANG_CACHE_KEY, "bn") ?: "bn"

        fun writeCachedLanguage(context: Context, lang: String) {
            context.getSharedPreferences(LANG_CACHE_PREFS, Context.MODE_PRIVATE)
                .edit().putString(LANG_CACHE_KEY, lang).apply()
        }
    }

    fun <T> flow(key: Preferences.Key<T>, default: T): Flow<T> =
        store.data.map { it[key] ?: default }

    val languageFlow: Flow<String> = flow(LANGUAGE, "bn")
    val numberDigitsFlow: Flow<String> = flow(NUMBER_DIGITS, "bengali")
    val timeFormatFlow: Flow<String> = flow(TIME_FORMAT, "12")
    val themeNameFlow: Flow<String> = flow(THEME_NAME, "emerald")
    val designStyleFlow: Flow<String> = flow(DESIGN_STYLE, "classic")
    val darkThemeFlow: Flow<Boolean> = flow(DARK_THEME, false)
    val animationsFlow: Flow<Boolean> = flow(ANIMATIONS, true)
    // 1.0.4: font-size flow. The Appearance picker stored FONT_SIZE since
    // 1.0.0 but nothing ever read it — MainActivity now applies it via a
    // scaled LocalDensity (see fontScaleFor in Theme.kt).
    val fontSizeFlow: Flow<String> = flow(FONT_SIZE, "normal")
    val prayerLatFlow: Flow<String> = flow(PRAYER_LAT, "")
    val prayerLngFlow: Flow<String> = flow(PRAYER_LNG, "")
    val prayerMethodFlow: Flow<String> = flow(PRAYER_METHOD, "dubai")
    val asrMadhabFlow: Flow<String> = flow(ASR_MADHAB, "hanafi")
    val rakahConfigFlow: Flow<String> = flow(RAKAH_CONFIG, "")
    val updateSourceFlow: Flow<String> = flow(UPDATE_SOURCE, "github")
    val updateAutoCheckFlow: Flow<Boolean> = flow(UPDATE_AUTO_CHECK, true)
    val updateLastCheckFlow: Flow<String> = flow(UPDATE_LAST_CHECK, "")
    val updateWebsiteUrlFlow: Flow<String> = flow(UPDATE_WEBSITE_URL, "https://www.bdomar.com/amalos/update.json")
    val updatePendingFlow: Flow<String> = flow(UPDATE_PENDING, "")
    val tasbihNightModeFlow: Flow<Boolean> = flow(TASBIH_NIGHT_MODE, false)
    val tasbihVibrationFlow: Flow<Boolean> = flow(TASBIH_VIBRATION, true)
    val tasbihSoundFlow: Flow<Boolean> = flow(TASBIH_SOUND, false)
    val tasbihKeepScreenOnFlow: Flow<Boolean> = flow(TASBIH_KEEP_SCREEN_ON, true)
    // 1.0.8: pro report preferences. Defaults match the approved sample
    // (Bismillah header, acceptance dua footer, gold frame border).
    val reportHeaderFlow: Flow<String> = flow(REPORT_HEADER, "বিসমিল্লাহির রহমানির রহিম")
    val reportFooterFlow: Flow<String> = flow(REPORT_FOOTER, "আল্লাহ আমাদের আমল কবুল করুন")
    val reportBorderStyleFlow: Flow<String> = flow(REPORT_BORDER_STYLE, "gold_frame")
    // 1.1.0: Home section visibility flows (default: shown).
    val homeShowWaqtFlow: Flow<Boolean> = flow(HOME_SHOW_WAQT, true)
    val homeShowStoriesFlow: Flow<Boolean> = flow(HOME_SHOW_STORIES, true)
    val homeShowFeedFlow: Flow<Boolean> = flow(HOME_SHOW_FEED, true)
    val homeShowQuickAccessFlow: Flow<Boolean> = flow(HOME_SHOW_QUICK_ACCESS, true)
    val homeShowMyAmalsFlow: Flow<Boolean> = flow(HOME_SHOW_MY_AMALS, true)
    val homeShowCategoriesFlow: Flow<Boolean> = flow(HOME_SHOW_CATEGORIES, true)
    // 1.1.3 (G): saved Quick Access icon keys (comma-separated; "" = default).
    val quickIconsFlow: Flow<String> = flow(QUICK_ICONS, "")
    // 1.1.1: Page & Display flows.
    val pageRefreshHoursFlow: Flow<String> = flow(PAGE_REFRESH_HOURS, "24")
    val pageArtworkFlow: Flow<Boolean> = flow(PAGE_ARTWORK, true)
    val pageJumuahFlow: Flow<Boolean> = flow(PAGE_JUMUAH, true)
    val pageDhikrBannerFlow: Flow<Boolean> = flow(PAGE_DHIKR_BANNER, true)
    val pageWeatherEffectFlow: Flow<Boolean> = flow(PAGE_WEATHER_EFFECT, true)
    // 1.1.4: categories last module / notification read ids / manual Quran pointer.
    val categoriesLastModuleFlow: Flow<String> = flow(CATEGORIES_LAST_MODULE, "dhikr")
    val notifReadFlow: Flow<String> = flow(NOTIF_READ, "")
    val quranManualPointerFlow: Flow<String> = flow(QURAN_MANUAL_POINTER, "")

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        store.edit { it[key] = value }
    }

    suspend fun setLanguage(lang: String) {
        store.edit {
            it[LANGUAGE] = lang
            it[NUMBER_DIGITS] = if (lang == "bn") "bengali" else "western"
        }
        // Mirror into the fast cache so attachBaseContext never has to
        // block on the DataStore (1.0.2 ANR fix).
        writeCachedLanguage(context, lang)
    }
}
