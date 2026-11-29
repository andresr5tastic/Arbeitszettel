package com.example.arbeitszettel.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszettel.model.DAYS
import com.example.arbeitszettel.model.DAYS_SHORT
import com.example.arbeitszettel.model.TimeRow
import com.example.arbeitszettel.model.getRowIndicesForDay
import com.example.arbeitszettel.util.TimeUtils
import java.time.LocalDate
import java.util.Locale

private data class TimePairMapping(
    val lineLabel: String,
    val rowIdx: Int,
    val startSlotIdx: Int,
    val endSlotIdx: Int
)

private data class RemarkMapping(
    val lineLabel: String,
    val rowIdx: Int
)

@OptIn(ExperimentalMaterial3Api::class)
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

    // Map Excel rows to the requested 4 sections
    val rA = dayRowIndices.firstOrNull() ?: 0
    val rB = dayRowIndices.getOrNull(1)

    val kindPairs = mutableListOf<TimePairMapping>().apply {
        add(TimePairMapping("1", rA, 0, 1))
        add(TimePairMapping("2", rA, 2, 3))
        if (rB != null) {
            add(TimePairMapping("3", rB, 0, 1))
            add(TimePairMapping("4", rB, 2, 3))
        }
    }

    val verfuegungPairs = mutableListOf<TimePairMapping>().apply {
        add(TimePairMapping("1", rA, 4, 5))
        add(TimePairMapping("2", rA, 6, 7))
        if (rB != null) {
            add(TimePairMapping("3", rB, 4, 5))
            add(TimePairMapping("4", rB, 6, 7))
        }
    }

    val elternPairs = mutableListOf<TimePairMapping>().apply {
        add(TimePairMapping("1", rA, 8, 9))
        if (rB != null) {
            add(TimePairMapping("2", rB, 8, 9))
        }
    }

    val remarkMappings = mutableListOf<RemarkMapping>().apply {
        add(RemarkMapping("1", rA))
        if (rB != null) {
            add(RemarkMapping("2", rB))
        }
    }

    // Total day worked minutes
    var totalDayMinutes = 0
    for (rIdx in dayRowIndices) {
        val row = rows.getOrElse(rIdx) { TimeRow() }
        for (p in 0 until 5) {
            val s1 = row.timeSlots.getOrElse(2 * p) { "" }
            val s2 = row.timeSlots.getOrElse(2 * p + 1) { "" }
            val (mins, _) = TimeUtils.pairStatus(s1, s2)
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

        // Main Day Input Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Arbeit am Kind
                CategoryTimeSection(
                    categoryTitle = "Arbeit am Kind",
                    mappings = kindPairs,
                    rows = rows,
                    onTimeChange = onTimeChange,
                    onTimeBlur = onTimeBlur
                )

                HorizontalDivider()

                // Section 2: Verfügungszeit
                CategoryTimeSection(
                    categoryTitle = "Verfügungszeit",
                    mappings = verfuegungPairs,
                    rows = rows,
                    onTimeChange = onTimeChange,
                    onTimeBlur = onTimeBlur
                )

                HorizontalDivider()

                // Section 3: Elternarbeit
                CategoryTimeSection(
                    categoryTitle = "Elternarbeit",
                    mappings = elternPairs,
                    rows = rows,
                    onTimeChange = onTimeChange,
                    onTimeBlur = onTimeBlur
                )

                HorizontalDivider()

                // Section 4: Bemerkungen / Tätigkeiten
                CategoryRemarkSection(
                    categoryTitle = "Bemerkungen / Tätigkeiten",
                    mappings = remarkMappings,
                    rows = rows,
                    remarks = remarks,
                    onRemarkChange = onRemarkChange,
                    onAddRemarkAndSelect = onAddRemarkAndSelect,
                    onDeleteRemark = onDeleteRemark
                )
            }
        }
    }
}

@Composable
private fun CategoryTimeSection(
    categoryTitle: String,
    mappings: List<TimePairMapping>,
    rows: List<TimeRow>,
    onTimeChange: (rowIdx: Int, cellIdx: Int, value: String) -> Unit,
    onTimeBlur: (rowIdx: Int, cellIdx: Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = categoryTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        mappings.forEach { map ->
            val row = rows.getOrElse(map.rowIdx) { TimeRow() }
            val startVal = row.timeSlots.getOrElse(map.startSlotIdx) { "" }
            val endVal = row.timeSlots.getOrElse(map.endSlotIdx) { "" }
            val (_, ok) = TimeUtils.pairStatus(startVal, endVal)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = map.lineLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(20.dp)
                )

                TimeInputBox(
                    value = startVal,
                    placeholder = "von",
                    hasError = !ok,
                    onValueChange = { onTimeChange(map.rowIdx, map.startSlotIdx, it) },
                    onBlur = { onTimeBlur(map.rowIdx, map.startSlotIdx) },
                    modifier = Modifier.width(130.dp)
                )

                Text("–", fontSize = 16.sp, fontWeight = FontWeight.Bold)

                TimeInputBox(
                    value = endVal,
                    placeholder = "bis",
                    hasError = !ok,
                    onValueChange = { onTimeChange(map.rowIdx, map.endSlotIdx, it) },
                    onBlur = { onTimeBlur(map.rowIdx, map.endSlotIdx) },
                    modifier = Modifier.width(130.dp)
                )
            }
        }
    }
}

@Composable
private fun TimeInputBox(
    value: String,
    placeholder: String,
    hasError: Boolean,
    onValueChange: (String) -> Unit,
    onBlur: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isFocused by remember { mutableStateOf(false) }

    val borderColor = when {
        hasError -> MaterialTheme.colorScheme.error
        isFocused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
    }

    val backgroundColor = if (hasError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface

    Row(
        modifier = modifier
            .height(38.dp)
            .background(backgroundColor, RoundedCornerShape(6.dp))
            .border(
                width = if (hasError || isFocused) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty() && !isFocused) {
                Text(
                    text = placeholder,
                    style = TextStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.outline),
                    textAlign = TextAlign.Center
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.sp,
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

        // Clock button to trigger TimePickerDialog
        IconButton(
            onClick = {
                val mins = try { TimeUtils.parseTime(value) } catch (_: Exception) { null }
                val initialHour = (mins ?: 480) / 60
                val initialMin = (mins ?: 480) % 60

                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        val formatted = "%02d:%02d".format(Locale.ROOT, hourOfDay, minute)
                        onValueChange(formatted)
                        onBlur()
                    },
                    initialHour,
                    initialMin,
                    true
                ).show()
            },
            modifier = Modifier.height(28.dp).width(28.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccessTime,
                contentDescription = "Uhrzeit auswählen",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.height(18.dp).width(18.dp)
            )
        }
    }
}

@Composable
private fun CategoryRemarkSection(
    categoryTitle: String,
    mappings: List<RemarkMapping>,
    rows: List<TimeRow>,
    remarks: List<String>,
    onRemarkChange: (rowIdx: Int, remark: String) -> Unit,
    onAddRemarkAndSelect: (text: String, rowIdx: Int) -> Unit,
    onDeleteRemark: (Int) -> Unit
) {
    var activeDialogRowIdx by remember { mutableStateOf<Int?>(null) }
    var showMasterAddDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = categoryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Button placed ONLY next to the title
            Button(
                onClick = { showMasterAddDialog = true }
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Neue Tätigkeit")
                Text("Neu")
            }
        }

        mappings.forEach { map ->
            val row = rows.getOrElse(map.rowIdx) { TimeRow() }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = map.lineLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(20.dp)
                )

                Box(modifier = Modifier.weight(1f)) {
                    RemarkDropdownField(
                        selectedRemark = row.remark,
                        remarks = remarks,
                        onRemarkSelected = { onRemarkChange(map.rowIdx, it) },
                        onOpenAddDialog = { activeDialogRowIdx = map.rowIdx },
                        onDeleteRemark = onDeleteRemark
                    )
                }
            }
        }
    }

    if (showMasterAddDialog) {
        AddRemarkDialog(
            onDismiss = { showMasterAddDialog = false },
            onConfirm = { newText ->
                val targetRow = mappings.firstOrNull()?.rowIdx ?: 0
                onAddRemarkAndSelect(newText, targetRow)
                showMasterAddDialog = false
            }
        )
    }

    if (activeDialogRowIdx != null) {
        val rIdx = activeDialogRowIdx!!
        AddRemarkDialog(
            onDismiss = { activeDialogRowIdx = null },
            onConfirm = { newText ->
                onAddRemarkAndSelect(newText, rIdx)
                activeDialogRowIdx = null
            }
        )
    }
}

@Composable
private fun RemarkDropdownField(
    selectedRemark: String,
    remarks: List<String>,
    onRemarkSelected: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDeleteRemark: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = selectedRemark.ifEmpty { "(Auswahlliste...)" },
                style = TextStyle(fontSize = 13.sp),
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
                Text("Geben Sie eine neue Tätigkeit ein. Sie wird in der Auswahlliste gespeichert und ausgewählt:")
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("z.B. Fortbildung") },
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
