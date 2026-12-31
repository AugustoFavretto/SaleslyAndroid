package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun TasksWeekStrip(selectedDate: LocalDate?, onSelect: (LocalDate) -> Unit, today: LocalDate = LocalDate.now()) {
    val start = today.minusDays(today.dayOfWeek.value.toLong() % 7)
    val days = listOf("D", "S", "T", "Q", "Q", "S", "S")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (0L..6L).forEach { offset ->
            val day = start.plusDays(offset)
            val selected = day == selectedDate
            Column(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) SaleslyGreen else Color.Transparent)
                    .clickable(role = Role.Button) { onSelect(day) }
                    .semantics {
                        contentDescription = day.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))) +
                            if (day == today) ", hoje" else ""
                        stateDescription = if (selected) "Selecionado" else "Não selecionado"
                    },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Text(days[day.dayOfWeek.value % 7], color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyMedium)
                Text(day.dayOfMonth.toString(), color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
