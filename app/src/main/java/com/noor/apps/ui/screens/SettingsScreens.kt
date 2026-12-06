package com.noor.apps.ui.screens

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.noor.apps.R
import com.noor.apps.data.RakahConfig
import com.noor.apps.data.RakahParts
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.Category
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.TimePickerField
import com.noor.apps.ui.common.moduleLabelRes
import com.noor.apps.ui.common.profileInitials
import com.noor.apps.ui.theme.DESIGN_STYLES
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.ui.theme.THEMES
import com.noor.apps.util.BackupManager
import com.noor.apps.util.PrayerCalc
import com.noor.apps.util.ProReport
import com.noor.apps.util.UpdateChecker
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

// ============================== SETTINGS HUB (Facebook style, 1.0.6) ==============================
// Facebook-mobile look: profile card on top, live search bar, grouped
// sections with small grey headers, every row a circular tinted icon +
// bold title + grey subtitle + chevron (or a live toggle for the two
// notification rows). ONLY the layout changed — all 15 settings screens
// from 1.0.5 stay reachable at the same routes.

private enum class HubToggle { NONE, REMINDER_PRAYER, ANIMATIONS }

private data class HubRow(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tintBg: Color,
    val tintFg: Color,
    val route: String?,
    val toggle: HubToggle = HubToggle.NONE
)

@Composable
private fun HubSectionHeader(text: String) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    )
}

@Composable
private fun HubRowView(
    ui: NoorUi,
    row: HubRow,
    reminderPrayer: Boolean,
    animations: Boolean,
    onToggleReminder: (Boolean) -> Unit,
    onToggleAnimations: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (row.route != null) Modifier.clickable { ui.navigate(row.route) } else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(row.tintBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(row.icon, contentDescription = null, tint = row.tintFg, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                row.title, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                row.subtitle, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        when (row.toggle) {
            HubToggle.REMINDER_PRAYER -> Switch(checked = reminderPrayer, onCheckedChange = onToggleReminder)
            HubToggle.ANIMATIONS -> Switch(checked = animations, onCheckedChange = onToggleAnimations)
            HubToggle.NONE -> Text("›", fontSize = 20.sp, color = NoorColors.SoftGold)
        }
    }
}

@Composable
fun SettingsScreen(ui: NoorUi) {
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val profileName by ui.settings.flow(SettingsStore.PROFILE_NAME, "").collectAsState(initial = "")
    val lang by ui.settings.languageFlow.collectAsState(initial = "bn")
    val timeFormat by ui.settings.timeFormatFlow.collectAsState(initial = "12")
    val designStyleKey by ui.settings.designStyleFlow.collectAsState(initial = "classic")
    val fontSize by ui.settings.flow(SettingsStore.FONT_SIZE, "normal").collectAsState(initial = "normal")
    val reminderPrayer by ui.settings.flow(SettingsStore.REMINDER_PRAYER, true).collectAsState(initial = true)
    val animations by ui.settings.animationsFlow.collectAsState(initial = true)
    val pdfTheme by ui.settings.flow(SettingsStore.PDF_DEFAULT_THEME, "emerald").collectAsState(initial = "emerald")
    val pdfPage by ui.settings.flow(SettingsStore.PDF_DEFAULT_PAGE, "A4").collectAsState(initial = "A4")
    // 1.1.0 (C): current global report template, shown as the hub subtitle.
    val reportStyleKey by ui.settings.reportBorderStyleFlow.collectAsState(initial = "gold_frame")
    val reportStyleName = ProReport.BorderStyle.fromKey(reportStyleKey).let {
        if (ui.lang == "bn") it.nameBn else it.nameEn
    }
    // 1.1.1: Page & Display refresh interval, shown as the hub subtitle.
    val refreshHours by ui.settings.pageRefreshHoursFlow.collectAsState(initial = "24")
    val refreshLabel = "${ui.num(refreshHours.toIntOrNull() ?: 24)} ${
        stringResource(if (refreshHours == "1") R.string.hour_unit_one else R.string.hour_unit)
    }"

    val fontSizeLabel = when (fontSize) {
        "small" -> stringResource(R.string.font_small)
        "large" -> stringResource(R.string.font_large)
        else -> stringResource(R.string.font_normal)
    }
    val styleName = DESIGN_STYLES.firstOrNull { it.key == designStyleKey }?.let {
        if (ui.lang == "bn") it.nameBn else it.nameEn
    } ?: ""
    val langLabel = if (lang == "bn") "বাংলা" else "English"
    val timeLabel = "${ui.num(timeFormat.toIntOrNull() ?: 12)} ${stringResource(R.string.time)}"
    val installedName = UpdateChecker.installedVersionName(context)
    val installedCode = UpdateChecker.installedVersionCode(context)

    // Circular-icon tints (Facebook-style pastel chips).
    val tints = listOf(
        Color(0xFFE8F3EE) to Color(0xFF0E7A5F),
        Color(0xFFFDF3E3) to Color(0xFFB07D2B),
        Color(0xFFE9EEF7) to Color(0xFF3B5B9E),
        Color(0xFFF3E8F7) to Color(0xFF7A3B9E),
        Color(0xFFE6F4F1) to Color(0xFF0B6B5B)
    )
    fun tint(i: Int): Pair<Color, Color> = tints[i % tints.size]

    // Every 1.0.5 hub row, grouped. The "অক্ষরের আকার" row is a shortcut
    // into the Appearance screen (that screen holds the font-size picker);
    // the রিমাইন্ডার switch drives the prayer reminder (the main one) and
    // tapping the row opens the full reminders screen.
    val groups: List<Pair<Int, List<HubRow>>> = listOf(
        R.string.settings_group_account to listOf(
            HubRow(
                stringResource(R.string.settings_profile),
                "${stringResource(R.string.profile_name)}, ${stringResource(R.string.profile_phones)}, ${stringResource(R.string.profile_email)}",
                Icons.Filled.Person, tint(0).first, tint(0).second, "settings_profile"
            ),
            HubRow(
                stringResource(R.string.settings_pin),
                stringResource(R.string.settings_pin_sub),
                Icons.Filled.Lock, tint(1).first, tint(1).second, "settings_pin"
            ),
            HubRow(
                stringResource(R.string.backup_title),
                stringResource(R.string.settings_backup_sub),
                Icons.Filled.Backup, tint(2).first, tint(2).second, "backup"
            ),
            HubRow(
                stringResource(R.string.settings_data),
                stringResource(R.string.settings_data_sub),
                Icons.Filled.Storage, tint(3).first, tint(3).second, "settings_data"
            )
        ),
        R.string.settings_group_appearance to listOf(
            HubRow(
                stringResource(R.string.settings_appearance), styleName,
                Icons.Filled.Palette, tint(0).first, tint(0).second, "settings_appearance"
            ),
            HubRow(
                stringResource(R.string.appearance_font_size), fontSizeLabel,
                Icons.Filled.TextFields, tint(1).first, tint(1).second, "settings_appearance"
            ),
            HubRow(
                stringResource(R.string.settings_language), "$langLabel · $timeLabel",
                Icons.Filled.Language, tint(2).first, tint(2).second, "settings_language"
            ),
            HubRow(
                stringResource(R.string.settings_home_arr),
                stringResource(R.string.home_arrange_sub),
                Icons.Filled.Home, tint(3).first, tint(3).second, "settings_home"
            ),
            HubRow(
                stringResource(R.string.settings_page_display),
                stringResource(R.string.page_refresh_every, refreshLabel),
                Icons.Filled.DisplaySettings, tint(4).first, tint(4).second, "settings_page_display"
            ),
            HubRow(
                stringResource(R.string.settings_modules),
                stringResource(R.string.animations_toggle),
                Icons.Filled.Tune, tint(4).first, tint(4).second, "settings_modules"
            )
        ),
        R.string.settings_group_prayer to listOf(
            HubRow(
                stringResource(R.string.timetable),
                "${stringResource(R.string.location)}, ${stringResource(R.string.method_name)}, ${stringResource(R.string.asr_madhab)}",
                Icons.Filled.Schedule, tint(0).first, tint(0).second, "settings_timetable"
            ),
            HubRow(
                stringResource(R.string.settings_nafl_dhikr),
                stringResource(R.string.settings_nafl_sub),
                Icons.Filled.Spa, tint(1).first, tint(1).second, "settings_nafl_dhikr"
            ),
            HubRow(
                stringResource(R.string.settings_categories),
                stringResource(R.string.settings_categories_sub),
                Icons.Filled.Category, tint(2).first, tint(2).second, "categories"
            ),
            HubRow(
                stringResource(R.string.settings_pdf),
                "${stringResource(R.string.report_design)} · $pdfTheme · $pdfPage",
                Icons.Filled.PictureAsPdf, tint(3).first, tint(3).second, "settings_pdf"
            ),
            HubRow(
                stringResource(R.string.report_template),
                reportStyleName,
                Icons.Filled.Style, tint(4).first, tint(4).second, "settings_report_template"
            )
        ),
        R.string.settings_group_notifications to listOf(
            HubRow(
                stringResource(R.string.settings_reminders),
                "${stringResource(R.string.prayer_title)}, ${stringResource(R.string.fasting_title)}, ${stringResource(R.string.dhikr_title)}",
                Icons.Filled.Notifications, tint(0).first, tint(0).second,
                "settings_reminders", HubToggle.REMINDER_PRAYER
            ),
            HubRow(
                stringResource(R.string.animations_toggle),
                stringResource(R.string.settings_animations_sub),
                Icons.Filled.Animation, tint(1).first, tint(1).second,
                null, HubToggle.ANIMATIONS
            )
        ),
        R.string.settings_group_help to listOf(
            HubRow(
                stringResource(R.string.update_title),
                "${stringResource(R.string.settings_version)}: $installedName (${ui.num(installedCode)})",
                Icons.Filled.SystemUpdate, tint(0).first, tint(0).second, "update"
            ),
            HubRow(
                stringResource(R.string.settings_about),
                stringResource(R.string.settings_about_sub),
                Icons.Filled.Info, tint(1).first, tint(1).second, "settings_about"
            )
        )
    )

    val searching = query.isNotBlank()
    val matches = if (searching) {
        groups.flatMap { it.second }.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    } else {
        emptyList()
    }

    fun onToggleReminder(value: Boolean) {
        scope.launch { ui.settings.set(SettingsStore.REMINDER_PRAYER, value) }
    }
    fun onToggleAnimations(value: Boolean) {
        scope.launch { ui.settings.set(SettingsStore.ANIMATIONS, value) }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.settings_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text(stringResource(R.string.settings_search)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        if (!searching) {
            // ---- Profile card (Facebook-style) ----
            Row(
                Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { ui.navigate("settings_profile") }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(NoorColors.DeepEmerald),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        profileInitials(profileName),
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (profileName.isBlank()) stringResource(R.string.settings_profile) else profileName,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        stringResource(R.string.profile_view), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("›", fontSize = 20.sp, color = NoorColors.SoftGold)
            }
            groups.forEach { (headerRes, rows) ->
                HubSectionHeader(stringResource(headerRes))
                rows.forEach { row ->
                    HubRowView(ui, row, reminderPrayer, animations, ::onToggleReminder, ::onToggleAnimations)
                }
            }
        } else {
            // ---- Live search: flat filtered rows across all groups ----
            if (matches.isEmpty()) {
                Text(
                    stringResource(R.string.no_data), fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                HubSectionHeader(stringResource(R.string.search_results))
                matches.forEach { row ->
                    HubRowView(ui, row, reminderPrayer, animations, ::onToggleReminder, ::onToggleAnimations)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${stringResource(R.string.settings_version)}: $installedName (${ui.num(installedCode)})",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
    }
}


@Composable
fun SettingsScaffold(title: String, ui: NoorUi, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { ui.back() }) { Text("‹ ${stringResource(R.string.back)}") }
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        content()
        Spacer(Modifier.height(24.dp))
    }
}

// ============================== PROFILE ==============================

@Composable
fun ProfileScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val settings = ui.settings
    var name by remember { mutableStateOf("") }
    var phones by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var intro by remember { mutableStateOf("") }
    var websites by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        name = settings.flow(SettingsStore.PROFILE_NAME, "").first()
        phones = settings.flow(SettingsStore.PROFILE_PHONES, "").first()
        email = settings.flow(SettingsStore.PROFILE_EMAIL, "").first()
        intro = settings.flow(SettingsStore.PROFILE_INTRO, "").first()
        websites = settings.flow(SettingsStore.PROFILE_WEBSITES, "").first()
        loaded = true
    }
    SettingsScaffold(stringResource(R.string.settings_profile), ui) {
        if (!loaded) return@SettingsScaffold
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.profile_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = phones, onValueChange = { phones = it }, label = { Text(stringResource(R.string.profile_phones)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(stringResource(R.string.profile_email)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = intro, onValueChange = { intro = it }, label = { Text(stringResource(R.string.profile_intro)) }, modifier = Modifier.fillMaxWidth().height(100.dp), maxLines = 4)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value = websites, onValueChange = { websites = it }, label = { Text(stringResource(R.string.profile_websites)) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        com.noor.apps.ui.common.PrimaryButton(
            text = stringResource(R.string.save),
            onClick = {
                scope.launch {
                    settings.set(SettingsStore.PROFILE_NAME, name)
                    settings.set(SettingsStore.PROFILE_PHONES, phones)
                    settings.set(SettingsStore.PROFILE_EMAIL, email)
                    settings.set(SettingsStore.PROFILE_INTRO, intro)
                    settings.set(SettingsStore.PROFILE_WEBSITES, websites)
                    saved = true
                }
            }
        )
        if (saved) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.fasting_saved), color = NoorColors.PrayedGreen)
        }
    }
}

// ============================== APPEARANCE (6 themes) ==============================

@Composable
fun AppearanceScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val themeName by ui.settings.themeNameFlow.collectAsState(initial = "emerald")
    val designStyleKey by ui.settings.designStyleFlow.collectAsState(initial = "classic")
    val fontSize by ui.settings.flow(SettingsStore.FONT_SIZE, "normal").collectAsState(initial = "normal")

    SettingsScaffold(stringResource(R.string.settings_appearance), ui) {
        // Design styles: 4 visibly different looks (card shape, spacing,
        // typography emphasis). Picking a style also applies its default
        // palette; the colour theme below can still be changed afterwards.
        SectionTitle(stringResource(R.string.design_style))
        DESIGN_STYLES.forEach { style ->
            val selected = designStyleKey == style.key
            NoorCard(
                onClick = {
                    scope.launch {
                        ui.settings.set(SettingsStore.DESIGN_STYLE, style.key)
                        ui.settings.set(SettingsStore.THEME_NAME, style.paletteKey)
                    }
                },
                goldBorder = selected
            ) {
                Column(Modifier.fillMaxWidth()) {
                    Text(if (ui.lang == "bn") style.nameBn else style.nameEn, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(
                        if (ui.lang == "bn") style.descBn else style.descEn,
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // 1.0.2 preview strip: header colour + palette swatches, so
                    // each style reads as a different design at a glance.
                    val palette = THEMES.firstOrNull { it.key == style.paletteKey }
                    if (palette != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth().height(28.dp).clip(MaterialTheme.shapes.small)) {
                            Box(Modifier.weight(1f).background(style.headerBg))
                            Box(Modifier.weight(1f).background(palette.surface))
                            Box(Modifier.weight(1f).background(palette.primary))
                            Box(Modifier.weight(1f).background(palette.accent))
                        }
                    }
                    if (selected) {
                        Text("✓ ${stringResource(R.string.done)}", fontSize = 12.sp, color = NoorColors.PrayedGreen)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.appearance_themes))
        THEMES.forEach { theme ->
            val selected = themeName == theme.key
            NoorCard(
                onClick = { scope.launch { ui.settings.set(SettingsStore.THEME_NAME, theme.key) } },
                goldBorder = selected
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape)
                            .background(theme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(theme.accent))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (ui.lang == "bn") theme.nameBn else theme.nameEn, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            if (selected) "✓ ${stringResource(R.string.done)}" else "",
                            fontSize = 12.sp, color = NoorColors.PrayedGreen
                        )
                    }
                }
                // Live preview strip.
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().height(28.dp).clip(MaterialTheme.shapes.small).background(theme.background)) {
                    Box(Modifier.weight(1f).background(theme.surfaceVariant))
                    Box(Modifier.weight(1f).background(theme.primary))
                    Box(Modifier.weight(1f).background(theme.accent))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        // System theme.
        NoorCard(
            onClick = { scope.launch { ui.settings.set(SettingsStore.THEME_NAME, "system") } },
            goldBorder = themeName == "system"
        ) {
            Text(stringResource(R.string.theme_system), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(stringResource(R.string.settings_about), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.appearance_font_size))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                stringResource(R.string.font_small) to "small",
                stringResource(R.string.font_normal) to "normal",
                stringResource(R.string.font_large) to "large"
            ).forEach { (label, key) ->
                FilterChip(
                    selected = fontSize == key,
                    onClick = { scope.launch { ui.settings.set(SettingsStore.FONT_SIZE, key) } },
                    label = { Text(label) }
                )
            }
        }
    }
}

// ============================== LANGUAGE & REGION ==============================

@Composable
fun LanguageScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val lang by ui.settings.languageFlow.collectAsState(initial = "bn")
    val timeFormat by ui.settings.timeFormatFlow.collectAsState(initial = "12")

    SettingsScaffold(stringResource(R.string.settings_language), ui) {
        Text(stringResource(R.string.language_note), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.language_bengali) + " / " + stringResource(R.string.language_english))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = lang == "bn", onClick = { scope.launch { ui.settings.setLanguage("bn") } }, label = { Text("বাংলা") })
            FilterChip(selected = lang == "en", onClick = { scope.launch { ui.settings.setLanguage("en") } }, label = { Text("English") })
        }
        Spacer(Modifier.height(12.dp))
        SectionTitle(stringResource(R.string.time))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = timeFormat == "12", onClick = { scope.launch { ui.settings.set(SettingsStore.TIME_FORMAT, "12") } }, label = { Text("12 ${stringResource(R.string.time)}") })
            FilterChip(selected = timeFormat == "24", onClick = { scope.launch { ui.settings.set(SettingsStore.TIME_FORMAT, "24") } }, label = { Text("24 ${stringResource(R.string.time)}") })
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${com.noor.apps.util.Formatters.clockTime("15:30", false, ui.bnDigits)} / ${com.noor.apps.util.Formatters.clockTime("15:30", true, ui.bnDigits)}",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ============================== CATEGORIES (unified tree) ==============================

private val CATEGORY_MODULES = listOf(
    "dhikr", "prayer", "quran", "money", "notes", "nafl", "tasks", "habits", "fasting", "focus", "health", "amal", "time"
)

@Composable
fun CategoriesScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    // 1.1.4 (A): remember the module the user was managing — reopening
    // management used to always land on the "dhikr" tab, so a money /
    // notes / tasks category change looked like it had not happened.
    val lastModule by ui.settings.categoriesLastModuleFlow.collectAsState(initial = "dhikr")
    var moduleOverride by remember { mutableStateOf<String?>(null) }
    val module = moduleOverride ?: lastModule
    val all by ui.repo.categories.getByModuleAll(module).collectAsState(initial = emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var parentForAdd by remember { mutableStateOf("") }
    var renameCat by remember { mutableStateOf<Category?>(null) }
    var deleteCat by remember { mutableStateOf<Category?>(null) }

    SettingsScaffold(stringResource(R.string.settings_categories), ui) {
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(CATEGORY_MODULES.size) { i ->
                val m = CATEGORY_MODULES[i]
                FilterChip(
                    selected = module == m,
                    onClick = {
                        moduleOverride = m
                        scope.launch { ui.settings.set(SettingsStore.CATEGORIES_LAST_MODULE, m) }
                    },
                    // 1.0.7: localized chips (যিকির/নামাজ/কুরআন/টাকা/নোট…),
                    // never the raw English module keys.
                    label = { Text(stringResource(moduleLabelRes(m)), maxLines = 1) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.categories_folder_hint),
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        AddButton(onClick = { parentForAdd = ""; showAdd = true })
        Spacer(Modifier.height(8.dp))
        // (B) 1.0.8 table header: column labels aligned with the rows
        // below (serial, name column, then the visible-toggle column).
        // 1.0.9: serial column added.
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.money_serial),
                fontWeight = FontWeight.Bold, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.categories_col_name),
                fontWeight = FontWeight.Bold, fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Box(Modifier.width(52.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(R.string.categories_col_visible),
                    fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // 1.1.2 (5): folder tree — recursive, any depth. Rows are
        // flattened in display order with their depth and a running
        // serial; a collapsed folder hides its whole subtree (its rows
        // are not in this list at all). A cycle in parentId is cut by
        // the guard set; orphaned rows (missing parent) read as top-level.
        var collapsedIds by remember { mutableStateOf(setOf<String>()) }
        val treeRows = remember(all, collapsedIds) {
            val rows = mutableListOf<Triple<Category, Int, Int>>()
            var serial = 0
            fun walk(parentId: String, depth: Int, guard: Set<String>) {
                val children = all.filter {
                    val p = if (it.parentId.isBlank() || all.none { x -> x.id == it.parentId }) "" else it.parentId
                    p == parentId
                }.sortedBy { it.sortOrder }
                for (child in children) {
                    if (child.id in guard) continue
                    serial++
                    rows.add(Triple(child, depth, serial))
                    if (child.id !in collapsedIds) walk(child.id, depth + 1, guard + child.id)
                }
            }
            walk("", 0, emptySet())
            rows
        }
        // 1.0.9 (B): serial numbers in display order (top-level + subs).
        treeRows.forEach { (cat, depth, serial) ->
            val hasChildren = all.any { it.parentId == cat.id }
            CategoryRow(
                ui, cat, all,
                serial = serial,
                depth = depth,
                hasChildren = hasChildren,
                expanded = cat.id !in collapsedIds,
                onToggleExpanded = {
                    collapsedIds = if (cat.id in collapsedIds) collapsedIds - cat.id else collapsedIds + cat.id
                },
                onAddSub = { parentForAdd = cat.id; showAdd = true },
                onRename = { renameCat = cat },
                onDelete = { deleteCat = cat },
                onMove = { dir ->
                    scope.launch {
                        val siblings = all.filter { it.parentId == cat.parentId }.sortedBy { it.sortOrder }
                        val idx = siblings.indexOfFirst { it.id == cat.id }
                        val swapIdx = idx + dir
                        if (swapIdx in siblings.indices) {
                            val reordered = siblings.toMutableList().apply {
                                val tmp = this[idx]
                                this[idx] = this[swapIdx]
                                this[swapIdx] = tmp
                            }
                            ui.repo.reorderCategorySiblings(reordered.map { it.id })
                        }
                    }
                },
                onToggleVisible = { visible ->
                    scope.launch { ui.repo.categories.update(cat.copy(visible = if (visible) 1 else 0)) }
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.report_isolated_note),
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (showAdd) {
            var name by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAdd = false },
                title = { Text(if (parentForAdd.isBlank()) stringResource(R.string.categories_add) else stringResource(R.string.categories_sub), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                },
                confirmButton = {
                    TextButton(
                        enabled = name.isNotBlank(),
                        onClick = {
                            scope.launch {
                                ui.repo.addCategory(module, name, parentForAdd)
                                showAdd = false
                            }
                        }
                    ) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { showAdd = false }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        renameCat?.let { cat ->
            var name by remember { mutableStateOf(cat.name) }
            AlertDialog(
                onDismissRequest = { renameCat = null },
                title = { Text(stringResource(R.string.edit), fontWeight = FontWeight.Bold) },
                text = {
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            ui.repo.renameCategory(cat.id, name)
                            renameCat = null
                        }
                    }) { Text(stringResource(R.string.save)) }
                },
                dismissButton = { TextButton(onClick = { renameCat = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
        deleteCat?.let { cat ->
            // Move/keep choice: entries are never deleted with the category.
            val targets = all.filter { it.id != cat.id && it.parentId.isBlank() }
            var moveTo by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { deleteCat = null },
                title = { Text(stringResource(R.string.categories_delete_confirm), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(cat.name, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.categories_move), fontSize = 14.sp)
                        targets.forEach { t ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.RadioButton(selected = moveTo == t.id, onClick = { moveTo = t.id })
                                Text(t.name)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.RadioButton(selected = moveTo == null, onClick = { moveTo = null })
                            Text(stringResource(R.string.categories_keep))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            ui.repo.deleteCategoryWithMove(cat.id, moveTo)
                            deleteCat = null
                        }
                    }) { Text(stringResource(R.string.delete)) }
                },
                dismissButton = { TextButton(onClick = { deleteCat = null }) { Text(stringResource(R.string.cancel)) } }
            )
        }
    }
}

@Composable
private fun CategoryRow(
    ui: NoorUi,
    cat: Category,
    all: List<Category>,
    onAddSub: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onMove: (Int) -> Unit,
    onToggleVisible: (Boolean) -> Unit,
    // 1.1.2 (5): folder depth + expand/collapse. Every row — top-level
    // or sub — gets + সাব / ↑ / ↓, so a sub-category can itself hold
    // sub-categories and be reordered among its siblings.
    depth: Int = 0,
    hasChildren: Boolean = false,
    expanded: Boolean = true,
    onToggleExpanded: () -> Unit = {},
    // 1.0.9 (B): serial number shown at the start of row 1.
    serial: Int = 0
) {
    // (B) 1.0.8 table layout: each row is a bordered table row — the
    // name owns the full first column (max 2 lines, never squeezed by
    // the toggle or the action buttons), the visible toggle sits in its
    // own fixed column, and all actions live on a second row. Keeps the
    // 1.0.7 two-row fix; the border + the header row above make it read
    // as a table.
    Box(
        Modifier.fillMaxWidth().padding(start = (depth * 20).dp, top = 4.dp, bottom = 4.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Folder chevron (only rows that have children); a fixed
            // spacer keeps the serial column aligned on leaf rows.
            if (hasChildren) {
                TextButton(
                    onClick = onToggleExpanded,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                    modifier = Modifier.width(28.dp).heightIn(min = 36.dp)
                ) { Text(if (expanded) "▾" else "▸", fontSize = 14.sp) }
            } else {
                Spacer(Modifier.width(28.dp))
            }
            if (depth > 0) {
                Text("└ ", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // 1.0.9 (B): serial badge at the start of the row.
            SerialBadge(serial, ui.bnDigits)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(12.dp).clip(CircleShape).background(Color(cat.color.toInt())))
            Spacer(Modifier.width(8.dp))
            Text(
                cat.name + if (cat.isDefault == 1) " (${stringResource(R.string.default_tag)})" else "",
                fontWeight = FontWeight.Bold, fontSize = 14.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (cat.visible == 0) {
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        stringResource(R.string.hide), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Switch(
                checked = cat.visible == 1,
                onCheckedChange = onToggleVisible
            )
        }
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val smallPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            TextButton(onClick = onAddSub, contentPadding = smallPadding, modifier = Modifier.heightIn(min = 36.dp)) {
                Text("+ ${stringResource(R.string.categories_sub_short)}", fontSize = 12.sp)
            }
            TextButton(onClick = { onMove(-1) }, contentPadding = smallPadding, modifier = Modifier.heightIn(min = 36.dp)) { Text("↑") }
            TextButton(onClick = { onMove(1) }, contentPadding = smallPadding, modifier = Modifier.heightIn(min = 36.dp)) { Text("↓") }
            TextButton(onClick = onRename, contentPadding = smallPadding, modifier = Modifier.heightIn(min = 36.dp)) {
                Text(stringResource(R.string.edit), fontSize = 12.sp)
            }
            if (cat.isDefault == 0) {
                TextButton(onClick = onDelete, contentPadding = smallPadding, modifier = Modifier.heightIn(min = 36.dp)) {
                    Text(stringResource(R.string.delete), fontSize = 12.sp, color = NoorColors.NotPrayedRed)
                }
            }
        }
    }
    }
}
