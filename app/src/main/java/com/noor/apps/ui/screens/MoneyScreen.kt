package com.noor.apps.ui.screens

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.db.MoneyEntry
import com.noor.apps.data.db.RemittanceEntry
import com.noor.apps.ui.common.AddButton
import com.noor.apps.ui.common.ConfirmDialog
import com.noor.apps.ui.common.ModuleGeneralReport
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.NumberField
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.ui.common.SerialBadge
import com.noor.apps.ui.common.categoryChipOptions
import com.noor.apps.ui.theme.NoorColors
import com.noor.apps.util.PdfHelper
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val MONTH_BAND_COLORS = listOf(
    Color(0xFFE8F5E9), Color(0xFFFFF8E1), Color(0xFFE3F2FD),
    Color(0xFFFCE4EC), Color(0xFFF3E5F5), Color(0xFFE0F2F1)
)

private fun maskAccount(account: String): String {
    val digits = account.filter { it.isDigit() }
    return if (digits.length <= 4) account else "•••• ${digits.takeLast(4)}"
}

@Composable
fun MoneyScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var ledger by remember { mutableStateOf("personal") } // personal | home | sadaqah
    var searchQuery by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    var editEntry by remember { mutableStateOf<MoneyEntry?>(null) }
    var editRemittance by remember { mutableStateOf<RemittanceEntry?>(null) }
    // 1.1.1 (D): which accounts go into the shared PDF.
    var showPdfChoice by remember { mutableStateOf(false) }
    var pdfChoice by remember { mutableStateOf("all") } // all | personal | sadaqah | home

    val personal by ui.repo.money.getEntriesByKind("personal").collectAsState(initial = emptyList())
    val sadaqah by ui.repo.money.getEntriesByKind("sadaqah").collectAsState(initial = emptyList())
    val remittance by ui.repo.money.getRemittance().collectAsState(initial = emptyList())

    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.money_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        // ---- Ledger switch (one visible at a time) ----
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                stringResource(R.string.money_personal) to "personal",
                stringResource(R.string.money_home) to "home",
                stringResource(R.string.money_sadaqah) to "sadaqah"
            ).forEach { (label, key) ->
                FilterChip(
                    selected = ledger == key,
                    onClick = { ledger = key },
                    label = { Text(label, fontSize = 13.sp) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        when (ledger) {
            "personal" -> LedgerView(
                ui, stringResource(R.string.money_personal), personal,
                onAdd = { showAdd = true },
                onEdit = { editEntry = it }
            )
            "sadaqah" -> LedgerView(
                ui, stringResource(R.string.money_sadaqah), sadaqah,
                onAdd = { showAdd = true },
                onEdit = { editEntry = it }
            )
            "home" -> RemittanceView(ui, remittance, onAdd = { showAdd = true }, onEdit = { editRemittance = it })
        }
        Spacer(Modifier.height(16.dp))

        // ---- 1.1.0 (D): টাকার হিসাব PDF — all three accounts in one
        // PDF, wearing the global template, shared via the share sheet
        // (so the user can send the money accounts to someone). ----
        Text(stringResource(R.string.money_accounts_pdf_sub), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            // 1.1.1 (D): ask WHICH accounts first — the user noted all
            // three accounts used to come together in the PDF.
            onClick = { showPdfChoice = true },
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) { Text(stringResource(R.string.money_accounts_pdf), fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))

        // ---- 1.1.1 (D): account selector dialog ----
        if (showPdfChoice) {
            AlertDialog(
                onDismissRequest = { showPdfChoice = false },
                title = { Text(stringResource(R.string.money_accounts_pdf), fontWeight = FontWeight.Bold) },
                text = {
                    Column {
                        Text(stringResource(R.string.money_pdf_choose), fontSize = 14.sp)
                        Spacer(Modifier.height(12.dp))
                        listOf(
                            stringResource(R.string.money_pdf_all) to "all",
                            stringResource(R.string.money_personal) to "personal",
                            stringResource(R.string.money_sadaqah) to "sadaqah",
                            stringResource(R.string.money_home) to "home"
                        ).forEach { (label, key) ->
                            Row(
                                Modifier.fillMaxWidth().clickable { pdfChoice = key }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                if (pdfChoice == key) {
                                    Text("✓", color = NoorColors.DeepEmerald, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showPdfChoice = false
                        scope.launch {
                            val blocks = moneyAccountsBlocks(context, ui, pdfChoice, personal, sadaqah, remittance)
                            val uri = PdfHelper.buildAndSave(
                                context, ui.settings, "money-accounts-$pdfChoice.pdf",
                                context.getString(R.string.money_accounts_pdf), blocks
                            )
                            if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.money_accounts_pdf))
                        }
                    }) { Text(stringResource(R.string.money_pdf_create), fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showPdfChoice = false }) { Text(stringResource(R.string.cancel)) }
                }
            )
        }

        // ---- Custom search report ----
        SectionTitle(stringResource(R.string.money_search))
        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            label = { Text(stringResource(R.string.money_search_hint)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        val q = searchQuery.trim().lowercase()
        val searchResults = if (q.isBlank()) emptyList() else remittance.filter {
            it.recipient.lowercase().contains(q) || it.reason.lowercase().contains(q) ||
                it.medium.lowercase().contains(q) || it.date.contains(q)
        }
        if (q.isNotBlank()) {
            Text(
                "${stringResource(R.string.money_search_total)}: ${ui.money(searchResults.sumOf { it.amount })} (${ui.num(searchResults.size)})",
                fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val blocks = listOf<PdfHelper.Block>(
                                PdfHelper.Block.Title(context.getString(R.string.money_search)),
                                PdfHelper.Block.Text(searchQuery),
                                PdfHelper.Block.BigNumber(context.getString(R.string.money_search_total), ui.money(searchResults.sumOf { it.amount })),
                                PdfHelper.Block.Table(
                                    headers = listOf("#", context.getString(R.string.money_date), context.getString(R.string.money_recipient), context.getString(R.string.money_reason), context.getString(R.string.money_medium), context.getString(R.string.amount)),
                                    rows = searchResults.mapIndexed { i, r ->
                                        listOf(ui.num(i + 1), r.date, r.recipient, r.reason, r.medium, ui.money(r.amount))
                                    }
                                )
                            )
                            val uri = PdfHelper.buildAndSave(context, ui.settings, "money-search.pdf", context.getString(R.string.money_search), blocks)
                            if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.money_search))
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.download_pdf), fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val uri = renderPosterJpg(
                                context,
                                context.getString(R.string.money_search),
                                searchResults.sumOf { it.amount },
                                searchResults.groupBy { it.recipient }.mapValues { it.value.sumOf { r -> r.amount } },
                                context.getString(R.string.total)
                            )
                            if (uri != null) shareToWhatsApp(context, uri)
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.download_jpg), fontSize = 12.sp) }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val uri = renderPosterJpg(
                                context,
                                context.getString(R.string.money_poster_title),
                                remittance.sumOf { it.amount },
                                remittance.groupBy { it.recipient }.mapValues { it.value.sumOf { r -> r.amount } },
                                context.getString(R.string.total)
                            )
                            if (uri != null) shareToWhatsApp(context, uri)
                        }
                    },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text(stringResource(R.string.share_whatsapp), fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(12.dp))

        ModuleGeneralReport { p ->
            scope.launch {
                val (from, to) = moneyReportRange(p)
                val inRange = remittance.filter { it.date in from..to }
                val blocks = mutableListOf<PdfHelper.Block>()
                blocks += PdfHelper.Block.Title(context.getString(R.string.money_title))
                blocks += PdfHelper.Block.Text("$from — $to")
                blocks += PdfHelper.Block.BigNumber(context.getString(R.string.money_total_sent), ui.money(inRange.sumOf { it.amount }))
                blocks += PdfHelper.Block.Table(
                    headers = listOf("#", context.getString(R.string.money_date), context.getString(R.string.money_recipient), context.getString(R.string.money_reason), context.getString(R.string.money_medium), context.getString(R.string.amount)),
                    rows = inRange.sortedBy { it.date }.mapIndexed { i, r ->
                        listOf(ui.num(i + 1), r.date, r.recipient, r.reason, r.medium, ui.money(r.amount))
                    }
                )
                val uri = PdfHelper.buildAndSave(context, ui.settings, "money-report-$from.pdf", context.getString(R.string.money_title), blocks)
                if (uri != null) PdfHelper.sharePdf(context, uri, context.getString(R.string.money_title))
            }
        }
        Spacer(Modifier.height(24.dp))

        if (showAdd) {
            if (ledger == "home") {
                RemittanceFormDialog(ui, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
            } else {
                MoneyFormDialog(ui, ledger, null, onDismiss = { showAdd = false }, onSaved = { showAdd = false })
            }
        }
        editEntry?.let { e ->
            MoneyFormDialog(ui, e.kind, e, onDismiss = { editEntry = null }, onSaved = { editEntry = null })
        }
        editRemittance?.let { r ->
            RemittanceFormDialog(ui, r, onDismiss = { editRemittance = null }, onSaved = { editRemittance = null })
        }
    }
}

private fun moneyReportRange(period: String): Pair<String, String> {
    val today = LocalDate.now()
    return when (period) {
        "daily" -> today.toString() to today.toString()
        "weekly" -> today.minusDays(6).toString() to today.toString()
        "monthly" -> today.withDayOfMonth(1).toString() to today.toString()
        "yearly" -> today.withDayOfYear(1).toString() to today.toString()
        else -> today.withDayOfMonth(1).toString() to today.toString()
    }
}

/** 1.1.1 (D): money-accounts PDF blocks for the CHOSEN accounts only.
 * "all" = all three; otherwise only the chosen one. Summary serials
 * restart at 1 within the chosen set. The global template still
 * applies (via PdfHelper.buildAndSave with ui.settings). */
private fun moneyAccountsBlocks(
    context: android.content.Context,
    ui: NoorUi,
    choice: String, // all | personal | sadaqah | home
    personal: List<MoneyEntry>,
    sadaqah: List<MoneyEntry>,
    remittance: List<RemittanceEntry>
): List<PdfHelper.Block> {
    val includePersonal = choice == "all" || choice == "personal"
    val includeSadaqah = choice == "all" || choice == "sadaqah"
    val includeHome = choice == "all" || choice == "home"
    val personalIncome = personal.filter { it.type == "income" }.sumOf { it.amount }
    val personalExpense = personal.filter { it.type == "expense" }.sumOf { it.amount }
    val sadaqahIncome = sadaqah.filter { it.type == "income" }.sumOf { it.amount }
    val sadaqahExpense = sadaqah.filter { it.type == "expense" }.sumOf { it.amount }
    val remittanceTotal = remittance.sumOf { it.amount }
    val blocks = mutableListOf<PdfHelper.Block>()
    blocks += PdfHelper.Block.Title(context.getString(R.string.money_title))
    blocks += PdfHelper.Block.Text(LocalDate.now().toString())
    val summaryRows = mutableListOf<List<String>>()
    var serial = 0
    if (includePersonal) {
        serial++
        summaryRows += listOf(
            ui.num(serial), context.getString(R.string.money_personal),
            ui.money(personalIncome), ui.money(personalExpense),
            ui.money(personalIncome - personalExpense)
        )
    }
    if (includeSadaqah) {
        serial++
        summaryRows += listOf(
            ui.num(serial), context.getString(R.string.money_sadaqah),
            ui.money(sadaqahIncome), ui.money(sadaqahExpense),
            ui.money(sadaqahIncome - sadaqahExpense)
        )
    }
    if (includeHome) {
        serial++
        summaryRows += listOf(
            ui.num(serial), context.getString(R.string.money_home),
            "—", ui.money(remittanceTotal), "—"
        )
    }
    blocks += PdfHelper.Block.Table(
        headers = listOf("#", context.getString(R.string.money_account), context.getString(R.string.money_income), context.getString(R.string.money_expense), context.getString(R.string.money_balance)),
        rows = summaryRows
    )
    if (includeHome && remittance.isNotEmpty()) {
        blocks += PdfHelper.Block.Subtitle(context.getString(R.string.money_home))
        blocks += PdfHelper.Block.Table(
            headers = listOf("#", context.getString(R.string.money_date), context.getString(R.string.money_recipient), context.getString(R.string.money_reason), context.getString(R.string.money_medium), context.getString(R.string.amount)),
            rows = remittance.sortedByDescending { it.date }.mapIndexed { i, r ->
                listOf(ui.num(i + 1), r.date, r.recipient, r.reason, r.medium, ui.money(r.amount))
            }
        )
    }
    if (includePersonal && personal.isNotEmpty()) {
        blocks += PdfHelper.Block.Subtitle(context.getString(R.string.money_personal))
        blocks += PdfHelper.Block.Table(
            headers = listOf("#", context.getString(R.string.money_date), context.getString(R.string.money_category), "${context.getString(R.string.money_income)}/${context.getString(R.string.money_expense)}", context.getString(R.string.amount)),
            rows = personal.sortedByDescending { it.date }.mapIndexed { i, e ->
                listOf(ui.num(i + 1), e.date, e.category.ifBlank { e.note }, if (e.type == "income") context.getString(R.string.money_income) else context.getString(R.string.money_expense), ui.money(e.amount))
            }
        )
    }
    if (includeSadaqah && sadaqah.isNotEmpty()) {
        blocks += PdfHelper.Block.Subtitle(context.getString(R.string.money_sadaqah))
        blocks += PdfHelper.Block.Table(
            headers = listOf("#", context.getString(R.string.money_date), context.getString(R.string.money_category), "${context.getString(R.string.money_income)}/${context.getString(R.string.money_expense)}", context.getString(R.string.amount)),
            rows = sadaqah.sortedByDescending { it.date }.mapIndexed { i, e ->
                listOf(ui.num(i + 1), e.date, e.category.ifBlank { e.note }, if (e.type == "income") context.getString(R.string.money_income) else context.getString(R.string.money_expense), ui.money(e.amount))
            }
        )
    }
    return blocks
}

@Composable
private fun LedgerView(
    ui: NoorUi,
    title: String,
    entries: List<MoneyEntry>,
    onAdd: () -> Unit,
    onEdit: (MoneyEntry) -> Unit
) {
    val income = entries.filter { it.type == "income" }.sumOf { it.amount }
    val expense = entries.filter { it.type == "expense" }.sumOf { it.amount }
    val balance = income - expense

    // ---- Hero totals in ৳ ----
    NoorCard(goldBorder = true) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(ui.money(balance), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
        Text(
            "${stringResource(R.string.money_balance)}",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${stringResource(R.string.money_income)}: ${ui.money(income)}", fontSize = 14.sp, color = NoorColors.PrayedGreen)
            Text("${stringResource(R.string.money_expense)}: ${ui.money(expense)}", fontSize = 14.sp, color = NoorColors.NotPrayedRed)
        }
    }
    Spacer(Modifier.height(12.dp))
    AddButton(onClick = onAdd)
    Spacer(Modifier.height(8.dp))
    if (entries.isEmpty()) {
        Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    } else {
        entries.forEachIndexed { i, e ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onEdit(e) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                SerialBadge(i + 1, ui.bnDigits)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.note.ifBlank { e.category }, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    Text(
                        "${e.date} · ${e.category}",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    (if (e.type == "income") "+" else "−") + ui.money(e.amount),
                    fontWeight = FontWeight.Bold,
                    color = if (e.type == "income") NoorColors.PrayedGreen else NoorColors.NotPrayedRed
                )
            }
        }
    }
}

@Composable
private fun RemittanceView(
    ui: NoorUi,
    remittance: List<RemittanceEntry>,
    onAdd: () -> Unit,
    onEdit: (RemittanceEntry) -> Unit
) {
    val total = remittance.sumOf { it.amount }
    val thisMonth = remittance.filter { it.date.startsWith(LocalDate.now().toString().substring(0, 7)) }
    val thisMonthTotal = thisMonth.sumOf { it.amount }
    val monthlyAvg = if (remittance.isEmpty()) 0L else total / remittance.map { it.date.substring(0, 7) }.distinct().size.coerceAtLeast(1)
    val byRecipient = remittance.groupBy { it.recipient }.mapValues { it.value.sumOf { r -> r.amount } }
    val byMedium = remittance.groupBy { it.medium }.mapValues { it.value.sumOf { r -> r.amount } }

    // ---- Hero totals ----
    NoorCard(goldBorder = true) {
        Text(stringResource(R.string.money_poster_title), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(ui.money(total), fontSize = 32.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
        Text(stringResource(R.string.money_total_sent), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${stringResource(R.string.money_this_month)}: ${ui.money(thisMonthTotal)}", fontSize = 13.sp)
            Text("${stringResource(R.string.money_monthly_avg)}: ${ui.money(monthlyAvg)}", fontSize = 13.sp)
        }
    }
    Spacer(Modifier.height(12.dp))
    AddButton(onClick = onAdd)
    Spacer(Modifier.height(12.dp))

    // ---- Poster with pie chart (percent on slices, total in middle) ----
    if (byRecipient.isNotEmpty()) {
        NoorCard {
            Text(stringResource(R.string.money_poster), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(8.dp))
            PieChart(ui, byRecipient, total)
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.money_by_recipient), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            // 1.0.9 (B): serial numbers on every by-recipient row.
            byRecipient.entries.sortedByDescending { it.value }.forEachIndexed { idx, (name, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${ui.num(idx + 1)}. $name", fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.money(amount), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.money_by_medium), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            // 1.0.9 (B): serial numbers on every by-medium row.
            byMedium.entries.sortedByDescending { it.value }.forEachIndexed { idx, (medium, amount) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${ui.num(idx + 1)}. $medium", fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(ui.money(amount), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.money_masked_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
    }

    // ---- 6-column one-line table with continuous serials + month bands ----
    SectionTitle(stringResource(R.string.money_home))
    if (remittance.isEmpty()) {
        Text(stringResource(R.string.no_data), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    } else {
        // Continuous serials across months: sorted oldest → newest, serial 1..N.
        val sorted = remittance.sortedBy { it.date }
        var serial = 0
        var lastMonth = ""
        var bandIdx = 0
        Column(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("#", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.money_date), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.money_recipient), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.money_reason), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.money_medium), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
                Text(stringResource(R.string.amount), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
            }
            sorted.forEach { r ->
                serial++
                val monthKey = r.date.substring(0, 7)
                if (monthKey != lastMonth) {
                    bandIdx++
                    lastMonth = monthKey
                }
                val band = MONTH_BAND_COLORS[bandIdx % MONTH_BAND_COLORS.size]
                val monthTotal = sorted.filter { it.date.startsWith(monthKey) }.sumOf { it.amount }
                Row(
                    Modifier.fillMaxWidth().background(band).clickable { onEdit(r) }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(ui.num(serial), fontSize = 12.sp, modifier = Modifier.width(40.dp), textAlign = TextAlign.Center)
                    Text(r.date.substring(5), fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center)
                    Column(Modifier.width(84.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(r.recipient, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
                        if (r.account.isNotBlank()) {
                            Text(maskAccount(r.account), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 1)
                        }
                    }
                    Text(r.reason, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center, maxLines = 1)
                    Text(r.medium, fontSize = 12.sp, modifier = Modifier.width(84.dp), textAlign = TextAlign.Center, maxLines = 1)
                    Text(ui.money(r.amount), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(100.dp), textAlign = TextAlign.End)
                }
                // Month total row at the end of each month group.
                val isLastOfMonth = sorted.getOrNull(serial)?.date?.startsWith(monthKey) != true
                if (isLastOfMonth) {
                    Row(Modifier.fillMaxWidth().background(band).padding(vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                        Text(
                            "${stringResource(R.string.money_month_total)} ($monthKey): ${ui.money(monthTotal)}",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "${stringResource(R.string.money_year_total)}: ${ui.money(remittance.filter { it.date.startsWith(LocalDate.now().toString().substring(0, 4)) }.sumOf { it.amount })}",
            fontWeight = FontWeight.Bold, fontSize = 14.sp
        )
    }
}

@Composable
private fun PieChart(ui: NoorUi, slices: Map<String, Long>, total: Long) {
    val colors = listOf(
        Color(0xFF114B3A), Color(0xFFC8A252), Color(0xFF2E7D5B),
        Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFF00695C)
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(220.dp)) {
            var startAngle = -90f
            slices.entries.sortedByDescending { it.value }.forEachIndexed { i, (_, value) ->
                val sweep = if (total > 0) 360f * value / total else 0f
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = true,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height)
                )
                // Percent label on the slice.
                if (sweep > 18f) {
                    val mid = Math.toRadians((startAngle + sweep / 2).toDouble())
                    val r = size.width * 0.32f
                    val x = size.width / 2 + (r * kotlin.math.cos(mid)).toFloat()
                    val y = size.height / 2 + (r * kotlin.math.sin(mid)).toFloat()
                    drawContext.canvas.nativeCanvas.drawText(
                        "${(value * 100 / total).toInt()}%",
                        x, y,
                        android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 30f
                            textAlign = android.graphics.Paint.Align.CENTER
                            isFakeBoldText = true
                        }
                    )
                }
                startAngle += sweep
            }
            // Total in the middle (donut hole).
            drawCircle(
                color = Color.White,
                radius = size.width * 0.30f,
                center = Offset(size.width / 2, size.height / 2)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.total), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(ui.money(total), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = NoorColors.DeepEmerald)
        }
    }
}

/** Renders a simple JPG poster (title + total + pie) into Downloads/NoorApps.
 * 1.0.2: suspend + IO — the 1080×1350 bitmap + canvas drawing used to run
 * on the MAIN thread from the JPG/WhatsApp buttons (UI freeze on tap). */
private suspend fun renderPosterJpg(
    context: android.content.Context,
    title: String,
    total: Long,
    slices: Map<String, Long>,
    totalLabel: String
): Uri? = withContext(Dispatchers.IO) {
    try {
        val w = 1080
        val h = 1350
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.parseColor("#FAF8F5"))
        val paint = Paint().apply { isAntiAlias = true }
        paint.color = android.graphics.Color.parseColor("#114B3A")
        paint.textSize = 64f
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = true
        canvas.drawText(title, w / 2f, 140f, paint)
        paint.color = android.graphics.Color.parseColor("#C8A252")
        paint.textSize = 96f
        canvas.drawText("৳ ${"%,d".format(total)}", w / 2f, 280f, paint)
        // Pie.
        val rect = RectF(w / 2f - 320f, 380f, w / 2f + 320f, 1020f)
        var start = -90f
        val pieColors = listOf(0xFF114B3A, 0xFFC8A252, 0xFF2E7D5B, 0xFF8D6E63, 0xFF5D4037, 0xFF00695C)
        slices.entries.sortedByDescending { it.value }.forEachIndexed { i, (_, value) ->
            val sweep = if (total > 0) 360f * value / total else 0f
            paint.color = pieColors[i % pieColors.size].toInt()
            paint.style = Paint.Style.FILL
            canvas.drawArc(rect, start, sweep, true, paint)
            start += sweep
        }
        paint.color = android.graphics.Color.parseColor("#FAF8F5")
        canvas.drawCircle(w / 2f, 700f, 170f, paint)
        paint.color = android.graphics.Color.parseColor("#114B3A")
        paint.textSize = 44f
        canvas.drawText(totalLabel, w / 2f, 700f, paint)
        var y = 1120f
        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 40f
        slices.entries.sortedByDescending { it.value }.take(6).forEachIndexed { i, (name, value) ->
            paint.color = pieColors[i % pieColors.size].toInt()
            canvas.drawCircle(120f, y - 14f, 18f, paint)
            paint.color = android.graphics.Color.parseColor("#114B3A")
            canvas.drawText("$name — ৳ ${"%,d".format(value)}", 160f, y, paint)
            y += 56f
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "noor-poster-${System.currentTimeMillis()}.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NoorApps")
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@withContext null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        uri
    } catch (e: Exception) {
        null
    }
}

private fun shareToWhatsApp(context: android.content.Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        setPackage("com.whatsapp")
    }
    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(fallback, "Share"))
    }
}

@Composable
private fun MoneyFormDialog(
    ui: NoorUi,
    kind: String,
    entry: MoneyEntry?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(entry?.type ?: "expense") }
    var amount by remember { mutableStateOf(entry?.amount?.toString() ?: "") }
    var category by remember { mutableStateOf(entry?.category ?: "") }
    var date by remember { mutableStateOf(entry?.date ?: LocalDate.now().toString()) }
    var note by remember { mutableStateOf(entry?.note ?: "") }
    val categories by ui.repo.categoriesByModule("money").collectAsState(initial = emptyList())
    var showNewCategory by remember { mutableStateOf(false) }
    var newCategoryName by remember { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entry == null) stringResource(R.string.money_add) else stringResource(R.string.money_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = type == "income", onClick = { type = "income" }, label = { Text(stringResource(R.string.type_income)) })
                    FilterChip(selected = type == "expense", onClick = { type = "expense" }, label = { Text(stringResource(R.string.type_expense)) })
                }
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.amount), amount, { amount = it })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(stringResource(R.string.money_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.money_category), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                // 1.1.2 (5): folder-ordered chips — the label carries the
                // depth, the value is the stored name; a sub-category at
                // any depth is selectable, new ones appear immediately.
                com.noor.apps.ui.common.CategoryChipsRow(
                    options = categoryChipOptions(categories) { it.name },
                    selected = category,
                    onSelect = { category = it },
                    onAddOwn = { showNewCategory = true }
                )
                if (showNewCategory) {
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newCategoryName, onValueChange = { newCategoryName = it },
                            label = { Text(stringResource(R.string.categories_add)) },
                            singleLine = true, modifier = Modifier.weight(1f)
                        )
                        androidx.compose.material3.Button(onClick = {
                            scope.launch {
                                val cat = ui.repo.addCategory("money", newCategoryName)
                                category = cat.name
                                newCategoryName = ""
                                showNewCategory = false
                            }
                        }, modifier = Modifier.height(56.dp)) { Text(stringResource(R.string.save)) }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.note)) }, modifier = Modifier.fillMaxWidth())
                if (entry != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = (amount.toLongOrNull() ?: 0L) > 0,
                onClick = {
                    scope.launch {
                        val e = MoneyEntry(
                            id = entry?.id ?: "money-" + UUID.randomUUID().toString().take(8),
                            kind = kind, type = type,
                            amount = amount.toLongOrNull() ?: 0L,
                            category = category.trim(), date = date.ifBlank { LocalDate.now().toString() },
                            note = note.trim(),
                            createdAtMillis = entry?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        ui.repo.saveMoneyEntry(e)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && entry != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = entry.note.ifBlank { entry.category },
            onConfirm = {
                scope.launch {
                    ui.repo.money.deleteEntry(entry.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}

@Composable
private fun RemittanceFormDialog(
    ui: NoorUi,
    entry: RemittanceEntry?,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var recipient by remember { mutableStateOf(entry?.recipient ?: "") }
    var reason by remember { mutableStateOf(entry?.reason ?: "") }
    var medium by remember { mutableStateOf(entry?.medium ?: "") }
    var account by remember { mutableStateOf(entry?.account ?: "") }
    var amount by remember { mutableStateOf(entry?.amount?.toString() ?: "") }
    var date by remember { mutableStateOf(entry?.date ?: LocalDate.now().toString()) }
    var note by remember { mutableStateOf(entry?.note ?: "") }
    var showDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entry == null) stringResource(R.string.money_add) else stringResource(R.string.money_edit), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text(stringResource(R.string.money_recipient)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text(stringResource(R.string.money_reason)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = medium, onValueChange = { medium = it }, label = { Text(stringResource(R.string.money_medium)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = account, onValueChange = { account = it }, label = { Text(stringResource(R.string.money_account)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.money_masked_note), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                NumberField(stringResource(R.string.amount), amount, { amount = it })
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(stringResource(R.string.money_date)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text(stringResource(R.string.note)) }, modifier = Modifier.fillMaxWidth())
                if (entry != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showDelete = true }) {
                        Text(stringResource(R.string.delete), color = NoorColors.NotPrayedRed)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = recipient.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0,
                onClick = {
                    scope.launch {
                        val e = RemittanceEntry(
                            id = entry?.id ?: "remit-" + UUID.randomUUID().toString().take(8),
                            date = date.ifBlank { LocalDate.now().toString() },
                            recipient = recipient.trim(), reason = reason.trim(),
                            medium = medium.trim(), account = account.trim(),
                            amount = amount.toLongOrNull() ?: 0L, note = note.trim(),
                            createdAtMillis = entry?.createdAtMillis ?: System.currentTimeMillis()
                        )
                        ui.repo.saveRemittance(e)
                        onSaved()
                    }
                }
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
    if (showDelete && entry != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_confirm),
            message = entry.recipient,
            onConfirm = {
                scope.launch {
                    ui.repo.money.deleteRemittance(entry.id)
                    showDelete = false
                    onDismiss()
                }
            },
            onDismiss = { showDelete = false }
        )
    }
}
