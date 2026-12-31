package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.br.salesly.tasks.domain.TaskItem

@Composable
internal fun TaskDetailSummary(task: TaskItem, busy: Boolean, aiEnabled: Boolean?,
                                listeningBusy: Boolean, listeningAvailable: Boolean,
                                onToggleListening: () -> Unit, onComplete: () -> Unit,
                                onReschedule: () -> Unit, onCalendar: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
            .background(colors.surface, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Outlined.PersonOutline, null, Modifier.size(38.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape).padding(9.dp), tint = SaleslyGreen)
            Column(Modifier.weight(1f)) {
                Text(if (task.customerId == null) "Tarefa pessoal" else task.customerName,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(if (task.done) "Concluída" else if (task.overdue) "Atrasada" else "Pendente",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (task.overdue) colors.error else colors.onSurfaceVariant)
            }
            if (task.customerId != null) {
                val listening = aiEnabled ?: true
                val canToggle = aiEnabled != null && listeningAvailable && !busy && !listeningBusy
                TextButton(onClick = onToggleListening,
                    enabled = canToggle,
                    modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape).heightIn(min = 36.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp)) {
                    Icon(if (listening) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = null, modifier = Modifier.size(16.dp),
                        tint = if (canToggle) SaleslyGreen else colors.onSurfaceVariant)
                    Spacer(Modifier.width(5.dp))
                    Text(if (listening) "Parar de escutar" else "Voltar a escutar",
                        color = if (canToggle) SaleslyGreen else colors.onSurfaceVariant,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
        Text(task.reason, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Outlined.CalendarToday, null, Modifier.size(16.dp), tint = colors.onSurfaceVariant)
            Text(dueLabel(task) + if (!task.timeConfirmed) " · Horário a confirmar" else "",
                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onComplete, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(12.dp)) { Text(if (task.done) "Reabrir" else "Concluir") }
            if (!task.done) OutlinedButton(onClick = onReschedule, enabled = !busy,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) { Text("Adiar") }
        }
        if (!task.done) TextButton(onClick = onCalendar, enabled = !busy,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Adicionar ao Google Calendar") }
    }
}
