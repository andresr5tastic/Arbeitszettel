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
        val weekendBgPaint = Paint().apply {
            color = Color.rgb(229, 231, 235)
        }

        val endDate = startDate.plusWeeks(4).minusDays(1)

        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        var y = 20f
        val marginX = 24f

        paint.textSize = 12f
        paint.isFakeBoldText = true
        paint.color = Color.rgb(31, 41, 55)
        val metaStr = "Arbeitszeitkarte   Name: ${state.name.ifEmpty { "-" }}"
        canvas.drawText(metaStr, marginX, y, paint)

        y += 16f
        canvas.drawLine(marginX, y, pageWidth - marginX, y, linePaint)
        y += 8f

        // Columns: Tag (45), Kind 1 (55), Kind 2 (55), Verf 1 (55), Verf 2 (55), Eltern (50), Gesamt (32), Bemerkung (200) = 547
        val colWidths = floatArrayOf(45f, 55f, 55f, 55f, 55f, 50f, 32f, 200f)
        val colTitles = arrayOf(
            arrayOf(" "),
            arrayOf("Arbeit am", "Kind"),
            arrayOf("Arbeit am", "Kind"),
            arrayOf("Verfügungs", "zeit"),
            arrayOf("Verfügungs", "zeit"),
            arrayOf("Eltern", "arbeit"),
            arrayOf("Gesamt"),
            arrayOf("Bemerkung/Tätigkeit")
        )

        for (w in 0 until 4) {
            val weekData = state.weeks.getOrElse(w) { WeekData() }
            val weekSummary = summary.weekSummaries.getOrElse(w) { null }
            val weekStartDate = startDate.plusWeeks(w.toLong())

            // Draw Week Header Box
            canvas.drawRect(marginX, y, pageWidth - marginX, y + 13f, bgPaint)
            paint.textSize = 8.5f
            paint.isFakeBoldText = true
            paint.color = Color.rgb(31, 41, 55)
            canvas.drawText("Datum: ${TimeUtils.formatDate(weekStartDate)} - ${TimeUtils.formatDate(weekStartDate.plusDays(6))}", marginX + 4f, y + 10f, paint)

            y += 13f

            // Table Header Row
            canvas.drawRect(marginX, y, pageWidth - marginX, y + 18f, bgPaint)
            var x = marginX
            for (c in colTitles.indices) {
                val lines = colTitles[c]
                var lineY = y + 7f
                for (line in lines) {
                    canvas.drawText(line, x + 2f, lineY, headerPaint)
                    lineY += 7f
                }
                x += colWidths[c]
            }
            y += 18f

            // 12 Rows
            for (i in 0 until 12) {
                val isFirst = ROW_IS_FIRST_OF_DAY[i]
                val dayIdx = ROW_DAY_INDICES[i]
                val dayName = DAYS[dayIdx]
                val dayDateStr = if (isFirst) dayName else ""

                val row = weekData.rows.getOrElse(i) { TimeRow() }

                x = marginX
                val rowHeight = 10f

                val isWeekend = (dayIdx == 5 || dayIdx == 6)
                if (isWeekend) {
                    canvas.drawRect(marginX, y, pageWidth - marginX, y + rowHeight, weekendBgPaint)
                }

                // Draw Day/Date
                canvas.drawText(dayDateStr, x + 2f, y + 7.5f, cellPaint)
                x += colWidths[0]

                // 5 Pairs
                var rowMinutes = 0
                for (p in 0 until 5) {
                    val s1 = row.timeSlots.getOrElse(2 * p) { "" }
                    val s2 = row.timeSlots.getOrElse(2 * p + 1) { "" }
                    val (mins, _) = TimeUtils.pairStatus(s1, s2)
                    rowMinutes += mins

                    val slotText = if (s1.isNotBlank() || s2.isNotBlank()) "$s1-$s2" else ""
                    canvas.drawText(slotText, x + 2f, y + 7.5f, cellPaint)
                    x += colWidths[p + 1]
                }

                // Total hours
                val totalStr = if (rowMinutes > 0) TimeUtils.fmtHours(rowMinutes / 60.0) else ""
                val totalTextWidth = headerPaint.measureText(totalStr)
                canvas.drawText(totalStr, x + colWidths[6] - totalTextWidth - 2f, y + 7.5f, headerPaint)
                x += colWidths[6]

                // Remark
                canvas.drawText(row.remark, x + 2f, y + 7.5f, cellPaint)

                // Line below row
                canvas.drawLine(marginX, y + rowHeight, pageWidth - marginX, y + rowHeight, linePaint)
                y += rowHeight
            }

            // Week Summary Rows (matching Excel layout)
            if (weekSummary != null) {
                val summaryRows = listOf(
                    Pair("Geleistete Wochen Arbeitszeit", TimeUtils.fmtHours(weekSummary.workedHours)),
                    Pair("\"Soll\" Wochenarbeitszeit", TimeUtils.fmtHours(weekSummary.sollHours)),
                    Pair("/+-Übertrag Vorwoche", TimeUtils.fmtHours(weekSummary.carryIn)),
                    Pair("Neuer Übertrag", TimeUtils.fmtHours(weekSummary.carryOut))
                )

                val summaryRowHeight = 10f
                val labelX = marginX + colWidths[0] + colWidths[1] + colWidths[2] // start of Verfügungszeit 1
                val valueX = marginX + colWidths[0] + colWidths[1] + colWidths[2] + colWidths[3] + colWidths[4] + colWidths[5] // start of Gesamt column

                for ((label, value) in summaryRows) {
                    canvas.drawRect(labelX, y, pageWidth - marginX, y + summaryRowHeight, bgPaint)
                    paint.textSize = 6.5f
                    paint.isFakeBoldText = true
                    paint.color = Color.rgb(31, 41, 55)

                    canvas.drawText(label, labelX + 2f, y + 7.5f, paint)
                    val valTextWidth = headerPaint.measureText(value)
                    canvas.drawText(value, valueX + colWidths[6] - valTextWidth - 2f, y + 7.5f, headerPaint)

                    canvas.drawLine(marginX, y + summaryRowHeight, pageWidth - marginX, y + summaryRowHeight, linePaint)
                    y += summaryRowHeight
                }
            }

            y += 3f
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }
}
