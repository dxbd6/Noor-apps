package com.noor.apps.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.UpdateChecker
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch

/**
 * 1.1.4 (B): a real notification inbox. The bell used to open reminder
 * SETTINGS; now it opens this screen. Every item is derived from the
 * user's own real state — today's pending prayers, Quran/Khatam targets
 * due, Jumu'ah, backup age, update availability — nothing is fabricated
 * and nothing comes from the network except the on-demand update check
 * (the same manifest the Update screen already uses). Offline/local.
 *
 * Read state lives in DataStore (notifications_read, comma-separated
 * ids). Opening the inbox marks the shown items read, so the bell badge
 * clears; tapping an item navigates to where it can be acted on.
 */
data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val route: String,
    val kind: String // prayer | quran | khatam | jumuah | backup | update
)

private val PRAYED_OPTIONS = setOf("jamat", "takbir", "alone")

/** Local items only (no network): the same list the bell badge counts. */
@Composable
fun collectLocalNotifications(ui: NoorUi): List<AppNotification> {
    val today = LocalDate.now()
    val todayStr = today.toString()
    val records by ui.repo.prayer.getRecordsForDate(todayStr).collectAsState(initial = emptyList())
    val quranPlans by ui.repo.quran.getPlans().collectAsState(initial = emptyList())
    val khatamPlans by ui.repo.quran.getKhatamPlans().collectAsState(initial = emptyList())
    val todayAyahs by ui.repo.quran.getAyahsForDate(todayStr).collectAsState(initial = 0)
    val jumuahMode by ui.settings.pageJumuahFlow.collectAsState(initial = true)
    val backups by ui.repo.misc.getBackupHistory().collectAsState(initial = emptyList())

    val list = mutableListOf<AppNotification>()

    // ---- Today's pending prayers (a record with jamat/takbir/alone counts as prayed) ----
    val byName = records.associateBy { it.prayer }
    val prayerKeys = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "tahajjud")
    val prayerNames = listOf(
        stringResource(R.string.prayer_fajr),
        stringResource(R.string.prayer_dhuhr),
        stringResource(R.string.prayer_asr),
        stringResource(R.string.prayer_maghrib),
        stringResource(R.string.prayer_isha),
        stringResource(R.string.prayer_tahajjud)
    )
    val pending = prayerKeys.indices.filter { byName[prayerKeys[it]]?.fardOption !in PRAYED_OPTIONS }
    if (pending.isNotEmpty()) {
        list += AppNotification(
            id = "prayer-pending-$todayStr",
            title = stringResource(R.string.notif_prayer_title),
            body = stringResource(
                R.string.notif_prayer_body,
                pending.joinToString(" · ") { prayerNames[it] },
                ui.num(pending.size)
            ),
            route = "prayer",
            kind = "prayer"
        )
    }

    // ---- Quran amal plans: today's target not yet reached (todayCount is date-scoped) ----
    quranPlans.filter { it.archived == 0 }.forEach { plan ->
        val todayCount = if (plan.lastCountDate == todayStr) plan.todayCount else 0
        if (plan.dailyTarget > 0 && todayCount < plan.dailyTarget) {
            list += AppNotification(
                id = "qplan-due-${plan.id}-$todayStr",
                title = stringResource(R.string.notif_qplan_title),
                body = stringResource(
                    R.string.notif_qplan_body,
                    plan.name,
                    ui.num(todayCount),
                    ui.num(plan.dailyTarget),
                    ui.num(plan.dailyTarget - todayCount)
                ),
                route = "quran_amal",
                kind = "quran"
            )
        }
    }

    // ---- Khatam plans: today's target due, else finishing within 3 days ----
    khatamPlans.filter { it.completed == 0 }.forEach { plan ->
        val start = runCatching { LocalDate.parse(plan.startDate) }.getOrNull() ?: today
        val elapsed = ChronoUnit.DAYS.between(start, today).toInt().coerceAtLeast(0)
        val daysLeft = (plan.totalDays - elapsed).coerceAtLeast(0)
        if (plan.dailyTarget > 0 && todayAyahs < plan.dailyTarget) {
            list += AppNotification(
                id = "khatam-due-${plan.id}-$todayStr",
                title = stringResource(R.string.notif_khatam_due_title),
                body = stringResource(
                    R.string.notif_khatam_due_body,
                    ui.num(todayAyahs),
                    ui.num(plan.dailyTarget)
                ),
                route = "quran_khatam",
                kind = "khatam"
            )
        } else if (daysLeft in 1..3) {
            list += AppNotification(
                id = "khatam-soon-${plan.id}-$daysLeft",
                title = stringResource(R.string.notif_khatam_soon_title),
                body = stringResource(R.string.notif_khatam_soon_body, ui.num(daysLeft)),
                route = "quran_khatam",
                kind = "khatam"
            )
        }
    }

    // ---- Jumu'ah (Friday only, mode on; Friday still counts under Dhuhr — no separate entry) ----
    if (jumuahMode && today.dayOfWeek == DayOfWeek.FRIDAY) {
        list += AppNotification(
            id = "jumuah-$todayStr",
            title = stringResource(R.string.jumuah_title),
            body = stringResource(R.string.jumuah_sub),
            route = "prayer",
            kind = "jumuah"
        )
    }

    // ---- Backup: never taken, or the last one is over a week old ----
    if (backups.isEmpty()) {
        list += AppNotification(
            id = "backup-none",
            title = stringResource(R.string.notif_backup_none_title),
            body = stringResource(R.string.notif_backup_none_body),
            route = "backup",
            kind = "backup"
        )
    } else {
        val last = backups.first()
        val lastDate = Instant.ofEpochMilli(last.createdAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        val daysAgo = ChronoUnit.DAYS.between(lastDate, today).toInt().coerceAtLeast(0)
        if (daysAgo >= 7) {
            list += AppNotification(
                id = "backup-old-${last.createdAtMillis}",
                title = stringResource(R.string.notif_backup_old_title),
                body = stringResource(R.string.notif_backup_old_body, ui.num(daysAgo)),
                route = "backup",
                kind = "backup"
            )
        }
    }
    return list
}

@Composable
fun collectNotificationReadIds(ui: NoorUi): Set<String> {
    val readStr by ui.settings.notifReadFlow.collectAsState(initial = "")
    return remember(readStr) { readStr.split(",").filter { it.isNotBlank() }.toSet() }
}

/** Unread count for the bell badge (local items only). */
@Composable
fun collectUnreadNotificationCount(ui: NoorUi): Int {
    val items = collectLocalNotifications(ui)
    val readIds = collectNotificationReadIds(ui)
    return items.count { it.id !in readIds }
}

@Composable
fun NotificationsScreen(ui: NoorUi) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localItems = collectLocalNotifications(ui)
    val readIds = collectNotificationReadIds(ui)

    // Update check (same manifest the Update screen uses; no-op offline).
    val source by ui.settings.updateSourceFlow.collectAsState(initial = "github")
    val websiteUrl by ui.settings.updateWebsiteUrlFlow.collectAsState(initial = "https://www.bdomar.com/amalos/update.json")
    var updateNotif by remember { mutableStateOf<AppNotification?>(null) }
    LaunchedEffect(source, websiteUrl) {
        val m = UpdateChecker.checkForUpdate(context, UpdateChecker.manifestUrlFor(source, websiteUrl))
        if (m != null) {
            updateNotif = AppNotification(
                id = "update-${m.versionCode}",
                title = context.getString(R.string.notif_update_title),
                body = context.getString(R.string.notif_update_body, m.versionName),
                route = "update",
                kind = "update"
            )
        }
    }

    val items = remember(localItems, updateNotif) {
        listOfNotNull(updateNotif) + localItems
    }
    val unreadIds = items.filter { it.id !in readIds }.map { it.id }

    // Opening the inbox marks everything shown as read.
    LaunchedEffect(items.map { it.id }) {
        if (items.isNotEmpty()) {
            val merged = (readIds + items.map { it.id }).joinToString(",")
            ui.settings.set(SettingsStore.NOTIF_READ, merged)
        }
    }

    SettingsScaffold(stringResource(R.string.notif_title), ui) {
        if (items.isEmpty()) {
            Spacer(Modifier.height(32.dp))
            Text(
                stringResource(R.string.notif_empty),
                fontSize = 17.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.notif_empty_sub),
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center
            )
        } else {
            if (unreadIds.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = {
                        scope.launch {
                            ui.settings.set(SettingsStore.NOTIF_READ, (readIds + items.map { it.id }).joinToString(","))
                        }
                    }) { Text(stringResource(R.string.notif_mark_all_read)) }
                }
            }
            items.forEach { notif ->
                val unread = notif.id in unreadIds
                NoorCard(onClick = {
                    scope.launch {
                        ui.settings.set(SettingsStore.NOTIF_READ, (readIds + notif.id).joinToString(","))
                    }
                    ui.navigate(notif.route)
                }) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .background(NoorColors.SoftGold.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (notif.kind) {
                                    "prayer" -> Icons.Filled.Schedule
                                    "quran", "khatam" -> Icons.Filled.MenuBook
                                    "jumuah" -> Icons.Filled.Spa
                                    "backup" -> Icons.Filled.Backup
                                    "update" -> Icons.Filled.SystemUpdate
                                    else -> Icons.Filled.MenuBook
                                },
                                contentDescription = null,
                                tint = NoorColors.DeepEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                notif.title,
                                fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 15.sp
                            )
                            Text(
                                notif.body,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (unread) {
                            Spacer(Modifier.width(8.dp))
                            Box(
                                Modifier.size(10.dp).clip(CircleShape)
                                    .background(NoorColors.DeepEmerald)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
