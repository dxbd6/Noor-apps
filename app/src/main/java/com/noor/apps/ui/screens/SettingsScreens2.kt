package com.noor.apps.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.noor.apps.R
import com.noor.apps.data.RakahConfig
import com.noor.apps.data.RakahParts
import com.noor.apps.data.SettingsStore
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.QUICK_ICON_DEFS
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.parseQuickIcons
import com.noor.apps.ui.common.TimePickerField
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.BackupManager
import com.noor.apps.util.PrayerCalc
import com.noor.apps.util.ProReport
import com.noor.apps.util.UpdateChecker
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// ============================== TIMETABLE + RAKAH ==============================

@Composable
fun TimetableScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val method by ui.settings.prayerMethodFlow.collectAsState(initial = "dubai")
    val madhab by ui.settings.asrMadhabFlow.collectAsState(initial = "hanafi")
    var lat by remember { mutableStateOf("") }
    var lng by remember { mutableStateOf("") }
    var latLngLoaded by remember { mutableStateOf(false) }
    var locationMsg by remember { mutableStateOf("") }
    // 1.0.5: city search query — the old preset chips are gone; the user
    // types a city name and picks from the bundled offline list.
    var cityQuery by remember { mutableStateOf("") }
    var manualFajr by remember { mutableStateOf("") }
    var manualSunrise by remember { mutableStateOf("") }
    var manualDhuhr by remember { mutableStateOf("") }
    var manualAsr by remember { mutableStateOf("") }
    var manualMaghrib by remember { mutableStateOf("") }
    var manualIsha by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        lat = ui.settings.prayerLatFlow.first()
        lng = ui.settings.prayerLngFlow.first()
        manualFajr = ui.settings.flow(SettingsStore.MANUAL_FAJR, "").first()
        manualSunrise = ui.settings.flow(SettingsStore.MANUAL_SUNRISE, "").first()
        manualDhuhr = ui.settings.flow(SettingsStore.MANUAL_DHUHR, "").first()
        manualAsr = ui.settings.flow(SettingsStore.MANUAL_ASR, "").first()
        manualMaghrib = ui.settings.flow(SettingsStore.MANUAL_MAGHRIB, "").first()
        manualIsha = ui.settings.flow(SettingsStore.MANUAL_ISHA, "").first()
        latLngLoaded = true
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            locationMsg = context.getString(R.string.location_failed)
            return@rememberLauncherForActivityResult
        }
        fetchLocation(context) { location ->
            if (location != null) {
                lat = location.latitude.toString()
                lng = location.longitude.toString()
                scope.launch {
                    ui.settings.set(SettingsStore.PRAYER_LAT, lat)
                    ui.settings.set(SettingsStore.PRAYER_LNG, lng)
                    locationMsg = context.getString(R.string.location_saved)
                }
            } else {
                locationMsg = context.getString(R.string.location_failed)
            }
        }
    }

    SettingsScaffold(stringResource(R.string.timetable), ui) {
        if (!latLngLoaded) return@SettingsScaffold
        SectionTitle(stringResource(R.string.method_name))
        androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            items(PrayerCalc.METHOD_ORDER.size) { i ->
                val m = PrayerCalc.METHOD_ORDER[i]
                FilterChip(
                    selected = method == m,
                    onClick = { scope.launch { ui.settings.set(SettingsStore.PRAYER_METHOD, m) } },
                    label = { Text(m) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.asr_madhab))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = madhab == "hanafi", onClick = { scope.launch { ui.settings.set(SettingsStore.ASR_MADHAB, "hanafi") } }, label = { Text(stringResource(R.string.hanafi)) })
            FilterChip(selected = madhab == "shafii", onClick = { scope.launch { ui.settings.set(SettingsStore.ASR_MADHAB, "shafii") } }, label = { Text(stringResource(R.string.shafii)) })
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.city_search))
        OutlinedTextField(
            value = cityQuery, onValueChange = { cityQuery = it },
            label = { Text(stringResource(R.string.city_search_hint)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        if (cityQuery.isNotBlank()) {
            val matches = PrayerCalc.SEARCH_CITIES.filter {
                it.nameBn.contains(cityQuery, ignoreCase = true) ||
                it.nameEn.contains(cityQuery, ignoreCase = true)
            }
            Spacer(Modifier.height(8.dp))
            if (matches.isEmpty()) {
                Text(stringResource(R.string.city_search_none), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            matches.take(8).forEach { city ->
                Row(
                    Modifier.fillMaxWidth()
                        .clickable {
                            lat = city.lat.toString()
                            lng = city.lng.toString()
                            cityQuery = ""
                            scope.launch {
                                ui.settings.set(SettingsStore.PRAYER_LAT, lat)
                                ui.settings.set(SettingsStore.PRAYER_LNG, lng)
                                locationMsg = context.getString(R.string.location_saved)
                            }
                        }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (ui.lang == "bn") city.nameBn else city.nameEn, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.location))
        OutlinedButton(
            onClick = {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    fetchLocation(context) { location ->
                        if (location != null) {
                            lat = location.latitude.toString()
                            lng = location.longitude.toString()
                            scope.launch {
                                ui.settings.set(SettingsStore.PRAYER_LAT, lat)
                                ui.settings.set(SettingsStore.PRAYER_LNG, lng)
                                locationMsg = context.getString(R.string.location_saved)
                            }
                        } else locationMsg = context.getString(R.string.location_failed)
                    }
                } else {
                    permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.use_current_location)) }
        Text(stringResource(R.string.gps_hint), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = lat, onValueChange = { lat = it }, label = { Text(stringResource(R.string.latitude)) }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = lng, onValueChange = { lng = it }, label = { Text(stringResource(R.string.longitude)) }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        com.noor.apps.ui.common.PrimaryButton(
            text = stringResource(R.string.save_location),
            onClick = {
                scope.launch {
                    ui.settings.set(SettingsStore.PRAYER_LAT, lat.trim())
                    ui.settings.set(SettingsStore.PRAYER_LNG, lng.trim())
                    locationMsg = context.getString(R.string.location_saved)
                }
            }
        )
        if (locationMsg.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(locationMsg, fontSize = 13.sp, color = NoorColors.PrayedGreen)
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.manual_times))
        TimePickerField(manualFajr, { v -> manualFajr = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_FAJR, v) } }, label = stringResource(R.string.prayer_fajr), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(manualSunrise, { v -> manualSunrise = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_SUNRISE, v) } }, label = stringResource(R.string.sunrise), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(manualDhuhr, { v -> manualDhuhr = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_DHUHR, v) } }, label = stringResource(R.string.prayer_dhuhr), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(manualAsr, { v -> manualAsr = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_ASR, v) } }, label = stringResource(R.string.prayer_asr), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(manualMaghrib, { v -> manualMaghrib = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_MAGHRIB, v) } }, label = stringResource(R.string.prayer_maghrib), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(manualIsha, { v -> manualIsha = v; scope.launch { ui.settings.set(SettingsStore.MANUAL_ISHA, v) } }, label = stringResource(R.string.prayer_isha), ui = ui)
        Spacer(Modifier.height(16.dp))
        RakahSettingsSection(ui)
    }
}

private fun fetchLocation(context: Context, onResult: (Location?) -> Unit) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val provider = when {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }
        if (provider == null) {
            onResult(null)
            return
        }
        val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        if (last != null) {
            onResult(last)
            return
        }
        lm.requestSingleUpdate(provider, object : LocationListener {
            override fun onLocationChanged(location: Location) = onResult(location)
            override fun onProviderDisabled(provider: String) = onResult(null)
            override fun onProviderEnabled(provider: String) {}
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }, null)
    } catch (e: SecurityException) {
        onResult(null)
    }
}

@Composable
private fun RakahSettingsSection(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val rakahJson by ui.settings.rakahConfigFlow.collectAsState(initial = "")
    val (madhab, parts) = remember(rakahJson) { RakahConfig.parse(rakahJson) }
    var edited by remember(rakahJson) { mutableStateOf(parts) }
    var editedMadhab by remember(rakahJson) { mutableStateOf(madhab) }

    SectionTitle(stringResource(R.string.madhab_settings))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("hanafi", "shafii", "maliki", "hanbali").forEach { m ->
            FilterChip(
                selected = editedMadhab == m,
                onClick = {
                    editedMadhab = m
                    edited = RakahConfig.PRESETS[m] ?: edited
                },
                label = { Text(m) }
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    RakahConfig.PRAYERS.forEach { prayer ->
        val p = edited[prayer] ?: RakahParts(0, 0, 0, 0, 0)
        Text(
            stringResource(
                when (prayer) {
                    "fajr" -> R.string.prayer_fajr
                    "dhuhr" -> R.string.prayer_dhuhr
                    "asr" -> R.string.prayer_asr
                    "maghrib" -> R.string.prayer_maghrib
                    else -> R.string.prayer_isha
                }
            ),
            fontWeight = FontWeight.Bold, fontSize = 15.sp
        )
        listOf(
            stringResource(R.string.fard) to p.fard,
            stringResource(R.string.sunnat_muakkadah) to p.muakkadah,
            stringResource(R.string.sunnat) to p.sunnat,
            stringResource(R.string.wajib) to p.wajib,
            stringResource(R.string.nafl) to p.nafl
        ).forEachIndexed { idx, (label, value) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp)
                OutlinedButton(
                    onClick = {
                        edited = edited.toMutableMap().apply {
                            put(prayer, setPart(p, idx, (value - 1).coerceAtLeast(0)))
                        }
                    },
                    modifier = Modifier.height(44.dp)
                ) { Text("−") }
                Text(ui.num(value), modifier = Modifier.width(36.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = {
                        edited = edited.toMutableMap().apply {
                            put(prayer, setPart(p, idx, (value + 1).coerceAtMost(12)))
                        }
                    },
                    modifier = Modifier.height(44.dp)
                ) { Text("+") }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = {
                scope.launch {
                    ui.settings.set(SettingsStore.RAKAH_CONFIG, RakahConfig.serialize(editedMadhab, edited))
                }
            },
            modifier = Modifier.weight(1f).height(52.dp)
        ) { Text(stringResource(R.string.save)) }
        OutlinedButton(
            onClick = {
                scope.launch {
                    ui.settings.set(SettingsStore.RAKAH_CONFIG, "")
                }
            },
            modifier = Modifier.weight(1f).height(52.dp)
        ) { Text(stringResource(R.string.rakah_reset)) }
    }
}

private fun setPart(p: RakahParts, idx: Int, value: Int): RakahParts = when (idx) {
    0 -> p.copy(fard = value)
    1 -> p.copy(muakkadah = value)
    2 -> p.copy(sunnat = value)
    3 -> p.copy(wajib = value)
    else -> p.copy(nafl = value)
}

// ============================== PIN LOCK ==============================

@Composable
fun PinScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val pinHash by ui.settings.flow(SettingsStore.PIN_HASH, "").collectAsState(initial = "")
    val autoLock by ui.settings.flow(SettingsStore.AUTO_LOCK, false).collectAsState(initial = false)
    val hideSensitive by ui.settings.flow(SettingsStore.HIDE_SENSITIVE, false).collectAsState(initial = false)
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var msgError by remember { mutableStateOf(false) }

    SettingsScaffold(stringResource(R.string.settings_pin), ui) {
        if (pinHash.isBlank()) {
            OutlinedTextField(
                value = pin1, onValueChange = { if (it.all { c -> c.isDigit() }) pin1 = it },
                label = { Text(stringResource(R.string.pin_new)) },
                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin2, onValueChange = { if (it.all { c -> c.isDigit() }) pin2 = it },
                label = { Text(stringResource(R.string.pin_confirm)) },
                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            com.noor.apps.ui.common.PrimaryButton(
                text = stringResource(R.string.pin_set),
                onClick = {
                    if (pin1.length < 4) {
                        msg = context.getString(R.string.pin_short); msgError = true
                    } else if (pin1 != pin2) {
                        msg = context.getString(R.string.pin_mismatch); msgError = true
                    } else {
                        scope.launch {
                            ui.settings.set(SettingsStore.PIN_HASH, BackupManager.sha256(pin1))
                            msg = context.getString(R.string.fasting_saved); msgError = false
                            pin1 = ""; pin2 = ""
                        }
                    }
                }
            )
        } else {
            Text(stringResource(R.string.pin_change), fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin1, onValueChange = { if (it.all { c -> c.isDigit() }) pin1 = it },
                label = { Text(stringResource(R.string.pin_new)) },
                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = pin2, onValueChange = { if (it.all { c -> c.isDigit() }) pin2 = it },
                label = { Text(stringResource(R.string.pin_confirm)) },
                singleLine = true, visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        if (pin1.length < 4 || pin1 != pin2) {
                            msg = context.getString(R.string.pin_mismatch); msgError = true
                        } else {
                            scope.launch {
                                ui.settings.set(SettingsStore.PIN_HASH, BackupManager.sha256(pin1))
                                msg = context.getString(R.string.fasting_saved); msgError = false
                                pin1 = ""; pin2 = ""
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(stringResource(R.string.pin_change)) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            ui.settings.set(SettingsStore.PIN_HASH, "")
                            msg = context.getString(R.string.pin_remove); msgError = false
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(stringResource(R.string.pin_remove)) }
            }
        }
        if (msg.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(msg, color = if (msgError) NoorColors.NotPrayedRed else NoorColors.PrayedGreen)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_pin) + " — auto-lock", modifier = Modifier.weight(1f))
            Switch(checked = autoLock, onCheckedChange = { scope.launch { ui.settings.set(SettingsStore.AUTO_LOCK, it) } })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.settings_pin) + " — hide sensitive", modifier = Modifier.weight(1f))
            Switch(checked = hideSensitive, onCheckedChange = { scope.launch { ui.settings.set(SettingsStore.HIDE_SENSITIVE, it) } })
        }
    }
}

// ============================== REMINDERS / MODULE / PDF / DATA / ABOUT ==============================

@Composable
fun RemindersScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val prayer by ui.settings.flow(SettingsStore.REMINDER_PRAYER, true).collectAsState(initial = true)
    val dhikr by ui.settings.flow(SettingsStore.REMINDER_DHIKR, false).collectAsState(initial = false)
    val fasting by ui.settings.flow(SettingsStore.REMINDER_FASTING, false).collectAsState(initial = false)
    val tahajjud by ui.settings.flow(SettingsStore.REMINDER_TAHAJJUD, false).collectAsState(initial = false)
    var quietStart by remember { mutableStateOf("") }
    var quietEnd by remember { mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        quietStart = ui.settings.flow(SettingsStore.QUIET_START, "").first()
        quietEnd = ui.settings.flow(SettingsStore.QUIET_END, "").first()
    }
    SettingsScaffold(stringResource(R.string.settings_reminders), ui) {
        listOf(
            stringResource(R.string.prayer_title) to (prayer to SettingsStore.REMINDER_PRAYER),
            stringResource(R.string.dhikr_title) to (dhikr to SettingsStore.REMINDER_DHIKR),
            stringResource(R.string.fasting_title) to (fasting to SettingsStore.REMINDER_FASTING),
            stringResource(R.string.prayer_tahajjud) to (tahajjud to SettingsStore.REMINDER_TAHAJJUD)
        ).forEach { (label, pair) ->
            val (value, key) = pair
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = Modifier.weight(1f), fontSize = 15.sp)
                Switch(checked = value, onCheckedChange = { scope.launch { ui.settings.set(key, it) } })
            }
            Spacer(Modifier.height(8.dp))
        }
        SectionTitle(stringResource(R.string.reminders_quiet_hours))
        TimePickerField(quietStart, { v -> quietStart = v; scope.launch { ui.settings.set(SettingsStore.QUIET_START, v) } }, label = stringResource(R.string.reminders_quiet_hours), ui = ui)
        Spacer(Modifier.height(8.dp))
        TimePickerField(quietEnd, { v -> quietEnd = v; scope.launch { ui.settings.set(SettingsStore.QUIET_END, v) } }, label = stringResource(R.string.reminders_quiet_hours), ui = ui)
    }
}

@Composable
fun ModuleSettingsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val animations by ui.settings.animationsFlow.collectAsState(initial = true)
    SettingsScaffold(stringResource(R.string.settings_modules), ui) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.animations_toggle), modifier = Modifier.weight(1f))
            Switch(checked = animations, onCheckedChange = { scope.launch { ui.settings.set(SettingsStore.ANIMATIONS, it) } })
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.language_note),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---- 1.1.0 (A): হোম সাজান ----
// One show/hide toggle per Home section. Every section defaults to
// shown; turning one off hides it from Home immediately (the flows
// are collected on HomeScreen). Nothing is removed — only hidden.
// "ক্যাটাগরি দেখালে দেখবে না হলে না" — the categories toggle works
// exactly that way.
@Composable
fun HomeArrangeScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val showStories by ui.settings.homeShowStoriesFlow.collectAsState(initial = true)
    val showFeed by ui.settings.homeShowFeedFlow.collectAsState(initial = true)
    val showQuickAccess by ui.settings.homeShowQuickAccessFlow.collectAsState(initial = true)
    val showMyAmals by ui.settings.homeShowMyAmalsFlow.collectAsState(initial = true)
    SettingsScaffold(stringResource(R.string.settings_home_arr), ui) {
        Text(
            stringResource(R.string.home_arrange_note),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        // 1.1.3 (A/C): the waqt + categories toggles are gone — the waqt
        // card lives in the "নামাজের সময়" sub-page and categories in
        // More, so there is nothing left to toggle for them here.
        listOf(
            Triple(R.string.home_show_stories, showStories, SettingsStore.HOME_SHOW_STORIES),
            Triple(R.string.home_show_feed, showFeed, SettingsStore.HOME_SHOW_FEED),
            Triple(R.string.home_show_quick_access, showQuickAccess, SettingsStore.HOME_SHOW_QUICK_ACCESS),
            Triple(R.string.home_show_my_amals, showMyAmals, SettingsStore.HOME_SHOW_MY_AMALS)
        ).forEach { (res, value, key) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(res), modifier = Modifier.weight(1f), fontSize = 15.sp)
                Switch(checked = value, onCheckedChange = { scope.launch { ui.settings.set(key, it) } })
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(4.dp))
        // 1.1.3 (G): the Quick-icon editor — its own screen.
        Row(
            Modifier.fillMaxWidth().clickable { ui.navigate("settings_quick_icons") },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.quick_icons_title), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.quick_icons_hint),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ---- 1.1.3 (G): কুইক আইকন সাজান ----
// The user's Quick Access icons: every available icon with a show/hide
// switch, saved as a preference and applied immediately on Home. A
// removed icon is only hidden — it stays in the list and can be added
// back anytime. "ডিফল্টে ফেরান" restores the default set.
@Composable
fun QuickIconArrangeScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val stored by ui.settings.quickIconsFlow.collectAsState(initial = "")
    val visible = parseQuickIcons(stored)
    SettingsScaffold(stringResource(R.string.quick_icons_title), ui) {
        Text(
            stringResource(R.string.quick_icons_hint),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        QUICK_ICON_DEFS.forEach { def ->
            val shown = def.key in visible
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    // Box-shaped icon tile, matching the Home tiles.
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(def.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(def.titleRes).take(1), color = def.fg,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(def.titleRes), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                            maxLines = 2, softWrap = true
                        )
                        Text(
                            stringResource(if (shown) R.string.quick_icons_shown else R.string.quick_icons_hidden),
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = shown,
                    onCheckedChange = { on ->
                        scope.launch {
                            val next = if (on) {
                                // Add back in canonical order.
                                QUICK_ICON_DEFS.map { it.key }.filter { it == def.key || it in visible }
                            } else {
                                visible.filter { it != def.key }
                            }
                            ui.settings.set(SettingsStore.QUICK_ICONS, next.joinToString(","))
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = { scope.launch { ui.settings.set(SettingsStore.QUICK_ICONS, "") } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) { Text(stringResource(R.string.quick_icons_reset), fontWeight = FontWeight.Bold) }
    }
}

// ---- 1.1.1: পেইজ ও ডিসপ্লে ----
// Reference-app settings page, rebuilt clean: the title sits on its
// own line, the subtitle below it, the toggle on the right — no
// mid-word wrapping like the reference screenshot's squeezed rows.
// Every row is a saved preference, applied immediately on Home.
@Composable
fun PageDisplayScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val refreshHours by ui.settings.pageRefreshHoursFlow.collectAsState(initial = "24")
    val artwork by ui.settings.pageArtworkFlow.collectAsState(initial = true)
    val jumuah by ui.settings.pageJumuahFlow.collectAsState(initial = true)
    val dhikrBanner by ui.settings.pageDhikrBannerFlow.collectAsState(initial = true)
    val weatherEffect by ui.settings.pageWeatherEffectFlow.collectAsState(initial = true)
    var showRefreshPicker by remember { mutableStateOf(false) }
    @Composable
    fun hourLabel(h: String): String {
        val n = h.toIntOrNull() ?: 24
        return "${ui.num(n)} ${stringResource(if (h == "1") R.string.hour_unit_one else R.string.hour_unit)}"
    }
    SettingsScaffold(stringResource(R.string.settings_page_display), ui) {
        // Auto-refresh row — opens the hour picker.
        Row(
            Modifier.fillMaxWidth().clickable { showRefreshPicker = true },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text(stringResource(R.string.page_refresh), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.page_refresh_every, hourLabel(refreshHours)),
                    fontSize = 13.sp, color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.page_refresh_sub),
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("›", fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        PageDisplayToggle(
            titleRes = R.string.page_artwork,
            subRes = R.string.page_artwork_sub,
            value = artwork,
            onChange = { scope.launch { ui.settings.set(SettingsStore.PAGE_ARTWORK, it) } }
        )
        PageDisplayToggle(
            titleRes = R.string.page_weather,
            subRes = R.string.page_weather_sub,
            value = weatherEffect,
            onChange = { scope.launch { ui.settings.set(SettingsStore.PAGE_WEATHER_EFFECT, it) } }
        )
        PageDisplayToggle(
            titleRes = R.string.page_jumuah,
            subRes = R.string.page_jumuah_sub,
            value = jumuah,
            onChange = { scope.launch { ui.settings.set(SettingsStore.PAGE_JUMUAH, it) } }
        )
        PageDisplayToggle(
            titleRes = R.string.page_dhikr_banner,
            subRes = R.string.page_dhikr_banner_sub,
            value = dhikrBanner,
            onChange = { scope.launch { ui.settings.set(SettingsStore.PAGE_DHIKR_BANNER, it) } }
        )
    }
    if (showRefreshPicker) {
        AlertDialog(
            onDismissRequest = { showRefreshPicker = false },
            title = { Text(stringResource(R.string.page_refresh), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf("1", "6", "12", "24").forEach { h ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                scope.launch { ui.settings.set(SettingsStore.PAGE_REFRESH_HOURS, h) }
                                showRefreshPicker = false
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                hourLabel(h),
                                fontSize = 15.sp, modifier = Modifier.weight(1f)
                            )
                            if (refreshHours == h) {
                                Text("✓", color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRefreshPicker = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

/** One toggle row: title on its own line, subtitle below, switch on
 * the right. The text column takes the remaining width so Bengali
 * wraps at word boundaries, never mid-word. */
@Composable
private fun PageDisplayToggle(
    titleRes: Int,
    subRes: Int,
    value: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(stringResource(titleRes), fontSize = 15.sp, fontWeight = FontWeight.Bold, softWrap = true)
            Text(
                stringResource(subRes),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, softWrap = true
            )
        }
        Switch(checked = value, onCheckedChange = onChange)
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
fun PdfSettingsScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val theme by ui.settings.flow(SettingsStore.PDF_DEFAULT_THEME, "emerald").collectAsState(initial = "emerald")
    val page by ui.settings.flow(SettingsStore.PDF_DEFAULT_PAGE, "A4").collectAsState(initial = "A4")
    SettingsScaffold(stringResource(R.string.settings_pdf), ui) {
        SectionTitle(stringResource(R.string.report_design))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("emerald", "minimal", "dark").forEach { d ->
                FilterChip(selected = theme == d, onClick = { scope.launch { ui.settings.set(SettingsStore.PDF_DEFAULT_THEME, d) } }, label = { Text(d) })
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.report_page_size))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("A4", "Letter").forEach { p ->
                FilterChip(selected = page == p, onClick = { scope.launch { ui.settings.set(SettingsStore.PDF_DEFAULT_PAGE, p) } }, label = { Text(p) })
            }
        }
    }
}

// ---- 1.1.0 (C): রিপোর্ট টেমপ্লেট (GLOBAL) ----
// The ONE template picker. The chosen template is used in EVERY PDF
// and report (prayer, dhikr/nafl/tasbih, Quran, fasting, money, yearly
// poster, pro report) via PdfHelper + ProReport. There is no second
// picker anywhere else — the old per-report picker is gone.
@Composable
fun ReportTemplateScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val savedStyle by ui.settings.reportBorderStyleFlow.collectAsState(initial = "gold_frame")
    val style = ProReport.BorderStyle.fromKey(savedStyle)
    SettingsScaffold(stringResource(R.string.report_template), ui) {
        Text(
            stringResource(R.string.report_template_sub),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        // `values()` returns an Array, and Array.chunked does not resolve
        // in this project's Kotlin setup — go through a List instead
        // (Iterable.chunked is used elsewhere in the codebase).
        ProReport.BorderStyle.values().toList().chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { s ->
                    val selected = style == s
                    Box(
                        Modifier.weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) Color(0xFFC8A252) else MaterialTheme.colorScheme.outline
                                ),
                                RoundedCornerShape(14.dp)
                            )
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { scope.launch { ui.settings.set(SettingsStore.REPORT_BORDER_STYLE, s.key) } }
                            .padding(10.dp)
                    ) {
                        Column {
                            BorderStylePreview(s)
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (ui.lang == "bn") s.nameBn else s.nameEn,
                                    fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selected) {
                                    Text("✓", color = Color(0xFFC8A252), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun DataScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    var wipeTarget by remember { mutableStateOf<String?>(null) }
    var resetConfirm by remember { mutableStateOf(false) }
    val modules = listOf(
        "prayer" to R.string.prayer_title,
        "dhikr" to R.string.dhikr_title,
        "nafl" to R.string.nafl_title,
        "quran" to R.string.quran_title,
        "fasting" to R.string.fasting_title,
        "money" to R.string.money_title,
        "notes" to R.string.notes_title,
        "tasks" to R.string.tasks_title,
        "habits" to R.string.habits_title,
        "focus" to R.string.focus_title,
        "hifz" to R.string.quran_hifz
    )
    SettingsScaffold(stringResource(R.string.settings_data), ui) {
        SectionTitle(stringResource(R.string.data_delete_module))
        modules.forEach { (key, res) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(res), fontSize = 15.sp)
                OutlinedButton(onClick = { wipeTarget = key }, modifier = Modifier.height(48.dp)) {
                    Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { resetConfirm = true },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.settings_reset)) }
        if (wipeTarget != null) {
            com.noor.apps.ui.common.ConfirmDialog(
                title = stringResource(R.string.data_delete_confirm),
                message = wipeTarget ?: "",
                onConfirm = {
                    scope.launch {
                        ui.repo.wipeModule(wipeTarget!!)
                        wipeTarget = null
                    }
                },
                onDismiss = { wipeTarget = null }
            )
        }
        if (resetConfirm) {
            AlertDialog(
                onDismissRequest = { resetConfirm = false },
                title = { Text(stringResource(R.string.settings_reset), fontWeight = FontWeight.Bold) },
                text = { Text(stringResource(R.string.settings_reset_confirm)) },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            // Reset the main toggles to defaults; data is untouched.
                            ui.settings.set(SettingsStore.LANGUAGE, "bn")
                            ui.settings.set(SettingsStore.TIME_FORMAT, "12")
                            ui.settings.set(SettingsStore.PRAYER_METHOD, "dubai")
                            ui.settings.set(SettingsStore.ASR_MADHAB, "hanafi")
                            ui.settings.set(SettingsStore.RAKAH_CONFIG, "")
                            ui.settings.set(SettingsStore.THEME_NAME, "emerald")
                            ui.settings.set(SettingsStore.ANIMATIONS, true)
                            resetConfirm = false
                        }
                    }) { Text(stringResource(R.string.confirm)) }
                },
                dismissButton = { TextButton(onClick = { resetConfirm = false }) { Text(stringResource(R.string.cancel)) } }
            )
        }
    }
}

@Composable
fun AboutScreen(ui: NoorUi) {
    val context = LocalContext.current
    SettingsScaffold(stringResource(R.string.settings_about), ui) {
        Text(stringResource(R.string.about_text), fontSize = 15.sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "${stringResource(R.string.settings_version)}: ${UpdateChecker.installedVersionName(context)} (${ui.num(UpdateChecker.installedVersionCode(context))})",
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        var feedback by remember { mutableStateOf("") }
        OutlinedTextField(value = feedback, onValueChange = { feedback = it }, label = { Text(stringResource(R.string.feedback_hint)) }, modifier = Modifier.fillMaxWidth().height(120.dp), maxLines = 5)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:bdomar.info@gmail.com")
                    putExtra(Intent.EXTRA_SUBJECT, "Noor Apps feedback")
                    putExtra(Intent.EXTRA_TEXT, feedback)
                }
                runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.settings_feedback)) }
    }
}

// ============================== PIN LOCK SCREEN (app launch gate) ==============================

@Composable
fun PinLockScreen(onUnlock: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SettingsStore(context.applicationContext) }
    val pinHash by settings.flow(SettingsStore.PIN_HASH, "").collectAsState(initial = "")
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(96.dp))
        Text(stringResource(R.string.app_name), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.pin_enter), fontSize = 16.sp)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = pin,
            onValueChange = {
                pin = it.filter { c -> c.isDigit() }
                error = false
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        if (error) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.pin_wrong), color = NoorColors.NotPrayedRed)
        }
        Spacer(Modifier.height(16.dp))
        com.noor.apps.ui.common.PrimaryButton(
            text = stringResource(R.string.notes_unlock),
            onClick = {
                if (pinHash.isNotBlank() && BackupManager.sha256(pin) == pinHash) {
                    onUnlock()
                } else {
                    error = true
                    pin = ""
                }
            }
        )
    }
}
