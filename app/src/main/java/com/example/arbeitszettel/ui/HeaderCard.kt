package com.example.arbeitszettel.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arbeitszettel.model.DAYS
import com.example.arbeitszettel.model.TimeCardState
import com.example.arbeitszettel.util.TimeUtils
import java.time.DayOfWeek

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeaderCard(
    state: TimeCardState,
    onNameChange: (String) -> Unit,
    onPercentChange: (String) -> Unit,
    onBaseHoursChange: (String) -> Unit,
    onStartDateChange: (String) -> Unit,
    onCarryChange: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onExportExcel: () -> Unit,
    onExportPdf: () -> Unit,
    onClearTimes: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val startDate = TimeUtils.parseDate(state.startDateStr)
    val dayHint = when {
        startDate == null -> ""
        startDate.dayOfWeek == DayOfWeek.MONDAY -> "Montag"
        else -> "${DAYS[startDate.dayOfWeek.value - 1]} (kein Montag)"
    }
    val dayHintIsWarning = startDate != null && startDate.dayOfWeek != DayOfWeek.MONDAY

    val summaryInfo = buildString {
        append("Name: ").append(state.name.ifEmpty { "Unbenannt" })
        append(" | Start: ").append(state.startDateStr.ifEmpty { "—" })
        append(" | ").append(state.percentStr).append("% (").append(state.baseHoursStr).append("h)")
        append(" | Übertrag: ").append(state.initialCarryStr).append("h")
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Foldable Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Arbeitszeitkarte Stammdaten",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isExpanded) {
                        Text(
                            text = summaryInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Einklappen" else "Ausklappen"
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider()

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = onNameChange,
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.width(220.dp)
                        )

                        OutlinedTextField(
                            value = state.percentStr,
                            onValueChange = onPercentChange,
                            label = { Text("Teilzeit (%)") },
                            singleLine = true,
                            modifier = Modifier.width(110.dp)
                        )

                        OutlinedTextField(
                            value = state.baseHoursStr,
                            onValueChange = onBaseHoursChange,
                            label = { Text("Vollzeit h/Woche") },
                            singleLine = true,
                            modifier = Modifier.width(140.dp)
                        )

                        Column {
                            OutlinedTextField(
                                value = state.startDateStr,
                                onValueChange = onStartDateChange,
                                label = { Text("Startdatum (TT.MM.JJJJ)") },
                                singleLine = true,
                                trailingIcon = {
                                    IconButton(onClick = onOpenCalendar) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarToday,
                                            contentDescription = "Datum auswählen"
                                        )
                                    }
                                },
                                modifier = Modifier.width(220.dp)
                            )
                            if (dayHint.isNotEmpty()) {
                                Text(
                                    text = dayHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dayHintIsWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.initialCarryStr,
                            onValueChange = onCarryChange,
                            label = { Text("Übertrag Vorwoche (h)") },
                            singleLine = true,
                            modifier = Modifier.width(180.dp)
                        )
                    }

                    HorizontalDivider()

                    // Export & Reset Action Buttons inside foldable header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onExportExcel
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = "Excel Export",
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text("Excel Export")
                        }

                        OutlinedButton(
                            onClick = onExportPdf
                        ) {
                            Icon(
                                imageVector = Icons.Default.PictureAsPdf,
                                contentDescription = "PDF Export",
                                modifier = Modifier.padding(end = 6.dp)
                            )
                            Text("PDF Export")
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        IconButton(
                            onClick = { showClearDialog = true }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Zeiten zurücksetzen",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Zeiten zurücksetzen?") },
            text = {
                Text("Möchten Sie wirklich alle eingetragenen Arbeitszeiten und Bemerkungen für den neuen Eingabezeitraum zurücksetzen?\n\nDer Übertrag und das Startdatum werden automatisch für die nächste 4-Wochen-Periode fortgeschrieben. Stammdaten bleiben erhalten.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearTimes()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Zurücksetzen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Abbrechen")
                }
            }
        )
    }
}
