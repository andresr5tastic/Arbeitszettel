package com.example.arbeitszettel.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.arbeitszettel.model.TimeCardState
import com.example.arbeitszettel.model.WeekData
import com.example.arbeitszettel.repository.TimeCardRepository
import com.example.arbeitszettel.util.TimeUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.OutputStream
import java.time.LocalDate

data class WeekSummary(
    val workedHours: Double,
    val sollHours: Double,
    val carryIn: Double,
    val carryOut: Double,
    val hasErrors: Boolean
)

data class CalculatedSummary(
    val sollHours: Double,
    val weekSummaries: List<WeekSummary>,
    val finalCarry: Double,
    val hasErrors: Boolean
)

class TimeCardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TimeCardRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(repository.loadState())
    val uiState: StateFlow<TimeCardState> = _uiState.asStateFlow()

    fun updateName(name: String) {
        _uiState.update { it.copy(name = name) }
        saveState()
    }

    fun updatePercent(percentStr: String) {
        _uiState.update { it.copy(percentStr = percentStr) }
        saveState()
    }

    fun updateBaseHours(baseHoursStr: String) {
        _uiState.update { it.copy(baseHoursStr = baseHoursStr) }
        saveState()
    }

    fun updateStartDate(startDateStr: String) {
        _uiState.update { it.copy(startDateStr = startDateStr) }
        saveState()
    }

    fun updateInitialCarry(initialCarryStr: String) {
        _uiState.update { it.copy(initialCarryStr = initialCarryStr) }
        saveState()
    }

    fun setSelectedWeek(index: Int) {
        if (index in 0..3) {
            _uiState.update { it.copy(selectedWeekIndex = index) }
        }
    }

    fun setSelectedDay(index: Int) {
        if (index in 0..6) {
            _uiState.update { it.copy(selectedDayIndex = index) }
        }
    }

    fun navigateNextDay() {
        _uiState.update { state ->
            val curDay = state.selectedDayIndex
            val curWeek = state.selectedWeekIndex
            if (curDay < 6) {
                state.copy(selectedDayIndex = curDay + 1)
            } else if (curWeek < 3) {
                state.copy(selectedWeekIndex = curWeek + 1, selectedDayIndex = 0)
            } else {
                state
            }
        }
    }

    fun navigatePreviousDay() {
        _uiState.update { state ->
            val curDay = state.selectedDayIndex
            val curWeek = state.selectedWeekIndex
            if (curDay > 0) {
                state.copy(selectedDayIndex = curDay - 1)
            } else if (curWeek > 0) {
                state.copy(selectedWeekIndex = curWeek - 1, selectedDayIndex = 6)
            } else {
                state
            }
        }
    }

    fun clearTimesForNewPeriod() {
        val summary = calculateSummary(_uiState.value)
        val finalCarry = summary.finalCarry
        val startDate = TimeUtils.parseDate(_uiState.value.startDateStr)
        val nextStartDate = if (startDate != null) startDate.plusWeeks(4) else TimeUtils.mondayOf(LocalDate.now())

        _uiState.update { state ->
            state.copy(
                startDateStr = TimeUtils.formatDate(nextStartDate),
                initialCarryStr = TimeUtils.fmtHours(finalCarry),
                weeks = List(4) { WeekData() },
                selectedWeekIndex = 0,
                selectedDayIndex = 0
            )
        }
        saveState()
    }

    fun addRemark(text: String) {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty() && !_uiState.value.remarks.contains(trimmed)) {
            _uiState.update { state ->
                state.copy(remarks = state.remarks + trimmed)
            }
            saveState()
        }
    }

    fun addRemarkAndSelect(text: String, weekIdx: Int, rowIdx: Int) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            val updatedRemarks = if (!state.remarks.contains(trimmed)) {
                state.remarks + trimmed
            } else {
                state.remarks
            }
            val weeks = state.weeks.toMutableList()
            if (weekIdx in weeks.indices) {
                val rows = weeks[weekIdx].rows.toMutableList()
                if (rowIdx in rows.indices) {
                    rows[rowIdx] = rows[rowIdx].copy(remark = trimmed)
                    weeks[weekIdx] = weeks[weekIdx].copy(rows = rows)
                }
            }
            state.copy(remarks = updatedRemarks, weeks = weeks)
        }
        saveState()
    }

    fun deleteRemark(index: Int) {
        _uiState.update { state ->
            if (index in state.remarks.indices) {
                val newRemarks = state.remarks.toMutableList().apply { removeAt(index) }
                state.copy(remarks = newRemarks)
            } else state
        }
        saveState()
    }

    fun updateCellTime(weekIdx: Int, rowIdx: Int, cellIdx: Int, value: String) {
        _uiState.update { state ->
            val weeks = state.weeks.toMutableList()
            if (weekIdx in weeks.indices) {
                val rows = weeks[weekIdx].rows.toMutableList()
                if (rowIdx in rows.indices) {
                    val slots = rows[rowIdx].timeSlots.toMutableList()
                    if (cellIdx in slots.indices) {
                        slots[cellIdx] = value
                        rows[rowIdx] = rows[rowIdx].copy(timeSlots = slots)
                        weeks[weekIdx] = weeks[weekIdx].copy(rows = rows)
                    }
                }
            }
            state.copy(weeks = weeks)
        }
        saveState()
    }

    fun normalizeCellTime(weekIdx: Int, rowIdx: Int, cellIdx: Int) {
        val currentValue = _uiState.value.weeks.getOrNull(weekIdx)?.rows?.getOrNull(rowIdx)?.timeSlots?.getOrNull(cellIdx) ?: return
        val normalized = TimeUtils.formatTime(currentValue)
        if (normalized != currentValue) {
            updateCellTime(weekIdx, rowIdx, cellIdx, normalized)
        }
    }

    fun updateCellRemark(weekIdx: Int, rowIdx: Int, remark: String) {
        _uiState.update { state ->
            val weeks = state.weeks.toMutableList()
            if (weekIdx in weeks.indices) {
                val rows = weeks[weekIdx].rows.toMutableList()
                if (rowIdx in rows.indices) {
                    rows[rowIdx] = rows[rowIdx].copy(remark = remark)
                    weeks[weekIdx] = weeks[weekIdx].copy(rows = rows)
                }
            }
            state.copy(weeks = weeks)
        }
        saveState()
    }

    fun calculateSummary(state: TimeCardState): CalculatedSummary {
        val percent = TimeUtils.parseGermanFloat(state.percentStr)
        val baseHours = TimeUtils.parseGermanFloat(state.baseHoursStr)
        val initialCarry = TimeUtils.parseGermanFloat(state.initialCarryStr)
        val startDate = TimeUtils.parseDate(state.startDateStr)

        val paramsValid = percent in 0.1..100.0 && baseHours > 0.0 && startDate != null
        val sollHours = if (paramsValid) baseHours * (percent / 100.0) else 0.0

        var currentCarry = initialCarry
        var globalHasErrors = !paramsValid

        val weekSummaries = mutableListOf<WeekSummary>()

        for (w in 0 until 4) {
            val week = state.weeks.getOrElse(w) { WeekData() }
            var weekMinutes = 0
            var weekHasErrors = false

            for (row in week.rows) {
                for (p in 0 until 5) {
                    val startStr = row.timeSlots.getOrElse(2 * p) { "" }
                    val endStr = row.timeSlots.getOrElse(2 * p + 1) { "" }
                    val (minutes, ok) = TimeUtils.pairStatus(startStr, endStr)
                    weekMinutes += minutes
                    if (!ok) {
                        weekHasErrors = true
                    }
                }
            }

            val workedHours = weekMinutes / 60.0
            val carryOut = workedHours - sollHours + currentCarry

            if (weekHasErrors) {
                globalHasErrors = true
            }

            weekSummaries.add(
                WeekSummary(
                    workedHours = workedHours,
                    sollHours = sollHours,
                    carryIn = currentCarry,
                    carryOut = carryOut,
                    hasErrors = weekHasErrors
                )
            )

            currentCarry = carryOut
        }

        return CalculatedSummary(
            sollHours = sollHours,
            weekSummaries = weekSummaries,
            finalCarry = currentCarry,
            hasErrors = globalHasErrors
        )
    }

    fun exportToExcel(outputStream: OutputStream): Result<Unit> {
        val state = _uiState.value
        val summary = calculateSummary(state)
        val startDate = TimeUtils.parseDate(state.startDateStr)

        if (startDate == null || summary.hasErrors) {
            return Result.failure(IllegalStateException("Startdatum ungültig oder unvollständige Zeiten (rot markiert)."))
        }

        return try {
            repository.exportExcel(
                state = state,
                startDate = startDate,
                percent = TimeUtils.parseGermanFloat(state.percentStr),
                baseHours = TimeUtils.parseGermanFloat(state.baseHoursStr),
                initialCarry = TimeUtils.parseGermanFloat(state.initialCarryStr),
                outputStream = outputStream
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun exportToPdf(outputStream: OutputStream): Result<Unit> {
        val state = _uiState.value
        val summary = calculateSummary(state)
        val startDate = TimeUtils.parseDate(state.startDateStr)

        if (startDate == null || summary.hasErrors) {
            return Result.failure(IllegalStateException("Startdatum ungültig oder unvollständige Zeiten (rot markiert)."))
        }

        return try {
            repository.exportPdf(
                state = state,
                startDate = startDate,
                summary = summary,
                outputStream = outputStream
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun saveState() {
        val state = _uiState.value
        val summary = calculateSummary(state)
        repository.saveState(state, summary.finalCarry)
    }
}
