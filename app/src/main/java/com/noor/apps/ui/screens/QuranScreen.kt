package com.noor.apps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.QuranData
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.KhatamPlan
import com.noor.apps.data.db.QuranAmalPlan
import com.noor.apps.data.db.QuranSession
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.DatePickerField
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorAnimatedEnter
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.SummaryCard
import com.noor.apps.ui.common.TimePickerField
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Bengali
import com.noor.apps.util.Formatters
import com.noor.apps.util.PdfHelper
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TOTAL_AYAHS = 6236

/**
 * 1.1.2 (3): ONE "next ayah to read" pointer, derived from the saved
 * tilawat sessions — the next ayah after the furthest-read saved
 * session (forward-only by construction: the max over all sessions, so
 * re-reading an earlier surah later never moves the pointer backwards).
 * The demo stores this pointer server-side (lastSurah/lastAyah); here it
 * is a pure function of the sessions, which is equivalent because the
 * APK has no move-the-pointer-by-navigation action — the pointer only
 * advances when a session is saved. Progress stays honest: it counts
 * only saved sessions, never the pointer alone.
 *
 * lastSurah/lastAyah = the last READ ayah (pointer − 1); null when no
 * session has ever been saved. complete = the furthest session reached
 * the last ayah of surah 114 (pointer wraps back to 1:1).
 */
private data class QuranPointer(
    val nextSurah: Int,
    val nextAyah: Int,
    val lastSurah: Int?,
    val lastAyah: Int?,
    val complete: Boolean
)

private fun quranPointer(
    sessions: List<QuranSession>,
    surahs: List<QuranData.Surah>
): QuranPointer {
    if (sessions.isEmpty()) return QuranPointer(1, 1, null, null, false)
    var maxIdx = 0
    var maxEnd: Pair<Int, Int>? = null
    for (s in sessions) {
        val idx = QuranData.idxOf(surahs, s.surah, s.endAyah)
        if (idx > maxIdx) {
            maxIdx = idx
            maxEnd = s.surah to s.endAyah
        }
    }
    val end = maxEnd ?: return QuranPointer(1, 1, null, null, false)
    return if (maxIdx >= TOTAL_AYAHS) {
        // Read to the very end: the Khatam is complete and the next read
        // starts again at 1:1; the last read stays 114:last.
        QuranPointer(1, 1, end.first, end.second, true)
    } else {
        // Rollover is automatic: Al-Kawthar 3/3 → next is 109:1, because
        // the absolute index + 1 lands in the next surah.
        val (ns, na) = QuranData.posOf(surahs, maxIdx + 1)
        QuranPointer(ns, na, end.first, end.second, false)
    }
}

/** 1.1.4 (D): parse the manual pointer override ("surah:ayah") or null. */
private fun parseManualPointer(raw: String): Pair<Int, Int>? {
    val parts = raw.split(":")
    if (parts.size != 2) return null
    val s = parts[0].toIntOrNull() ?: return null
    val a = parts[1].toIntOrNull() ?: return null
    if (s !in 1..114 || a < 1) return null
    return s to a
}

/** 1.1.4 (C): one stat tile of the redesigned progress card. */
@Composable
private fun QuranStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            color = NoorColors.DeepEmerald, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        Text(
            label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }
}

/** Surah display name: Bengali in Bengali mode, transliteration in English mode. */
private fun surahDisplayName(lang: String, surahId: Int): String {
    val meta = QuranData.META.getOrNull(surahId - 1) ?: return surahId.toString()
    return if (lang == "bn") meta.bangla else meta.transliteration
}

@Composable
fun QuranScreen(ui: NoorUi, startReading: Boolean = false, initialTab: Int = 0) {
    val context = LocalContext.current
    var tab by remember(initialTab) { mutableStateOf(initialTab) } // 0 tilawat, 1 amal, 2 khatam, 3 hifz, 4 report
    var readingSurah by remember { mutableStateOf<Int?>(null) }
    var readAyah by remember { mutableStateOf(1) }
    var surahs by remember { mutableStateOf<List<QuranData.Surah>>(emptyList()) }
    // 1.0.2: the Tanzil JSON (1.5 MB, 6,236 verses) was parsed on the MAIN
    // thread here — a 1–3 s freeze on first Quran open per process, and an
    // ANR ("kicked out on tapping Quran") on a slow/busy device. Parse it
    // on IO; the list renders from META meanwhile and the reader waits for
    // the verses (it already handles an empty list).
    LaunchedEffect(Unit) { surahs = withContext(Dispatchers.IO) { QuranData.load(context) } }
    // 1.1.3 (I): the "তিলাওয়াত শুরু করুন" route (from Home) opens the
    // reader DIRECTLY at the "next ayah to read" pointer (1.1.2 item 3).
    // The old behaviour only opened the Tilawat list, so tapping "start
    // tilawat" never started the reading. Fires once per entry; going
    // back lands on the Tilawat tab and does NOT re-trigger.
    val sessions by ui.repo.quran.getSessions().collectAsState(initial = emptyList())
    val pointer = remember(sessions, surahs) { quranPointer(sessions, surahs) }
    // 1.1.4 (D): a manual pointer overrides the session-derived one for
    // the "next read" position (reading position only — progress still
    // counts saved sessions).
    val manualRaw by ui.settings.quranManualPointerFlow.collectAsState(initial = "")
    val manualPointer = remember(manualRaw) { parseManualPointer(manualRaw) }
    var autoOpened by remember { mutableStateOf(false) }
    // 1.1.5: WAIT for the first real Room/DataStore emissions before
    // auto-opening. collectAsState starts from empty placeholders, so
    // the effect used to fire with the empty-sessions pointer (1,1) and
    // open Al-Fatiha even for a user whose next read is Al-Baqarah —
    // autoOpened then blocked the real pointer from ever applying.
    var dataReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        ui.repo.quran.getSessions().first()
        ui.settings.quranManualPointerFlow.first()
        dataReady = true
    }
    LaunchedEffect(startReading, pointer, manualPointer, autoOpened, dataReady) {
        if (startReading && dataReady && !autoOpened) {
            autoOpened = true
            readAyah = manualPointer?.second ?: pointer.nextAyah
            readingSurah = manualPointer?.first ?: pointer.nextSurah
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.quran_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (surahs.isEmpty()) {
            Text(stringResource(R.string.quran_loading), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(8.dp))
        // 1.0.7: the 5 tabs never fit a 360dp row — the Hifz/Report tabs
        // were clipped off-screen and "খতম পরিকল্পনা" wrapped to two
        // lines. Scrollable row + single-line labels fix both.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                stringResource(R.string.quran_tilawat) to 0,
                stringResource(R.string.quran_amal) to 1,
                stringResource(R.string.quran_khatam) to 2,
                stringResource(R.string.quran_hifz) to 3,
                stringResource(R.string.report) to 4
            ).forEach { (label, idx) ->
                FilterChip(
                    selected = tab == idx,
                    onClick = { tab = idx; readingSurah = null },
                    label = { Text(label, fontSize = 12.sp, maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        when {
            readingSurah != null -> QuranReaderView(ui, readingSurah!!, surahs, initialAyah = readAyah) { readingSurah = null }
            tab == 0 -> TilawatList(ui, surahs) { surah, ayah ->
                // 1.1.1 (C): the bookmark "পড়ুন" now jumps to the
                // bookmarked ayah, not just the surah start.
                readAyah = ayah
                readingSurah = surah
            }
            tab == 1 -> QuranAmalTab(ui)
            tab == 2 -> KhatamTab(ui, surahs)
            tab == 3 -> HifzTab(ui)
            tab == 4 -> QuranReportTab(ui, surahs) { surah, ayah ->
                readAyah = ayah
                readingSurah = surah
            }
        }
    }
}

@Composable
private fun TilawatList(ui: NoorUi, surahs: List<QuranData.Surah>, onOpen: (Int, Int) -> Unit) {
    var query by remember { mutableStateOf("") }
    val bookmarks by ui.repo.quran.getBookmarks().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    // 1.1.2 (3): everything on this tab — the progress card, the
    // "শেষ জায়গা থেকে পড়ুন" button and the surah tap — reads ONE
    // "next ayah to read" pointer derived from the saved sessions.
    val sessions by ui.repo.quran.getSessions().collectAsState(initial = emptyList())
    val totalAyahs by ui.repo.quran.getTotalAyahs().collectAsState(initial = 0)
    val todayAyahs by ui.repo.quran.getAyahsForDate(LocalDate.now().toString()).collectAsState(initial = 0)
    val khatamPlans by ui.repo.quran.getKhatamPlans().collectAsState(initial = emptyList())
    val pointer = remember(sessions, surahs) { quranPointer(sessions, surahs) }
    val todaySecs = sessions.filter { it.date == LocalDate.now().toString() }.sumOf { it.durationMillis }
    val totalSecs = sessions.sumOf { it.durationMillis }
    val completedKhatams = khatamPlans.count { it.completed == 1 }

    // 1.1.4 (D): manual pointer override (reading position only).
    val manualRaw by ui.settings.quranManualPointerFlow.collectAsState(initial = "")
    val manualPointer = remember(manualRaw) { parseManualPointer(manualRaw) }
    val nextSurah = manualPointer?.first ?: pointer.nextSurah
    val nextAyah = manualPointer?.second ?: pointer.nextAyah
    var showManual by remember { mutableStateOf(false) }

    // 1.1.4 (C): last 7 days of SAVED sessions only (never the pointer).
    val last7 = remember(sessions) {
        val today = LocalDate.now()
        (6 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            d to sessions.filter { it.date == d.toString() }.sumOf { it.ayahCount }
        }
    }
    val maxDay = (last7.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    // 1.1.5: the whole Tilawat tab scrolls as ONE page. The 1.1.4
    // progress card grew so tall that, with no scroll container,
    // the card clipped its own bottom (Card clips to its shape) and
    // the surah list got ~0dp — the user could not reach "শেষ জায়গা
    // থেকে পড়ুন", the manual pointer, the search, or any surah. A
    // LazyColumn cannot live inside a scrolling Column, so the surah
    // rows render in a plain Column (114 rows max).
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

        // ---- Overall progress + last read / next read (redesigned 1.1.4) ----
        NoorCard(goldBorder = true) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.quran_overall_progress), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (pointer.complete) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.quran_khatam_done),
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(10.dp))
                val pct = (totalAyahs.toFloat() / TOTAL_AYAHS).coerceIn(0f, 1f)
                ProgressRing(progress = pct, size = 140.dp, stroke = 12.dp, animated = ui.animationsOn) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(pct * 100).toInt()}%", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                        Text(stringResource(R.string.quran_done_label), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuranStatTile(
                        stringResource(R.string.quran_completed_ayahs),
                        "${ui.num(totalAyahs)} / ${ui.num(TOTAL_AYAHS)}",
                        Modifier.weight(1f)
                    )
                    QuranStatTile(
                        stringResource(R.string.quran_remaining_ayahs),
                        ui.num((TOTAL_AYAHS - totalAyahs).coerceAtLeast(0)),
                        Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuranStatTile(
                        stringResource(R.string.quran_total_time),
                        Formatters.duration(totalSecs, ui.bnDigits),
                        Modifier.weight(1f)
                    )
                    QuranStatTile(
                        stringResource(R.string.quran_khatam_count),
                        ui.num(completedKhatams),
                        Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NoorColors.SoftGold.copy(alpha = 0.18f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "${stringResource(R.string.quran_today_ayahs)}: ${ui.num(todayAyahs)} · ${stringResource(R.string.tasbih_today_time)}: ${Formatters.duration(todaySecs, ui.bnDigits)}",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.quran_last_7_days),
                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    val today = LocalDate.now()
                    val locale = Locale(if (ui.lang == "bn") "bn" else "en")
                    last7.forEach { (date, count) ->
                        val isToday = date == today
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                            Box(Modifier.height(44.dp), contentAlignment = Alignment.BottomCenter) {
                                Box(
                                    Modifier
                                        .width(22.dp)
                                        .height((8 + 34 * count / maxDay).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isToday) NoorColors.DeepEmerald else NoorColors.SoftGold)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                                fontSize = 10.sp,
                                color = if (isToday) NoorColors.DeepEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(ui.num(count), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (pointer.lastSurah != null)
                        "${stringResource(R.string.quran_last_read)}: ${surahDisplayName(ui.lang, pointer.lastSurah)} · ${stringResource(R.string.quran_ayah)} ${ui.num(pointer.lastAyah ?: 1)} — ${stringResource(R.string.quran_next_read)} ${surahDisplayName(ui.lang, nextSurah)} · ${stringResource(R.string.quran_ayah)} ${ui.num(nextAyah)}"
                    else
                        stringResource(R.string.quran_not_started),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                )
                if (manualPointer != null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.clip(CircleShape)
                            .background(NoorColors.SoftGold.copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(stringResource(R.string.quran_manual_badge), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.quran_progress_honest),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onOpen(nextSurah, nextAyah) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(stringResource(R.string.quran_read_from_last), fontWeight = FontWeight.Bold) }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { showManual = true }) {
                        Text(stringResource(R.string.quran_manual_set), fontSize = 13.sp)
                    }
                    if (manualPointer != null) {
                        TextButton(onClick = {
                            scope.launch { ui.settings.set(SettingsStore.QURAN_MANUAL_POINTER, "") }
                        }) {
                            Text(stringResource(R.string.quran_manual_clear), fontSize = 13.sp, color = NoorColors.NotPrayedRed)
                        }
                    }
                }
            }
        }
        if (showManual) {
            ManualPointerDialog(ui, surahs, manualPointer, onDismiss = { showManual = false }, onSaved = { showManual = false })
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text(stringResource(R.string.quran_search)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        val filtered = QuranData.META.filter {
            query.isBlank() ||
                it.transliteration.contains(query, ignoreCase = true) ||
                it.bangla.contains(query, ignoreCase = true) ||
                it.meaning.contains(query, ignoreCase = true) ||
                it.id.toString() == query.trim()
        }
        if (bookmarks.isNotEmpty()) {
            SectionTitle(stringResource(R.string.quran_bookmarks))
            // 1.0.9 (B): serial numbers on bookmark rows.
            bookmarks.take(10).forEachIndexed { idx, b ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${surahDisplayName(ui.lang, b.surah)} : ${ui.num(b.ayah)}",
                        Modifier.weight(1f), fontSize = 14.sp
                    )
                    TextButton(onClick = { onOpen(b.surah, b.ayah) }) { Text(stringResource(R.string.quran_read_from_here)) }
                    TextButton(onClick = { scope.launch { ui.repo.quran.deleteBookmark(b.id) } }) {
                        Text(stringResource(R.string.delete))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        filtered.forEach { meta ->
            val count = surahs.firstOrNull { it.id == meta.id }?.verses?.size ?: 0
            // 1.1.2 (3) + 1.1.4 (D): tapping the pointer's own surah opens
            // at the pointer's ayah (the manual override counts as the
            // pointer here); any other surah opens at ayah 1.
            NoorCard(onClick = { onOpen(meta.id, if (meta.id == nextSurah) nextAyah else 1) }) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${ui.num(meta.id)}. ${surahDisplayName(ui.lang, meta.id)}",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp
                        )
                        Text(
                            if (ui.lang == "bn") "${meta.transliteration} · ${stringResource(if (meta.revelation == "makki") R.string.revelation_makki else R.string.revelation_madani)} · ${ui.num(count)} ${stringResource(R.string.quran_ayah)}"
                            else "${meta.meaning} · ${stringResource(if (meta.revelation == "makki") R.string.revelation_makki else R.string.revelation_madani)} · ${ui.num(count)} ${stringResource(R.string.quran_ayah)}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(meta.arabic, fontSize = 20.sp, color = NoorColors.DeepEmerald)
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * 1.1.4 (D): set the "next ayah to read" pointer by hand. It stores the
 * position ONLY (SettingsStore quran_manual_pointer) — it creates NO
 * session history, so progress still counts saved sessions only. Saving
 * a Tilawat session clears it again.
 */
@Composable
private fun ManualPointerDialog(
    ui: NoorUi,
    surahs: List<QuranData.Surah>,
    current: Pair<Int, Int>?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var surah by remember { mutableStateOf((current?.first ?: 1).toString()) }
    var ayah by remember { mutableStateOf((current?.second ?: 1).toString()) }
    val surahId = Bengali.toWesternDigits(surah).toIntOrNull()?.coerceIn(1, 114) ?: 1
    val ayahCount = surahs.firstOrNull { it.id == surahId }?.verses?.size
    val ayahNum = Bengali.toWesternDigits(ayah).toIntOrNull() ?: 1
    val ayahValid = ayahNum >= 1 && (ayahCount == null || ayahNum <= ayahCount)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quran_manual_title), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.quran_surah), surah, { surah = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.quran_ayah), ayah, { ayah = it }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${surahDisplayName(ui.lang, surahId)}" +
                        if (ayahCount != null) " · ${ui.num(ayahCount)} ${stringResource(R.string.quran_ayah)}" else "",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald
                )
                if (!ayahValid && ayahCount != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.quran_manual_invalid_ayah, ui.num(ayahCount)),
                        fontSize = 12.sp, color = NoorColors.NotPrayedRed
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.quran_manual_note),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = ayahValid,
                onClick = {
                    scope.launch {
                        val a = ayahNum.coerceIn(1, ayahCount ?: 286)
                        ui.settings.set(SettingsStore.QURAN_MANUAL_POINTER, "$surahId:$a")
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun QuranReaderView(
    ui: NoorUi,
    surahId: Int,
    surahs: List<QuranData.Surah>,
    initialAyah: Int = 1,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val meta = QuranData.META.getOrNull(surahId - 1)
    val surah = surahs.firstOrNull { it.id == surahId }
    var showText by remember { mutableStateOf(true) }
    var startAyah by remember { mutableStateOf(initialAyah.toString()) }
    var endAyah by remember { mutableStateOf("") }
    var timerRunning by remember { mutableStateOf(false) }
    var timerStart by remember { mutableStateOf(0L) }
    var accumulatedMs by remember { mutableStateOf(0L) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerRunning) {
        while (timerRunning) {
            delay(1000)
            nowMs = System.currentTimeMillis()
        }
    }
    val sessionMs = accumulatedMs + if (timerRunning) nowMs - timerStart else 0L

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ ${stringResource(R.string.back)}") }
            Text(
                "${stringResource(R.string.quran_juz)} ${ui.num(QuranData.juzFor(surahId, 1))} · ${stringResource(R.string.quran_page_approx)}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "${ui.num(surahId)}. ${surahDisplayName(ui.lang, surahId)}",
            fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Text(meta?.arabic ?: "", fontSize = 24.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showText = !showText },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (showText) stringResource(R.string.quran_hide_text) else stringResource(R.string.quran_show_text))
        }
        Spacer(Modifier.height(8.dp))
        if (showText && surah != null) {
            surah.verses.forEach { verse ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(verse.text, fontSize = 20.sp, textAlign = TextAlign.Right, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        ui.num(verse.id),
                        fontSize = 12.sp, color = NoorColors.DeepEmerald,
                        modifier = Modifier.clickable {
                            scope.launch {
                                ui.repo.quran.insertBookmark(
                                    com.noor.apps.data.db.QuranBookmark(
                                        UUID.randomUUID().toString(), surahId, verse.id, "",
                                        System.currentTimeMillis()
                                    )
                                )
                            }
                        }.padding(4.dp)
                    )
                }
            }
        } else if (surah == null) {
            // 1.1.1 (C): while the Tanzil text is still loading, say so
            // — the old code showed the "hide text" label here, which
            // read as if the verses were hidden on purpose.
            Text(
                stringResource(R.string.quran_loading),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
        } else {
            Text(
                stringResource(R.string.quran_hide_text),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(12.dp))
        // ---- Tilawat timer ----
        NoorCard {
            Text(stringResource(R.string.quran_timer), fontWeight = FontWeight.Bold)
            Text(Formatters.duration(sessionMs, ui.bnDigits), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.quran_ayah), startAyah, { startAyah = it }, Modifier.weight(1f))
                NumberField(stringResource(R.string.quran_end_ayah), endAyah, { endAyah = it }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (timerRunning) {
                            accumulatedMs = sessionMs
                            timerRunning = false
                        } else {
                            timerStart = System.currentTimeMillis()
                            nowMs = timerStart
                            timerRunning = true
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (timerRunning) stringResource(R.string.quran_timer_pause) else stringResource(R.string.quran_timer_start))
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val s = startAyah.toIntOrNull() ?: 1
                            val e = endAyah.toIntOrNull() ?: s
                            ui.repo.saveQuranSession(surahId, s, e, sessionMs, timerStart)
                            // 1.1.4 (D): a real saved session takes over —
                            // the manual pointer is cleared.
                            ui.settings.set(SettingsStore.QURAN_MANUAL_POINTER, "")
                            timerRunning = false
                            accumulatedMs = 0L
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.quran_timer_save)) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun QuranAmalTab(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val plans by ui.repo.quran.getPlans().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var editPlan by remember { mutableStateOf<QuranAmalPlan?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every Quran plan row.
        plans.forEachIndexed { idx, plan ->
            NoorAnimatedEnter(0, ui.animationsOn) {
                NoorCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SerialBadge(idx + 1, ui.bnDigits)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(plan.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text(
                                "${surahDisplayName(ui.lang, plan.surah)} ${ui.num(plan.startAyah)}–${ui.num(plan.endAyah)}",
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${stringResource(R.string.quran_plan_daily)}: ${ui.num(plan.todayCount)}/${ui.num(plan.dailyTarget)} · ${stringResource(R.string.total)}: ${ui.num(plan.totalCount)}/${ui.num(plan.totalTarget)}",
                                fontSize = 13.sp
                            )
                            if (plan.preferredTime.isNotBlank()) {
                                Text(
                                    "${stringResource(R.string.preferred_time)}: ${ui.clock(plan.preferredTime)}",
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(onClick = { editPlan = plan }, modifier = Modifier.height(48.dp)) {
                            Text(stringResource(R.string.edit))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { if (plan.totalTarget > 0) (plan.totalCount.toFloat() / plan.totalTarget).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
                        color = NoorColors.SoftGold, trackColor = NoorColors.Border
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { scope.launch { ui.repo.bumpQuranPlan(plan, 1) } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("+1") }
                        OutlinedButton(
                            onClick = { scope.launch { ui.repo.bumpQuranPlan(plan, 10) } },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("+10") }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    ui.repo.quran.updatePlan(plan.copy(archived = if (plan.archived == 1) 0 else 1))
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (plan.archived == 1) stringResource(R.string.quran_plan_restore) else stringResource(R.string.quran_plan_archive))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            QuranPlanFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
        editPlan?.let { plan ->
            QuranPlanFormDialog(ui, plan, onDismiss = { editPlan = null }, onSaved = { editPlan = null })
        }
    }
}

@Composable
private fun QuranPlanFormDialog(
    ui: NoorUi,
    plan: QuranAmalPlan?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(plan?.name ?: "") }
    var surah by remember { mutableStateOf((plan?.surah ?: 1).toString()) }
    var startAyah by remember { mutableStateOf((plan?.startAyah ?: 1).toString()) }
    var endAyah by remember { mutableStateOf((plan?.endAyah ?: 7).toString()) }
    var dailyTarget by remember { mutableStateOf((plan?.dailyTarget ?: 10).toString()) }
    var totalTarget by remember { mutableStateOf((plan?.totalTarget ?: 100).toString()) }
    var preferredTime by remember { mutableStateOf(plan?.preferredTime ?: "") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (plan == null) stringResource(R.string.quran_plan_add) else stringResource(R.string.edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.quran_plan_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.quran_surah), surah, { surah = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.quran_ayah), startAyah, { startAyah = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.quran_end_ayah), endAyah, { endAyah = it }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.quran_plan_daily), dailyTarget, { dailyTarget = it })
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.quran_plan_total), totalTarget, { totalTarget = it })
                Spacer(Modifier.height(8.dp))
                TimePickerField(preferredTime, { preferredTime = it }, ui = ui)
                if (plan != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    scope.launch {
                        if (plan == null) {
                            ui.repo.addQuranPlan(
                                name,
                                surah.toIntOrNull()?.coerceIn(1, 114) ?: 1,
                                startAyah.toIntOrNull() ?: 1,
                                endAyah.toIntOrNull() ?: 7,
                                dailyTarget.toIntOrNull() ?: 10,
                                totalTarget.toIntOrNull() ?: 100
                            ).let { p ->
                                if (preferredTime.isNotBlank()) ui.repo.quran.updatePlan(p.copy(preferredTime = preferredTime))
                            }
                        } else {
                            ui.repo.quran.updatePlan(
                                plan.copy(
                                    name = name.trim(),
                                    surah = surah.toIntOrNull()?.coerceIn(1, 114) ?: 1,
                                    startAyah = startAyah.toIntOrNull() ?: 1,
                                    endAyah = endAyah.toIntOrNull() ?: 7,
                                    dailyTarget = dailyTarget.toIntOrNull() ?: 10,
                                    totalTarget = totalTarget.toIntOrNull() ?: 100,
                                    preferredTime = preferredTime
                                )
                            )
                        }
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && plan != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = plan.name,
            onConfirm = {
                scope.launch {
                    ui.repo.quran.deletePlan(plan.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun KhatamTab(ui: NoorUi, surahs: List<QuranData.Surah>) {
    val scope = rememberCoroutineScope()
    val plans by ui.repo.quran.getKhatamPlans().collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var editPlan by remember { mutableStateOf<KhatamPlan?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        // 1.0.9 (B): serial numbers on every Khatam plan row.
        plans.forEachIndexed { idx, plan ->
            val read = if (plan.completed == 1) TOTAL_AYAHS else ayahsBefore(surahs, plan.currentSurah) + (plan.currentAyah - 1)
            val progress = (read.toFloat() / TOTAL_AYAHS).coerceIn(0f, 1f)
            val start = runCatching { LocalDate.parse(plan.startDate) }.getOrNull() ?: LocalDate.now()
            val elapsed = java.time.temporal.ChronoUnit.DAYS.between(start, LocalDate.now()).toInt().coerceAtLeast(0)
            val daysLeft = if (plan.completed == 1) 0 else (plan.totalDays - elapsed).coerceAtLeast(0)
            NoorCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(idx + 1, ui.bnDigits)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(plan.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            "${stringResource(R.string.quran_khatam_daily_target)}: ${ui.num(plan.dailyTarget)} ${stringResource(R.string.quran_ayah)}",
                            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${stringResource(R.string.quran_position)}: ${surahDisplayName(ui.lang, plan.currentSurah)} : ${ui.num(plan.currentAyah)}",
                            fontSize = 13.sp
                        )
                        Text(
                            "${stringResource(R.string.quran_khatam_countdown)}: ${ui.num(daysLeft)} ${stringResource(R.string.days_unit)}",
                            fontSize = 13.sp, color = NoorColors.DeepEmerald
                        )
                    }
                    OutlinedButton(onClick = { editPlan = plan }, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.edit))
                    }
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
                    color = NoorColors.SoftGold, trackColor = NoorColors.Border
                )
                Text(
                    "${ui.num((progress * 100).toInt())}% · ${ui.num(read)}/${ui.num(TOTAL_AYAHS)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            KhatamFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
        editPlan?.let { plan ->
            KhatamFormDialog(ui, plan, onDismiss = { editPlan = null }, onSaved = { editPlan = null })
        }
    }
}

private fun ayahsBefore(surahs: List<QuranData.Surah>, surahId: Int): Int {
    if (surahs.isEmpty()) {
        // Fallback: standard counts are unknown without the dataset; use the
        // metadata-based estimate only when the dataset failed to load.
        return 0
    }
    return surahs.filter { it.id < surahId }.sumOf { it.verses.size }
}

@Composable
private fun KhatamFormDialog(
    ui: NoorUi,
    plan: KhatamPlan?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    // 1.0.7: the daily target is AUTO-COMPUTED from the days (6,236 ÷
    // days, rounded up — 30 days → 208) and updates live whenever the
    // days change; the start position (সূরা/আয়াত) is OPTIONAL — blank
    // means start from the beginning. The name is pre-filled so "সেভ
    // করুন" is enabled as soon as the days are valid.
    val defaultName = stringResource(R.string.quran_khatam)
    var name by remember { mutableStateOf(plan?.name ?: defaultName) }
    var totalDays by remember { mutableStateOf((plan?.totalDays ?: 30).toString()) }
    var dailyTarget by remember { mutableStateOf((plan?.dailyTarget ?: 208).toString()) }
    var currentSurah by remember { mutableStateOf(if (plan == null) "" else plan.currentSurah.toString()) }
    var currentAyah by remember { mutableStateOf(if (plan == null) "" else plan.currentAyah.toString()) }
    var startDate by remember { mutableStateOf(plan?.startDate ?: LocalDate.now().toString()) }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (plan == null) stringResource(R.string.quran_khatam_add) else stringResource(R.string.edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.quran_khatam)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                NumberField(
                    stringResource(R.string.quran_khatam_days),
                    totalDays,
                    {
                        totalDays = it
                        val days = it.toIntOrNull()
                        if (days != null && days > 0) {
                            dailyTarget = ((TOTAL_AYAHS + days - 1) / days).toString()
                        }
                    }
                )
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.quran_khatam_daily_target), dailyTarget, { dailyTarget = it })
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.quran_khatam_daily_hint),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.quran_surah), currentSurah, { currentSurah = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.quran_ayah), currentAyah, { currentAyah = it }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.quran_khatam_start_hint),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                // 1.1.1 (C): native calendar pickers — the custom-period
                // dates are no longer plain text fields.
                DatePickerField(
                    value = startDate, onChange = { startDate = it },
                    label = stringResource(R.string.start_date), ui = ui
                )
                if (plan != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank() && (totalDays.toIntOrNull() ?: 0) >= 1,
                onClick = {
                    scope.launch {
                        val p = KhatamPlan(
                            id = plan?.id ?: "khatam-" + UUID.randomUUID().toString().take(8),
                            name = name.trim(),
                            totalDays = totalDays.toIntOrNull()?.coerceAtLeast(1) ?: 30,
                            dailyTarget = dailyTarget.toIntOrNull() ?: 208,
                            startDate = startDate.ifBlank { LocalDate.now().toString() },
                            currentSurah = currentSurah.toIntOrNull()?.coerceIn(1, 114) ?: 1,
                            currentAyah = currentAyah.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                            completed = plan?.completed ?: 0,
                            createdAtMillis = plan?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        ui.repo.quran.insertKhatamPlan(p)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && plan != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = plan.name,
            onConfirm = {
                scope.launch {
                    ui.repo.quran.deleteKhatamPlan(plan.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun HifzTab(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val entries by ui.repo.quran.getHifzEntries().collectAsState(initial = emptyList())
    val totalAyahs by ui.repo.quran.getHifzTotalAyahs().collectAsState(initial = 0)
    var showAdd by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // 6,236-ayah ring.
        NoorCard(goldBorder = true) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.quran_hifz), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                ProgressRing(progress = (totalAyahs.toFloat() / TOTAL_AYAHS).coerceIn(0f, 1f), size = 160.dp, stroke = 12.dp, animated = ui.animationsOn) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${ui.num(totalAyahs)}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                        Text("/ ${ui.num(TOTAL_AYAHS)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "${stringResource(R.string.quran_hifz_total)}: ${ui.num(totalAyahs)} ${stringResource(R.string.quran_ayah)}",
                    fontSize = 14.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        // Per-type totals.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("sabak", "sabqi", "manzil").forEach { type ->
                val sum = entries.filter { it.type == type }.sumOf { it.ayahCount }
                androidx.compose.foundation.layout.Box(Modifier.weight(1f)) {
                    SummaryCard(
                        title = stringResource(
                            when (type) {
                                "sabak" -> R.string.quran_hifz_sabak
                                "sabqi" -> R.string.quran_hifz_sabqi
                                else -> R.string.quran_hifz_manzil
                            }
                        ),
                        items = listOf(stringResource(R.string.quran_ayah) to ui.num(sum))
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        AddButton(onClick = { showAdd = true })
        Spacer(Modifier.height(8.dp))
        entries.forEachIndexed { i, e ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                SerialBadge(i + 1, ui.bnDigits)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "${stringResource(when (e.type) { "sabak" -> R.string.quran_hifz_sabak; "sabqi" -> R.string.quran_hifz_sabqi; else -> R.string.quran_hifz_manzil })} — ${surahDisplayName(ui.lang, e.surah)} ${ui.num(e.startAyah)}–${ui.num(e.endAyah)}",
                        fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                    Text("${e.date} · ${ui.num(e.ayahCount)} ${stringResource(R.string.quran_ayah)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { scope.launch { ui.repo.quran.deleteHifz(e.id) } }) {
                    Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        if (showAdd) {
            HifzFormDialog(ui, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
        }
    }
}

@Composable
private fun HifzFormDialog(ui: NoorUi, onDismiss: () -> Unit, onSaved: () -> Unit) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf("sabak") }
    var surah by remember { mutableStateOf("1") }
    var startAyah by remember { mutableStateOf("1") }
    var endAyah by remember { mutableStateOf("7") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quran_hifz_add), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        stringResource(R.string.quran_hifz_sabak) to "sabak",
                        stringResource(R.string.quran_hifz_sabqi) to "sabqi",
                        stringResource(R.string.quran_hifz_manzil) to "manzil"
                    ).forEach { (label, t) ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(label, fontSize = 12.sp) })
                    }
                }
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.quran_surah), surah, { surah = it })
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.quran_ayah), startAyah, { startAyah = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.quran_end_ayah), endAyah, { endAyah = it }, Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch {
                    ui.repo.saveHifz(
                        type,
                        surah.toIntOrNull()?.coerceIn(1, 114) ?: 1,
                        startAyah.toIntOrNull() ?: 1,
                        endAyah.toIntOrNull() ?: 7
                    )
                    onSaved()
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun QuranReportTab(ui: NoorUi, surahs: List<QuranData.Surah>, onRead: (Int, Int) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var period by remember { mutableStateOf("daily") }
    var reportKey by remember { mutableStateOf(0) }
    // Custom period: real from/to date fields (YYYY-MM-DD), defaulting to
    // the last 30 days; invalid input falls back to that default.
    var customFrom by remember { mutableStateOf(LocalDate.now().minusDays(29).toString()) }
    var customTo by remember { mutableStateOf(LocalDate.now().toString()) }
    val sessions by ui.repo.quran.getSessions().collectAsState(initial = emptyList())
    val totalAyahs by ui.repo.quran.getTotalAyahs().collectAsState(initial = 0)

    val (from, to) = remember(period, reportKey, sessions, customFrom, customTo) {
        val today = LocalDate.now()
        when (period) {
            "daily" -> today.toString() to today.toString()
            "weekly" -> today.minusDays(6).toString() to today.toString()
            "monthly" -> today.withDayOfMonth(1).toString() to today.toString()
            "yearly" -> today.withDayOfYear(1).toString() to today.toString()
            "custom" -> (runCatching { LocalDate.parse(customFrom) }.getOrNull() ?: today.minusDays(29)).toString() to
                (runCatching { LocalDate.parse(customTo) }.getOrNull() ?: today).toString()
            // "all" (সর্বমোট): open range — earliest session → today.
            else -> (sessions.minOfOrNull { it.date } ?: today.toString()) to today.toString()
        }
    }
    val inRange = sessions.filter { it.date in from..to }
    // 1.1.2 (3): the report tab reads the SAME pointer as the Tilawat
    // tab — last read AND next read come from it, never from the
    // most-recent session alone.
    val pointer = remember(sessions, surahs) { quranPointer(sessions, surahs) }
    // 1.1.4 (D): a manual pointer overrides the next-read position here too.
    val manualRaw by ui.settings.quranManualPointerFlow.collectAsState(initial = "")
    val manualPointer = remember(manualRaw) { parseManualPointer(manualRaw) }
    val nextSurah = manualPointer?.first ?: pointer.nextSurah
    val nextAyah = manualPointer?.second ?: pointer.nextAyah
    val positionSurah = pointer.lastSurah ?: 1
    val positionAyah = pointer.lastAyah ?: 1
    val perSurah = inRange.groupBy { it.surah }.mapValues { (_, list) -> list.sumOf { it.ayahCount } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // 1.0.7: 6 period chips never fit a 360dp row — scrollable.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                stringResource(R.string.daily) to "daily",
                stringResource(R.string.weekly) to "weekly",
                stringResource(R.string.monthly) to "monthly",
                stringResource(R.string.yearly) to "yearly",
                stringResource(R.string.custom) to "custom",
                stringResource(R.string.all_total) to "all"
            ).forEach { (label, p) ->
                FilterChip(selected = period == p, onClick = { period = p; reportKey++ }, label = { Text(label, fontSize = 12.sp, maxLines = 1) })
            }
        }
        if (period == "custom") {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // 1.1.1 (C): native calendar pickers — the custom-period
                // dates are no longer plain text fields.
                DatePickerField(
                    value = customFrom, onChange = { customFrom = it; reportKey++ },
                    label = stringResource(R.string.start_date), ui = ui,
                    modifier = Modifier.weight(1f)
                )
                DatePickerField(
                    value = customTo, onChange = { customTo = it; reportKey++ },
                    label = stringResource(R.string.end_date), ui = ui,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("$from — $to", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        // Current position + Khatam progress (restyled 1.1.4 — same
        // language as the Tilawat progress card: ring + stat tiles).
        val periodAyahs = inRange.sumOf { it.ayahCount }
        NoorCard(goldBorder = true) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.quran_position), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                val periodPct = (periodAyahs.toFloat() / TOTAL_AYAHS).coerceIn(0f, 1f)
                ProgressRing(progress = periodPct, size = 120.dp, stroke = 10.dp, animated = ui.animationsOn) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(periodPct * 100).toInt()}%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                        Text(stringResource(R.string.quran_done_label), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuranStatTile(
                        stringResource(R.string.quran_ayah),
                        ui.num(periodAyahs),
                        Modifier.weight(1f)
                    )
                    QuranStatTile(
                        stringResource(R.string.quran_surah),
                        surahDisplayName(ui.lang, positionSurah),
                        Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (pointer.lastSurah != null)
                        "${stringResource(R.string.quran_last_read)}: ${surahDisplayName(ui.lang, positionSurah)} : ${ui.num(positionAyah)}"
                    else
                        stringResource(R.string.quran_not_started),
                    fontSize = 14.sp, textAlign = TextAlign.Center
                )
                Text(
                    "${stringResource(R.string.quran_next_read)}: ${surahDisplayName(ui.lang, nextSurah)} : ${ui.num(nextAyah)}",
                    fontSize = 14.sp, color = NoorColors.DeepEmerald, textAlign = TextAlign.Center
                )
                if (manualPointer != null) {
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.clip(CircleShape)
                            .background(NoorColors.SoftGold.copy(alpha = 0.25f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(stringResource(R.string.quran_manual_badge), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
                    }
                }
                Spacer(Modifier.height(10.dp))
                // 1.0.7: "পড়ুন" — open the saved offline reader at the
                // current position (bundled Tanzil text); PDF export is the
                // "PDF" button under the report below.
                // 1.1.2 (3): it opens at the NEXT ayah to read, not at the
                // last-read ayah (re-reading the same ayah again).
                OutlinedButton(
                    onClick = { onRead(nextSurah, nextAyah) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(stringResource(R.string.quran_read), fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(12.dp))
        // Per-surah breakdown.
        SectionTitle(stringResource(R.string.quran_per_surah))
        if (perSurah.isEmpty()) {
            Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        } else {
            // 1.0.9 (B): serial numbers on every per-surah row.
            perSurah.entries.sortedByDescending { it.value }.forEachIndexed { idx, (surahId, count) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${ui.num(idx + 1)}. ${surahDisplayName(ui.lang, surahId)}", fontSize = 14.sp)
                    Text("${ui.num(count)} ${stringResource(R.string.quran_ayah)}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        // Session list with serials.
        SectionTitle(stringResource(R.string.quran_sessions))
        if (inRange.isEmpty()) {
            Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        } else {
            inRange.take(30).forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    SerialBadge(i + 1, ui.bnDigits)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${surahDisplayName(ui.lang, s.surah)} ${ui.num(s.startAyah)}–${ui.num(s.endAyah)}",
                            fontWeight = FontWeight.Bold, fontSize = 14.sp
                        )
                        Text(
                            "${s.date} · ${ui.clockMillis(s.startTimeMillis)} · ${Formatters.duration(s.durationMillis, ui.bnDigits)}",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("${ui.num(s.ayahCount)}", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        ModuleGeneralReport { p ->
            if (p == "pdf") {
                scope.launch {
                    val blocks = mutableListOf<PdfHelper.Block>()
                    blocks += PdfHelper.Block.Title(context.getString(R.string.quran_report_title))
                    blocks += PdfHelper.Block.Text("$from — $to")
                    blocks += PdfHelper.Block.BigNumber(
                        context.getString(R.string.quran_position),
                        "${QuranData.META.getOrNull(positionSurah - 1)?.transliteration ?: positionSurah} : $positionAyah"
                    )
                    blocks += PdfHelper.Block.BigNumber(
                        context.getString(R.string.total), ui.num(totalAyahs)
                    )
                    // 1.0.9 (B): serial "#" column on both PDF tables.
                    blocks += PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.quran_surah), context.getString(R.string.quran_ayah)),
                        rows = perSurah.entries.sortedByDescending { it.value }.mapIndexed { i, e ->
                            listOf(ui.num(i + 1), QuranData.META.getOrNull(e.key - 1)?.transliteration ?: e.key.toString(), ui.num(e.value))
                        }
                    )
                    blocks += PdfHelper.Block.Table(
                        headers = listOf("#", context.getString(R.string.date), context.getString(R.string.quran_surah), context.getString(R.string.quran_ayah)),
                        rows = inRange.take(50).mapIndexed { i, s ->
                            listOf(ui.num(i + 1), s.date, QuranData.META.getOrNull(s.surah - 1)?.transliteration ?: s.surah.toString(), ui.num(s.ayahCount))
                        }
                    )
                    val uri = PdfHelper.buildAndSave(context, ui.settings, "quran-report-$from.pdf", context.getString(R.string.quran_report_title), blocks)
                    if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.quran_report_title))
                }
            } else {
                period = p
                reportKey++
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
