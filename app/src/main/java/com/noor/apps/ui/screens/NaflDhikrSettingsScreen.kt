package com.noor.apps.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.DhikrEntry
import com.noor.apps.data.db.NaflPrayer
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.timeCategoryLabelForId

/**
 * Settings → Nafl & Dhikr: per-item edit options for every Nafl prayer and
 * every Dhikr entry (name, daily target, total target, time, category,
 * delete) — the same full dialogs used on the Nafl/Dhikr screens, so nothing
 * is editable only in one place. Hidden items are listed too, so a hidden
 * item can be shown again from here.
 */
@Composable
fun NaflDhikrSettingsScreen(ui: NoorUi) {
    val prayers by ui.repo.nafl.getPrayers().collectAsState(initial = emptyList())
    val entries by ui.repo.dhikr.getEntries().collectAsState(initial = emptyList())
    val timeCats by ui.repo.categoriesByModule("time").collectAsState(initial = emptyList())
    var editPrayer by remember { mutableStateOf<NaflPrayer?>(null) }
    var showAddPrayer by remember { mutableStateOf(false) }
    var editEntry by remember { mutableStateOf<DhikrEntry?>(null) }
    var showAddEntry by remember { mutableStateOf(false) }

    SettingsScaffold(stringResource(R.string.settings_nafl_dhikr), ui) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)) {
            // ---- Nafl prayers ----
            SectionTitle(stringResource(R.string.nafl_title))
            AddButton(onClick = { showAddPrayer = true })
            Spacer(Modifier.height(8.dp))
            if (prayers.isEmpty()) {
                Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                prayers.forEach { p ->
                    NoorCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                val parts = mutableListOf<String>()
                                parts += "${stringResource(R.string.daily_target)}: ${ui.num(p.targetRakah)} ${stringResource(R.string.rakah)}"
                                if (p.totalTargetRakah > 0) parts += "${stringResource(R.string.total_target)}: ${ui.num(p.totalTargetRakah)} ${stringResource(R.string.rakah)}"
                                val pTime = timeCategoryLabelForId(timeCats, p.timeCategoryId)
                                if (pTime.isNotBlank()) parts += pTime
                                Text(parts.joinToString(" · "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { editPrayer = p }, modifier = Modifier.height(48.dp)) {
                                Text(stringResource(R.string.edit))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            // ---- Dhikr entries ----
            SectionTitle(stringResource(R.string.dhikr_title))
            AddButton(onClick = { showAddEntry = true })
            Spacer(Modifier.height(8.dp))
            if (entries.isEmpty()) {
                Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            } else {
                entries.forEach { e ->
                    NoorCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                val parts = mutableListOf<String>()
                                parts += "${stringResource(R.string.daily_target)}: ${ui.num(e.target)} ${stringResource(R.string.unit_times)}"
                                if (e.totalTarget > 0) parts += "${stringResource(R.string.total_target)}: ${ui.num(e.totalTarget)} ${stringResource(R.string.unit_times)}"
                                val eTime = timeCategoryLabelForId(timeCats, e.timeCategoryId)
                                if (eTime.isNotBlank()) parts += eTime
                                Text(parts.joinToString(" · "), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(onClick = { editEntry = e }, modifier = Modifier.height(48.dp)) {
                                Text(stringResource(R.string.edit))
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
    if (showAddPrayer) {
        NaflFormDialog(ui, null, onDismiss = { showAddPrayer = false }, onSaved = { showAddPrayer = false })
    }
    editPrayer?.let { p ->
        NaflFormDialog(ui, p, onDismiss = { editPrayer = null }, onSaved = { editPrayer = null })
    }
    if (showAddEntry) {
        DhikrFormDialog(ui, null, onDismiss = { showAddEntry = false }, onSaved = { showAddEntry = false })
    }
    editEntry?.let { e ->
        DhikrFormDialog(ui, e, onDismiss = { editEntry = null }, onSaved = { editEntry = null })
    }
}
