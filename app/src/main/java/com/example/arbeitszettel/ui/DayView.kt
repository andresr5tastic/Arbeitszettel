package com.example.arbeitszettel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszettel.model.DAYS
import com.example.arbeitszettel.model.DAYS_SHORT
import com.example.arbeitszettel.model.PAIR_TITLES
import com.example.arbeitszettel.model.TimeRow
import com.example.arbeitszettel.model.getRowIndicesForDay
import com.example.arbeitszettel.util.TimeUtils
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayView(
    selectedWeekIndex: Int,
    selectedDayIndex: Int,
    rows: List<TimeRow>,
    remarks: List<String>,
    startDate: LocalDate?,
    onSelectWeek: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
    onTimeChange: (rowIdx: Int, cellIdx: Int, value: String) -> Unit,
    onTimeBlur: (rowIdx: Int, cellIdx: Int) -> Unit,
    onRemarkChange: (rowIdx: Int, remark: String) -> Unit,
    onAddRemarkAndSelect: (text: String, rowIdx: Int) -> Unit,
    onDeleteRemark: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val dayRowIndices = remember(selectedDayIndex) { getRowIndicesForDay(selectedDayIndex) }
    val dayName = DAYS.getOrElse(selectedDayIndex) { "Tag" }

    val dateFormatted = if (startDate != null) {
        val date = startDate.plusWeeks(selectedWeekIndex.toLong()).plusDays(selectedDayIndex.toLong())
        "$dayName, ${TimeUtils.formatDate(date)}"
    } else {
        dayName
    }

    // Calculate total minutes worked for this day
    var totalDayMinutes = 0
    for (rIdx in dayRowIndices) {
        val row = rows.getOrElse(rIdx) { TimeRow() }
        for (p in 0 until 5) {
            val startStr = row.timeSlots.getOrElse(2 * p) { "" }
            val endStr = row.timeSlots.getOrElse(2 * p + 1) { "" }
            val (mins, _) = TimeUtils.pairStatus(startStr, endStr)
            totalDayMinutes += mins
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Week Selection Tabs
        PrimaryTabRow(
            selectedTabIndex = selectedWeekIndex,
            modifier = Modifier.fillMaxWidth()
        ) {
            for (w in 0 until 4) {
                Tab(
                    selected = selectedWeekIndex == w,
                    onClick = { onSelectWeek(w) },
                    text = { Text("Woche ${w + 1}") }
                )
            }
        }

        // Day Selection Tabs (Mo .. So)
        SecondaryTabRow(
            selectedTabIndex = selectedDayIndex,
            modifier = Modifier.fillMaxWidth()
        ) {
            DAYS_SHORT.forEachIndexed { dIdx, shortName ->
                Tab(
                    selected = selectedDayIndex == dIdx,
                    onClick = { onSelectDay(dIdx) },
                    text = { Text(shortName, fontWeight = if (selectedDayIndex == dIdx) FontWeight.Bold else FontWeight.Normal) }
                )
            }
        }

        // Day Navigation Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevDay) {
                    Icon(imageVector = Icons.Default.ChevronLeft, contentDescription = "Vorheriger Tag")
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tagesgesamt: ${TimeUtils.fmtHours(totalDayMinutes / 60.0)} h",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }

                IconButton(onClick = onNextDay) {
                    Icon(imageVector = Icons.Default.ChevronRight, contentDescription = "Nächster Tag")
                }
            }
        }

        // Row Blocks for the selected day
        dayRowIndices.forEachIndexed { blockIdx, rIdx ->
            val timeRow = rows.getOrElse(rIdx) { TimeRow() }
            val blockTitle = if (dayRowIndices.size > 1) {
                if (blockIdx == 0) "1. Zeile (Vormittag)" else "2. Zeile (Nachmittag)"
            } else {
                "Arbeitszeitzeile"
            }

            DayRowCard(
                blockTitle = blockTitle,
                rowIdx = rIdx,
                timeRow = timeRow,
                remarks = remarks,
                onTimeChange = onTimeChange,
                onTimeBlur = onTimeBlur,
                onRemarkChange = onRemarkChange,
                onAddRemarkAndSelect = onAddRemarkAndSelect,
                onDeleteRemark = onDeleteRemark
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayRowCard(
    blockTitle: String,
    rowIdx: Int,
    timeRow: TimeRow,
    remarks: List<String>,
    onTimeChange: (rowIdx: Int, cellIdx: Int, value: String) -> Unit,
    onTimeBlur: (rowIdx: Int, cellIdx: Int) -> Unit,
    onRemarkChange: (rowIdx: Int, remark: String) -> Unit,
    onAddRemarkAndSelect: (text: String, rowIdx: Int) -> Unit,
    onDeleteRemark: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    // Calculate row total minutes & pair errors
    var rowMinutes = 0
    val pairErrors = BooleanArray(5)

    for (p in 0 until 5) {
        val startStr = timeRow.timeSlots.getOrElse(2 * p) { "" }
        val endStr = timeRow.timeSlots.getOrElse(2 * p + 1) { "" }
        val (mins, ok) = TimeUtils.pairStatus(startStr, endStr)
        rowMinutes += mins
        pairErrors[p] = !ok
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = blockTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Geleistet: ${TimeUtils.fmtHours(rowMinutes / 60.0)} h",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            HorizontalDivider()

            // 5 Time Slots Cards/Fields
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (p in 0 until 5) {
                    val title = PAIR_TITLES[p]
                    val startVal = timeRow.timeSlots.getOrElse(2 * p) { "" }
                    val endVal = timeRow.timeSlots.getOrElse(2 * p + 1) { "" }
                    val hasError = pairErrors[p]

                    Column(
                        modifier = Modifier
                            .width(160.dp)
                            .background(
                                color = if (hasError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SingleTimeInput(
                                value = startVal,
                                placeholder = "von",
                                hasError = hasError,
                                onValueChange = { onTimeChange(rowIdx, 2 * p, it) },
                                onBlur = { onTimeBlur(rowIdx, 2 * p) },
                                modifier = Modifier.weight(1f)
                            )

                            Text("–", fontSize = 14.sp)

                            SingleTimeInput(
                                value = endVal,
                                placeholder = "bis",
                                hasError = hasError,
                                onValueChange = { onTimeChange(rowIdx, 2 * p + 1, it) },
                                onBlur = { onTimeBlur(rowIdx, 2 * p + 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Remark Selection & Add Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tätigkeit / Bemerkung:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )

                Box(modifier = Modifier.weight(1f)) {
                    SelectOrAddRemarkDropdown(
                        selectedRemark = timeRow.remark,
                        remarks = remarks,
                        onRemarkSelected = { onRemarkChange(rowIdx, it) },
                        onOpenAddDialog = { showAddDialog = true },
                        onDeleteRemark = onDeleteRemark
                    )
                }

                Button(
                    onClick = { showAddDialog = true }
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Neue Tätigkeit")
                    Text("Neu")
                }
            }
        }
    }

    if (showAddDialog) {
        AddRemarkDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { newText ->
                onAddRemarkAndSelect(newText, rowIdx)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SingleTimeInput(
    value: String,
    placeholder: String,
    hasError: Boolean,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        hasError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))
            .border(
                width = if (hasError || isFocused) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        if (value.isEmpty() && !isFocused) {
            Text(
                text = placeholder,
                style = TextStyle(fontSize = 12.sp, color = MaterialTheme.colorScheme.outline),
                textAlign = TextAlign.Center
            )
        }

        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (isFocused && !focusState.isFocused) {
                        onBlur()
                    }
                    isFocused = focusState.isFocused
                }
        )
    }
}

@Composable
private fun SelectOrAddRemarkDropdown(
    selectedRemark: String,
    remarks: List<String>,
    onRemarkSelected: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDeleteRemark: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = selectedRemark.ifEmpty { "(Keine Bemerkung gewählt)" },
                style = TextStyle(fontSize = 14.sp),
                maxLines = 1
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("(Keine Bemerkung)") },
                onClick = {
                    onRemarkSelected("")
                    expanded = false
                }
            )

            remarks.forEachIndexed { index, remark ->
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(remark, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { onDeleteRemark(index) },
                                modifier = Modifier.height(24.dp).width(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Löschen",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    },
                    onClick = {
                        onRemarkSelected(remark)
                        expanded = false
                    }
                )
            }

            HorizontalDivider()

            DropdownMenuItem(
                text = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Neue Tätigkeit")
                        Text(" Neue Tätigkeit hinzufügen...", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                onClick = {
                    expanded = false
                    onOpenAddDialog()
                }
            )
        }
    }
}

@Composable
private fun AddRemarkDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Neue Tätigkeit / Bemerkung") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Geben Sie eine neue Tätigkeit ein. Sie wird gespeichert und in der Auswahlliste verfügbar sein:")
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("z.B. Dienstbesprechung") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (text.isNotBlank()) {
                        onConfirm(text.trim())
                    }
                },
                enabled = text.isNotBlank()
            ) {
                Text("Hinzufügen & Auswählen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abbrechen")
            }
        }
    )
}
