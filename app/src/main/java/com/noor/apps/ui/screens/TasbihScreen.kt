package com.noor.apps.ui.screens

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.ui.common.CustomCountControl
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.ProgressRing
import com.noor.apps.ui.common.timeCategoryLabelForId
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.Formatters
import java.time.LocalDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dedicated Tasbih counting experience (20:32): night mode (dark, low
 * brightness, eye-friendly), large tap area, keep-screen-on, haptic
 * vibration on tap (toggle), sound tick (toggle), quick +10, undo −1,
 * custom add/subtract, target + progress ring, session timer.
 * Toggles are saved in SettingsStore so they survive restarts.
 */
@Composable
fun TasbihScreen(ui: NoorUi, entryId: String) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as? Activity
    val dateStr = LocalDate.now().toString()

    val nightMode by ui.settings.tasbihNightModeFlow.collectAsState(initial = false)
    val vibrationOn by ui.settings.tasbihVibrationFlow.collectAsState(initial = true)
    val soundOn by ui.settings.tasbihSoundFlow.collectAsState(initial = false)
    val keepScreenOn by ui.settings.tasbihKeepScreenOnFlow.collectAsState(initial = true)

    val entries by ui.repo.dhikr.getVisibleEntries().collectAsState(initial = emptyList())
    val entry = entries.firstOrNull { it.id == entryId }
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    val dayCounts by ui.repo.dhikr.getDayCounts(dateStr).collectAsState(initial = emptyList())
    val todayCount = dayCounts.firstOrNull { it.entryId == entryId }?.count ?: 0
    var saveFailed by remember { mutableStateOf(false) }
    var showAdd by remember { mutableStateOf(false) }

    // ---- Session timer (paused time excluded) ----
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

    // ---- Keep screen on while counting ----
    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // ---- Night mode: dim the window brightness (restored on leave) ----
    DisposableEffect(nightMode) {
        val window = activity?.window
        val attrs = window?.attributes
        val original = attrs?.screenBrightness ?: -1f
        if (nightMode && attrs != null) {
            attrs.screenBrightness = 0.2f
            window.attributes = attrs
        }
        onDispose {
            if (attrs != null) {
                attrs.screenBrightness = original
                window?.attributes = attrs
            }
        }
    }

    // ---- Sound tick (ToneGenerator, released on leave) ----
    val toneGen = remember { runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 50) }.getOrNull() }
    DisposableEffect(Unit) {
        onDispose { toneGen?.release() }
    }
    val vibrator = remember {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // 1.1.5: the vibrate() call MUST be guarded — without the VIBRATE
    // permission (now declared in the manifest) it throws
    // SecurityException on the tap path and the app closes. A vibration
    // failure must never break counting, so it is swallowed here.
    fun tapFeedback() {
        runCatching {
            if (vibrationOn && vibrator?.hasVibrator() == true) {
                vibrator.vibrate(VibrationEffect.createOneShot(30, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        }
        if (soundOn) {
            runCatching { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 60) }
        }
    }

    val bg = if (nightMode) Color.Black else MaterialTheme.colorScheme.background
    val fg = if (nightMode) Color(0xFFFFD98A) else MaterialTheme.colorScheme.onBackground
    val muted = if (nightMode) Color(0xFFB59A5E) else MaterialTheme.colorScheme.onSurfaceVariant

    if (entry == null) {
        Column(
            Modifier.fillMaxSize().background(bg).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(stringResource(R.string.no_data), color = fg)
            TextButton(onClick = { ui.back() }) { Text(stringResource(R.string.back), color = fg) }
        }
        return
    }

    Column(
        Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { ui.back() }) { Text("‹ ${stringResource(R.string.back)}", color = fg) }
            Text(stringResource(R.string.tasbih_title), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = fg)
            TextButton(onClick = {
                scope.launch {
                    ui.settings.set(SettingsStore.TASBIH_NIGHT_MODE, !nightMode)
                }
            }) { Text(if (nightMode) "☀" else "🌙", fontSize = 20.sp) }
        }

        Text(entry.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = fg, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        if (entry.arabic.isNotBlank()) {
            Text(entry.arabic, fontSize = 24.sp, color = fg, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
        }
        Spacer(Modifier.height(8.dp))

        // ---- Large tap area with ring ----
        val progress = if (entry.target > 0) todayCount.toFloat() / entry.target else 0f
        Box(
            Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(MaterialTheme.shapes.large)
                .background(if (nightMode) Color(0xFF1A1408) else NoorColors.SurfaceWarm)
                .clickable {
                    tapFeedback()
                    scope.launch {
                        try {
                            ui.repo.incrementDhikr(entry.id, dateStr, 1)
                            saveFailed = false
                        } catch (e: Exception) {
                            saveFailed = true
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            ProgressRing(progress = progress, size = 240.dp, stroke = 14.dp, animated = ui.animationsOn) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        ui.num(todayCount),
                        fontSize = 64.sp, fontWeight = FontWeight.Bold,
                        color = if (nightMode) Color(0xFFFFD98A) else NoorColors.DeepEmerald
                    )
                    Text(
                        "${stringResource(R.string.dhikr_target)} ${ui.num(entry.target)}",
                        fontSize = 14.sp, color = muted
                    )
                    // 1.1.2 (1): remaining from the SAME target and
                    // today-count as the ring progress above.
                    Text(
                        "${stringResource(R.string.dhikr_remaining)}: ${ui.num((entry.target - todayCount).coerceAtLeast(0))}",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold,
                        color = if (nightMode) Color(0xFFFFD98A) else NoorColors.DeepEmerald
                    )
                    Text(
                        stringResource(R.string.tasbih_tap_hint),
                        fontSize = 12.sp, color = muted
                    )
                }
            }
        }
        if (saveFailed) {
            Text(stringResource(R.string.dhikr_save_failed), color = NoorColors.NotPrayedRed, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))

        // ---- Quick controls ----
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    tapFeedback()
                    scope.launch { ui.repo.incrementDhikr(entry.id, dateStr, 10) }
                },
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text(stringResource(R.string.dhikr_add_10)) }
            OutlinedButton(
                onClick = { scope.launch { ui.repo.decrementDhikr(entry.id, dateStr, 1) } },
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text(stringResource(R.string.dhikr_undo)) }
        }
        Spacer(Modifier.height(12.dp))
        if (nightMode) {
            // Custom control on a dark card in night mode.
            Box(Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(Color(0xFF1A1408)).padding(12.dp)) {
                CustomCountControl(
                    label = stringResource(R.string.tasbih_custom_add),
                    onAdd = { n -> scope.launch { ui.repo.incrementDhikr(entry.id, dateStr, n) } },
                    onSubtract = { n -> scope.launch { ui.repo.decrementDhikr(entry.id, dateStr, n) } }
                )
            }
        } else {
            CustomCountControl(
                label = stringResource(R.string.tasbih_custom_add),
                onAdd = { n -> scope.launch { ui.repo.incrementDhikr(entry.id, dateStr, n) } },
                onSubtract = { n -> scope.launch { ui.repo.decrementDhikr(entry.id, dateStr, n) } }
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---- Per-dhikr explainer card (1.0.5, Nur-style "কোন তাসবিহ
        // পড়বেন ও কেন"): only the entry's own stored data — its meaning
        // and its time-of-day category — never invented rewards or quotes.
        val timeLabel = timeCategoryLabelForId(timeCats, entry.timeCategoryId)
        if (entry.meaning.isNotBlank() || timeLabel.isNotBlank()) {
            NoorCard {
                Text(stringResource(R.string.tasbih_about), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                if (entry.meaning.isNotBlank()) {
                    Text(
                        "${stringResource(R.string.dhikr_meaning)}: ${entry.meaning}",
                        fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (timeLabel.isNotBlank()) {
                    Text(
                        "${stringResource(R.string.tasbih_when)}: $timeLabel",
                        fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ---- Session timer ----
        NoorCard {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(stringResource(R.string.dhikr_timing), fontWeight = FontWeight.Bold)
                    Text(Formatters.duration(sessionMs, ui.bnDigits), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (timerRunning) stringResource(R.string.dhikr_pause) else stringResource(R.string.dhikr_start_timer))
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                if (sessionMs > 0) {
                                    ui.repo.saveDhikrSession(entry.id, dateStr, timerStart, sessionMs, todayCount)
                                }
                                timerRunning = false
                                accumulatedMs = 0L
                            }
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text(stringResource(R.string.dhikr_finish_save)) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Facilities toggles ----
        NoorCard {
            TasbihToggle(
                label = stringResource(R.string.tasbih_night_mode),
                checked = nightMode,
                onChange = { scope.launch { ui.settings.set(SettingsStore.TASBIH_NIGHT_MODE, it) } }
            )
            TasbihToggle(
                label = stringResource(R.string.tasbih_keep_screen_on),
                checked = keepScreenOn,
                onChange = { scope.launch { ui.settings.set(SettingsStore.TASBIH_KEEP_SCREEN_ON, it) } }
            )
            TasbihToggle(
                label = stringResource(R.string.tasbih_vibration),
                checked = vibrationOn,
                onChange = { scope.launch { ui.settings.set(SettingsStore.TASBIH_VIBRATION, it) } }
            )
            TasbihToggle(
                label = stringResource(R.string.tasbih_sound),
                checked = soundOn,
                onChange = { scope.launch { ui.settings.set(SettingsStore.TASBIH_SOUND, it) } }
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---- 1.1.2 (4): add a new dhikr from the Tasbih screen too —
        // saving opens the new entry's Tasbih screen right away.
        OutlinedButton(
            onClick = { showAdd = true },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.dhikr_new)) }
        if (showAdd) {
            DhikrFormDialog(
                ui = ui,
                entry = null,
                onDismiss = { showAdd = false },
                onSaved = { newId ->
                    showAdd = false
                    ui.navigate("tasbih/$newId")
                }
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TasbihToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
    Spacer(Modifier.height(4.dp))
}
