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
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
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
import com.example.arbeitszettel.util.TimeUtils
import com.example.arbeitszettel.viewmodel.TimeCardViewModel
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

    // Storage Access Framework Launcher for Excel export
    val exportLauncher = rememberLauncherForActivityResult(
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
                            snackbarHostState.showSnackbar("Export-Fehler: ${err.message}")
                        }
                    }
                }
            } catch (e: Exception) {
                scope.launch {
                    snackbarHostState.showSnackbar("Fehler beim Erstellen der Datei: ${e.message}")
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
                    val startDate = TimeUtils.parseDate(state.startDateStr)
                    val defaultFileName = if (startDate != null) {
                        "Neue AZ ${state.percentStr}_${startDate}.xlsx"
                    } else {
                        "Neue AZ.xlsx"
                    }
                    exportLauncher.launch(defaultFileName)
                }
            )

            RemarksPanel(
                remarks = state.remarks,
                onAddRemark = { viewModel.addRemark(it) },
                onDeleteRemark = { viewModel.deleteRemark(it) }
            )

            // Week Selection Tabs
            PrimaryTabRow(
                selectedTabIndex = state.selectedWeekIndex,
                modifier = Modifier.fillMaxWidth()
            ) {
                for (w in 0 until 4) {
                    Tab(
                        selected = state.selectedWeekIndex == w,
                        onClick = { viewModel.setSelectedWeek(w) },
                        text = { Text("Woche ${w + 1}") }
                    )
                }
            }

            // Current Week Grid
            val currentWeek = state.weeks.getOrElse(state.selectedWeekIndex) { com.example.arbeitszettel.model.WeekData() }
            val startDate = TimeUtils.parseDate(state.startDateStr)

            WeekView(
                weekIndex = state.selectedWeekIndex,
                rows = currentWeek.rows,
                remarks = state.remarks,
                startDate = startDate,
                onTimeChange = { rIdx, cIdx, valStr -> viewModel.updateCellTime(state.selectedWeekIndex, rIdx, cIdx, valStr) },
                onTimeBlur = { rIdx, cIdx -> viewModel.normalizeCellTime(state.selectedWeekIndex, rIdx, cIdx) },
                onRemarkChange = { rIdx, remark -> viewModel.updateCellRemark(state.selectedWeekIndex, rIdx, remark) }
            )

            // Current Week Summary
            val currentSummary = summary.weekSummaries.getOrElse(state.selectedWeekIndex) {
                com.example.arbeitszettel.viewmodel.WeekSummary(0.0, 0.0, 0.0, 0.0, false)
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
