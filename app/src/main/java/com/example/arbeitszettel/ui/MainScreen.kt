package com.example.arbeitszettel.ui

import android.app.DatePickerDialog
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arbeitszettel.model.WeekData
import com.example.arbeitszettel.util.TimeUtils
import com.example.arbeitszettel.viewmodel.TimeCardViewModel
import com.example.arbeitszettel.viewmodel.WeekSummary
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TimeCardViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val state by viewModel.uiState.collectAsState()
    val summary = remember(state) { viewModel.calculateSummary(state) }

    // Excel Export Launcher
    val excelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val result = viewModel.exportToExcel(outputStream)
                    result.onSuccess {
                        Toast.makeText(context, "Excel-Datei erfolgreich gespeichert!", Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Excel Export-Fehler: ${err.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Fehler beim Erstellen der Excel-Datei: ${e.message}")
                }
            }
        }
    }

    // PDF Export Launcher
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    val result = viewModel.exportToPdf(outputStream)
                    result.onSuccess {
                        Toast.makeText(context, "PDF-Datei erfolgreich gespeichert!", Toast.LENGTH_LONG).show()
                    }.onFailure { err ->
                        scope.launch {
                            snackbarHostState.showSnackbar("PDF Export-Fehler: ${err.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Fehler beim Erstellen der PDF-Datei: ${e.message}")
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Arbeitszeitkarte",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            HeaderCard(
                state = state,
                onNameChange = { viewModel.updateName(it) },
                onPercentChange = { viewModel.updatePercent(it) },
                onBaseHoursChange = { viewModel.updateBaseHours(it) },
                onStartDateChange = { viewModel.updateStartDate(it) },
                onCarryChange = { viewModel.updateInitialCarry(it) },
                onOpenCalendar = {
                    val currentStart = TimeUtils.parseDate(state.startDateStr) ?: LocalDate.now()
                    DatePickerDialog(
                        context,
                        { _, year, month, dayOfMonth ->
                            val pickedDate = LocalDate.of(year, month + 1, dayOfMonth)
                            val monday = TimeUtils.mondayOf(pickedDate)
                            viewModel.updateStartDate(TimeUtils.formatDate(monday))
                        },
                        currentStart.year,
                        currentStart.monthValue - 1,
                        currentStart.dayOfMonth
                    ).show()
                },
                onExportExcel = {
                    val startDate = TimeUtils.parseDate(state.startDateStr) ?: LocalDate.now()
                    val fileName = TimeUtils.generateExportFileName(state.name, startDate, "xlsx")
                    excelLauncher.launch(fileName)
                },
                onExportPdf = {
                    val startDate = TimeUtils.parseDate(state.startDateStr) ?: LocalDate.now()
                    val fileName = TimeUtils.generateExportFileName(state.name, startDate, "pdf")
                    pdfLauncher.launch(fileName)
                },
                onClearTimes = {
                    viewModel.clearTimesForNewPeriod()
                    Toast.makeText(context, "Zeiten für neue Periode zurückgesetzt!", Toast.LENGTH_SHORT).show()
                }
            )

            // Current Day Page View
            val currentWeek = state.weeks.getOrElse(state.selectedWeekIndex) { WeekData() }
            val startDate = TimeUtils.parseDate(state.startDateStr)

            DayView(
                selectedWeekIndex = state.selectedWeekIndex,
                selectedDayIndex = state.selectedDayIndex,
                rows = currentWeek.rows,
                remarks = state.remarks,
                startDate = startDate,
                onSelectWeek = { viewModel.setSelectedWeek(it) },
                onSelectDay = { viewModel.setSelectedDay(it) },
                onPrevDay = { viewModel.navigatePreviousDay() },
                onNextDay = { viewModel.navigateNextDay() },
                onTimeChange = { rIdx, cIdx, valStr -> viewModel.updateCellTime(state.selectedWeekIndex, rIdx, cIdx, valStr) },
                onTimeBlur = { rIdx, cIdx -> viewModel.normalizeCellTime(state.selectedWeekIndex, rIdx, cIdx) },
                onRemarkChange = { rIdx, remark -> viewModel.updateCellRemark(state.selectedWeekIndex, rIdx, remark) },
                onAddRemarkAndSelect = { text, rIdx -> viewModel.addRemarkAndSelect(text, state.selectedWeekIndex, rIdx) },
                onDeleteRemark = { viewModel.deleteRemark(it) }
            )

            // Current Week Summary Card
            val currentSummary = summary.weekSummaries.getOrElse(state.selectedWeekIndex) {
                WeekSummary(0.0, 0.0, 0.0, 0.0, false)
            }

            WeekSummaryCard(
                summary = currentSummary,
                baseHours = TimeUtils.parseGermanFloat(state.baseHoursStr),
                percent = TimeUtils.parseGermanFloat(state.percentStr),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
