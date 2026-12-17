package com.br.salesly.tasks.presentation.components

import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun SaleslyTaskCard(task: TaskItem, grouped: Boolean = false,
    onWhatsApp: (String) -> Unit = {}, onToggle: () -> Unit, onOpen: () -> Unit) {
    val date = runCatching { java.time.Instant.parse(task.dueAt).atZone(ZoneId.systemDefault()) }.getOrNull()
    val dueText = when {
        task.hasDueDate == null -> "Data não informada"
        task.hasDueDate == false -> "Sem data"
        !task.dateConfirmed && date != null -> "Prevista: ${date.format(DateTimeFormatter.ofPattern("dd/MM"))}"
        date == null -> task.dueAt
        task.overdue && date.toLocalDate() == LocalDate.now().minusDays(1) -> "Ontem${if (task.timeConfirmed) " · ${date.format(DateTimeFormatter.ofPattern("HH:mm"))}" else ""}"
        task.overdue -> "${date.format(DateTimeFormatter.ofPattern("dd/MM"))}${if (task.timeConfirmed) " · ${date.format(DateTimeFormatter.ofPattern("HH:mm"))}" else ""}"
        task.timeConfirmed -> date.format(DateTimeFormatter.ofPattern("HH:mm"))
        else -> date.format(DateTimeFormatter.ofPattern("dd/MM"))
    }
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = if (grouped) RoundedCornerShape(0.dp) else RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface,
        border = if (grouped) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), shadowElevation = 0.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                Icon(if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (task.done) "Reabrir tarefa ${task.reason}" else "Concluir tarefa ${task.reason}",
                    tint = if (task.done) SaleslyGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.width(2.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(task.reason, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!grouped) Text(task.customerName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(17.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(7.dp))
                        Text(dueText, color = if (task.overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    }
                    task.customerStatus?.let { status ->
                        Text(status, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    FollowUpBadge(task)
                }
            }
            task.whatsAppUrl?.let { url ->
                IconButton(onClick = { onWhatsApp(url) }, modifier = Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_whatsapp),
                        contentDescription = "Abrir WhatsApp de ${task.customerName}",
                        tint = SaleslyGreen, modifier = Modifier.size(26.dp))
                }
            }
        }
    }
}
