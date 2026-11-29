package com.example.arbeitszettel.repository

import android.content.Context
import com.example.arbeitszettel.model.TimeCardState
import com.example.arbeitszettel.model.TimeRow
import com.example.arbeitszettel.model.WeekData
import com.example.arbeitszettel.util.PdfExporter
import com.example.arbeitszettel.util.TimeUtils
import com.example.arbeitszettel.viewmodel.CalculatedSummary
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.time.LocalDate

class TimeCardRepository(private val context: Context) {

    private val dataFile = File(context.filesDir, "data.json")

    fun loadState(): TimeCardState {
        if (!dataFile.exists()) {
            val defaultStart = TimeUtils.mondayOf(LocalDate.now())
            return TimeCardState(
                startDateStr = TimeUtils.formatDate(defaultStart)
            )
        }

        return try {
            val jsonStr = dataFile.readText(Charsets.UTF_8)
            val json = JSONObject(jsonStr)

            val name = json.optString("name", "")
            val percent = json.optDouble("percent", 60.0)
            val baseHours = json.optDouble("base_hours", 39.0)
            val exportDir = json.optString("export_dir", "")

            val remarksArray = json.optJSONArray("remarks") ?: JSONArray()
            val remarks = List(remarksArray.length()) { i -> remarksArray.getString(i) }

            val last = json.optJSONObject("last")
            if (last != null) {
                val startIso = last.optString("start", "")
                val startDate = if (startIso.isNotEmpty()) {
                    LocalDate.parse(startIso).plusWeeks(4)
                } else {
                    TimeUtils.mondayOf(LocalDate.now())
                }
                val finalCarry = last.optDouble("final_carry", 0.0)

                val weeksArray = last.optJSONArray("weeks")
                val weeks = mutableListOf<WeekData>()
                if (weeksArray != null) {
                    for (w in 0 until minOf(4, weeksArray.length())) {
                        val rowsArray = weeksArray.getJSONArray(w)
                        val rows = mutableListOf<TimeRow>()
                        for (r in 0 until minOf(12, rowsArray.length())) {
                            val rowObj = rowsArray.getJSONObject(r)
                            val tArray = rowObj.optJSONArray("t") ?: JSONArray()
                            val tList = List(10) { idx -> if (idx < tArray.length()) tArray.getString(idx) else "" }
                            val remark = rowObj.optString("r", "")
                            rows.add(TimeRow(tList, remark))
                        }
                        while (rows.size < 12) rows.add(TimeRow())
                        weeks.add(WeekData(rows))
                    }
                }
                while (weeks.size < 4) weeks.add(WeekData())

                TimeCardState(
                    name = name,
                    percentStr = percent.toString().replace(".0", ""),
                    baseHoursStr = baseHours.toString().replace(".0", ""),
                    startDateStr = TimeUtils.formatDate(startDate),
                    initialCarryStr = TimeUtils.fmtHours(finalCarry),
                    remarks = remarks,
                    weeks = weeks,
                    exportDir = exportDir,
                    lastStartDate = startIso
                )
            } else {
                val defaultStart = TimeUtils.mondayOf(LocalDate.now())
                TimeCardState(
                    name = name,
                    percentStr = percent.toString().replace(".0", ""),
                    baseHoursStr = baseHours.toString().replace(".0", ""),
                    startDateStr = TimeUtils.formatDate(defaultStart),
                    remarks = remarks,
                    exportDir = exportDir
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
            val defaultStart = TimeUtils.mondayOf(LocalDate.now())
            TimeCardState(
                startDateStr = TimeUtils.formatDate(defaultStart)
            )
        }
    }

    fun saveState(state: TimeCardState, finalCarry: Double) {
        try {
            val json = JSONObject()
            json.put("name", state.name.trim())
            json.put("percent", TimeUtils.parseGermanFloat(state.percentStr))
            json.put("base_hours", TimeUtils.parseGermanFloat(state.baseHoursStr))

            val remarksArray = JSONArray()
            state.remarks.forEach { remarksArray.put(it) }
            json.put("remarks", remarksArray)
            json.put("export_dir", state.exportDir)

            val startDate = TimeUtils.parseDate(state.startDateStr)
            if (startDate != null) {
                val lastObj = JSONObject()
                lastObj.put("start", startDate.toString())
                lastObj.put("final_carry", finalCarry)

                val weeksArray = JSONArray()
                state.weeks.forEach { week ->
                    val rowsArray = JSONArray()
                    week.rows.forEach { row ->
                        val rowObj = JSONObject()
                        val tArray = JSONArray()
                        row.timeSlots.forEach { tArray.put(it) }
                        rowObj.put("t", tArray)
                        rowObj.put("r", row.remark)
                        rowsArray.put(rowObj)
                    }
                    weeksArray.put(rowsArray)
                }
                lastObj.put("weeks", weeksArray)
                json.put("last", lastObj)
            }

            dataFile.writeText(json.toString(2), Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun exportExcel(
        state: TimeCardState,
        startDate: LocalDate,
        percent: Double,
        baseHours: Double,
        initialCarry: Double,
        outputStream: OutputStream
    ) {
        context.assets.open("template/Neue AZ 60_.xlsx").use { inputStream ->
            val workbook = WorkbookFactory.create(inputStream)
            val sheet = workbook.getSheetAt(0)

            // D1 (row 0, col 3)
            val nameRow = sheet.getRow(0) ?: sheet.createRow(0)
            val nameCell = nameRow.getCell(3) ?: nameRow.createCell(3)
            nameCell.setCellValue(state.name.trim())

            // 4 Weeks
            for (w in 0 until 4) {
                val off = 18 * w

                // Week start date cell: A2, A20, A38, A56 (row 1 + off, col 0)
                val dateRow = sheet.getRow(1 + off) ?: sheet.createRow(1 + off)
                val dateCell = dateRow.getCell(0) ?: dateRow.createCell(0)
                val weekDate = startDate.plusWeeks(w.toLong())
                val javaDate = java.sql.Date.valueOf(weekDate.toString())
                dateCell.setCellValue(javaDate)

                val weekData = if (w < state.weeks.size) state.weeks[w] else WeekData()

                for (i in 0 until 12) {
                    val r = 3 + off + i
                    val excelRow = sheet.getRow(r) ?: sheet.createRow(r)
                    val timeRow = if (i < weekData.rows.size) weekData.rows[i] else TimeRow()

                    for (p in 0 until 5) {
                        for (k in 0 until 2) {
                            val timeIdx = 2 * p + k
                            val rawTime = if (timeIdx < timeRow.timeSlots.size) timeRow.timeSlots[timeIdx] else ""
                            val minutes = try { TimeUtils.parseTime(rawTime) } catch (_: Exception) { null }

                            val cellIdx = 1 + 2 * p + k
                            val timeCell = excelRow.getCell(cellIdx) ?: excelRow.createCell(cellIdx)
                            if (minutes != null) {
                                timeCell.setCellValue(minutes / 1440.0)
                            } else {
                                timeCell.setBlank()
                            }
                        }
                    }

                    // Remark: Column M (col index 12)
                    val remarkCell = excelRow.getCell(12) ?: excelRow.createCell(12)
                    if (timeRow.remark.isNotBlank()) {
                        remarkCell.setCellValue(timeRow.remark)
                    } else {
                        remarkCell.setBlank()
                    }
                }
            }

            // Target formula cell: L17 (row 16, col 11)
            val sollRow = sheet.getRow(16) ?: sheet.createRow(16)
            val sollCell = sollRow.getCell(11) ?: sollRow.createCell(11)
            sollCell.cellFormula = "$baseHours*${percent / 100.0}"

            // Initial carry cell: L18 (row 17, col 11)
            val carryRow = sheet.getRow(17) ?: sheet.createRow(17)
            val carryCell = carryRow.getCell(11) ?: carryRow.createCell(11)
            carryCell.setCellValue(initialCarry)

            workbook.setForceFormulaRecalculation(true)
            workbook.write(outputStream)
            workbook.close()
        }
    }

    fun exportPdf(
        state: TimeCardState,
        startDate: LocalDate,
        summary: CalculatedSummary,
        outputStream: OutputStream
    ) {
        PdfExporter.export(state, startDate, summary, outputStream)
    }
}
