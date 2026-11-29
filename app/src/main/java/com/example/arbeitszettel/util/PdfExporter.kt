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
        val pageWidth = 842 // A4 Landscape points
        val pageHeight = 595

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            isFakeBoldText = true
            color = Color.rgb(31, 41, 55)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            isFakeBoldText = true
            color = Color.rgb(31, 41, 55)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8f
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

        // 2 Pages (Weeks 1 & 2 on Page 1, Weeks 3 & 4 on Page 2)
        for (pageIdx in 0..1) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            var y = 28f
            val marginX = 28f

            // Document Title & Metadata Header
            canvas.drawText("Arbeitszeitkarte", marginX, y, titlePaint)

            paint.textSize = 9f
            paint.isFakeBoldText = false
            paint.color = Color.rgb(75, 85, 99)
            val metaStr = "Name: ${state.name.ifEmpty { "-" }}   |   Teilzeit: ${state.percentStr}%   |   Soll: ${state.baseHoursStr} h/Woche   |   Zeitraum: ${TimeUtils.formatIsoDate(startDate)} bis ${TimeUtils.formatIsoDate(endDate)}"
            canvas.drawText(metaStr, marginX + 160f, y, paint)

            y += 18f
            canvas.drawLine(marginX, y, pageWidth - marginX, y, linePaint)
            y += 12f

            val weekStartIdx = pageIdx * 2
            for (w in weekStartIdx..weekStartIdx + 1) {
                val weekData = state.weeks.getOrElse(w) { WeekData() }
                val weekSummary = summary.weekSummaries.getOrElse(w) { null }
                val weekStartDate = startDate.plusWeeks(w.toLong())

                // Draw Week Header Box
                canvas.drawRect(marginX, y, pageWidth - marginX, y + 16f, bgPaint)
                paint.textSize = 10f
                paint.isFakeBoldText = true
                paint.color = Color.rgb(31, 41, 55)
                canvas.drawText("Woche ${w + 1} (${TimeUtils.formatDate(weekStartDate)} - ${TimeUtils.formatDate(weekStartDate.plusDays(6))})", marginX + 6f, y + 12f, paint)

                y += 16f

                // Columns: Tag (85), Kind 1 (110), Kind 2 (110), Verf 1 (110), Verf 2 (110), Eltern (100), Gesamt (46), Bemerkung (115)
                val colWidths = floatArrayOf(85f, 110f, 110f, 110f, 110f, 100f, 46f, 115f)
                val colTitles = arrayOf("Tag / Datum", "Arbeit am Kind 1", "Arbeit am Kind 2", "Verfügungszeit 1", "Verfügungszeit 2", "Elternarbeit", "Gesamt", "Bemerkung / Tätigkeit")

                // Table Header Row
                canvas.drawRect(marginX, y, pageWidth - marginX, y + 14f, bgPaint)
                var x = marginX
                for (c in colTitles.indices) {
                    canvas.drawText(colTitles[c], x + 3f, y + 10f, headerPaint)
                    x += colWidths[c]
                }
                y += 14f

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
                    val rowHeight = 13f

                    // Draw Day/Date
                    canvas.drawText(dayDateStr, x + 3f, y + 9f, cellPaint)
                    x += colWidths[0]

                    // 5 Pairs
                    var rowMinutes = 0
                    for (p in 0 until 5) {
                        val s1 = row.timeSlots.getOrElse(2 * p) { "" }
                        val s2 = row.timeSlots.getOrElse(2 * p + 1) { "" }
                        val (mins, _) = TimeUtils.pairStatus(s1, s2)
                        rowMinutes += mins

                        val slotText = if (s1.isNotBlank() || s2.isNotBlank()) "$s1 - $s2" else ""
                        canvas.drawText(slotText, x + 3f, y + 9f, cellPaint)
                        x += colWidths[p + 1]
                    }

                    // Total hours
                    val totalStr = if (rowMinutes > 0) TimeUtils.fmtHours(rowMinutes / 60.0) else ""
                    canvas.drawText(totalStr, x + 3f, y + 9f, headerPaint)
                    x += colWidths[6]

                    // Remark
                    canvas.drawText(row.remark, x + 3f, y + 9f, cellPaint)

                    // Line below row
                    canvas.drawLine(marginX, y + rowHeight, pageWidth - marginX, y + rowHeight, linePaint)
                    y += rowHeight
                }

                // Week Summary Bar
                if (weekSummary != null) {
                    canvas.drawRect(marginX, y, pageWidth - marginX, y + 15f, bgPaint)
                    paint.textSize = 9f
                    paint.isFakeBoldText = true
                    val sumStr = "Geleistet: ${TimeUtils.fmtHours(weekSummary.workedHours)} h   |   Soll: ${TimeUtils.fmtHours(weekSummary.sollHours)} h   |   Übertrag Vorwoche: ${TimeUtils.fmtHours(weekSummary.carryIn)} h   |   Neuer Übertrag: ${TimeUtils.fmtHours(weekSummary.carryOut)} h"
                    canvas.drawText(sumStr, marginX + 6f, y + 11f, paint)
                    y += 15f
                }

                y += 14f
            }

            // Final carry summary footer on Page 2
            if (pageIdx == 1) {
                y += 4f
                canvas.drawRect(marginX, y, pageWidth - marginX, y + 24f, bgPaint)
                paint.textSize = 11f
                paint.isFakeBoldText = true
                paint.color = Color.rgb(17, 24, 39)
                canvas.drawText("Gesamtergebnis nach 4 Wochen (Neuer Übertrag): ${TimeUtils.fmtHours(summary.finalCarry)} h", marginX + 12f, y + 16f, paint)

                y += 36f
                paint.textSize = 9f
                paint.isFakeBoldText = false
                canvas.drawText("Datum: _______________________", marginX, y, paint)
                canvas.drawText("Unterschrift Mitarbeiter/in: _______________________", marginX + 260f, y, paint)
                canvas.drawText("Unterschrift Leitung: _______________________", marginX + 540f, y, paint)
            }

            pdfDocument.finishPage(page)
        }

        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}
