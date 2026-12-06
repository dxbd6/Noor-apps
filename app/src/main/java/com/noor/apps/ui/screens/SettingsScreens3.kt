package com.noor.apps.ui.screens

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.BackupManager
import com.noor.apps.util.UpdateChecker
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

// ============================== SETTINGS SNAPSHOT (for backup) ==============================

suspend fun collectSettingsSnapshot(settings: SettingsStore): JSONObject {
    val o = JSONObject()
    suspend fun <T> put(key: String, flow: kotlinx.coroutines.flow.Flow<T>) {
        val v = flow.first()
        when (v) {
            is String -> o.put(key, v)
            is Boolean -> o.put(key, v)
            is Int -> o.put(key, v)
        }
    }
    put("language", settings.languageFlow)
    put("numberDigits", settings.numberDigitsFlow)
    put("timeFormat", settings.timeFormatFlow)
    put("themeName", settings.themeNameFlow)
    put("designStyle", settings.designStyleFlow)
    put("darkTheme", settings.darkThemeFlow)
    put("animations", settings.animationsFlow)
    put("fontSize", settings.flow(SettingsStore.FONT_SIZE, "normal"))
    put("prayerLat", settings.prayerLatFlow)
    put("prayerLng", settings.prayerLngFlow)
    put("prayerMethod", settings.prayerMethodFlow)
    put("asrMadhab", settings.asrMadhabFlow)
    put("manualFajr", settings.flow(SettingsStore.MANUAL_FAJR, ""))
    put("manualSunrise", settings.flow(SettingsStore.MANUAL_SUNRISE, ""))
    put("manualDhuhr", settings.flow(SettingsStore.MANUAL_DHUHR, ""))
    put("manualAsr", settings.flow(SettingsStore.MANUAL_ASR, ""))
    put("manualMaghrib", settings.flow(SettingsStore.MANUAL_MAGHRIB, ""))
    put("manualIsha", settings.flow(SettingsStore.MANUAL_ISHA, ""))
    put("rakahConfig", settings.rakahConfigFlow)
    put("qazaTotal", settings.flow(SettingsStore.QAZA_TOTAL, 0))
    put("updateSource", settings.updateSourceFlow)
    put("updateAutoCheck", settings.updateAutoCheckFlow)
    put("updateWebsiteUrl", settings.updateWebsiteUrlFlow)
    put("profileName", settings.flow(SettingsStore.PROFILE_NAME, ""))
    put("profilePhones", settings.flow(SettingsStore.PROFILE_PHONES, ""))
    put("profileEmail", settings.flow(SettingsStore.PROFILE_EMAIL, ""))
    put("profileIntro", settings.flow(SettingsStore.PROFILE_INTRO, ""))
    put("profileWebsites", settings.flow(SettingsStore.PROFILE_WEBSITES, ""))
    put("autoLock", settings.flow(SettingsStore.AUTO_LOCK, false))
    put("hideSensitive", settings.flow(SettingsStore.HIDE_SENSITIVE, false))
    put("reminderPrayer", settings.flow(SettingsStore.REMINDER_PRAYER, true))
    put("reminderDhikr", settings.flow(SettingsStore.REMINDER_DHIKR, false))
    put("reminderFasting", settings.flow(SettingsStore.REMINDER_FASTING, false))
    put("reminderTahajjud", settings.flow(SettingsStore.REMINDER_TAHAJJUD, false))
    put("quietStart", settings.flow(SettingsStore.QUIET_START, ""))
    put("quietEnd", settings.flow(SettingsStore.QUIET_END, ""))
    put("monthColors", settings.flow(SettingsStore.MONTH_COLORS, ""))
    put("posterTemplate", settings.flow(SettingsStore.POSTER_TEMPLATE, ""))
    put("yearlyDesign", settings.flow(SettingsStore.YEARLY_DESIGN, ""))
    put("autoBackup", settings.flow(SettingsStore.AUTO_BACKUP, ""))
    put("backupRetention", settings.flow(SettingsStore.BACKUP_RETENTION, 5))
    put("homeTiles", settings.flow(SettingsStore.HOME_TILES, ""))
    put("pdfDefaultTheme", settings.flow(SettingsStore.PDF_DEFAULT_THEME, "emerald"))
    put("pdfDefaultPage", settings.flow(SettingsStore.PDF_DEFAULT_PAGE, "A4"))
    return o
}

suspend fun applySettingsSnapshot(settings: SettingsStore, json: JSONObject) {
    // Applied one by one (suspend set).
    if (json.has("language")) settings.setLanguage(json.optString("language"))
    if (json.has("numberDigits")) settings.set(SettingsStore.NUMBER_DIGITS, json.optString("numberDigits"))
    if (json.has("timeFormat")) settings.set(SettingsStore.TIME_FORMAT, json.optString("timeFormat"))
    if (json.has("themeName")) settings.set(SettingsStore.THEME_NAME, json.optString("themeName"))
    if (json.has("designStyle")) settings.set(SettingsStore.DESIGN_STYLE, json.optString("designStyle"))
    if (json.has("darkTheme")) settings.set(SettingsStore.DARK_THEME, json.optBoolean("darkTheme"))
    if (json.has("animations")) settings.set(SettingsStore.ANIMATIONS, json.optBoolean("animations"))
    if (json.has("fontSize")) settings.set(SettingsStore.FONT_SIZE, json.optString("fontSize"))
    if (json.has("prayerLat")) settings.set(SettingsStore.PRAYER_LAT, json.optString("prayerLat"))
    if (json.has("prayerLng")) settings.set(SettingsStore.PRAYER_LNG, json.optString("prayerLng"))
    if (json.has("prayerMethod")) settings.set(SettingsStore.PRAYER_METHOD, json.optString("prayerMethod"))
    if (json.has("asrMadhab")) settings.set(SettingsStore.ASR_MADHAB, json.optString("asrMadhab"))
    if (json.has("manualFajr")) settings.set(SettingsStore.MANUAL_FAJR, json.optString("manualFajr"))
    if (json.has("manualSunrise")) settings.set(SettingsStore.MANUAL_SUNRISE, json.optString("manualSunrise"))
    if (json.has("manualDhuhr")) settings.set(SettingsStore.MANUAL_DHUHR, json.optString("manualDhuhr"))
    if (json.has("manualAsr")) settings.set(SettingsStore.MANUAL_ASR, json.optString("manualAsr"))
    if (json.has("manualMaghrib")) settings.set(SettingsStore.MANUAL_MAGHRIB, json.optString("manualMaghrib"))
    if (json.has("manualIsha")) settings.set(SettingsStore.MANUAL_ISHA, json.optString("manualIsha"))
    if (json.has("rakahConfig")) settings.set(SettingsStore.RAKAH_CONFIG, json.optString("rakahConfig"))
    if (json.has("qazaTotal")) settings.set(SettingsStore.QAZA_TOTAL, json.optInt("qazaTotal"))
    if (json.has("updateSource")) settings.set(SettingsStore.UPDATE_SOURCE, json.optString("updateSource"))
    if (json.has("updateAutoCheck")) settings.set(SettingsStore.UPDATE_AUTO_CHECK, json.optBoolean("updateAutoCheck"))
    if (json.has("updateWebsiteUrl")) settings.set(SettingsStore.UPDATE_WEBSITE_URL, json.optString("updateWebsiteUrl"))
    if (json.has("profileName")) settings.set(SettingsStore.PROFILE_NAME, json.optString("profileName"))
    if (json.has("profilePhones")) settings.set(SettingsStore.PROFILE_PHONES, json.optString("profilePhones"))
    if (json.has("profileEmail")) settings.set(SettingsStore.PROFILE_EMAIL, json.optString("profileEmail"))
    if (json.has("profileIntro")) settings.set(SettingsStore.PROFILE_INTRO, json.optString("profileIntro"))
    if (json.has("profileWebsites")) settings.set(SettingsStore.PROFILE_WEBSITES, json.optString("profileWebsites"))
    if (json.has("autoLock")) settings.set(SettingsStore.AUTO_LOCK, json.optBoolean("autoLock"))
    if (json.has("hideSensitive")) settings.set(SettingsStore.HIDE_SENSITIVE, json.optBoolean("hideSensitive"))
    if (json.has("reminderPrayer")) settings.set(SettingsStore.REMINDER_PRAYER, json.optBoolean("reminderPrayer"))
    if (json.has("reminderDhikr")) settings.set(SettingsStore.REMINDER_DHIKR, json.optBoolean("reminderDhikr"))
    if (json.has("reminderFasting")) settings.set(SettingsStore.REMINDER_FASTING, json.optBoolean("reminderFasting"))
    if (json.has("reminderTahajjud")) settings.set(SettingsStore.REMINDER_TAHAJJUD, json.optBoolean("reminderTahajjud"))
    if (json.has("quietStart")) settings.set(SettingsStore.QUIET_START, json.optString("quietStart"))
    if (json.has("quietEnd")) settings.set(SettingsStore.QUIET_END, json.optString("quietEnd"))
    if (json.has("monthColors")) settings.set(SettingsStore.MONTH_COLORS, json.optString("monthColors"))
    if (json.has("posterTemplate")) settings.set(SettingsStore.POSTER_TEMPLATE, json.optString("posterTemplate"))
    if (json.has("yearlyDesign")) settings.set(SettingsStore.YEARLY_DESIGN, json.optString("yearlyDesign"))
    if (json.has("autoBackup")) settings.set(SettingsStore.AUTO_BACKUP, json.optString("autoBackup"))
    if (json.has("backupRetention")) settings.set(SettingsStore.BACKUP_RETENTION, json.optInt("backupRetention"))
    if (json.has("homeTiles")) settings.set(SettingsStore.HOME_TILES, json.optString("homeTiles"))
    if (json.has("pdfDefaultTheme")) settings.set(SettingsStore.PDF_DEFAULT_THEME, json.optString("pdfDefaultTheme"))
    if (json.has("pdfDefaultPage")) settings.set(SettingsStore.PDF_DEFAULT_PAGE, json.optString("pdfDefaultPage"))
}

// ============================== BACKUP & RESTORE + TRANSFER ==============================

private val BACKUP_MODULES = listOf(
    "prayer", "dhikr", "nafl", "quran", "fasting", "money", "notes", "tasks",
    "habits", "focus", "goals", "categories", "amals"
)

@Composable
fun BackupScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var scopeSel by remember { mutableStateOf("complete") }
    var customModules by remember { mutableStateOf(setOf<String>()) }
    var password by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var lastChecksum by remember { mutableStateOf("") }
    val history by ui.repo.misc.getBackupHistory().collectAsState(initial = emptyList())
    val qazaTotal by ui.settings.flow(SettingsStore.QAZA_TOTAL, 0).collectAsState(initial = 0)
    val backupSuccessLabel = stringResource(R.string.backup_success)
    val backupTicketLabel = stringResource(R.string.backup_ticket)
    val backupFailedLabel = stringResource(R.string.backup_failed)
    val restoreSuccessLabel = stringResource(R.string.restore_success)
    val restoreFailedLabel = stringResource(R.string.restore_failed)
    val transferCreatedLabel = stringResource(R.string.transfer_created)
    val transferTicketMismatchLabel = stringResource(R.string.transfer_ticket_mismatch)

    // Restore state.
    var restoreJson by remember { mutableStateOf<String?>(null) }
    var restorePreview by remember { mutableStateOf<BackupManager.ImportPreview?>(null) }
    var restoreMode by remember { mutableStateOf("replace") }
    var restorePassword by remember { mutableStateOf("") }
    // Transfer state.
    var transferPassword by remember { mutableStateOf("") }
    var transferTicket by remember { mutableStateOf("") }
    var receiveTicket by remember { mutableStateOf("") }
    var receivePassword by remember { mutableStateOf("") }
    var receiveJson by remember { mutableStateOf<String?>(null) }

    val pickRestoreFile = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) {
                restoreJson = text
                restorePreview = BackupManager.previewImport(text, restorePassword.ifBlank { null })
            }
        }
    }
    val pickReceiveFile = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch(Dispatchers.IO) {
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text != null) receiveJson = text
        }
    }

    SettingsScaffold(stringResource(R.string.backup_title), ui) {
        SectionTitle(stringResource(R.string.backup_scope))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                stringResource(R.string.scope_complete) to "complete",
                stringResource(R.string.scope_records) to "records",
                stringResource(R.string.scope_settings) to "settings",
                stringResource(R.string.scope_custom) to "custom"
            ).forEach { (label, key) ->
                FilterChip(selected = scopeSel == key, onClick = { scopeSel = key }, label = { Text(label, fontSize = 12.sp) })
            }
        }
        if (scopeSel == "custom") {
            Spacer(Modifier.height(8.dp))
            BACKUP_MODULES.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = customModules.contains(m),
                        onCheckedChange = { checked ->
                            customModules = if (checked) customModules + m else customModules - m
                        }
                    )
                    Text(m)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text(stringResource(R.string.backup_password)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        com.noor.apps.ui.common.PrimaryButton(
            text = stringResource(R.string.backup_now),
            onClick = {
                scope.launch {
                    try {
                        val snapshot = collectSettingsSnapshot(ui.settings)
                        val result = withContext(Dispatchers.IO) {
                            BackupManager.export(
                                ui.repo, scopeSel, customModules,
                                password.ifBlank { null }, qazaTotal, snapshot
                            )
                        }
                        val fileName = "noor-backup-${System.currentTimeMillis()}.json"
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NoorApps")
                        }
                        val uri = context.contentResolver.insert(MediaStore.Files.getContentUri("external"), values)
                        uri?.let {
                            context.contentResolver.openOutputStream(it)?.use { out ->
                                out.write(result.json.toByteArray(Charsets.UTF_8))
                            }
                        }
                        ui.repo.misc.insertBackupHistory(
                            com.noor.apps.data.db.BackupHistory(
                                UUID.randomUUID().toString(), fileName,
                                System.currentTimeMillis(), result.sizeBytes.toLong(),
                                result.checksum, scopeSel
                            )
                        )
                        lastChecksum = result.checksum
                        status = "$backupSuccessLabel · $backupTicketLabel: ${BackupManager.verificationTicket(result.checksum)}"
                    } catch (e: Exception) {
                        status = backupFailedLabel
                    }
                }
            }
        )
        if (status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(status, fontSize = 13.sp, color = NoorColors.PrayedGreen)
        }
        if (lastChecksum.isNotBlank()) {
            Text(
                "${stringResource(R.string.backup_checksum)}: ${lastChecksum.take(16)}…",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.backup_history))
        if (history.isEmpty()) {
            Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        }
        history.take(10).forEach { h ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(h.name, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(
                        "${h.scope} · ${ui.num(h.sizeBytes)} B · ${BackupManager.verificationTicket(h.checksum)}",
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = { scope.launch { ui.repo.misc.deleteBackupHistory(h.id) } }) {
                    Text(stringResource(R.string.delete))
                }
            }
        }

        // ---- Restore ----
        Spacer(Modifier.height(16.dp))
        SectionTitle(stringResource(R.string.backup_import))
        OutlinedTextField(
            value = restorePassword, onValueChange = { restorePassword = it },
            label = { Text(stringResource(R.string.backup_password)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { pickRestoreFile.launch("*/*") }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text(stringResource(R.string.backup_import))
        }
        restorePreview?.let { preview ->
            Spacer(Modifier.height(8.dp))
            NoorCard {
                Text(stringResource(R.string.backup_import_preview), fontWeight = FontWeight.Bold)
                Text(
                    "${stringResource(R.string.backup_checksum)}: ${if (preview.checksumOk) "✓" else "✗"}",
                    color = if (preview.checksumOk) NoorColors.PrayedGreen else NoorColors.NotPrayedRed
                )
                preview.modules.forEach { (k, v) ->
                    Text("$k: ${ui.num(v)}", fontSize = 13.sp)
                }
                if (preview.encrypted) {
                    Text(stringResource(R.string.backup_password), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = restoreMode == "replace", onClick = { restoreMode = "replace" }, label = { Text(stringResource(R.string.restore_complete)) })
                FilterChip(selected = restoreMode == "merge", onClick = { restoreMode = "merge" }, label = { Text(stringResource(R.string.restore_merge)) })
            }
            Spacer(Modifier.height(8.dp))
            com.noor.apps.ui.common.PrimaryButton(
                text = stringResource(R.string.restore_preview),
                onClick = {
                    scope.launch {
                        val json = restoreJson ?: return@launch
                        val inserted = withContext(Dispatchers.IO) {
                            BackupManager.restore(ui.repo, json, restorePassword.ifBlank { null }, restoreMode)
                        }
                        if (inserted >= 0) {
                            withContext(Dispatchers.IO) {
                                BackupManager.extrasFrom(json, restorePassword.ifBlank { null })
                            }?.let { extras ->
                                if (extras.qazaTotal > 0) ui.settings.set(SettingsStore.QAZA_TOTAL, extras.qazaTotal)
                                extras.settings?.let { applySettingsSnapshot(ui.settings, it) }
                            }
                            status = "$restoreSuccessLabel · ${ui.num(inserted)}"
                        } else {
                            status = restoreFailedLabel
                        }
                        restorePreview = null
                        restoreJson = null
                    }
                }
            )
        }

        // ---- Phone-to-phone transfer ----
        Spacer(Modifier.height(16.dp))
        SectionTitle(stringResource(R.string.transfer_title))
        Text(stringResource(R.string.transfer_hint), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = transferPassword, onValueChange = { transferPassword = it },
            label = { Text(stringResource(R.string.transfer_password_hint)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                scope.launch {
                    try {
                        val snapshot = collectSettingsSnapshot(ui.settings)
                        val result = withContext(Dispatchers.IO) {
                            BackupManager.export(
                                ui.repo, "complete", emptySet(),
                                transferPassword.ifBlank { null }, qazaTotal, snapshot
                            )
                        }
                        val file = File(context.cacheDir, "noor-transfer.json")
                        file.writeText(result.json)
                        transferTicket = BackupManager.verificationTicket(result.checksum)
                        val uri = FileProvider.getUriForFile(context, "com.noor.apps.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, context.getString(R.string.transfer_send)))
                        status = "$transferCreatedLabel · $backupTicketLabel: $transferTicket"
                    } catch (e: Exception) {
                        status = backupFailedLabel
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.transfer_send)) }
        if (transferTicket.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("${stringResource(R.string.backup_ticket)}: $transferTicket", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = receiveTicket, onValueChange = { receiveTicket = it },
            label = { Text(stringResource(R.string.transfer_ticket_hint)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = receivePassword, onValueChange = { receivePassword = it },
            label = { Text(stringResource(R.string.transfer_password_hint)) },
            singleLine = true, visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { pickReceiveFile.launch("*/*") }, modifier = Modifier.weight(1f).height(52.dp)) {
                Text(stringResource(R.string.transfer_receive))
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val json = receiveJson ?: return@launch
                        val preview = withContext(Dispatchers.IO) {
                            BackupManager.previewImport(json, receivePassword.ifBlank { null })
                        }
                        if (preview == null || !preview.checksumOk) {
                            status = restoreFailedLabel
                            return@launch
                        }
                        val checksum = JSONObject(json).optString("checksum", "")
                        if (receiveTicket.isNotBlank() && BackupManager.verificationTicket(checksum).uppercase() != receiveTicket.trim().uppercase()) {
                            status = transferTicketMismatchLabel
                            return@launch
                        }
                        val inserted = withContext(Dispatchers.IO) {
                            BackupManager.restore(ui.repo, json, receivePassword.ifBlank { null }, "replace")
                        }
                        status = if (inserted >= 0) "$restoreSuccessLabel · ${ui.num(inserted)}" else restoreFailedLabel
                        receiveJson = null
                    }
                },
                modifier = Modifier.weight(1f).height(52.dp)
            ) { Text(stringResource(R.string.restore_preview)) }
        }
    }
}

// ============================== APP UPDATE ==============================

@Composable
fun UpdateScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val source by ui.settings.updateSourceFlow.collectAsState(initial = "github")
    val autoCheck by ui.settings.updateAutoCheckFlow.collectAsState(initial = true)
    val websiteUrl by ui.settings.updateWebsiteUrlFlow.collectAsState(initial = "https://www.bdomar.com/amalos/update.json")
    val lastChecked by ui.settings.updateLastCheckFlow.collectAsState(initial = "")
    var manifest by remember { mutableStateOf<UpdateChecker.Manifest?>(null) }
    var status by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var websiteEdit by remember { mutableStateOf(websiteUrl) }

    val installedCode = UpdateChecker.installedVersionCode(context)
    val installedName = UpdateChecker.installedVersionName(context)

    suspend fun checkNow() {
        status = context.getString(R.string.update_downloading)
        val url = UpdateChecker.manifestUrlFor(source, websiteUrl)
        val m = withContext(Dispatchers.IO) { UpdateChecker.checkForUpdate(context, url) }
        manifest = m
        scope.launch {
            ui.settings.set(SettingsStore.UPDATE_LAST_CHECK, java.time.LocalDateTime.now().toString())
        }
        status = if (m == null) {
            context.getString(R.string.update_failed)
        } else if (m.versionCode > installedCode) {
            context.getString(R.string.update_available)
        } else {
            context.getString(R.string.update_up_to_date)
        }
    }

    SettingsScaffold(stringResource(R.string.update_title), ui) {
        NoorCard {
            Text("${stringResource(R.string.update_installed)}: $installedName (${ui.num(installedCode)})", fontWeight = FontWeight.Bold)
            if (lastChecked.isNotBlank()) {
                Text("${stringResource(R.string.update_last_checked)}: $lastChecked", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.update_source))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("github" to "GitHub", "vercel" to "Vercel", "website" to "Website").forEach { (key, label) ->
                FilterChip(selected = source == key, onClick = { scope.launch { ui.settings.set(SettingsStore.UPDATE_SOURCE, key) } }, label = { Text(label) })
            }
        }
        if (source == "website") {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = websiteEdit, onValueChange = { websiteEdit = it },
                label = { Text(stringResource(R.string.update_website_url)) },
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = { scope.launch { ui.settings.set(SettingsStore.UPDATE_WEBSITE_URL, websiteEdit.trim()) } },
                modifier = Modifier.height(48.dp)
            ) { Text(stringResource(R.string.save)) }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.update_auto), modifier = Modifier.weight(1f))
            Switch(checked = autoCheck, onCheckedChange = { scope.launch { ui.settings.set(SettingsStore.UPDATE_AUTO_CHECK, it) } })
        }
        Spacer(Modifier.height(12.dp))
        com.noor.apps.ui.common.PrimaryButton(
            text = stringResource(R.string.update_check_now),
            onClick = { scope.launch { checkNow() } }
        )
        if (status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(status, fontSize = 14.sp, color = if (status == context.getString(R.string.update_failed)) NoorColors.NotPrayedRed else NoorColors.PrayedGreen)
        }
        manifest?.let { m ->
            Spacer(Modifier.height(12.dp))
            NoorCard(goldBorder = true) {
                Text("${stringResource(R.string.update_available)}: ${m.versionName} (${ui.num(m.versionCode)})", fontWeight = FontWeight.Bold)
                val changelog = if (ui.lang == "bn") m.changelogBn else m.changelogEn
                if (changelog.isNotBlank()) {
                    Text("${stringResource(R.string.update_changelog)}: $changelog", fontSize = 13.sp)
                }
                Spacer(Modifier.height(8.dp))
                if (downloading) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            downloading = true
                            progress = 0f
                            val ok = withContext(Dispatchers.IO) {
                                try {
                                    val url = java.net.URL(m.apkUrl)
                                    val conn = url.openConnection() as java.net.HttpURLConnection
                                    conn.connectTimeout = 15000
                                    conn.readTimeout = 60000
                                    val total = conn.contentLengthLong.coerceAtLeast(1)
                                    val file = File(context.cacheDir, "noor-update.apk")
                                    conn.inputStream.use { input ->
                                        file.outputStream().use { out ->
                                            val buf = ByteArray(8192)
                                            var read: Int
                                            var done = 0L
                                            while (input.read(buf).also { read = it } != -1) {
                                                out.write(buf, 0, read)
                                                done += read
                                                progress = (done.toFloat() / total).coerceIn(0f, 1f)
                                            }
                                        }
                                    }
                                    val verified = UpdateChecker.verifyDownloadedApk(context, file, m)
                                    if (verified) {
                                        UpdateChecker.installApk(context, file)
                                        true
                                    } else {
                                        file.delete()
                                        false
                                    }
                                } catch (e: Exception) {
                                    false
                                }
                            }
                            downloading = false
                            status = if (ok) context.getString(R.string.update_install) else context.getString(R.string.update_verify_failed)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) { Text(stringResource(R.string.update_download)) }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { UpdateChecker.openUnknownSourcesSettings(context) }) {
                    Text(stringResource(R.string.update_install_unknown))
                }
            }
        }
    }
}

// ============================== MORE ==============================

@Composable
fun MoreScreen(ui: NoorUi) {
    // 1.0.5: grouped feature list + search (Nur-style "সব ফিচার ও আমল").
    // Typing filters every item across all groups; empty query shows the
    // four groups exactly as before.
    var query by remember { mutableStateOf("") }
    val sections: List<Pair<Int, List<Pair<String, String>>>> = listOf(
        R.string.more_worship to listOf(
            // 1.1.3 (C): prayer times live on their own sub-page now.
            stringResource(R.string.prayer_times_title) to "prayer_times",
            stringResource(R.string.dhikr_title) to "dhikr",
            stringResource(R.string.nafl_title) to "nafl",
            stringResource(R.string.tasbih_title) to "tasbih_first",
            stringResource(R.string.fasting_title) to "fasting",
            stringResource(R.string.quran_hifz) to "quran",
            stringResource(R.string.zakat_title) to "zakat"
        ),
        R.string.more_life to listOf(
            stringResource(R.string.notes_title) to "notes",
            stringResource(R.string.tasks_title) to "tasks",
            stringResource(R.string.habits_title) to "habits",
            stringResource(R.string.focus_title) to "focus",
            stringResource(R.string.goals_title) to "goals",
            stringResource(R.string.stats_title) to "stats"
        ),
        R.string.more_money to listOf(
            stringResource(R.string.money_title) to "money",
            stringResource(R.string.reports_title) to "reports"
        ),
        R.string.more_settings_data to listOf(
            stringResource(R.string.settings_title) to "settings",
            stringResource(R.string.settings_categories) to "categories",
            stringResource(R.string.backup_title) to "backup",
            stringResource(R.string.update_title) to "update",
            stringResource(R.string.amal_my_amals) to "add_amal"
        )
    )
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.more_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text(stringResource(R.string.more_search)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        if (query.isBlank()) {
            // 1.1.4 (A): categories used to live only in the LAST section,
            // below the fold — the user opened More and never saw it, so
            // the move "did not happen". Promote it to a full-width card
            // at the top. The settings-section entry stays, so search
            // still finds it.
            NoorCard(onClick = { ui.navigate("categories") }) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_categories), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(stringResource(R.string.settings_categories_sub), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            sections.forEach { (titleRes, items) ->
                SectionTitle(stringResource(titleRes))
                MoreGrid(ui, items)
            }
        } else {
            val matches = sections.flatMap { it.second }
                .filter { (label, _) -> label.contains(query, ignoreCase = true) }
            if (matches.isEmpty()) {
                Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                SectionTitle(stringResource(R.string.search_results))
                MoreGrid(ui, matches)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MoreGrid(ui: NoorUi, items: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth()) {
        items.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (label, route) ->
                    NoorCard(
                        modifier = Modifier.weight(1f),
                        onClick = { ui.navigate(route) }
                    ) {
                        Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
