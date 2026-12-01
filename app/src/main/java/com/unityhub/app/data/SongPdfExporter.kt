package com.unityhub.app.data

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.Typeface
import com.unityhub.app.domain.chordpro.ChordProDocument
import com.unityhub.app.domain.chordpro.ChordProLine
import com.unityhub.app.domain.chordpro.ChordTransposer
import java.io.OutputStream
import kotlin.math.max

/**
 * Creates a selectable, multi-page PDF from the parsed ChordPro chart.
 * Chords are drawn above their lyric positions rather than flattening the
 * chart into a screenshot.
 */
object SongPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 44f
    private const val RIGHT = 44f
    private const val TOP = 46f
    private const val BOTTOM = 48f

    fun write(
        title: String,
        artist: String,
        key: String?,
        tempo: Int?,
        timeSignature: String?,
        document: ChordProDocument,
        transpose: Int,
        output: OutputStream
    ) {
        require(!document.isTruncated) {
            "This chart exceeds the safe PDF export limit. Shorten the chart or export the original ChordPro file."
        }
        val pdf = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1E382B.toInt()
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF5C675F.toInt()
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF426C51.toInt()
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val lyricsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF202522.toInt()
            textSize = 11.5f
            typeface = Typeface.MONOSPACE
        }
        val chordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF9A5B3B.toInt()
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val commentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF65736A.toInt()
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF89918B.toInt()
            textSize = 8.5f
            typeface = Typeface.DEFAULT
        }
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD9DFDA.toInt()
            strokeWidth = 0.8f
        }

        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = TOP
        val contentWidth = PAGE_WIDTH - LEFT - RIGHT
        val monoCharacterWidth = max(1f, lyricsPaint.measureText("M"))
        val maxCharacters = max(12, (contentWidth / monoCharacterWidth).toInt())

        fun drawFooter(target: Canvas, number: Int) {
            target.drawLine(LEFT, PAGE_HEIGHT - 30f, PAGE_WIDTH - RIGHT, PAGE_HEIGHT - 30f, rulePaint)
            target.drawText("UnityHub · Song chart", LEFT, PAGE_HEIGHT - 17f, footerPaint)
            target.drawText("Page $number", PAGE_WIDTH - RIGHT - 38f, PAGE_HEIGHT - 17f, footerPaint)
        }

        fun startPage() {
            page?.let { finished ->
                drawFooter(finished.canvas, pageNumber)
                pdf.finishPage(finished)
            }
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            page = pdf.startPage(info)
            canvas = page!!.canvas
            y = TOP
            if (pageNumber == 1) {
                canvas!!.drawText(title.take(80), LEFT, y + titlePaint.textSize, titlePaint)
                y += 34f
                if (artist.isNotBlank()) {
                    canvas!!.drawText(artist.take(120), LEFT, y, subtitlePaint)
                    y += 17f
                }
                val metadata = buildList {
                    key?.takeIf(String::isNotBlank)?.let { add("Key $it") }
                    tempo?.let { add("$it BPM") }
                    timeSignature?.takeIf(String::isNotBlank)?.let { add(it) }
                    if (transpose != 0) {
                        val sign = if (transpose > 0) "+" else ""
                        add(sign + transpose + " semitones")
                    }
                }.joinToString("  ·  ")
                if (metadata.isNotBlank()) {
                    canvas!!.drawText(metadata.take(140), LEFT, y, subtitlePaint)
                    y += 13f
                }
                canvas!!.drawLine(LEFT, y + 3f, PAGE_WIDTH - RIGHT, y + 3f, rulePaint)
                y += 18f
            } else {
                canvas!!.drawText("$title (continued)".take(90), LEFT, y + 11f, sectionPaint)
                y += 25f
            }
        }

        fun ensureSpace(height: Float) {
            if (page == null || y + height > PAGE_HEIGHT - BOTTOM) startPage()
        }

        fun drawWrappedText(value: String, paint: Paint, lineHeight: Float) {
            val availableCharacters = max(12, (contentWidth / max(1f, paint.measureText("M"))).toInt())
            var start = 0
            if (value.isEmpty()) return
            while (start < value.length) {
                var end = minOf(value.length, start + availableCharacters)
                if (end < value.length) {
                    val breakAt = value.lastIndexOf(' ', end - 1).takeIf { it > start + 8 }
                    if (breakAt != null) end = breakAt
                }
                val part = value.substring(start, end).trimEnd()
                ensureSpace(lineHeight)
                canvas!!.drawText(part, LEFT, y, paint)
                y += lineHeight
                start = end
                while (start < value.length && value[start].isWhitespace()) start++
            }
        }

        fun drawChartLine(line: ChordProLine) {
            when {
                line.section != null && line.lyrics.isBlank() && line.chords.isEmpty() -> {
                    ensureSpace(28f)
                    y += 10f
                    canvas!!.drawText(line.section.uppercase().take(80), LEFT, y, sectionPaint)
                    y += 14f
                }
                line.comment -> {
                    ensureSpace(18f)
                    drawWrappedText(line.lyrics, commentPaint, 15f)
                    y += 2f
                }
                line.lyrics.isBlank() && line.chords.isEmpty() -> {
                    ensureSpace(10f)
                    y += 8f
                }
                else -> {
                    val lyrics = line.lyrics
                    var start = 0
                    var firstChunk = true
                    while (start < lyrics.length || (lyrics.isEmpty() && firstChunk)) {
                        firstChunk = false
                        var end = minOf(lyrics.length, start + maxCharacters)
                        if (end < lyrics.length) {
                            val breakAt = lyrics.lastIndexOf(' ', end - 1).takeIf { it > start + 8 }
                            if (breakAt != null) end = breakAt + 1
                        }
                        val chunk = lyrics.substring(start, end).trimEnd()
                        val chords = line.chords.filter { chord ->
                            chord.position >= start && (chord.position < end || (end == lyrics.length && chord.position == end))
                        }
                        ensureSpace(if (chords.isNotEmpty()) 30f else 18f)
                        if (chords.isNotEmpty()) {
                            chords.forEach { chord ->
                                val localPosition = (chord.position - start).coerceAtLeast(0)
                                val transposed = ChordTransposer.transposeChord(chord.chord, transpose)
                                val chordX = LEFT + localPosition * monoCharacterWidth
                                if (chordX < PAGE_WIDTH - RIGHT - 8f) {
                                    canvas!!.drawText(transposed.take(20), chordX, y + chordPaint.textSize, chordPaint)
                                }
                            }
                            y += 14f
                        }
                        canvas!!.drawText(chunk, LEFT, y + lyricsPaint.textSize, lyricsPaint)
                        y += 17f
                        start = end
                        if (lyrics.isEmpty()) break
                    }
                    y += 1f
                }
            }
        }

        try {
            startPage()
            document.lines.forEach(::drawChartLine)
            val finished = page ?: error("No PDF page was created.")
            drawFooter(finished.canvas, pageNumber)
            pdf.finishPage(finished)
            page = null
            pdf.writeTo(output)
        } finally {
            pdf.close()
        }
    }
}
