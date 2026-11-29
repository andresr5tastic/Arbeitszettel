package com.example.arbeitszettel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arbeitszettel.model.DAYS
import com.example.arbeitszettel.model.PAIR_TITLES
import com.example.arbeitszettel.model.ROW_DAY_INDICES
import com.example.arbeitszettel.model.ROW_IS_FIRST_OF_DAY
import com.example.arbeitszettel.model.TimeRow
import com.example.arbeitszettel.util.TimeUtils
import java.time.LocalDate

@Composable
fun WeekView(
    weekIndex: Int,
    rows: List<TimeRow>,
    remarks: List<String>,
    startDate: LocalDate?,
    onTimeChange: (rowIdx: Int, cellIdx: Int, value: String) -> Unit,
    onTimeBlur: (rowIdx: Int, cellIdx: Int) -> Unit,
    onRemarkChange: (rowIdx: Int, remark: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val horizontalScrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(horizontalScrollState)
            .padding(vertical = 8.dp)
    ) {
        // Table Header
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Tag",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(130.dp),
                textAlign = TextAlign.Start
            )

            for (title in PAIR_TITLES) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(130.dp),
                    textAlign = TextAlign.Center
                )
            }

            Text(
                text = "Gesamt",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(70.dp),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Bemerkung / Tätigkeit",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(200.dp),
                textAlign = TextAlign.Start
            )
        }

        // 12 Rows
        for (i in 0 until 12) {
            val isFirstOfDay = ROW_IS_FIRST_OF_DAY[i]
            val dayIdx = ROW_DAY_INDICES[i]
            val dayName = DAYS[dayIdx]

            val dayLabel = if (isFirstOfDay) {
                if (startDate != null) {
                    val date = startDate.plusWeeks(weekIndex.toLong()).plusDays(dayIdx.toLong())
                    "$dayName ${TimeUtils.DATE_SHORT_FORMATTER.format(date)}"
                } else {
                    dayName
                }
            } else ""

            val timeRow = if (i < rows.size) rows[i] else TimeRow()

            // Calculate row minutes & pair errors
            var rowMinutes = 0
            val pairErrors = BooleanArray(5)

            for (p in 0 until 5) {
                val startStr = timeRow.timeSlots.getOrElse(2 * p) { "" }
                val endStr = timeRow.timeSlots.getOrElse(2 * p + 1) { "" }
                val (minutes, ok) = TimeUtils.pairStatus(startStr, endStr)
                rowMinutes += minutes
                pairErrors[p] = !ok
            }

            val topPadding = if (isFirstOfDay && i > 0) 10.dp else 2.dp

            Row(
                modifier = Modifier
                    .padding(top = topPadding, bottom = 2.dp, start = 4.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Day Label
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isFirstOfDay) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.width(130.dp)
                )

                // 5 Time Pairs
                for (p in 0 until 5) {
                    val hasError = pairErrors[p]
                    Row(
                        modifier = Modifier.width(130.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TimeInputField(
                            value = timeRow.timeSlots.getOrElse(2 * p) { "" },
                            placeholder = "von",
                            hasError = hasError,
                            onValueChange = { onTimeChange(i, 2 * p, it) },
                            onBlur = { onTimeBlur(i, 2 * p) },
                            modifier = Modifier.weight(1f)
                        )

                        TimeInputField(
                            value = timeRow.timeSlots.getOrElse(2 * p + 1) { "" },
                            placeholder = "bis",
                            hasError = hasError,
                            onValueChange = { onTimeChange(i, 2 * p + 1, it) },
                            onBlur = { onTimeBlur(i, 2 * p + 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Row Total
                Text(
                    text = if (rowMinutes > 0) TimeUtils.fmtHours(rowMinutes / 60.0) else "",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(70.dp),
                    textAlign = TextAlign.Center
                )

                // Remark Dropdown
                RemarkDropdown(
                    selectedRemark = timeRow.remark,
                    remarks = remarks,
                    onRemarkSelected = { onRemarkChange(i, it) },
                    modifier = Modifier.width(200.dp)
                )
            }
        }
    }
}

@Composable
private fun TimeInputField(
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

    val backgroundColor = if (hasError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .height(36.dp)
            .background(backgroundColor, RoundedCornerShape(6.dp))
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
private fun RemarkDropdown(
    selectedRemark: String,
    remarks: List<String>,
    onRemarkSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            shape = RoundedCornerShape(6.dp)
        ) {
            Text(
                text = selectedRemark.ifEmpty { "Bemerkung..." },
                style = TextStyle(fontSize = 12.sp),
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

            remarks.forEach { remark ->
                DropdownMenuItem(
                    text = { Text(remark) },
                    onClick = {
                        onRemarkSelected(remark)
                        expanded = false
                    }
                )
            }
        }
    }
}
