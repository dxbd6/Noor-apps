package com.noor.apps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.AmalItem
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.RakahCounter
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.profileInitials
import com.noor.apps.ui.common.rememberPrayerTimes
import com.noor.apps.ui.common.QUICK_ICON_DEFS
import com.noor.apps.ui.common.parseQuickIcons
import com.noor.apps.ui.common.prayerNameRes
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Bengali
import com.noor.apps.util.Formatters
import com.noor.apps.util.PrayerCalc
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val SIX_PRAYERS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "tahajjud")

@Composable
fun HomeScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    var date by remember { mutableStateOf(LocalDate.now()) }
    var now by remember { mutableStateOf(LocalTime.now()) }
    var query by remember { mutableStateOf("") }
    var search by remember { mutableStateOf<NoorRepositorySearch?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = LocalTime.now()
        }
    }
    // Silent 7 AM Tahajjud auto-mark (INVENTORY.md §4): runs once per day view.
    LaunchedEffect(date) {
        if (date == LocalDate.now()) {
            ui.repo.autoMarkTahajjudIfNeeded(date.toString())
        }
    }

    val dateStr = date.toString()
    val records by ui.repo.prayer.getRecordsForDate(dateStr).collectAsState(initial = emptyList())
    val dhikrToday by ui.repo.dhikr.getTotalCountForDate(dateStr).collectAsState(initial = 0)
    val dhikrEntries by ui.repo.dhikr.getVisibleEntries().collectAsState(initial = emptyList())
    val dhikrDayCounts by ui.repo.dhikr.getDayCounts(dateStr).collectAsState(initial = emptyList())
    val quranToday by ui.repo.quran.getAyahsForDate(dateStr).collectAsState(initial = 0)
    val homeAmals by ui.repo.amal.getHomeAmals().collectAsState(initial = emptyList())
    val tasks by ui.repo.misc.getTasks().collectAsState(initial = emptyList())
    val habits by ui.repo.misc.getHabits().collectAsState(initial = emptyList())
    val remittance by ui.repo.money.getRemittance().collectAsState(initial = emptyList())
    var fastToday by remember(dateStr) { mutableStateOf<com.noor.apps.data.db.FastRecord?>(null) }
    LaunchedEffect(dateStr) {
        fastToday = ui.repo.fasting.getFast(dateStr)
    }
    // Today's-report chips (INVENTORY.md §1): Khatam plans for the Quran
    // daily target, today's Tahajjud rakah (excludes auto-marked), and
    // today's Sadaqah entries. Habits are counted via their day logs.
    val khatamPlans by ui.repo.quran.getKhatamPlans().collectAsState(initial = emptyList())
    val tahajjudRakah by ui.repo.nafl.getTodayRakah("nafl-tahajjud", dateStr).collectAsState(initial = 0)
    val sadaqahEntries by ui.repo.money.getEntriesByKind("sadaqah").collectAsState(initial = emptyList())
    var habitsDone by remember(dateStr) { mutableStateOf(0) }
    LaunchedEffect(habits, dateStr) {
        habitsDone = habits.count { h -> ui.repo.misc.getHabitLog(h.id, dateStr)?.done == 1 }
    }
    val profileName by ui.settings.flow(SettingsStore.PROFILE_NAME, "").collectAsState(initial = "")
    // 1.1.3 (G/H): the user's chosen Quick Access icons (saved pref) and
    // the counts behind the Notes / Nafl / Goals tiles.
    val quickIconsStored by ui.settings.quickIconsFlow.collectAsState(initial = "")
    val notes by ui.repo.notes.getNotes().collectAsState(initial = emptyList())
    val naflPrayers by ui.repo.nafl.getVisiblePrayers().collectAsState(initial = emptyList())
    val goals by ui.repo.misc.getGoals().collectAsState(initial = emptyList())
    // 1.1.0 (A): Home section visibility — Settings → হোম সাজান. Every
    // section defaults to shown; a hidden section is simply not composed.
    // (1.1.3 (A): the waqt + categories toggles are gone — the waqt card
    // lives in the "নামাজের সময়" sub-page and categories in More.)
    val showStories by ui.settings.homeShowStoriesFlow.collectAsState(initial = true)
    val showFeed by ui.settings.homeShowFeedFlow.collectAsState(initial = true)
    val showQuickAccess by ui.settings.homeShowQuickAccessFlow.collectAsState(initial = true)
    val showMyAmals by ui.settings.homeShowMyAmalsFlow.collectAsState(initial = true)
    // 1.1.1 (Page & Display): refresh interval, Jumu'ah mode, dhikr
    // banner — all saved prefs, applied at once. (Artwork + weather
    // effect + location moved with the waqt card to the sub-page.)
    val refreshHours by ui.settings.pageRefreshHoursFlow.collectAsState(initial = "24")
    val jumuahMode by ui.settings.pageJumuahFlow.collectAsState(initial = true)
    val dhikrBannerOn by ui.settings.pageDhikrBannerFlow.collectAsState(initial = true)
    // Auto-refresh (1.1.1): the waqt times re-fetch on this interval.
    // The live countdown still ticks every second — only the underlying
    // recompute follows the interval.
    var refreshKey by remember { mutableStateOf(0) }
    val refreshHoursInt = refreshHours.toIntOrNull()?.takeIf { it in setOf(1, 6, 12, 24) } ?: 24
    LaunchedEffect(refreshHoursInt) {
        while (true) {
            delay(refreshHoursInt * 3_600_000L)
            refreshKey++
        }
    }
    // 1.0.7: prayer bottom sheet — which waqt (if any) is being marked.
    var sheetPrayer by remember { mutableStateOf<String?>(null) }

    val times = key(refreshKey) { rememberPrayerTimes(ui.settings, date) }
    val nextFajrMinutes = remember(times, date) {
        // Tomorrow's Fajr for the Isha window end; falls back to today's Fajr.
        if (times != null) PrayerCalc.hourToMinutes(times.fajr) else null
    }
    // 1.0.8 (pro): the current waqt, shared by the waqt card (gold badge)
    // and the prayer circles (gold ring on the current waqt).
    val nowMinutes = now.hour * 60 + now.minute
    val currentWaqt = remember(times, nowMinutes, nextFajrMinutes) {
        if (times != null) {
            PrayerCalc.currentWaqt(times, nowMinutes, nextFajrMinutes ?: PrayerCalc.hourToMinutes(times.fajr))
        } else null
    }

    // Hoisted live numbers — shared by the stories row, the feed cards and
    // the today's-report card below.
    // 1.0.7: "alone" (একা) counts as prayed too.
    val doneCount = records.count {
        it.fardOption == "jamat" || it.fardOption == "takbir" || it.fardOption == "alone"
    }
    val khatamTarget = (khatamPlans.firstOrNull()?.dailyTarget ?: 208).coerceAtLeast(1)
    val dhikrTargetSum = dhikrEntries.sumOf { it.target }.coerceAtLeast(1)
    val dhikrCountsByEntry = remember(dhikrDayCounts) {
        dhikrDayCounts.associate { it.entryId to it.count }
    }
    val fastStatus = when (fastToday?.status) {
        "kept" -> stringResource(R.string.fasting_kept)
        "broken" -> stringResource(R.string.fasting_broken)
        "not_kept" -> stringResource(R.string.fasting_not_kept)
        else -> stringResource(R.string.not_done)
    }

    val scroll = rememberScrollState()
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // ---- Pro header (1.0.8): gradient emerald card with greeting,
        // live clock and the 3-line date bar (with navigation) inside.
        // Same data and actions as before — only the presentation is new.
        val hour = now.hour
        val greeting = when {
            hour < 12 -> stringResource(R.string.greeting_morning)
            hour < 15 -> stringResource(R.string.greeting_afternoon)
            hour < 18 -> stringResource(R.string.greeting_evening)
            else -> stringResource(R.string.greeting_night)
        }
        // ---- 1.1.3 (combined timing header): the greeting card, the live
        // clock, the waqt countdown and the sunrise/sunset chips are ONE
        // card now — the user asked for the three timing displays to
        // become one. The greeting sits on its OWN line (the 1.1.1
        // screenshot cut "আসসালামু আলাই..." off beside the clock); the
        // clock shares a line with the time-of-day greeting instead. The
        // CURRENT waqt keeps its icon (box tile, gold border) + countdown
        // here; every other prayer time lives in the "নামাজের সময়"
        // sub-page — tapping the waqt block opens it. The full sun-arc +
        // timetable moved there too (item C). The weekday + Hijri +
        // Bengali date block lives in that sub-page as well.
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        listOf(NoorColors.DeepEmerald, NoorColors.EmeraldMid, Color(0xFF0B5C46))
                    )
                )
                .padding(16.dp)
        ) {
            Column {
                // Greeting on its own line — never truncated beside the clock.
                Text(
                    if (profileName.isNotBlank()) {
                        "${stringResource(R.string.greeting_salam)}, $profileName"
                    } else {
                        stringResource(R.string.greeting_salam)
                    },
                    color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, softWrap = true
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(greeting, color = NoorColors.GoldSoft, fontSize = 13.sp)
                    Text(
                        Formatters.clockWithSeconds(now, ui.use24h, ui.bnDigits),
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White,
                        maxLines = 1
                    )
                }
                // Current waqt block — only when times are set. Tap it to
                // open the "নামাজের সময়" sub-page with the full timetable.
                if (times != null && currentWaqt != null) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .clickable { ui.navigate("prayer_times") }
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Current prayer icon — box tile with gold border.
                            Box(
                                Modifier.size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NoorColors.SoftGold)
                                    .border(2.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    stringResource(prayerNameRes(currentWaqt.nameKey)).take(1),
                                    color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold, fontSize = 20.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(prayerNameRes(currentWaqt.nameKey)),
                                    color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                val started = currentWaqt.elapsed > 0
                                val remainingSeconds = if (started) {
                                    (currentWaqt.endMinutes - nowMinutes) * 60 - now.second
                                } else 0
                                val untilSeconds = if (!started) {
                                    (currentWaqt.startMinutes - nowMinutes) * 60 - now.second
                                } else 0
                                Text(
                                    stringResource(
                                        if (started) R.string.home_waqt_ends_in
                                        else R.string.home_waqt_starts_in
                                    ),
                                    color = NoorColors.GoldSoft, fontSize = 12.sp,
                                    maxLines = 1
                                )
                                Text(
                                    Formatters.duration(
                                        (if (started) remainingSeconds else untilSeconds)
                                            .coerceAtLeast(0) * 1000L,
                                        ui.bnDigits
                                    ),
                                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Text("›", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Sunrise / sunset inside the same card.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            stringResource(R.string.sunrise) to times.sunrise,
                            stringResource(R.string.sunset) to times.sunset
                        ).forEach { (label, hour) ->
                            Box(
                                Modifier.weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "$label ${Formatters.clockTime(PrayerCalc.formatHour(hour), ui.use24h, ui.bnDigits)}",
                                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    // No times set yet — point at the timetable settings.
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.timetable),
                        color = NoorColors.GoldSoft, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        modifier = Modifier.clickable { ui.navigate("settings_timetable") }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { date = date.minusDays(1) }) {
                        Text("‹", fontSize = 28.sp, color = Color.White)
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        // Weekday + Gregorian date in Bengali when Bengali
                        // digits are on, else English. The full Hijri +
                        // Bengali date block lives in the "নামাজের সময়"
                        // sub-page now.
                        val dateLine = if (ui.bnDigits) {
                            "${Bengali.banglaWeekday(date)}, ${Bengali.gregorianDateLineBn(date)}"
                        } else {
                            Bengali.englishDateLine(date)
                        }
                        Text(
                            dateLine, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold, color = Color.White,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        if (date != LocalDate.now()) {
                            Text(
                                stringResource(R.string.today),
                                color = NoorColors.SoftGold,
                                modifier = Modifier.clickable { date = LocalDate.now() }
                            )
                        }
                    }
                    IconButton(onClick = { date = date.plusDays(1) }) {
                        Text("›", fontSize = 28.sp, color = Color.White)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // 1.1.1 (Page & Display): Jumu'ah card — Fridays only, display
        // ONLY. Friday still counts under Dhuhr in the prayer tracker;
        // this card creates NO separate Jumu'ah entry and changes NO
        // rakah accounting. Today only (navigating to another date
        // must not show today's reminder).
        val isToday = date == LocalDate.now()
        if (jumuahMode && isToday && date.dayOfWeek == DayOfWeek.FRIDAY) {
            NoorCard(goldBorder = true) {
                Text(
                    stringResource(R.string.jumuah_title),
                    fontWeight = FontWeight.Bold, fontSize = 18.sp, color = NoorColors.DeepEmerald
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.jumuah_sub),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { ui.navigate("prayer") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.jumuah_open), fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(12.dp))
        }

        // 1.1.1 (Page & Display): active dhikr banner — only during the
        // real morning window (Fajr → sunrise) and evening window
        // (Asr → Maghrib), today only. It contains NO dua text; it only
        // opens the user's own Dhikr page.
        if (dhikrBannerOn && isToday && times != null) {
            val fajrMin = PrayerCalc.hourToMinutes(times.fajr)
            val sunriseMin = PrayerCalc.hourToMinutes(times.sunrise)
            val asrMin = PrayerCalc.hourToMinutes(times.asr)
            val maghribMin = PrayerCalc.hourToMinutes(times.maghrib)
            val window: String? = when (nowMinutes) {
                in fajrMin until sunriseMin -> "morning"
                in asrMin until maghribMin -> "evening"
                else -> null
            }
            if (window != null) {
                val startMin = if (window == "morning") fajrMin else asrMin
                val endMin = if (window == "morning") sunriseMin else maghribMin
                val startClock = Formatters.clockTime(
                    LocalTime.of(startMin / 60, startMin % 60), ui.use24h, ui.bnDigits
                )
                val endClock = Formatters.clockTime(
                    LocalTime.of(endMin / 60, endMin % 60), ui.use24h, ui.bnDigits
                )
                NoorCard(onClick = { ui.navigate("dhikr") }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        // 1.1.3 (F): box-shaped icon tile, like the others.
                        Box(
                            Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFDF3E3)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.dhikr_title).take(1),
                                color = Color(0xFFB07D2B), fontWeight = FontWeight.Bold, fontSize = 18.sp
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(
                                    if (window == "morning") R.string.dhikr_banner_morning
                                    else R.string.dhikr_banner_evening
                                ),
                                fontWeight = FontWeight.Bold, fontSize = 15.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "$startClock – $endClock · ${stringResource(R.string.dhikr_banner_sub)}",
                                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        // ---- Composer bar (Facebook-style, 1.0.6) ----
        // Avatar + "আজ কী আমল করবেন?" pill + green "+" — both open the
        // add-amal form, exactly like the approved sample.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(NoorColors.DeepEmerald),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    profileInitials(profileName),
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.weight(1f).height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { ui.navigate("add_amal") }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    stringResource(R.string.home_composer_hint),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            // 1.1.3 (F): the "+" is a box tile like every other Home icon.
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(NoorColors.DeepEmerald)
                    .clickable { ui.navigate("add_amal") },
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(12.dp))

        // 1.1.0 (A): stories row — hidden when the toggle is off.
        if (showStories) {
        // ---- Stories row: today's amals with LIVE progress (1.0.6) ----
        // First card adds a new amal; each card taps into its module.
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item { StoryAddCard(onClick = { ui.navigate("add_amal") }) }
            item {
                StoryCard(
                    letter = stringResource(R.string.prayer_title).take(1),
                    title = stringResource(R.string.home_story_prayer),
                    subtitle = "${ui.num(doneCount)}/${ui.num(6)}",
                    gradient = Brush.linearGradient(listOf(NoorColors.DeepEmerald, NoorColors.EmeraldMid)),
                    onClick = { ui.navigate("prayer") }
                )
            }
            item {
                StoryCard(
                    letter = stringResource(R.string.prayer_tahajjud).take(1),
                    title = stringResource(R.string.home_story_tahajjud),
                    subtitle = "${ui.num(tahajjudRakah)}/${ui.num(12)}",
                    gradient = Brush.linearGradient(listOf(Color(0xFF3B2F6B), Color(0xFF6B4FA1))),
                    onClick = { ui.navigate("nafl") }
                )
            }
            item {
                StoryCard(
                    letter = stringResource(R.string.dhikr_title).take(1),
                    title = stringResource(R.string.home_story_dhikr),
                    subtitle = "${ui.num(dhikrToday)} ${stringResource(R.string.unit_times)}",
                    gradient = Brush.linearGradient(listOf(Color(0xFF8A6D1B), NoorColors.SoftGold)),
                    onClick = { ui.navigate("dhikr") }
                )
            }
            item {
                StoryCard(
                    letter = stringResource(R.string.quran_title).take(1),
                    title = stringResource(R.string.home_story_quran),
                    subtitle = "${ui.num(quranToday)}/${ui.num(khatamTarget)}",
                    gradient = Brush.linearGradient(listOf(Color(0xFF0B4F5C), Color(0xFF1B8A7A))),
                    // 1.1.3 (I): today's tilawat card opens the reader at
                    // the "next ayah to read" pointer, like the feed button.
                    onClick = { ui.navigate("quran_read") }
                )
            }
            item {
                StoryCard(
                    letter = stringResource(R.string.fasting_title).take(1),
                    title = stringResource(R.string.home_story_fasting),
                    subtitle = fastStatus,
                    gradient = Brush.linearGradient(listOf(Color(0xFF14532D), NoorColors.PrayedGreen)),
                    onClick = { ui.navigate("fasting") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        }

        // 1.1.0 (A): feed cards (prayer + dhikr + quran posts + today's
        // report) — hidden as one group when the toggle is off.
        // 1.1.3 (C): the sun-arc waqt card + prayer timetable moved to
        // the "নামাজের সময়" sub-page; the combined timing header above
        // is Home's only timing display now.
        if (showFeed) {

        // ---- FEED: today's prayer post (with the 6 tappable circles) ----
        NoorAnimatedEnter(60, ui.animationsOn) {
            NoorCard(flat = true) {
                // 1.0.8 (pro): gold progress ring beside the header.
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.weight(1f)) {
                        FeedHeader(
                            letter = stringResource(R.string.prayer_title).take(1),
                            iconBg = NoorColors.SurfaceWarm,
                            iconFg = NoorColors.DeepEmerald,
                            title = stringResource(R.string.home_today_prayer),
                            subtitle = "${stringResource(R.string.today)} · ${ui.num(doneCount)}/${ui.num(6)}",
                            onClick = { ui.navigate("prayer") }
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    ProgressRing(
                        progress = doneCount / 6f,
                        size = 56.dp,
                        stroke = 6.dp,
                        color = NoorColors.SoftGold,
                        animated = ui.animationsOn
                    ) {
                        Text(
                            "${ui.num(doneCount)}/${ui.num(6)}",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // The 6 prayer circles. 1.0.7: tapping a waqt circle marks
                // it INLINE via a bottom sheet on Home (জামাতে/একা/ক্বাযা)
                // and never navigates away; Tahajjud opens the Nafl
                // screen. Sized to fit inside the card at 360dp with
                // equal-weight columns so nothing can overflow.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SIX_PRAYERS.forEach { key ->
                        val rec = records.firstOrNull { it.prayer == key }
                        val color = when (rec?.fardOption) {
                            "jamat", "takbir", "alone" -> NoorColors.PrayedGreen
                            "qaza" -> NoorColors.NotPrayedRed
                            "not_prayed" -> NoorColors.NotPrayedRed.copy(alpha = 0.55f)
                            else -> NoorColors.Border
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f).clickable {
                                if (key == "tahajjud") ui.navigate("nafl")
                                else sheetPrayer = key
                            }
                        ) {
                            // 1.0.8 (pro): gold ring on the CURRENT waqt.
                            val isCurrent = currentWaqt?.nameKey == key
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(color)
                                    .then(
                                        if (isCurrent) Modifier.border(
                                            2.5.dp, NoorColors.SoftGold, CircleShape
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    stringResource(prayerNameRes(key)).take(1),
                                    color = if (rec == null) NoorColors.DeepEmerald else Color.White,
                                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(prayerNameRes(key)), fontSize = 10.sp,
                                maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { ui.navigate("reports") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.report_link)) }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- FEED: today's dhikr post ----
        NoorAnimatedEnter(120, ui.animationsOn) {
            NoorCard(flat = true) {
                FeedHeader(
                    letter = stringResource(R.string.dhikr_title).take(1),
                    iconBg = Color(0xFFFDF3E3),
                    iconFg = Color(0xFFB07D2B),
                    title = stringResource(R.string.home_today_dhikr),
                    subtitle = "${stringResource(R.string.dhikr_today)}: ${ui.num(dhikrToday)}",
                    onClick = { ui.navigate("dhikr") }
                )
                Spacer(Modifier.height(10.dp))
                val topEntries = dhikrEntries.take(3)
                if (topEntries.isEmpty()) {
                    Text(
                        stringResource(R.string.no_data), fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // 1.0.9 (B): serial numbers on the top-3 Dhikr rows.
                    topEntries.forEachIndexed { idx, entry ->
                        val count = dhikrCountsByEntry[entry.id] ?: 0
                        val target = entry.target.coerceAtLeast(1)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SerialBadge(idx + 1, ui.bnDigits)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                entry.name, fontSize = 13.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${ui.num(count)}/${ui.num(entry.target)}",
                                fontSize = 13.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (count.toFloat() / target).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = NoorColors.DeepEmerald,
                            trackColor = NoorColors.Border
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Text(
                    "${stringResource(R.string.dhikr_today)}: ${ui.num(dhikrToday)} / ${ui.num(dhikrTargetSum)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { ui.navigate("tasbih_first") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.tasbih_open)) }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- FEED: today's quran post ----
        NoorAnimatedEnter(180, ui.animationsOn) {
            NoorCard(flat = true) {
                FeedHeader(
                    letter = stringResource(R.string.quran_title).take(1),
                    iconBg = Color(0xFFE9EEF7),
                    iconFg = Color(0xFF3B5B9E),
                    title = stringResource(R.string.home_today_quran),
                    subtitle = "${stringResource(R.string.quran_today)}: ${ui.num(quranToday)} / ${ui.num(khatamTarget)}",
                    onClick = { ui.navigate("quran") }
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { (quranToday.toFloat() / khatamTarget).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = NoorColors.DeepEmerald,
                    trackColor = NoorColors.Border
                )
                Spacer(Modifier.height(10.dp))
                // 1.1.3 (I): "তিলাওয়াত শুরু করুন" opens the reader
                // DIRECTLY at the "next ayah to read" pointer — the old
                // button only opened the Quran list, so tapping it never
                // started the reading.
                OutlinedButton(
                    onClick = { ui.navigate("quran_read") },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.quran_start_tilawat)) }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Today's report (small simple box, multi-chip average %) ----
        // INVENTORY.md §1: 7 chips — prayer, habits, Quran, Tahajjud,
        // dhikr, fasting, sadaqah. Zero chips count as 0 (never dropped);
        // Quran's denominator is the Khatam daily target (default 208).
        val prayerPct = doneCount * 100 / 6
        val habitsPct = if (habits.isEmpty()) 0 else habitsDone * 100 / habits.size
        val quranPct = (quranToday * 100 / khatamTarget).coerceAtMost(100)
        val tahajjudPct = (tahajjudRakah * 100 / 12).coerceAtMost(100)
        val dhikrPct = (dhikrToday * 100 / dhikrTargetSum).coerceAtMost(100)
        val fastPct = if (fastToday?.status == "kept") 100 else 0
        val sadaqahPct = if (sadaqahEntries.any { it.date == dateStr }) 100 else 0
        val avgPct = listOf(prayerPct, habitsPct, quranPct, tahajjudPct, dhikrPct, fastPct, sadaqahPct).average().toInt()
        NoorCard(flat = true) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.today_report), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        "${ui.num(avgPct)}%",
                        fontSize = 28.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald
                    )
                }
                Text(
                    stringResource(R.string.report_link),
                    color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { ui.navigate("reports") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        }

        // ---- Global search ----
        OutlinedTextField(
            value = query,
            onValueChange = { q ->
                query = q
                if (q.isBlank()) search = null else scope.launch {
                    val r = ui.repo.searchAll(q)
                    search = NoorRepositorySearch(r.notes.size, r.tasks.size, r.dhikr.size)
                }
            },
            label = { Text(stringResource(R.string.search_hint_home)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        search?.let { s ->
            Spacer(Modifier.height(8.dp))
            Text(
                "${stringResource(R.string.search_results)}: ${stringResource(R.string.notes_title)} ${ui.num(s.notes)} · ${stringResource(R.string.tasks_title)} ${ui.num(s.tasks)} · ${stringResource(R.string.dhikr_title)} ${ui.num(s.dhikr)}",
                fontSize = 13.sp
            )
            if (s.notes == 0 && s.tasks == 0 && s.dhikr == 0) {
                Text(stringResource(R.string.no_results), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))

        // 1.1.0 (A) + 1.1.1 (B): Quick Access tiles — hidden when the
        // toggle is off. 1.1.3 (F): every tile is a box (ঘরের আকারে) —
        // soft 3D depth from the card, a rounded-square icon tile, full
        // label with word wrapping, good contrast. 1.1.3 (G): the tiles
        // come from the user's saved Quick Access set (editor in
        // "হোম সাজান"); (H) Notes is a tile now. Rows are plain chunked
        // rows (not a capped lazy grid) so every chosen tile is always
        // visible — no inner scroll, nothing clipped. Serial badges kept
        // (1.0.9). The "হোম এডিট" button opens Settings → হোম সাজান.
        if (showQuickAccess) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { SectionTitle(stringResource(R.string.quick_access)) }
            OutlinedButton(
                onClick = { ui.navigate("settings_home") },
                modifier = Modifier.heightIn(min = 40.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) { Text(stringResource(R.string.home_edit), fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
        val thisMonth = remittance.filter { it.date.startsWith(dateStr.substring(0, 7)) }
        val tasksDone = tasks.count { it.done == 1 }
        val notesActive = notes.count { it.archived == 0 && it.trashed == 0 }
        val visibleKeys = parseQuickIcons(quickIconsStored)
        val tiles = visibleKeys.mapNotNull { key ->
            val def = QUICK_ICON_DEFS.firstOrNull { it.key == key } ?: return@mapNotNull null
            val sub = when (key) {
                "prayer" -> currentWaqt?.let { stringResource(prayerNameRes(it.nameKey)) }
                    ?: stringResource(R.string.amal_sub_prayer)
                "nafl" -> "${stringResource(R.string.prayer_tahajjud)}: ${ui.num(tahajjudRakah)}/${ui.num(12)}"
                "tasbih" -> stringResource(R.string.tasbih_open)
                "dhikr" -> "${stringResource(R.string.dhikr_today)}: ${ui.num(dhikrToday)}"
                "quran" -> "${stringResource(R.string.quran_today)}: ${ui.num(quranToday)}"
                "fasting" -> fastStatus
                "money" -> "${stringResource(R.string.money_this_month)}: ${ui.money(thisMonth.sumOf { it.amount })}"
                "notes" -> "${ui.num(notesActive)} ${stringResource(R.string.notes_title)}"
                "tasks" -> "${stringResource(R.string.tasks_done_label)}: ${ui.num(tasksDone)}/${ui.num(tasks.size)}"
                "habits" -> "${stringResource(R.string.habits_done_label)}: ${ui.num(habits.size)}"
                "focus" -> stringResource(R.string.amal_sub_focus)
                "goals" -> "${ui.num(goals.size)} ${stringResource(R.string.goals_title)}"
                "stats" -> stringResource(R.string.amal_sub_stats)
                "reports" -> stringResource(R.string.today_report)
                "zakat" -> stringResource(R.string.amal_sub_zakat)
                "ruqyah" -> stringResource(R.string.amal_sub_ruqyah)
                else -> ""
            }
            QuickTile(stringResource(def.titleRes), sub, def.route, def.actionRes, def.bg, def.fg)
        }
        // 1.0.9 (B): serial numbers on the Quick Access tiles.
        tiles.withIndex().chunked(3).forEach { rowTiles ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowTiles.forEach { (idx, tile) ->
                    Box(Modifier.weight(1f)) {
                        NoorCard(onClick = { ui.navigate(tile.route) }) {
                            Box(Modifier.fillMaxWidth()) {
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(tile.bg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            tile.title.take(1), color = tile.fg,
                                            fontWeight = FontWeight.Bold, fontSize = 18.sp
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        tile.title, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                        maxLines = 2, softWrap = true, overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        tile.sub, fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = { ui.navigate(tile.route) },
                                        modifier = Modifier.height(32.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                    ) { Text(stringResource(tile.actionRes), fontSize = 12.sp) }
                                }
                                // Small serial badge in the top-start corner.
                                SerialBadge(idx + 1, ui.bnDigits, size = 22.dp, fontSize = 10.sp)
                            }
                        }
                    }
                }
                repeat(3 - rowTiles.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(4.dp))
        }

        // ---- My Amals (Home cards) ----
        if (showMyAmals && homeAmals.isNotEmpty()) {
            SectionTitle(stringResource(R.string.my_amals_title))
            homeAmals.forEachIndexed { idx, amal ->
                HomeAmalCard(ui, amal, dateStr, idx + 1)
                Spacer(Modifier.height(8.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    // ---- Prayer bottom sheet (1.0.7): mark a waqt inline, stay on Home.
    sheetPrayer?.let { key ->
        PrayerMarkSheet(
            ui = ui, dateStr = dateStr, prayerKey = key,
            onDismiss = { sheetPrayer = null },
            onOpenTracker = { sheetPrayer = null; ui.navigate("prayer") }
        )
    }
}

/**
 * 1.0.7: mark one waqt prayer inline on Home (জামাতে/একা/ক্বাযা/পড়া
 * হয়নি). Saving locks the record — the same rule as the tracker
 * screen — so an already-saved prayer shows its saved state here and
 * can only be changed from the tracker.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrayerMarkSheet(
    ui: NoorUi,
    dateStr: String,
    prayerKey: String,
    onDismiss: () -> Unit,
    onOpenTracker: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val records by ui.repo.prayer.getRecordsForDate(dateStr).collectAsState(initial = emptyList())
    val rec = records.firstOrNull { it.prayer == prayerKey }
    var option by remember(rec) { mutableStateOf(rec?.fardOption ?: "") }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                stringResource(prayerNameRes(prayerKey)),
                fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            if (rec?.locked == true) {
                Text(
                    stringResource(R.string.already_saved),
                    fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        stringResource(R.string.how_jamat) to "jamat",
                        stringResource(R.string.how_alone) to "alone",
                        stringResource(R.string.how_qaza) to "qaza",
                        stringResource(R.string.how_not_prayed) to "not_prayed"
                    ).forEach { (label, value) ->
                        FilterChip(
                            selected = option == value,
                            onClick = { option = value },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            if (option.isNotBlank()) {
                                ui.repo.savePrayerRecord(dateStr, prayerKey, option, false, false, emptyMap())
                            }
                            onDismiss()
                        }
                    },
                    enabled = option.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                ) { Text(stringResource(R.string.save_record), fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onOpenTracker, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.prayer_mark_details))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** Facebook-style post header: box icon tile + bold title + grey subtitle; whole row taps into the module. */
@Composable
private fun FeedHeader(
    letter: String,
    iconBg: Color,
    iconFg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 1.1.3 (F): box-shaped icon tile (ঘরের আকারে), not a circle.
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Text(letter, color = iconFg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Facebook-stories-style card for one of today's amals, with live progress. */
@Composable
private fun StoryCard(
    letter: String,
    title: String,
    subtitle: String,
    gradient: Brush,
    onClick: () -> Unit
) {
    // 1.1.3 (F): box tile with soft 3D depth (shadow) and a box-shaped
    // letter badge — consistent with the Quick Access tiles.
    Box(
        Modifier.size(width = 104.dp, height = 148.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(gradient)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                    .border(BorderStroke(2.dp, NoorColors.SoftGold), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(letter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Column {
                Text(
                    title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle, color = Color.White.copy(alpha = 0.9f), fontSize = 11.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** First story card: "+ আমল যোগ করুন" — opens the add-amal form. */
@Composable
private fun StoryAddCard(onClick: () -> Unit) {
    // 1.1.3 (F): same box-tile language as the story cards (shadow +
    // box-shaped "+" badge).
    Box(
        Modifier.size(width = 104.dp, height = 148.dp)
            .shadow(4.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(BorderStroke(1.5.dp, NoorColors.SoftGold), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(NoorColors.DeepEmerald),
                contentAlignment = Alignment.Center
            ) {
                Text("+", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            Text(
                stringResource(R.string.home_add_amal_card),
                fontWeight = FontWeight.Bold, fontSize = 13.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
        }
    }
}


/** One Quick Access tile: title, live subtitle, route, action verb and icon tints. */
private data class QuickTile(
    val title: String,
    val sub: String,
    val route: String,
    val actionRes: Int,
    val bg: Color,
    val fg: Color
)

private data class NoorRepositorySearch(val notes: Int, val tasks: Int, val dhikr: Int)

@Composable
private fun HomeAmalCard(ui: NoorUi, amal: AmalItem, dateStr: String, serial: Int = 0) {
    val scope = rememberCoroutineScope()
    var count by remember { mutableStateOf(0) }
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(amal.id, dateStr) {
        val p = ui.repo.amal.getDayProgress(amal.id, dateStr)
        count = p?.count ?: 0
        done = (p?.done ?: 0) == 1
    }
    // 1.0.9 (A): prayer-type amals with a rakah target show the BIG rakah
    // counter; their "+" counts RAKAH (per-session rakah, else 1), never
    // countPerSession. Rakah and session accounting stay strictly separate.
    val isPrayerAmal = amal.amalType == "prayer" || amal.amalType == "nafl"
    val hasRakahTarget = isPrayerAmal && (amal.dailyTarget > 0 || amal.rakah > 0)
    val rakahStep = amal.rakah.coerceAtLeast(1)
    NoorCard(onClick = { ui.navigate("add_amal") }) {
        if (hasRakahTarget) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SerialBadge(serial, ui.bnDigits)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        amal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    if (amal.totalTarget > 0) {
                        Text(
                            "${stringResource(R.string.amal_total_target)}: ${ui.num(amal.totalTarget)} ${stringResource(R.string.rakah)}",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            RakahCounter(
                prayed = count,
                target = amal.dailyTarget,
                perTap = rakahStep,
                ui = ui,
                onAdd = { step ->
                    scope.launch { count = ui.repo.countAmal(amal.id, dateStr, step) }
                },
                onSubtract = { step ->
                    scope.launch { count = ui.repo.countAmal(amal.id, dateStr, -step) }
                }
            )
            return@NoorCard
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SerialBadge(serial, ui.bnDigits)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(amal.title, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (amal.dailyTarget > 0) {
                    Text(
                        "${stringResource(R.string.amal_daily_target)}: ${ui.num(count)}/${ui.num(amal.dailyTarget)}",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (amal.totalTarget > 0) {
                    Text(
                        "${stringResource(R.string.amal_total_target)}: ${ui.num(amal.totalTarget)}",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (amal.amalType == "dhikr") {
                IconButton(
                    onClick = {
                        scope.launch {
                            count = ui.repo.countAmal(amal.id, dateStr, amal.countPerSession.coerceAtLeast(1))
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(NoorColors.SoftGold)
                ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            } else {
                IconButton(
                    onClick = {
                        scope.launch {
                            val next = !done
                            ui.repo.tickAmalDone(amal.id, dateStr, next)
                            done = next
                        }
                    },
                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                        .background(if (done) NoorColors.PrayedGreen else NoorColors.Border)
                ) { Text(if (done) "✓" else "", fontSize = 20.sp, color = Color.White) }
            }
        }
    }
}
