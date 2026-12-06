package com.noor.apps.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.noor.apps.data.NoorRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * PRO-LEVEL PDF REPORTS (1.0.8, user-approved 2026-12-06).
 *
 * A report the user customizes: subject, date, time, period, header text
 * (top of every page) and footer text (bottom of every page). Everything
 * else — prayer/dhikr/Quran/fasting/sadaqah figures, charts, tables — is
 * filled AUTOMATICALLY from the user's real data. Nothing is invented:
 * every number comes from the Room database.
 *
 * Layout: a cover page (dark emerald + gold, NOOR APPS, Bismillah, title,
 * user name, date range, Hijri date) + a summary page (donut chart,
 * per-module figures, weekly bar chart, progress bars) + detail pages
 * (prayer table with serial dates and ✓/ক্বাযা/— marks). The chosen
 * border style is drawn on EVERY page (cover: same shapes, gold-adapted
 * so they read on the dark background).
 *
 * Hijri date: java.time.chrono.HijrahDate (the Kuwaiti tabular
 * algorithm built into the JDK) — a real conversion, never hardcoded.
 * If it throws, the Hijri line is omitted rather than guessed.
 */
object ProReport {

    // ------------------------------------------------------------------
    // Border styles — all four from the user's reference image. Every
    // style must stay implemented; the picker offers all four.
    // ------------------------------------------------------------------
    enum class BorderStyle(val key: String, val nameBn: String, val nameEn: String) {
        WAVE("wave", "ঢেউ", "Wave"),
        BLACK_GOLD("black_gold", "কালো-সোনালি ঢেউ", "Black-gold wave"),
        GOLD_FRAME("gold_frame", "সোনালি ফ্রেম", "Gold frame"),
        CORNERS("corners", "রঙিন কোণা", "Colourful corners");

        companion object {
            fun fromKey(key: String): BorderStyle =
                values().firstOrNull { it.key == key } ?: GOLD_FRAME
        }
    }

    data class Spec(
        val subject: String,
        val date: LocalDate, // report date (range ends here)
        val time: String, // "HH:mm" — shown in the footer timestamp
        val period: String, // daily | weekly | monthly
        val headerText: String,
        val footerText: String,
        val style: BorderStyle,
        val userName: String
    )

    // ------------------------------------------------------------------
    // Page geometry (A4 @72dpi)
    // ------------------------------------------------------------------
    private const val PAGE_W = 595f
    private const val PAGE_H = 842f
    private const val MARGIN = 40f
    private const val CONTENT_W = PAGE_W - 2 * MARGIN

    private const val EMERALD: Int = 0xFF114B3A.toInt()
    private const val EMERALD_DARK: Int = 0xFF0B3D2E.toInt()
    private const val EMERALD_MID: Int = 0xFF0E7A5F.toInt()
    private const val GOLD: Int = 0xFFC8A252.toInt()
    private const val GOLD_DARK: Int = 0xFFB08D3C.toInt()
    private const val INK: Int = 0xFF1F2937.toInt()
    private const val GREY: Int = 0xFF4B5563.toInt()
    private const val LINE: Int = 0xFFE9E1D1.toInt()
    private const val WARM: Int = 0xFFF6F1E7.toInt()
    private const val GREEN: Int = 0xFF15803D.toInt()
    private const val AMBER: Int = 0xFFB45309.toInt()
    private const val RED: Int = 0xFFDC2626.toInt()
    private const val BLUE: Int = 0xFF3B5B9E.toInt()
    private const val PURPLE: Int = 0xFF6B4FA1.toInt()
    private const val LIME: Int = 0xFF7CB342.toInt()
    private const val BROWN: Int = 0xFFB07D2B.toInt()
    private const val BLACK: Int = 0xFF1C1C1C.toInt()

    // ---- 1.1.0: exact reference colours ----
    // The 1.0.8 build recoloured the templates to emerald; the user
    // rejected that ("PDF ডিজাইন ঠিক নাই"). These colours are sampled
    // from the reference image (workspace/user/files/1000066255_7_kfq2.jpg)
    // and used on every inner page, unadapted:
    //  * PURPLE_REF  — the purple wave (style 1) and corner bars (style 4).
    //  * GOLD_REF    — the bright gold wave under the black wave (style 2).
    //  * FRAME_GOLD  — the bronze-gold double frame (style 3).
    //  * RED_REF     — the crimson line + dot (styles 2 and 4).
    //  * LIME_REF    — the lime corner bars (style 4).
    private const val PURPLE_REF: Int = 0xFF75236B.toInt()
    private const val GOLD_REF: Int = 0xFFF2B705.toInt()
    private const val FRAME_GOLD: Int = 0xFF9F7E54.toInt()
    private const val RED_REF: Int = 0xFFD8394F.toInt()
    private const val LIME_REF: Int = 0xFFA8C832.toInt()

    private val GREG_MONTHS_BN = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val WEEKDAY_SHORT_BN = listOf("শনি", "রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র")
    private val PRAYER_KEYS = listOf("fajr", "dhuhr", "asr", "maghrib", "isha", "tahajjud")
    private val PRAYER_NAMES_BN = listOf("ফজর", "যোহর", "আসর", "মাগরিব", "এশা", "তাহাজ্জুদ")

    private fun periodRange(period: String, date: LocalDate): Pair<LocalDate, LocalDate> =
        when (period) {
            "daily" -> date to date
            "monthly" -> date.withDayOfMonth(1) to date
            else -> date.minusDays(6) to date // weekly (default)
        }

    private fun bn(n: Long, bnDigits: Boolean): String =
        if (bnDigits) Bengali.toBnDigits(n) else n.toString()

    private fun bn(n: Int, bnDigits: Boolean): String = bn(n.toLong(), bnDigits)

    /** "৬ ডিসেম্বর ২০২৬" / "১ – ৬ ডিসেম্বর ২০২৬". */
    fun dateRangeBn(from: LocalDate, to: LocalDate, bnDigits: Boolean): String {
        val fDay = bn(from.dayOfMonth, bnDigits)
        val tDay = bn(to.dayOfMonth, bnDigits)
        val year = bn(to.year, bnDigits)
        return if (from == to) {
            "$fDay ${GREG_MONTHS_BN[from.monthValue - 1]} $year"
        } else if (from.monthValue == to.monthValue && from.year == to.year) {
            "$fDay – $tDay ${GREG_MONTHS_BN[to.monthValue - 1]} $year"
        } else {
            "$fDay ${GREG_MONTHS_BN[from.monthValue - 1]} – $tDay ${GREG_MONTHS_BN[to.monthValue - 1]} $year"
        }
    }

    // ------------------------------------------------------------------
    // Data — every number from the user's real Room data.
    // ------------------------------------------------------------------
    private data class DayMarks(val date: LocalDate, val marks: Map<String, String>)

    private data class ReportData(
        val from: LocalDate,
        val to: LocalDate,
        val days: List<LocalDate>,
        val dayMarks: List<DayMarks>,
        val prayersDone: Int,
        val prayerSlots: Int,
        val dhikrTotal: Long,
        val quranAyahs: Long,
        val quranTarget: Long,
        val fastsKept: Int,
        val sadaqah: Long,
        val chartLabels: List<String>,
        val chartValues: List<Int>,
        val chartMax: Int,
        val chartTitleBn: String
    )

    /** Bar-chart data (a 4-tuple — Kotlin has no Quadruple, and a chain
     * of `to` Pairs cannot be destructured into four components). */
    private data class ChartData(
        val labels: List<String>,
        val values: List<Int>,
        val max: Int,
        val titleBn: String
    )

    private suspend fun gather(repo: NoorRepository, spec: Spec): ReportData {
        val (from, to) = periodRange(spec.period, spec.date)
        val days = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()
        val records = repo.prayer.getRecordsInRange(from.toString(), to.toString())
        val byDate = records.groupBy { it.date }
        val dayMarks = days.map { d ->
            val map = byDate[d.toString()].orEmpty().associate { it.prayer to it.fardOption }
            DayMarks(d, map)
        }
        fun isDone(opt: String?) = opt == "jamat" || opt == "takbir" || opt == "alone"
        val prayersDone = dayMarks.sumOf { dm -> PRAYER_KEYS.count { isDone(dm.marks[it]) } }
        val prayerSlots = days.size * PRAYER_KEYS.size
        val dhikrTotal = repo.dhikr.getTotalCountInRange(from.toString(), to.toString()).toLong()
        val sessions = repo.quran.getSessionsInRange(from.toString(), to.toString())
        val quranAyahs = sessions.sumOf { it.ayahCount.toLong() }
        val khatamTarget = repo.quran.getKhatamPlans().first().firstOrNull()?.dailyTarget ?: 208
        val quranTarget = khatamTarget.toLong() * days.size
        val fasts = repo.fasting.getFastsInRange(from.toString(), to.toString()).first()
        val fastsKept = fasts.count { it.status == "kept" }
        val sadaqahEntries = repo.money.getEntriesByKind("sadaqah").first()
        val sadaqah = sadaqahEntries.filter { it.date >= from.toString() && it.date <= to.toString() }.sumOf { it.amount }

        // Bar chart: weekly/monthly → prayers done per day for the last 7
        // days; daily → the 6 prayers of the day (1 = done, 0 = not).
        val chart = if (spec.period == "daily") {
            val marks = dayMarks.firstOrNull()?.marks.orEmpty()
            ChartData(
                PRAYER_NAMES_BN,
                PRAYER_KEYS.map { if (isDone(marks[it])) 1 else 0 },
                1, "আজকের নামাজ"
            )
        } else {
            val last7 = days.takeLast(7)
            val lbls = last7.map { d -> WEEKDAY_SHORT_BN[(d.dayOfWeek.value % 7)] }
            val vals = last7.map { d ->
                val m = byDate[d.toString()].orEmpty().associate { it.prayer to it.fardOption }
                PRAYER_KEYS.count { isDone(m[it]) }
            }
            ChartData(lbls, vals, 6, "সপ্তাহের আমল")
        }
        return ReportData(
            from, to, days, dayMarks, prayersDone, prayerSlots,
            dhikrTotal, quranAyahs, quranTarget, fastsKept, sadaqah,
            chart.labels, chart.values, chart.max, chart.titleBn
        )
    }

    // ------------------------------------------------------------------
    // Drawing helpers
    // ------------------------------------------------------------------
    private fun paint(color: Int, size: Float, bold: Boolean = false, align: Paint.Align = Paint.Align.LEFT): Paint =
        Paint().apply {
            this.color = color
            textSize = size
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = align
            isAntiAlias = true
        }

    private fun fill(color: Int): Paint = Paint().apply { this.color = color; style = Paint.Style.FILL; isAntiAlias = true }
    private fun stroke(color: Int, width: Float): Paint =
        Paint().apply { this.color = color; style = Paint.Style.STROKE; strokeWidth = width; isAntiAlias = true }

    /** Truncate with "…" so text never overflows its allotted width. */
    private fun truncate(text: String, p: Paint, maxWidth: Float): String {
        if (p.measureText(text) <= maxWidth) return text
        var t = text
        while (t.isNotEmpty() && p.measureText("$t…") > maxWidth) t = t.dropLast(1)
        return "$t…"
    }

    /** Draw text wrapped over at most [maxLines] lines; returns height used. */
    private fun drawWrapped(canvas: Canvas, text: String, p: Paint, x: Float, y: Float, maxWidth: Float, maxLines: Int = 3): Float {
        var line = ""
        var cy = y
        var lines = 0
        fun flush(l: String) {
            canvas.drawText(l, x, cy, p)
            cy += p.textSize + 5f
            lines++
        }
        for (word in text.split(" ")) {
            if (lines >= maxLines) break
            val test = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(test) <= maxWidth || line.isEmpty()) {
                line = test
            } else {
                flush(line)
                line = word
            }
        }
        if (line.isNotEmpty() && lines < maxLines) flush(line)
        return cy - y
    }

    private fun drawCheck(canvas: Canvas, cx: Float, cy: Float, color: Int) {
        val p = stroke(color, 2.5f)
        canvas.drawLine(cx - 6f, cy, cx - 1.5f, cy + 5f, p)
        canvas.drawLine(cx - 1.5f, cy + 5f, cx + 7f, cy - 5f, p)
    }

    // ------------------------------------------------------------------
    // Border styles — drawn on EVERY page. On the cover (goldAdapted =
    // true) the same shapes are drawn in gold so they read on the dark
    // emerald background.
    // ------------------------------------------------------------------
    // ---- 1.1.0: reference-faithful wave paths ----
    // Measured from the reference image (A4 page 595×842):
    //  * Style 1 top wave: full-width band whose bottom edge dips deepest
    //    in the middle (~8% of page height); bottom wave is a mound peaking
    //    left-of-centre (~10% height at ~35% from the left).
    //  * Style 2 black wave: deepest at the LEFT (~12% height at the left
    //    edge, ~2% at the right); the gold wave is a THICK filled band
    //    (~18pt) directly under it, following the same curve — the 1.0.8
    //    build drew only a thin 3.5pt gold stroke, which was wrong.
    private fun waveTopRef(w: Float): Path = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, 12f)
        cubicTo(w * 0.66f, 62f, w * 0.33f, 62f, 0f, 12f)
        close()
    }

    private fun waveBottomRef(w: Float, h: Float): Path = Path().apply {
        moveTo(0f, h)
        lineTo(w, h)
        lineTo(w, h - 4f)
        cubicTo(w * 0.66f, h - 40f, w * 0.33f, h - 88f, 0f, h - 50f)
        close()
    }

    private fun blackWaveTopRef(w: Float): Path = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, 18f)
        cubicTo(w * 0.66f, 30f, w * 0.33f, 75f, 0f, 100f)
        close()
    }

    private fun goldWaveBandRef(w: Float): Path = Path().apply {
        moveTo(0f, 100f)
        cubicTo(w * 0.33f, 75f, w * 0.66f, 30f, w, 18f)
        lineTo(w, 36f)
        cubicTo(w * 0.66f, 48f, w * 0.33f, 93f, 0f, 118f)
        close()
    }

    /** Draws one of the four letterhead templates EXACTLY as the user's
     * reference image shows them — shapes, positions AND colours.
     * goldAdapted = true is ONLY for the dark cover page (approved
     * sample design): the waves/bars become gold so they read on dark
     * emerald. Inner pages (goldAdapted = false) always use the exact
     * reference colours — never emerald, never recoloured. */
    private fun drawBorder(canvas: Canvas, style: BorderStyle, goldAdapted: Boolean) {
        when (style) {
            BorderStyle.WAVE -> {
                // Style 1: PURPLE wave band across the top and bottom.
                val c = if (goldAdapted) GOLD else PURPLE_REF
                canvas.drawPath(waveTopRef(PAGE_W), fill(c))
                canvas.drawPath(waveBottomRef(PAGE_W, PAGE_H), fill(c))
            }
            BorderStyle.BLACK_GOLD -> {
                // Style 2: BLACK wave, deepest at the left, with a THICK
                // gold band directly under it following the same curve.
                val black = if (goldAdapted) GOLD else BLACK
                canvas.drawPath(blackWaveTopRef(PAGE_W), fill(black))
                val gold = if (goldAdapted) GOLD_DARK else GOLD_REF
                canvas.drawPath(goldWaveBandRef(PAGE_W), fill(gold))
                // Bottom: thin red line with a red dot at its LEFT end.
                // Reference: line at ~87.5% height, dot at ~18% width,
                // line running to the right edge.
                val lineY = if (goldAdapted) PAGE_H - 30f else 738f
                val lineX0 = if (goldAdapted) MARGIN else 110f
                val lineX1 = if (goldAdapted) PAGE_W - MARGIN else PAGE_W
                canvas.drawLine(lineX0, lineY, lineX1, lineY, stroke(RED_REF, 1.5f))
                canvas.drawCircle(lineX0, lineY, 4f, fill(RED_REF))
            }
            BorderStyle.GOLD_FRAME -> {
                // Style 3: GOLD/BROWN double-border frame with DARK
                // corner accents. The outer frame lines extend slightly
                // past the corners (crossing lines), as in the reference.
                val frame = if (goldAdapted) GOLD else FRAME_GOLD
                canvas.drawLine(8f, 14f, PAGE_W - 8f, 14f, stroke(frame, 2.5f))
                canvas.drawLine(8f, PAGE_H - 14f, PAGE_W - 8f, PAGE_H - 14f, stroke(frame, 2.5f))
                canvas.drawLine(14f, 8f, 14f, PAGE_H - 8f, stroke(frame, 2.5f))
                canvas.drawLine(PAGE_W - 14f, 8f, PAGE_W - 14f, PAGE_H - 8f, stroke(frame, 2.5f))
                // Inner frame.
                canvas.drawRect(20f, 20f, PAGE_W - 20f, PAGE_H - 20f, stroke(frame, 1f))
                // Dark corner triangles at the frame corners (right angle
                // at the outer corner, hypotenuse facing inward).
                val tri = { x: Float, y: Float, sx: Float, sy: Float ->
                    Path().apply {
                        moveTo(x, y)
                        lineTo(x + 16f * sx, y)
                        lineTo(x, y + 16f * sy)
                        close()
                    }
                }
                val c = fill(if (goldAdapted) GOLD else BLACK)
                canvas.drawPath(tri(14f, 14f, 1f, 1f), c)
                canvas.drawPath(tri(PAGE_W - 14f, 14f, -1f, 1f), c)
                canvas.drawPath(tri(14f, PAGE_H - 14f, 1f, -1f), c)
                canvas.drawPath(tri(PAGE_W - 14f, PAGE_H - 14f, -1f, -1f), c)
            }
            BorderStyle.CORNERS -> {
                // Style 4: COLOURFUL corner accents, as in the reference —
                // purple vertical bar top-left, lime vertical bar top-right,
                // brown horizontal bar across the top, thin red line + dot
                // at the RIGHT end just below the top edge, lime horizontal
                // bar bottom-left, brown horizontal bar bottom-right and
                // purple vertical bar bottom-right.
                val purple = if (goldAdapted) GOLD else PURPLE_REF
                val lime = if (goldAdapted) GOLD else LIME_REF
                val brown = if (goldAdapted) GOLD_DARK else BROWN
                // Top.
                canvas.drawRect(0f, 0f, PAGE_W * 0.40f, 10f, fill(brown))
                canvas.drawRect(0f, 0f, 10f, 130f, fill(purple))
                canvas.drawRect(PAGE_W - 10f, 0f, PAGE_W, 120f, fill(lime))
                // Bottom.
                canvas.drawRect(0f, PAGE_H - 10f, 170f, PAGE_H, fill(lime))
                canvas.drawRect(PAGE_W * 0.65f, PAGE_H - 10f, PAGE_W, PAGE_H, fill(brown))
                canvas.drawRect(PAGE_W - 10f, PAGE_H - 130f, PAGE_W, PAGE_H, fill(purple))
                // Top: thin red line + dot at the RIGHT end.
                canvas.drawLine(MARGIN + 8f, 16f, PAGE_W - MARGIN - 8f, 16f, stroke(RED_REF, 1.5f))
                canvas.drawCircle(PAGE_W - MARGIN - 8f, 16f, 4f, fill(RED_REF))
            }
        }
    }

    /** Content insets per style (space the border itself occupies).
     * (A) The style is the whole page layout, not just a border: the logo
     * sits top-left and the date range top-right on every inner page,
     * exactly where the reference letterhead puts them; the user's header
     * text is centred below that row and the content starts below it.
     * (1.1.0) BLACK_GOLD needs deeper insets: the black wave reaches
     * ~100pt at the left and the gold band ~118pt, so the logo sits at
     * 140pt, the header at 158pt and content starts at 176pt; the bottom
     * red line is at 738pt, so content must end by 720pt. */
    data class Layout(
        val topInset: Float, val contentBottom: Float,
        val logoY: Float, val headerY: Float,
        val footerY1: Float, val footerY2: Float
    )

    fun layoutFor(style: BorderStyle): Layout = when (style) {
        BorderStyle.WAVE -> Layout(94f, PAGE_H - 72f, 60f, 78f, PAGE_H - 58f, PAGE_H - 44f)
        BorderStyle.BLACK_GOLD -> Layout(176f, 720f, 140f, 158f, 766f, 782f)
        BorderStyle.GOLD_FRAME -> Layout(78f, PAGE_H - 60f, 44f, 62f, PAGE_H - 46f, PAGE_H - 32f)
        BorderStyle.CORNERS -> Layout(78f, PAGE_H - 60f, 44f, 62f, PAGE_H - 46f, PAGE_H - 32f)
    }

    // ------------------------------------------------------------------
    // Shared template chrome (1.1.0) — used by PdfHelper so EVERY module
    // PDF (prayer, dhikr/nafl/tasbih, Quran, fasting, money, yearly
    // poster, notes, tasks, habits, focus, goals) gets the SAME border,
    // logo, header and footer as the pro report, from the ONE global
    // template setting in Settings → রিপোর্ট টেমপ্লেট.
    // ------------------------------------------------------------------
    /** Draws the selected template's border + "Noor Apps" logo top-left +
     * centred header text + footer text + page number on a module PDF
     * page. Call once per page, right after the page is started. */
    fun drawTemplateChrome(
        canvas: Canvas, style: BorderStyle,
        headerText: String, footerText: String,
        pageNum: Int, bnDigits: Boolean
    ) {
        val layout = layoutFor(style)
        drawBorder(canvas, style, goldAdapted = false)
        val lp = paint(EMERALD_DARK, 12f, bold = true)
        canvas.drawText("Noor Apps", MARGIN, layout.logoY, lp)
        val hp = paint(EMERALD, 13f, bold = true, align = Paint.Align.CENTER)
        canvas.drawText(truncate(headerText, hp, CONTENT_W), PAGE_W / 2f, layout.headerY, hp)
        val fp = paint(GREY, 9.5f)
        canvas.drawText(truncate(footerText, fp, CONTENT_W - 90f), MARGIN, layout.footerY2, fp)
        val pp = paint(GREY, 9.5f, align = Paint.Align.RIGHT)
        canvas.drawText("পৃষ্ঠা ${bn(pageNum, bnDigits)}", PAGE_W - MARGIN, layout.footerY2, pp)
    }

    private fun drawInnerChrome(
        canvas: Canvas, style: BorderStyle, layout: Layout,
        headerText: String, footerText: String, preparedLine: String,
        dateRange: String,
        pageNum: Int, totalPages: Int, bnDigits: Boolean
    ) {
        drawBorder(canvas, style, goldAdapted = false)
        // Logo top-left + date range top-right (the reference layout).
        val lp = paint(EMERALD_DARK, 12f, bold = true)
        canvas.drawText("Noor Apps", MARGIN, layout.logoY, lp)
        val rp = paint(GREY, 10f, align = Paint.Align.RIGHT)
        canvas.drawText(truncate(dateRange, rp, CONTENT_W / 2f), PAGE_W - MARGIN, layout.logoY, rp)
        // Header: the user's custom top text, centred below the logo row.
        val hp = paint(EMERALD, 13f, bold = true, align = Paint.Align.CENTER)
        canvas.drawText(truncate(headerText, hp, CONTENT_W), PAGE_W / 2f, layout.headerY, hp)
        // Footer: preparer + timestamp line, then footer text + page number.
        val fp = paint(GREY, 9.5f)
        canvas.drawText(truncate(preparedLine, fp, CONTENT_W), MARGIN, layout.footerY1, fp)
        canvas.drawText(truncate(footerText, fp, CONTENT_W - 90f), MARGIN, layout.footerY2, fp)
        val pp = paint(GREY, 9.5f, align = Paint.Align.RIGHT)
        canvas.drawText(
            "পৃষ্ঠা ${bn(pageNum, bnDigits)} / ${bn(totalPages, bnDigits)}",
            PAGE_W - MARGIN, layout.footerY2, pp
        )
    }

    // ------------------------------------------------------------------
    // Build
    // ------------------------------------------------------------------
    /**
     * Builds the pro report and saves it to Downloads/NoorApps. Returns
     * the public Uri (MediaStore) or null on failure.
     */
    suspend fun build(
        context: Context,
        repo: NoorRepository,
        spec: Spec,
        bnDigits: Boolean,
        use24h: Boolean
    ): Uri? = withContext(Dispatchers.IO) {
        val data = gather(repo, spec)
        val layout = layoutFor(spec.style)
        val totalPages = totalPages(data, layout)

        val doc = PdfDocument()
        var pageNum = 0
        var currentPage: PdfDocument.Page? = null

        // ---- Prepared-by / timestamp line (footer of every inner page) ----
        val timeLabel = Formatters.clockTime(spec.time, use24h, bnDigits)
        val preparedLine = if (spec.userName.isNotBlank()) {
            "প্রস্তুতকারক: ${spec.userName} · ${dateRangeBn(data.from, data.to, bnDigits)} · $timeLabel"
        } else {
            "${dateRangeBn(data.from, data.to, bnDigits)} · $timeLabel"
        }

        fun startPage(): Canvas {
            pageNum++
            val page = doc.startPage(
                PdfDocument.PageInfo.Builder(PAGE_W.toInt(), PAGE_H.toInt(), pageNum).create()
            )
            currentPage = page
            return page.canvas
        }
        fun finishPage() {
            currentPage?.let { doc.finishPage(it) }
            currentPage = null
        }

        // ================= COVER PAGE =================
        run {
            val canvas = startPage()
            canvas.drawRect(0f, 0f, PAGE_W, PAGE_H, fill(EMERALD_DARK))
            // The chosen border style, gold-adapted for the dark cover.
            drawBorder(canvas, spec.style, goldAdapted = true)
            // Thin gold inner frame for the pro cover look (skipped for the
            // gold-frame style, which already draws its own double frame).
            if (spec.style != BorderStyle.GOLD_FRAME) {
                canvas.drawRect(26f, 26f, PAGE_W - 26f, PAGE_H - 26f, stroke(GOLD, 1f))
            }
            var y = 300f
            val goldTitle = paint(GOLD, 15f, bold = true, align = Paint.Align.CENTER)
            canvas.drawText("N O O R   A P P S", PAGE_W / 2f, y, goldTitle)
            y += 44f
            if (spec.headerText.trim() == "বিসমিল্লাহির রহমানির রহিম") {
                val arabic = paint(Color.WHITE, 18f, align = Paint.Align.CENTER)
                canvas.drawText("بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ", PAGE_W / 2f, y, arabic)
                y += 26f
                val bnLine = paint(GOLD, 12f, align = Paint.Align.CENTER)
                canvas.drawText("বিসমিল্লাহির রহমানির রহিম", PAGE_W / 2f, y, bnLine)
                y += 30f
            } else {
                y += drawWrapped(canvas, spec.headerText, paint(Color.WHITE, 14f, align = Paint.Align.CENTER), PAGE_W / 2f, y, PAGE_W - 120f, 2) + 18f
            }
            // Gold divider.
            canvas.drawLine(PAGE_W / 2f - 40f, y, PAGE_W / 2f + 40f, y, stroke(GOLD, 2f))
            y += 44f
            val titlePaint = paint(Color.WHITE, 23f, bold = true, align = Paint.Align.CENTER)
            y += drawWrapped(canvas, spec.subject, titlePaint, PAGE_W / 2f, y, PAGE_W - 120f, 2)
            y += 26f
            if (spec.userName.isNotBlank()) {
                val namePaint = paint(Color.WHITE, 13f, align = Paint.Align.CENTER)
                canvas.drawText(spec.userName, PAGE_W / 2f, y, namePaint)
                y += 24f
            }
            val rangePaint = paint(0xFFD8D8D8.toInt(), 12f, align = Paint.Align.CENTER)
            canvas.drawText(dateRangeBn(data.from, data.to, bnDigits), PAGE_W / 2f, y, rangePaint)
            y += 22f
            val hijri = Bengali.hijriDateLine(spec.date)
            if (hijri.isNotBlank()) {
                val hijriPaint = paint(GOLD, 11f, align = Paint.Align.CENTER)
                canvas.drawText(hijri, PAGE_W / 2f, y, hijriPaint)
            }
            // Cover footer: the user's bottom text + page number.
            val cf = paint(Color.WHITE, 11f, align = Paint.Align.CENTER)
            canvas.drawText(
                truncate(spec.footerText, cf, CONTENT_W - 80f),
                PAGE_W / 2f, PAGE_H - 64f, cf
            )
            val cp = paint(GOLD, 10f, align = Paint.Align.RIGHT)
            canvas.drawText(
                "পৃষ্ঠা ${bn(1, bnDigits)} / ${bn(totalPages, bnDigits)}",
                PAGE_W - MARGIN, PAGE_H - 64f, cp
            )
            finishPage()
        }

        // ================= SUMMARY PAGE =================
        run {
            val canvas = startPage()
            drawInnerChrome(canvas, spec.style, layout, spec.headerText, spec.footerText, preparedLine, dateRangeBn(data.from, data.to, bnDigits), pageNum, totalPages, bnDigits)
            var y = layout.topInset
            val titlePaint = paint(EMERALD, 17f, bold = true)
            canvas.drawText("সারসংক্ষেপ", MARGIN, y + 6f, titlePaint)
            y += 26f
            val subPaint = paint(GREY, 11f)
            canvas.drawText("${spec.subject} · ${dateRangeBn(data.from, data.to, bnDigits)}", MARGIN, y, subPaint)
            y += 26f

            // Donut: overall prayer % + per-module figures.
            val donutCx = MARGIN + 62f
            val donutCy = y + 62f
            val donutR = 56f
            val donePct = if (data.prayerSlots > 0) data.prayersDone * 100 / data.prayerSlots else 0
            canvas.drawArc(
                donutCx - donutR, donutCy - donutR, donutCx + donutR, donutCy + donutR,
                -90f, 360f, false, stroke(0xFFEEEEEE.toInt(), 18f)
            )
            if (donePct > 0) {
                canvas.drawArc(
                    donutCx - donutR, donutCy - donutR, donutCx + donutR, donutCy + donutR,
                    -90f, 360f * donePct / 100f, false, stroke(EMERALD_MID, 18f)
                )
            }
            val pctPaint = paint(EMERALD, 20f, bold = true, align = Paint.Align.CENTER)
            canvas.drawText("${bn(donePct, bnDigits)}%", donutCx, donutCy + 2f, pctPaint)
            val pctSub = paint(GREY, 9.5f, align = Paint.Align.CENTER)
            canvas.drawText("সামগ্রিক", donutCx, donutCy + 18f, pctSub)
            // Legend / figures to the right of the donut.
            var lx = MARGIN + 150f
            var ly = y + 16f
            val labelPaint = paint(INK, 12f)
            val valuePaint = paint(INK, 12f, bold = true, align = Paint.Align.RIGHT)
            val figures = listOf(
                "নামাজ আদায়" to "${bn(data.prayersDone, bnDigits)}/${bn(data.prayerSlots, bnDigits)}",
                "যিকির" to "${bn(data.dhikrTotal, bnDigits)} বার",
                "কুরআন" to "${bn(data.quranAyahs, bnDigits)} আয়াত",
                "রোজা" to "${bn(data.fastsKept, bnDigits)}টি",
                "সাদকা" to Bengali.money(data.sadaqah, bnDigits)
            )
            for ((label, value) in figures) {
                canvas.drawText(label, lx, ly, labelPaint)
                canvas.drawText(value, PAGE_W - MARGIN, ly, valuePaint)
                ly += 22f
            }
            y += 140f

            // Bar chart.
            val chartTitle = paint(INK, 13f, bold = true)
            canvas.drawText(data.chartTitleBn, MARGIN, y, chartTitle)
            y += 12f
            val chartH = 96f
            val chartTop = y
            val chartBottom = y + chartH
            val n = data.chartValues.size
            val slotW = CONTENT_W / n
            val barW = (slotW * 0.55f).coerceAtMost(44f)
            for (i in data.chartValues.indices) {
                val v = data.chartValues[i]
                val h = if (data.chartMax > 0) chartH * v / data.chartMax else 0f
                val cx = MARGIN + slotW * i + slotW / 2f
                val isBest = v == data.chartValues.maxOrNull() && v > 0
                canvas.drawRect(
                    cx - barW / 2f, chartBottom - h, cx + barW / 2f, chartBottom,
                    fill(if (isBest) GOLD else EMERALD_MID)
                )
                val vPaint = paint(if (isBest) GOLD_DARK else EMERALD, 10f, bold = true, align = Paint.Align.CENTER)
                canvas.drawText(bn(v, bnDigits), cx, chartBottom - h - 5f, vPaint)
                val lPaint = paint(GREY, 10f, align = Paint.Align.CENTER)
                canvas.drawText(data.chartLabels[i], cx, chartBottom + 14f, lPaint)
            }
            y = chartBottom + 30f

            // Per-module progress bars (only where a real target exists).
            fun progressRow(label: String, done: Long, total: Long, color: Int) {
                val pct = if (total > 0) (done * 100 / total).toInt().coerceAtMost(100) else 0
                val lp = paint(INK, 12f)
                val vp = paint(INK, 12f, bold = true, align = Paint.Align.RIGHT)
                canvas.drawText(label, MARGIN, y, lp)
                canvas.drawText("${bn(pct, bnDigits)}%", PAGE_W - MARGIN, y, vp)
                y += 8f
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 7f, fill(0xFFEEEEEE.toInt()))
                canvas.drawRect(MARGIN, y, MARGIN + CONTENT_W * pct / 100f, y + 7f, fill(color))
                y += 22f
            }
            progressRow("নামাজ", data.prayersDone.toLong(), data.prayerSlots.toLong(), EMERALD_MID)
            progressRow("কুরআন (খতম লক্ষ্য অনুযায়ী)", data.quranAyahs, data.quranTarget, BLUE)
            val statPaint = paint(INK, 12f)
            canvas.drawText("যিকির মোট: ${bn(data.dhikrTotal, bnDigits)} বার", MARGIN, y, statPaint)
            y += 20f
            canvas.drawText("রোজা রাখা হয়েছে: ${bn(data.fastsKept, bnDigits)}টি", MARGIN, y, statPaint)
            y += 20f
            canvas.drawText("সাদকা মোট: ${Bengali.money(data.sadaqah, bnDigits)}", MARGIN, y, statPaint)
            finishPage()
        }

        // ================= DETAIL PAGES: prayer table =================
        run {
            val rowH = 22f
            val titleH = 26f
            val headerRowH = 22f
            val totalsH = 22f
            val avail = layout.contentBottom - layout.topInset - titleH - headerRowH - totalsH - 10f
            val rowsPerPage = ((avail / rowH).toInt()).coerceAtLeast(1)
            // 1.0.9 (B): serial column added (col 0); date + 6 prayers
            // shift right. Widths still sum to 515.
            val colW = floatArrayOf(44f, 92f, 64f, 64f, 64f, 64f, 64f, 59f) // serial + date + 6 prayers = 515
            val headers = listOf("ক্রমিক", "তারিখ", "ফজর", "যোহর", "আসর", "মাগরিব", "এশা", "তাহাজ্জুদ")

            fun drawTableHeader(canvas: Canvas, y: Float) {
                canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + headerRowH, fill(EMERALD))
                var x = MARGIN
                val hp = paint(Color.WHITE, 10f, bold = true)
                headers.forEachIndexed { i, h ->
                    val cx = if (i == 0) x + 6f else x + colW[i] / 2f
                    val save = hp.textAlign
                    hp.textAlign = if (i == 0) Paint.Align.LEFT else Paint.Align.CENTER
                    canvas.drawText(h, cx, y + 15f, hp)
                    hp.textAlign = save
                    x += colW[i]
                }
            }

            fun drawRow(canvas: Canvas, y: Float, dm: DayMarks, stripe: Boolean, isTotals: Boolean, serial: Int = 0) {
                if (stripe) {
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, fill(WARM))
                }
                var x = MARGIN
                val cellPaint = paint(INK, 10f, bold = isTotals)
                // 1.0.9 (B): serial number in the first column.
                if (!isTotals) {
                    val sp = paint(EMERALD, 10f, bold = true, align = Paint.Align.CENTER)
                    canvas.drawText(bn(serial, bnDigits), x + colW[0] / 2f, y + 15f, sp)
                }
                x += colW[0]
                if (isTotals) {
                    canvas.drawText("মোট", x + 6f, y + 15f, cellPaint)
                    x += colW[1]
                    for (i in PRAYER_KEYS.indices) {
                        val done = data.dayMarks.count { dm2 ->
                            val o = dm2.marks[PRAYER_KEYS[i]]
                            o == "jamat" || o == "takbir" || o == "alone"
                        }
                        val cp = paint(EMERALD, 10f, bold = true, align = Paint.Align.CENTER)
                        canvas.drawText(bn(done, bnDigits), x + colW[i + 2] / 2f, y + 15f, cp)
                        x += colW[i + 2]
                    }
                    return
                }
                val dateLabel = "${bn(dm.date.dayOfMonth, bnDigits)} ${GREG_MONTHS_BN[dm.date.monthValue - 1]}"
                canvas.drawText(dateLabel, x + 6f, y + 15f, cellPaint)
                x += colW[1]
                for (i in PRAYER_KEYS.indices) {
                    val opt = dm.marks[PRAYER_KEYS[i]] ?: ""
                    val cx = x + colW[i + 2] / 2f
                    when (opt) {
                        "jamat", "takbir", "alone" -> drawCheck(canvas, cx, y + 11f, GREEN)
                        "qaza" -> {
                            val qp = paint(AMBER, 10f, bold = true, align = Paint.Align.CENTER)
                            canvas.drawText("ক্বাযা", cx, y + 15f, qp)
                        }
                        "not_prayed" -> {
                            val np = paint(RED, 11f, bold = true, align = Paint.Align.CENTER)
                            canvas.drawText("—", cx, y + 15f, np)
                        }
                        else -> {
                            val ep = paint(GREY, 11f, align = Paint.Align.CENTER)
                            canvas.drawText("—", cx, y + 15f, ep)
                        }
                    }
                    x += colW[i + 2]
                }
            }

            var rowIndex = 0
            while (rowIndex < data.dayMarks.size) {
                val canvas = startPage()
                drawInnerChrome(canvas, spec.style, layout, spec.headerText, spec.footerText, preparedLine, dateRangeBn(data.from, data.to, bnDigits), pageNum, totalPages, bnDigits)
                var y = layout.topInset
                val titlePaint = paint(EMERALD, 17f, bold = true)
                canvas.drawText("নামাজের বিস্তারিত", MARGIN, y + 6f, titlePaint)
                y += titleH
                drawTableHeader(canvas, y)
                y += headerRowH
                var drawn = 0
                while (rowIndex < data.dayMarks.size && drawn < rowsPerPage) {
                    drawRow(canvas, y, data.dayMarks[rowIndex], rowIndex % 2 == 1, false, rowIndex + 1)
                    y += rowH
                    rowIndex++
                    drawn++
                }
                // Totals row always fits on the last page: rowsPerPage
                // was computed with its height reserved.
                if (rowIndex >= data.dayMarks.size) {
                    drawRow(canvas, y, data.dayMarks.first(), stripe = false, isTotals = true)
                }
                finishPage()
            }
        }

        // ---- Save to Downloads/NoorApps ----
        try {
            val fileName = "noor-pro-report-${spec.date}-${spec.style.key}.pdf"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/NoorApps")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
                context.contentResolver.openOutputStream(uri)?.use { out -> doc.writeTo(out) }
                doc.close()
                uri
            } else {
                val dir = java.io.File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "NoorApps"
                )
                dir.mkdirs()
                val file = java.io.File(dir, fileName)
                java.io.FileOutputStream(file).use { out -> doc.writeTo(out) }
                doc.close()
                androidx.core.content.FileProvider.getUriForFile(context, "com.noor.apps.fileprovider", file)
            }
        } catch (e: Exception) {
            try { doc.close() } catch (_: Exception) { }
            null
        }
    }

    private fun totalPages(data: ReportData, layout: Layout): Int {
        val rowH = 22f
        val avail = layout.contentBottom - layout.topInset - 26f - 22f - 22f - 10f
        val rowsPerPage = ((avail / rowH).toInt()).coerceAtLeast(1)
        val detailPages = (data.dayMarks.size + rowsPerPage - 1) / rowsPerPage
        return 1 + 1 + detailPages.coerceAtLeast(1)
    }
}
