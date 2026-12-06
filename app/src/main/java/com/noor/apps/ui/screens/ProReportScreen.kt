package com.noor.apps.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.noor.apps.R
import com.noor.apps.data.SettingsStore
import com.noor.apps.data.db.GeneratedReport
import com.noor.apps.ui.common.NoorCard
import com.noor.apps.ui.common.NoorUi
import com.noor.apps.ui.common.PrimaryButton
import com.noor.apps.ui.common.SectionTitle
import com.noor.apps.util.PdfHelper
import com.noor.apps.util.ProReport
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.launch

/**
 * PRO REPORT customize screen (1.0.8, user-approved).
 * The user types only: subject, date, time, period, header text (top of
 * every page) and footer text (bottom of every page). Everything else —
 * prayer/dhikr/Quran/fasting/sadaqah figures, charts, tables — fills in
 * automatically from the user's real data. Header/footer/border style
 * are saved as preferences so they persist.
 */
@Composable
fun ProReportScreen(ui: NoorUi) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val savedHeader by ui.settings.reportHeaderFlow.collectAsState(initial = "বিসমিল্লাহির রহমানির রহিম")
    val savedFooter by ui.settings.reportFooterFlow.collectAsState(initial = "আল্লাহ আমাদের আমল কবুল করুন")
    val savedStyle by ui.settings.reportBorderStyleFlow.collectAsState(initial = "gold_frame")
    val profileName by ui.settings.flow(SettingsStore.PROFILE_NAME, "").collectAsState(initial = "")

    val today = LocalDate.now()
    var subject by remember { mutableStateOf("") }
    var subjectTouched by remember { mutableStateOf(false) }
    var dateStr by remember { mutableStateOf(today.toString()) }
    var timeStr by remember { mutableStateOf("%02d:%02d".format(LocalTime.now().hour, LocalTime.now().minute)) }
    var period by remember { mutableStateOf("weekly") }
    var headerText by remember { mutableStateOf<String?>(null) }
    var footerText by remember { mutableStateOf<String?>(null) }
    var generating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var lastSubject by remember { mutableStateOf("") }

    val header = headerText ?: savedHeader
    val footer = footerText ?: savedFooter
    // 1.1.0 (C): the template is a GLOBAL setting — this screen only
    // shows it. The picker lives in Settings → রিপোর্ট টেমপ্লেট, so
    // there is never a second, conflicting picker.
    val style = ProReport.BorderStyle.fromKey(savedStyle)

    fun defaultSubject(p: String): String = when (p) {
        "daily" -> if (ui.lang == "bn") "আজকের আমলের প্রতিবেদন" else "Today's Amal Report"
        "monthly" -> if (ui.lang == "bn") "মাসিক আমলের প্রতিবেদন" else "Monthly Amal Report"
        else -> if (ui.lang == "bn") "সাপ্তাহিক আমলের প্রতিবেদন" else "Weekly Amal Report"
    }
    val shownSubject = if (subjectTouched) subject else defaultSubject(period)

    fun generate(shareAfter: Boolean) {
        val date = runCatching { LocalDate.parse(dateStr.trim()) }.getOrNull()
        if (date == null) {
            error = context.getString(R.string.pro_report_invalid_date)
            return
        }
        val time = runCatching { LocalTime.parse(timeStr.trim()) }.getOrNull()
            ?: LocalTime.now()
        error = ""
        generating = true
        scope.launch {
            // Persist header/footer so the next report reuses them.
            ui.settings.set(SettingsStore.REPORT_HEADER, header)
            ui.settings.set(SettingsStore.REPORT_FOOTER, footer)
            val spec = ProReport.Spec(
                subject = shownSubject.ifBlank { defaultSubject(period) },
                date = date,
                time = "%02d:%02d".format(time.hour, time.minute),
                period = period,
                headerText = header,
                footerText = footer,
                style = style,
                userName = profileName
            )
            val uri = ProReport.build(context, ui.repo, spec, ui.bnDigits, ui.use24h)
            generating = false
            if (uri != null) {
                lastUri = uri
                lastSubject = spec.subject
                ui.repo.misc.insertGeneratedReport(
                    GeneratedReport(
                        UUID.randomUUID().toString(), spec.subject, "pro",
                        System.currentTimeMillis(), uri.toString()
                    )
                )
                if (shareAfter) PdfHelper.sharePdf(context, uri, spec.subject)
            } else {
                error = context.getString(R.string.pro_report_failed)
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(stringResource(R.string.pro_report_title), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.pro_report_auto_note),
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        // ---- Subject / date / time ----
        OutlinedTextField(
            value = shownSubject,
            onValueChange = { subject = it; subjectTouched = true },
            label = { Text(stringResource(R.string.pro_report_subject)) },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = dateStr,
                onValueChange = { dateStr = it },
                label = { Text(stringResource(R.string.pro_report_date)) },
                singleLine = true, modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = timeStr,
                onValueChange = { timeStr = it },
                label = { Text(stringResource(R.string.pro_report_time)) },
                singleLine = true, modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))

        // ---- Period ----
        SectionTitle(stringResource(R.string.pro_report_period))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "daily" to R.string.pro_report_period_today,
                "weekly" to R.string.pro_report_period_week,
                "monthly" to R.string.pro_report_period_month
            ).forEach { (key, res) ->
                FilterChip(
                    selected = period == key,
                    onClick = {
                        period = key
                        // Keep the subject in sync unless the user typed
                        // a custom one.
                        if (!subjectTouched) subject = ""
                    },
                    label = { Text(stringResource(res)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Header / footer text (persisted) ----
        SectionTitle(stringResource(R.string.pro_report_header_text))
        OutlinedTextField(
            value = header,
            onValueChange = { headerText = it },
            label = { Text(stringResource(R.string.pro_report_header_hint)) },
            modifier = Modifier.fillMaxWidth(), maxLines = 2
        )
        Spacer(Modifier.height(8.dp))
        SectionTitle(stringResource(R.string.pro_report_footer_text))
        OutlinedTextField(
            value = footer,
            onValueChange = { footerText = it },
            label = { Text(stringResource(R.string.pro_report_footer_hint)) },
            modifier = Modifier.fillMaxWidth(), maxLines = 2
        )
        Spacer(Modifier.height(12.dp))

        // ---- Template (1.1.0): GLOBAL — picked in Settings → রিপোর্ট
        // টেমপ্লেট, used in every report. Shown here, changed there. ----
        SectionTitle(stringResource(R.string.pro_report_border_style))
        NoorCard {
            BorderStylePreview(style)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (ui.lang == "bn") style.nameBn else style.nameEn,
                    fontWeight = FontWeight.Bold, fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { ui.navigate("settings_report_template") },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.report_template_change), fontWeight = FontWeight.Bold) }
            }
            Text(
                stringResource(R.string.report_template_sub),
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(12.dp))

        if (error.isNotBlank()) {
            Text(error, color = Color(0xFFDC2626), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }
        if (generating) {
            Text(stringResource(R.string.pro_report_generating), fontSize = 13.sp)
            Spacer(Modifier.height(8.dp))
        }

        // ---- Generate / share ----
        PrimaryButton(
            text = stringResource(R.string.pro_report_generate),
            onClick = { generate(false) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { generate(true) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
        ) { Text(stringResource(R.string.pro_report_generate_share), fontWeight = FontWeight.Bold) }
        lastUri?.let { uri ->
            Spacer(Modifier.height(12.dp))
            NoorCard {
                Text(
                    "✓ ${stringResource(R.string.pro_report_saved)}",
                    fontWeight = FontWeight.Bold, fontSize = 14.sp
                )
                Text(lastSubject, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { PdfHelper.sharePdf(context, uri, lastSubject) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text(stringResource(R.string.share), fontWeight = FontWeight.Bold) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Mini preview of one border style, drawn with Compose boxes.
 * 1.1.0: the preview uses the EXACT reference colours (purple wave,
 * bright-gold band, bronze frame, crimson line) — never emerald.
 * Reused by the Settings → রিপোর্ট টেমপ্লেট picker. */
@Composable
fun BorderStylePreview(style: ProReport.BorderStyle) {
    Box(
        Modifier.fillMaxWidth().height(64.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .border(1.dp, Color(0xFFE9E1D1), RoundedCornerShape(6.dp))
    ) {
        when (style) {
            ProReport.BorderStyle.WAVE -> {
                Box(
                    Modifier.fillMaxWidth().height(16.dp)
                        .background(
                            Color(0xFF75236B),
                            RoundedCornerShape(bottomStartPercent = 60, bottomEndPercent = 25)
                        )
                )
                Box(
                    Modifier.fillMaxWidth().height(16.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Color(0xFF75236B),
                            RoundedCornerShape(topStartPercent = 25, topEndPercent = 60)
                        )
                )
                Text(
                    "Noor Apps", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = Color(0xFF114B3A),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            ProReport.BorderStyle.BLACK_GOLD -> {
                Box(
                    Modifier.fillMaxWidth().height(14.dp)
                        .background(Color(0xFF1C1C1C), RoundedCornerShape(bottomStartPercent = 50, bottomEndPercent = 20))
                )
                // Thick gold band under the black wave (reference), not a
                // thin line.
                Box(
                    Modifier.fillMaxWidth().height(4.dp)
                        .align(Alignment.TopCenter).offset(y = 14.dp)
                        .background(Color(0xFFF2B705))
                )
                Box(
                    Modifier.fillMaxWidth().height(2.dp)
                        .align(Alignment.BottomCenter).offset(y = (-10).dp)
                        .background(Color(0xFFD8394F))
                )
                Text(
                    "Noor Apps", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = Color(0xFF114B3A),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            ProReport.BorderStyle.GOLD_FRAME -> {
                Box(
                    Modifier.fillMaxSize().padding(5.dp)
                        .border(2.dp, Color(0xFF9F7E54), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        Modifier.fillMaxSize().padding(3.dp)
                            .border(1.dp, Color(0xFF9F7E54), RoundedCornerShape(2.dp))
                    )
                }
                Text(
                    "Noor Apps", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = Color(0xFF114B3A),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            ProReport.BorderStyle.CORNERS -> {
                // Brown bar across the top (reference) + purple/lime bars.
                Box(Modifier.fillMaxWidth(0.4f).height(6.dp).align(Alignment.TopStart).background(Color(0xFFB07D2B)))
                Box(Modifier.size(6.dp, 20.dp).align(Alignment.TopStart).background(Color(0xFF75236B)))
                Box(Modifier.size(6.dp, 20.dp).align(Alignment.TopEnd).background(Color(0xFFA8C832)))
                Box(Modifier.size(20.dp, 6.dp).align(Alignment.BottomStart).background(Color(0xFFA8C832)))
                Box(Modifier.size(6.dp, 20.dp).align(Alignment.BottomEnd).background(Color(0xFF75236B)))
                Box(Modifier.size(20.dp, 6.dp).align(Alignment.BottomEnd).background(Color(0xFFB07D2B)))
                Text(
                    "Noor Apps", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    color = Color(0xFF114B3A),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}
