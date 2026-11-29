package com.example.arbeitszettel.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arbeitszettel.util.TimeUtils
import com.example.arbeitszettel.viewmodel.WeekSummary

@Composable
fun WeekSummaryCard(
    summary: WeekSummary,
    baseHours: Double,
    percent: Double,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Zusammenfassung der Woche",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            SummaryRow(
                label = "Geleistete Wochenarbeitszeit",
                value = "${TimeUtils.fmtHours(summary.workedHours)} h"
            )

            SummaryRow(
                label = "\"Soll\" Wochenarbeitszeit",
                value = "${TimeUtils.fmtHours(summary.sollHours)} h",
                subtitle = if (baseHours > 0 && percent > 0) "${baseHours.toInt()} h Vollzeit × ${percent.toInt()} %" else ""
            )

            SummaryRow(
                label = "Übertrag Vorwoche (+/-)",
                value = "${TimeUtils.fmtHours(summary.carryIn)} h"
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            SummaryRow(
                label = "Neuer Übertrag (+/-)",
                value = "${TimeUtils.fmtHours(summary.carryOut)} h",
                isBold = true
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    subtitle: String = "",
    isBold: Boolean = false,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium
        )
    }
}
