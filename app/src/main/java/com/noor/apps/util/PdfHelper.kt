package com.noor.apps.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.noor.apps.data.SettingsStore
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * REAL text PDFs (Android PdfDocument draws vector text; Bengali/Arabic are
 * shaped by the platform text stack). PDF content follows the UI language —
 * the caller passes already-translated strings.
 *
 * 1.1.0: every PDF now wears the ONE global template from Settings →
 * রিপোর্ট টেমপ্লেট (border + logo top-left + centred header + footer
 * text + page number), drawn by ProReport.drawTemplateChrome. Callers
 * pass the SettingsStore (the overload reads the saved template, header,
 * footer and digit style); without a template the old plain look is kept.
 */
object PdfHelper {

    sealed class Block {
        data class Title(val text: String) : Block()
        data class Subtitle(val text: String) : Block()
        data class Text(val text: String, val bold: Boolean = false, val size: Float = 12f) : Block()
        data class Divider(val color: Int = 0xFFC8A252.toInt()) : Block()
        data class Spacer(val height: Float = 12f) : Block()
        data class BigNumber(val label: String, val value: String) : Block()
        data class Table(val headers: List<String>, val rows: List<List<String>>, val totalsRow: List<String>? = null) : Block()
        data class Pie(val slices: List<PieSlice>) : Block()
        data class KeyValue(val key: String, val value: String) : Block()

        /** 1.0.9 (C) — two-sided report row: LEFT serial + date + time/timing,
         * RIGHT the rakah / count number drawn BIG. */
        data class TwoSidedRow(
            val serial: Int,
            val leftTitle: String,
            val leftSub: String,
            val bigValue: String,
            val bigUnit: String
        ) : Block()
    }

    data class PieSlice(val label: String, val value: Long, val color: Int)

    private const val PAGE_W = 595f // A4 @72dpi
    private const val PAGE_H = 842f
    private const val MARGIN = 40f

    private val PIE_COLORS = intArrayOf(
        0xFF114B3A.toInt(), 0xFFC8A252.toInt(), 0xFF0284C7.toInt(),
        0xFFE11D48.toInt(), 0xFF7C3AED.toInt(), 0xFFB45309.toInt(), 0xFF15803D.toInt()
    )

    fun pieColors(index: Int): Int = PIE_COLORS[index % PIE_COLORS.size]

    /**
     * 1.1.0: builds a PDF wearing the GLOBAL template — reads the saved
     * template style, header text, footer text and digit style from the
     * SettingsStore, so one Settings choice shows in every report.
     */
    suspend fun buildAndSave(
        context: Context, settings: SettingsStore,
        fileName: String, title: String, blocks: List<Block>
    ): Uri? {
        val style = ProReport.BorderStyle.fromKey(settings.reportBorderStyleFlow.first())
        val header = settings.reportHeaderFlow.first()
        val footer = settings.reportFooterFlow.first()
        val bnDigits = settings.numberDigitsFlow.first() == "bengali"
        return buildAndSave(
            context, fileName, title, blocks,
            template = style, headerText = header, footerText = footer, bnDigits = bnDigits
        )
    }

    /**
     * Builds the PDF and saves it to Downloads/NoorApps/<fileName>. Returns the
     * public Uri (MediaStore) or null on failure.
     *
     * 1.0.2: suspend + IO — the whole build (PdfDocument drawing + MediaStore
     * write) used to run synchronously on the MAIN thread from every PDF
     * button, freezing the UI for seconds on a big report (ANR risk).
     */
    suspend fun buildAndSave(
        context: Context, fileName: String, title: String, blocks: List<Block>,
        template: ProReport.BorderStyle? = null,
        headerText: String? = null,
        footerText: String? = null,
        bnDigits: Boolean = true
    ): Uri? =
        withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W.toInt(), PAGE_H.toInt(), 1).create())
        var canvas = page.canvas
        var pageNum = 1
        // 1.1.0: with a template, content starts below the letterhead
        // chrome and ends above the footer/red line; without one, the
        // old plain margins apply.
        val layout = template?.let { ProReport.layoutFor(it) }
        var y = layout?.topInset ?: MARGIN
        fun drawChrome() {
            template?.let {
                ProReport.drawTemplateChrome(canvas, it, headerText ?: "", footerText ?: "", pageNum, bnDigits)
            }
        }

        val titlePaint = Paint().apply { color = 0xFF114B3A.toInt(); textSize = 20f; typeface = Typeface.DEFAULT_BOLD }
        val subPaint = Paint().apply { color = 0xFF4B5563.toInt(); textSize = 11f }
        val bodyPaint = Paint().apply { color = 0xFF1F2937.toInt(); textSize = 12f }
        val boldPaint = Paint().apply { color = 0xFF1F2937.toInt(); textSize = 12f; typeface = Typeface.DEFAULT_BOLD }
        val smallPaint = Paint().apply { color = 0xFF4B5563.toInt(); textSize = 10f }
        val linePaint = Paint().apply { color = 0xFFC8A252.toInt(); strokeWidth = 2f }
        val cellPaint = Paint().apply { color = 0xFF1F2937.toInt(); textSize = 10f }
        val headerPaint = Paint().apply { color = Color.WHITE; textSize = 10f; typeface = Typeface.DEFAULT_BOLD }
        val headerBg = Paint().apply { color = 0xFF114B3A.toInt() }

        fun newPage() {
            // Footer on the finished page (plain look only — with a
            // template the chrome already drew footer + page number).
            if (template == null) {
                canvas.drawText("Noor Apps · Organize Your Life. Track Your Amal.", MARGIN, PAGE_H - 24f, smallPaint)
                canvas.drawText("$pageNum", PAGE_W - MARGIN - 20f, PAGE_H - 24f, smallPaint)
            }
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W.toInt(), PAGE_H.toInt(), pageNum).create())
            canvas = page.canvas
            drawChrome()
            y = layout?.topInset ?: MARGIN
        }

        fun need(height: Float) {
            val bottom = layout?.contentBottom ?: (PAGE_H - 48f)
            if (y + height > bottom) newPage()
        }

        fun drawWrapped(text: String, paint: Paint, maxWidth: Float): Float {
            // Simple word wrap (splits on spaces; Bengali words have no spaces
            // inside, so long words are drawn whole and may wrap by width).
            var line = ""
            var used = 0f
            for (word in text.split(" ")) {
                val test = if (line.isEmpty()) word else "$line $word"
                if (paint.measureText(test) <= maxWidth || line.isEmpty()) {
                    line = test
                } else {
                    need(paint.textSize + 4f)
                    canvas.drawText(line, MARGIN, y, paint)
                    y += paint.textSize + 4f
                    used += paint.textSize + 4f
                    line = word
                }
            }
            if (line.isNotEmpty()) {
                need(paint.textSize + 4f)
                canvas.drawText(line, MARGIN, y, paint)
                y += paint.textSize + 4f
                used += paint.textSize + 4f
            }
            return used
        }

        // Header block (template chrome first, so the logo/header/footer
        // sit on page 1 just like every later page).
        drawChrome()
        canvas.drawText(title, MARGIN, y + 8f, titlePaint)
        y += 30f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, linePaint)
        y += 18f

        for (block in blocks) {
            when (block) {
                is Block.Title -> { need(28f); canvas.drawText(block.text, MARGIN, y + 8f, titlePaint); y += 30f }
                is Block.Subtitle -> { need(18f); canvas.drawText(block.text, MARGIN, y, subPaint); y += 18f }
                is Block.Text -> drawWrapped(block.text, if (block.bold) boldPaint else bodyPaint.apply { textSize = block.size }, PAGE_W - 2 * MARGIN)
                is Block.Divider -> { need(10f); canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, Paint().apply { color = block.color; strokeWidth = 1.5f }); y += 10f }
                is Block.Spacer -> { y += block.height }
                is Block.BigNumber -> {
                    need(46f)
                    val numPaint = Paint().apply { color = 0xFF114B3A.toInt(); textSize = 22f; typeface = Typeface.DEFAULT_BOLD }
                    canvas.drawText(block.value, MARGIN, y + 20f, numPaint)
                    canvas.drawText(block.label, MARGIN, y + 38f, smallPaint)
                    y += 52f
                }
                is Block.KeyValue -> {
                    need(16f)
                    canvas.drawText("${block.key}: ${block.value}", MARGIN, y, bodyPaint)
                    y += 16f
                }
                is Block.Table -> {
                    val cols = block.headers.size
                    val colW = (PAGE_W - 2 * MARGIN) / cols
                    val rowH = 20f
                    need(rowH * 2)
                    // Header row.
                    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, headerBg)
                    block.headers.forEachIndexed { i, h ->
                        canvas.drawText(h, MARGIN + i * colW + 6f, y + 14f, headerPaint)
                    }
                    y += rowH
                    val allRows = block.rows + (block.totalsRow?.let { listOf(it) } ?: emptyList())
                    for ((ri, row) in allRows.withIndex()) {
                        need(rowH)
                        if (ri % 2 == 1) {
                            canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + rowH, Paint().apply { color = 0xFFF6F1E7.toInt() })
                        }
                        val paint = if (block.totalsRow != null && ri == allRows.size - 1) boldPaint.apply { textSize = 10f } else cellPaint
                        row.forEachIndexed { i, cell ->
                            val text = if (paint.measureText(cell) > colW - 10f) {
                                var t = cell
                                while (paint.measureText("$t…") > colW - 10f && t.isNotEmpty()) t = t.dropLast(1)
                                "$t…"
                            } else cell
                            canvas.drawText(text, MARGIN + i * colW + 6f, y + 14f, paint)
                        }
                        y += rowH
                    }
                    y += 8f
                }
                is Block.TwoSidedRow -> {
                    // 1.0.9 (C): LEFT serial + date + time/timing, RIGHT the
                    // rakah / count number drawn BIG. Fixed height 62f.
                    need(62f)
                    val rowTop = y
                    val rowTitlePaint = Paint().apply {
                        color = 0xFF111827.toInt(); textSize = 15f
                        typeface = Typeface.DEFAULT_BOLD
                    }
                    canvas.drawText(
                        "${block.serial}. ${block.leftTitle}",
                        MARGIN, rowTop + 16f, rowTitlePaint
                    )
                    val rowSubPaint = Paint().apply { color = 0xFF6B7280.toInt(); textSize = 12f }
                    canvas.drawText(block.leftSub, MARGIN, rowTop + 34f, rowSubPaint)
                    val bigPaint = Paint().apply {
                        color = 0xFF114B3A.toInt(); textSize = 34f
                        typeface = Typeface.DEFAULT_BOLD
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(block.bigValue, PAGE_W - MARGIN, rowTop + 26f, bigPaint)
                    val unitPaint = Paint().apply {
                        color = 0xFF6B7280.toInt(); textSize = 11f
                        typeface = Typeface.DEFAULT_BOLD
                        textAlign = Paint.Align.RIGHT
                    }
                    canvas.drawText(block.bigUnit, PAGE_W - MARGIN, rowTop + 44f, unitPaint)
                    canvas.drawLine(
                        MARGIN, rowTop + 50f, PAGE_W - MARGIN, rowTop + 50f,
                        Paint().apply { color = 0xFFE9E1D1.toInt(); strokeWidth = 1f }
                    )
                    y += 62f
                }
                is Block.Pie -> {
                    val total = block.slices.sumOf { it.value }.coerceAtLeast(1L)
                    val size = 180f
                    need(size + 24f)
                    val rect = RectF(MARGIN, y, MARGIN + size, y + size)
                    var start = -90f
                    block.slices.forEach { slice ->
                        val sweep = (slice.value.toFloat() / total) * 360f
                        val p = Paint().apply { color = slice.color; style = Paint.Style.FILL }
                        canvas.drawArc(rect, start, sweep, true, p)
                        start += sweep
                    }
                    // Total in the middle.
                    val totalPaint = Paint().apply { color = 0xFF114B3A.toInt(); textSize = 16f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER }
                    canvas.drawText(Bengali.money(total), MARGIN + size / 2, y + size / 2, totalPaint)
                    // Legend.
                    var lx = MARGIN + size + 16f
                    var ly = y + 16f
                    block.slices.forEach { slice ->
                        val pct = (slice.value * 100 / total)
                        val sw = Paint().apply { color = slice.color; style = Paint.Style.FILL }
                        canvas.drawRect(lx, ly - 10f, lx + 12f, ly + 2f, sw)
                        canvas.drawText("${slice.label} — ${Bengali.money(slice.value)} ($pct%)", lx + 18f, ly, cellPaint)
                        ly += 20f
                    }
                    y += size + 16f
                }
            }
        }
        // Final footer (plain look only — with a template the chrome
        // already drew it on every page).
        if (template == null) {
            canvas.drawText("Noor Apps · Organize Your Life. Track Your Amal.", MARGIN, PAGE_H - 24f, smallPaint)
            canvas.drawText("$pageNum", PAGE_W - MARGIN - 20f, PAGE_H - 24f, smallPaint)
        }
        doc.finishPage(page)

        try {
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
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "NoorApps")
                dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out -> doc.writeTo(out) }
                doc.close()
                FileProvider.getUriForFile(context, "com.noor.apps.fileprovider", file)
            }
        } catch (e: Exception) {
            try { doc.close() } catch (_: Exception) { }
            null
        }
    }

    /** Shares a PDF Uri via the system share sheet. */
    fun sharePdf(context: Context, uri: Uri, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }
}
