package com.example.arbeitszettel.util

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.example.arbeitszettel.model.DAYS
import com.example.arbeitszettel.model.ROW_DAY_INDICES
import com.example.arbeitszettel.model.ROW_IS_FIRST_OF_DAY
import com.example.arbeitszettel.model.TimeCardState
import com.example.arbeitszettel.model.TimeRow
import com.example.arbeitszettel.model.WeekData
import com.example.arbeitszettel.viewmodel.CalculatedSummary
import java.io.OutputStream
import java.time.LocalDate

object PdfExporter {

    fun export(
        state: TimeCardState,
        startDate: LocalDate,
        summary: CalculatedSummary,
        outputStream: OutputStream
    ) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595 // A4 Portrait points
        val pageHeight = 842

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 14f
            isFakeBoldText = true
            color = Color.rgb(31, 41, 55)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 7.5f
            isFakeBoldText = true
            color = Color.rgb(31, 41, 55)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 7f
            color = Color.rgb(17, 24, 39)
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(209, 213, 219)
            strokeWidth = 0.5f
        }
        val bgPaint = Paint().apply {
            color = Color.rgb(243, 244, 246)
        }

        val endDate = startDate.plusWeeks(4).minusDays(1)

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        var y = 20f
        val marginX = 24f

        // Document Title & Metadata Header
        canvas.drawText("Arbeitszeitkarte", marginX, y, titlePaint)
        y += 12f

        paint.textSize = 8f
        paint.isFakeBoldText = false
        paint.color = Color.rgb(75, 85, 99)
        val metaStr = "Name: ${state.name.ifEmpty { "-" }}   |   Teilzeit: ${state.percentStr}%   |   Soll: ${state.baseHoursStr} h/W.   |   Zeitraum: ${TimeUtils.formatIsoDate(startDate)} bis ${TimeUtils.formatIsoDate(endDate)}"
        canvas.drawText(metaStr, marginX, y, paint)

        y += 10f
        canvas.drawLine(marginX, y, pageWidth - marginX, y, linePaint)
        y += 8f

        // Columns: Tag (55), Kind 1 (72), Kind 2 (72), Verf 1 (72), Verf 2 (72), Eltern (62), Gesamt (35), Bemerkung (55) = 547 (Printable = 595 - 48 = 547)
        val colWidths = floatArrayOf(55f, 72f, 72f, 72f, 72f, 62f, 35f, 55f)
        val colTitles = arrayOf("Tag / Datum", "Arbeit am Kind", "Arbeit am Kind", "Verfügunsgzeit", "Verfügunsgzeit", "Elternarbeit", "Gesamt", "Bemerkung/Tätigkeit")

        for (w in 0 until 4) {
            val weekData = state.weeks.getOrElse(w) { WeekData() }
            val weekSummary = summary.weekSummaries.getOrElse(w) { null }
            val weekStartDate = startDate.plusWeeks(w.toLong())

            // Draw Week Header Box
            canvas.drawRect(marginX, y, pageWidth - marginX, y + 13f, bgPaint)
            paint.textSize = 8.5f
            paint.isFakeBoldText = true
            paint.color = Color.rgb(31, 41, 55)
            canvas.drawText("Woche ${w + 1} (${TimeUtils.formatDate(weekStartDate)} - ${TimeUtils.formatDate(weekStartDate.plusDays(6))})", marginX + 4f, y + 10f, paint)

            y += 13f

            // Table Header Row
            canvas.drawRect(marginX, y, pageWidth - marginX, y + 12f, bgPaint)
            var x = marginX
            for (c in colTitles.indices) {
                canvas.drawText(colTitles[c], x + 2f, y + 9f, headerPaint)
                x += colWidths[c]
            }
            y += 12f

            // 12 Rows
            for (i in 0 until 12) {
                val isFirst = ROW_IS_FIRST_OF_DAY[i]
                val dayIdx = ROW_DAY_INDICES[i]
                val dayName = DAYS[dayIdx]
                val dayDateStr = if (isFirst) {
                    val date = weekStartDate.plusDays(dayIdx.toLong())
                    "$dayName ${TimeUtils.DATE_SHORT_FORMATTER.format(date)}"
                } else ""

                val row = weekData.rows.getOrElse(i) { TimeRow() }

                x = marginX
                val rowHeight = 11f

                // Draw Day/Date
                canvas.drawText(dayDateStr, x + 2f, y + 8f, cellPaint)
                x += colWidths[0]

                // 5 Pairs
                var rowMinutes = 0
                for (p in 0 until 5) {
                    val s1 = row.timeSlots.getOrElse(2 * p) { "" }
                    val s2 = row.timeSlots.getOrElse(2 * p + 1) { "" }
                    val (mins, _) = TimeUtils.pairStatus(s1, s2)
                    rowMinutes += mins

                    val slotText = if (s1.isNotBlank() || s2.isNotBlank()) "$s1-$s2" else ""
                    canvas.drawText(slotText, x + 2f, y + 8f, cellPaint)
                    x += colWidths[p + 1]
                }

                // Total hours
                val totalStr = if (rowMinutes > 0) TimeUtils.fmtHours(rowMinutes / 60.0) else ""
                canvas.drawText(totalStr, x + 2f, y + 8f, headerPaint)
                x += colWidths[6]

                // Remark
                canvas.drawText(row.remark, x + 2f, y + 8f, cellPaint)

                // Line below row
                canvas.drawLine(marginX, y + rowHeight, pageWidth - marginX, y + rowHeight, linePaint)
                y += rowHeight
            }

            // Week Summary Bar
            if (weekSummary != null) {
                canvas.drawRect(marginX, y, pageWidth - marginX, y + 12f, bgPaint)
                paint.textSize = 7.5f
                paint.isFakeBoldText = true
                val sumStr = "Geleistet: ${TimeUtils.fmtHours(weekSummary.workedHours)} h  |  Soll: ${TimeUtils.fmtHours(weekSummary.sollHours)} h  |  Übertrag: ${TimeUtils.fmtHours(weekSummary.carryOut)} h"
                canvas.drawText(sumStr, marginX + 4f, y + 9f, paint)
                y += 12f
            }

            y += 4f
        }

        // Final carry summary footer
        y += 2f
        canvas.drawRect(marginX, y, pageWidth - marginX, y + 18f, bgPaint)
        paint.textSize = 8.5f
        paint.isFakeBoldText = true
        paint.color = Color.rgb(17, 24, 39)
        canvas.drawText("Gesamtergebnis nach 4 Wochen (Neuer Übertrag): ${TimeUtils.fmtHours(summary.finalCarry)} h", marginX + 6f, y + 13f, paint)

        y += 22f
        paint.textSize = 8f
        paint.isFakeBoldText = false
        canvas.drawText("Datum: _______________", marginX, y, paint)
        canvas.drawText("Unterschrift Mitarbeiter/in: ___________________", marginX + 160f, y, paint)
        y += 14f
        canvas.drawText("Unterschrift Leitung: ___________________", marginX, y, paint)

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}
