package com.noor.apps

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.noor.apps.data.NoorRepository
import com.noor.apps.data.SettingsStore
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.screens.AboutScreen
import com.noor.apps.ui.screens.AddAmalScreen
import com.noor.apps.ui.screens.AmalListScreen
import com.noor.apps.ui.screens.AppearanceScreen
import com.noor.apps.ui.screens.BackupScreen
import com.noor.apps.ui.screens.CategoriesScreen
import com.noor.apps.ui.screens.DataScreen
import com.noor.apps.ui.screens.DhikrScreen
import com.noor.apps.ui.screens.FastingScreen
import com.noor.apps.ui.screens.FocusScreen
import com.noor.apps.ui.screens.GoalsScreen
import com.noor.apps.ui.screens.HabitsScreen
import com.noor.apps.ui.screens.HomeArrangeScreen
import com.noor.apps.ui.screens.HomeScreen
import com.noor.apps.ui.screens.LanguageScreen
import com.noor.apps.ui.screens.ModuleSettingsScreen
import com.noor.apps.ui.screens.MoneyScreen
import com.noor.apps.ui.screens.MoreScreen
import com.noor.apps.ui.screens.MyAmalsScreen
import com.noor.apps.ui.screens.NaflDhikrSettingsScreen
import com.noor.apps.ui.screens.NaflScreen
import com.noor.apps.ui.screens.NotesScreen
import com.noor.apps.ui.screens.PdfSettingsScreen
import com.noor.apps.ui.screens.PageDisplayScreen
import com.noor.apps.ui.screens.PinLockScreen
import com.noor.apps.ui.screens.PinScreen
import com.noor.apps.ui.screens.PrayerScreen
import com.noor.apps.ui.screens.PrayerTimesScreen
import com.noor.apps.ui.screens.ProReportScreen
import com.noor.apps.ui.screens.ProfileScreen
import com.noor.apps.ui.screens.QuickIconArrangeScreen
import com.noor.apps.ui.screens.NotificationsScreen
import com.noor.apps.ui.screens.QuranScreen
import com.noor.apps.ui.screens.collectUnreadNotificationCount
import com.noor.apps.ui.screens.RemindersScreen
import com.noor.apps.ui.screens.ReportTemplateScreen
import com.noor.apps.ui.screens.ReportsScreen
import com.noor.apps.ui.screens.RuqyahScreen
import com.noor.apps.ui.screens.SettingsScreen
import com.noor.apps.ui.screens.StatsScreen
import com.noor.apps.ui.screens.TasbihScreen
import com.noor.apps.ui.screens.TargetsCalendarScreen
import com.noor.apps.ui.screens.TasksScreen
import com.noor.apps.ui.screens.TimetableScreen
import com.noor.apps.ui.screens.UpdateScreen
import com.noor.apps.ui.screens.ZakatScreen
import com.noor.apps.ui.theme.LocalDesignStyle
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.ui.theme.NoorTheme
import com.noor.apps.ui.theme.designStyleFor
import com.noor.apps.ui.theme.fontScaleFor
import java.util.Locale

/**
 * Noor Apps 1.0.1 — real navigation shell.
 * Bottom nav: Home / Amal / Quran / Money / More.
 * Simple built-in back stack (no navigation library — offline build).
 * Locale is applied from the saved language; changing it recreates the activity.
 *
 * CRASH FIX (1.0.1, 2026-12-05): the language watcher used
 * collectAsState(initial = "bn"). On every activity start the state was
 * "bn" for the first composition, then the stored language (e.g. "en")
 * arrived from DataStore and the watcher called recreate() — and after
 * the restart the same "bn" → "en" sequence repeated, so the activity
 * restarted in an infinite loop. Any tap looked like the app "kicking
 * the user out". Fixed by collecting with initial = null and gating the
 * recreate on a real (non-null) flow value, so a restart no longer
 * re-triggers the switch.
 */
class MainActivity : ComponentActivity() {

    // Process-level singletons: recreate() on a language change must NOT
    // re-open Room or rebuild DataStore (that was a large part of the slow
    // language switch). The Room database and the DataStore are created
    // once per process and reused across recreates.
    companion object {
        @Volatile
        private var repoInstance: NoorRepository? = null

        @Volatile
        private var settingsInstance: SettingsStore? = null

        /**
         * The locale this activity instance was wrapped with in
         * attachBaseContext (1.0.2). The recreate gate compares the
         * DataStore language against THIS value, not against null.
         */
        @Volatile
        var attachLang: String = "bn"
            private set

        fun getRepo(context: Context): NoorRepository =
            repoInstance ?: synchronized(this) {
                repoInstance ?: NoorRepository(context.applicationContext).also { repoInstance = it }
            }

        fun getSettings(context: Context): SettingsStore =
            settingsInstance ?: synchronized(this) {
                settingsInstance ?: SettingsStore(context.applicationContext).also { settingsInstance = it }
            }
    }

    private lateinit var repo: NoorRepository
    private lateinit var settings: SettingsStore

    override fun attachBaseContext(newBase: Context) {
        // 1.0.2: NEVER block the main thread here. The old code did
        // runBlocking { languageFlow.first() } — a DataStore disk read on
        // the UI thread on EVERY activity start (cold start + every
        // recreate). On a slow device that stalls launch for seconds and
        // can ANR ("kicked out even when opening the app"). The language
        // is now mirrored in a tiny SharedPreferences file (written by
        // SettingsStore.setLanguage and by the flow watcher below), so
        // this read is a ~1ms lookup. If the mirror is missing (first
        // 1.0.2 launch for an existing user) we start with "bn" and the
        // watcher below recreates ONCE with the stored language.
        val lang = SettingsStore.readCachedLanguage(newBase.applicationContext)
        attachLang = lang
        super.attachBaseContext(newBase.wrapLocale(lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repo = getRepo(applicationContext)
        settings = getSettings(applicationContext)
        setContent {
            // initial = null on purpose (see the crash-fix note above):
            // the initial value must NOT be a guessed language.
            val lang by settings.languageFlow.collectAsState(initial = null)
            val effectiveLang = lang ?: "bn"
            val use24h by settings.timeFormatFlow.collectAsState(initial = "12")
            val bnDigits by settings.numberDigitsFlow.collectAsState(initial = "bengali")
            val animationsOn by settings.animationsFlow.collectAsState(initial = true)
            val themeName by settings.themeNameFlow.collectAsState(initial = "emerald")
            val designStyleKey by settings.designStyleFlow.collectAsState(initial = "classic")
            val darkTheme by settings.darkThemeFlow.collectAsState(initial = false)
            val pinHash by settings.flow(SettingsStore.PIN_HASH, "").collectAsState(initial = "")
            // 1.0.4: font size (user-approved 2026-12-06). Collected as
            // state so picking a size in Settings applies immediately —
            // no restart, no recreate.
            val fontSizeKey by settings.fontSizeFlow.collectAsState(initial = "normal")

            // Recreate ONCE when the saved language differs from the locale
            // this activity instance was wrapped with (see attachBaseContext).
            // appliedLang starts as the ATTACH locale, not null: on a cold
            // start with a stale/missing language mirror the flow's first
            // value differs once -> one recreate, then the mirror holds the
            // right value and later starts are stable. Same-value
            // re-emissions never restart this effect (keyed on the value),
            // so no loop is possible under any timing.
            var appliedLang by remember { mutableStateOf(attachLang) }
            LaunchedEffect(lang) {
                val l = lang ?: return@LaunchedEffect
                SettingsStore.writeCachedLanguage(applicationContext, l)
                if (appliedLang != l) {
                    appliedLang = l
                    recreate()
                }
            }

            // 1.0.4 — FONT SIZE (user-approved 2026-12-06): the
            // Appearance picker stored FONT_SIZE since 1.0.0 but nothing
            // ever applied it — tapping "বড়" changed nothing on screen.
            // Every .sp size in the app (Quran verses, Tasbih/Dhikr
            // counters, all screens) converts to px through LocalDensity,
            // so providing a density whose fontScale is the system scale
            // multiplied by our factor scales ALL text at once. The
            // system accessibility font scale is preserved (multiplied,
            // not replaced); dp layout sizes are untouched. Applies
            // immediately on pick because fontSizeKey is state (above).
            val baseDensity = LocalDensity.current
            val scaledDensity = Density(
                density = baseDensity.density,
                fontScale = baseDensity.fontScale * fontScaleFor(fontSizeKey)
            )
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                NoorTheme(themeName = themeName, darkTheme = darkTheme, designStyle = designStyleFor(designStyleKey)) {
                    var unlocked by remember { mutableStateOf(pinHash.isBlank()) }
                    if (pinHash.isNotBlank() && !unlocked) {
                        PinLockScreen(onUnlock = { unlocked = true })
                    } else {
                        NoorShell(
                            repo = repo,
                            settings = settings,
                            lang = effectiveLang,
                            use24h = use24h == "24",
                            bnDigits = bnDigits == "bengali",
                            animationsOn = animationsOn
                        )
                    }
                }
            }
        }
    }
}

private fun Context.wrapLocale(lang: String): Context {
    val locale = Locale(if (lang == "bn") "bn" else "en")
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    return createConfigurationContext(config)
}

private val BOTTOM_TABS = setOf("home", "amal", "quran", "money", "more")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoorShell(
    repo: NoorRepository,
    settings: SettingsStore,
    lang: String,
    use24h: Boolean,
    bnDigits: Boolean,
    animationsOn: Boolean
) {
    // Simple back stack: list of route strings; last = current.
    val stack = remember { mutableStateListOf("home") }
    val currentRoute = stack.lastOrNull() ?: "home"
    val currentBase = currentRoute.substringBefore("?").substringBefore("/")

    fun navigate(route: String) {
        if (route in BOTTOM_TABS) {
            // Switching tabs resets to the tab root.
            stack.clear()
            stack.add(route)
        } else if (route == currentRoute) {
            // no-op
        } else {
            stack.add(route)
        }
    }
    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }
    BackHandler(enabled = stack.size > 1) { back() }

    val ui = NoorUi(
        repo = repo,
        settings = settings,
        lang = lang,
        use24h = use24h,
        bnDigits = bnDigits,
        animationsOn = animationsOn,
        navigate = ::navigate,
        back = ::back
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = LocalDesignStyle.current.headerContent
                    )
                },
                actions = {
                    // 1.0.7: Facebook-style — Settings gear next to the bell.
                    IconButton(onClick = { navigate("settings") }) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = LocalDesignStyle.current.headerContent
                        )
                    }
                    // 1.1.4 (B): the bell opens the notification INBOX
                    // (it used to open reminder settings). The badge
                    // counts unread items derived from the user's own
                    // state; opening the inbox clears it.
                    IconButton(onClick = { navigate("notifications") }) {
                        val unreadCount = collectUnreadNotificationCount(ui)
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(
                                        containerColor = NoorColors.SoftGold,
                                        contentColor = NoorColors.DeepEmerald
                                    ) { Text(ui.num(unreadCount)) }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = stringResource(R.string.notif_title),
                                tint = LocalDesignStyle.current.headerContent
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    // 1.0.2: the header follows the DESIGN STYLE, not just the
                    // colour theme — each style has its own header treatment
                    // (solid emerald / flat white / bold teal / dark gold),
                    // so the four styles read as different designs at a glance.
                    containerColor = LocalDesignStyle.current.headerBg,
                    titleContentColor = LocalDesignStyle.current.headerContent
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                val items = listOf(
                    Triple("home", stringResource(R.string.nav_home), Icons.Filled.Home),
                    Triple("amal", stringResource(R.string.nav_amal), Icons.Filled.Spa),
                    Triple("quran", stringResource(R.string.nav_quran), Icons.Filled.MenuBook),
                    Triple("money", stringResource(R.string.nav_money), Icons.Filled.AccountBalance),
                    Triple("more", stringResource(R.string.nav_more), Icons.Filled.MoreHoriz)
                )
                items.forEach { (route, label, icon) ->
                    val selected = when (route) {
                        "home" -> currentBase == "home"
                        "amal" -> currentBase in setOf("amal", "prayer", "dhikr", "nafl", "fasting", "my_amals", "add_amal", "tasbih", "ruqyah", "targets_calendar")
                        "quran" -> currentBase in setOf("quran", "quran_read", "quran_khatam", "quran_amal")
                        "money" -> currentBase == "money"
                        "more" -> currentBase in setOf("more", "settings", "settings_home", "settings_quick_icons", "settings_page_display", "settings_report_template", "reports", "pro_report", "notes", "tasks", "habits", "focus", "goals", "stats", "zakat", "backup", "update", "categories", "prayer_times", "notifications")
                        else -> false
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navigate(route) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = NoorColors.SoftGold.copy(alpha = 0.35f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            // Spring-based screen transition (gated by the animations toggle:
            // off means an instant switch, no motion).
            if (animationsOn) {
                AnimatedContent(
                    targetState = currentBase,
                    transitionSpec = {
                        (fadeIn(animationSpec = tween(250)) +
                            slideInHorizontally(
                                animationSpec = spring(
                                    stiffness = Spring.StiffnessMediumLow,
                                    dampingRatio = Spring.DampingRatioMediumBouncy
                                )
                            ) { it / 6 }) togetherWith
                            (fadeOut(animationSpec = tween(200)) +
                                slideOutHorizontally(animationSpec = tween(200)) { -it / 6 })
                    },
                    label = "screenTransition"
                ) { base ->
                    CurrentScreen(ui = ui, currentBase = base, currentRoute = currentRoute)
                }
            } else {
                CurrentScreen(ui = ui, currentBase = currentBase, currentRoute = currentRoute)
            }
        }
    }
}

/**
 * The destination for a route. Every Home destination (Quick Access tiles,
 * bottom nav, circles, "রিপোর্ট →") routes through here; each branch is a
 * plain composable call, so no branch can throw on navigation.
 */
@Composable
private fun CurrentScreen(ui: NoorUi, currentBase: String, currentRoute: String) {
    when (currentBase) {
        "home" -> HomeScreen(ui)
        // 1.0.7: "amal" is now the list of ALL amals; the 5-waqt tracker
        // lives under "prayer" only.
        "amal" -> AmalListScreen(ui)
        "prayer" -> PrayerScreen(ui)
        "ruqyah" -> RuqyahScreen(ui)
        "dhikr" -> DhikrScreen(ui)
        "nafl" -> NaflScreen(ui)
        "quran" -> QuranScreen(ui)
        // 1.1.3 (I): "তিলাওয়াত শুরু করুন" opens the reader directly at
        // the "next ayah to read" pointer.
        "quran_read" -> QuranScreen(ui, startReading = true)
        // 1.1.4 (B): notification deep-links open the Quran screen on
        // the Khatam / Amal tab.
        "quran_khatam" -> QuranScreen(ui, initialTab = 2)
        "quran_amal" -> QuranScreen(ui, initialTab = 1)
        "notifications" -> NotificationsScreen(ui)
        // 1.1.3 (C): the dedicated "নামাজের সময়" sub-page.
        "prayer_times" -> PrayerTimesScreen(ui)
        "fasting" -> FastingScreen(ui)
        "money" -> MoneyScreen(ui)
        "notes" -> NotesScreen(ui)
        "tasks" -> TasksScreen(ui)
        "habits" -> HabitsScreen(ui)
        "focus" -> FocusScreen(ui)
        "goals" -> GoalsScreen(ui)
        "stats" -> StatsScreen(ui)
        "zakat" -> ZakatScreen(ui)
        "reports" -> ReportsScreen(ui)
        "pro_report" -> ProReportScreen(ui)
        "my_amals" -> MyAmalsScreen(ui)
        "targets_calendar" -> TargetsCalendarScreen(ui)
        "add_amal" -> {
            val editId = currentRoute.substringAfter("edit=", "").ifBlank { null }
            AddAmalScreen(ui, editId = editId)
        }
        "tasbih" -> TasbihScreen(ui, entryId = currentRoute.substringAfter("/"))
        "tasbih_first" -> TasbihFirstScreen(ui)
        "settings" -> SettingsScreen(ui)
        "settings_profile" -> ProfileScreen(ui)
        "settings_appearance" -> AppearanceScreen(ui)
        "settings_language" -> LanguageScreen(ui)
        "settings_home" -> HomeArrangeScreen(ui) // 1.1.0 (A): Home customization toggles.
        "settings_quick_icons" -> QuickIconArrangeScreen(ui) // 1.1.3 (G): Quick Access editor.
        "settings_page_display" -> PageDisplayScreen(ui) // 1.1.1: Page & Display.
        "categories" -> CategoriesScreen(ui)
        "settings_timetable" -> TimetableScreen(ui)
        "settings_modules" -> ModuleSettingsScreen(ui)
        "settings_nafl_dhikr" -> NaflDhikrSettingsScreen(ui)
        "settings_pdf" -> PdfSettingsScreen(ui)
        "settings_report_template" -> ReportTemplateScreen(ui) // 1.1.0 (C): global template picker.
        "settings_pin" -> PinScreen(ui)
        "settings_reminders" -> RemindersScreen(ui)
        "backup" -> BackupScreen(ui)
        "update" -> UpdateScreen(ui)
        "settings_data" -> DataScreen(ui)
        "settings_about" -> AboutScreen(ui)
        "more" -> MoreScreen(ui)
        else -> HomeScreen(ui)
    }
}

@Composable
private fun TasbihFirstScreen(ui: NoorUi) {
    val firstId by ui.repo.dhikr.getFirstEntryId().collectAsState(initial = null as String?)
    LaunchedEffect(firstId) {
        if (firstId != null) {
            ui.navigate("tasbih/$firstId")
        }
    }
    // While resolving, show the Dhikr list.
    DhikrScreen(ui)
}
