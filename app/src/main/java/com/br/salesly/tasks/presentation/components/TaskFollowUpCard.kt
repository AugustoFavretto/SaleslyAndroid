package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.FollowUpNextStage
import com.br.salesly.tasks.domain.TaskItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskFollowUpCard(task: TaskItem, busyAction: String?, canAct: Boolean,
                              accessMessage: String?,
                              onEnd: (String) -> Unit, onRemove: () -> Unit) {
    if (!task.isFollowUpTask || task.customerId == null) return
    val colors = MaterialTheme.colorScheme
    val pending = busyAction != null
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Régua de follow-up", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                FollowUpBadge(task)
            }
            if (task.isFollowUpWorkflow == false) {
                Text("O follow-up foi encerrado.", color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium)
            } else {
                task.followUp?.let { roster ->
                    roster.followUpStartedAt?.let { started ->
                        Text("Entrada na régua: ${shortDate(started)}", style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(roster.nextStage?.let(::nextStageLabel) ?: "Nenhuma próxima etapa programada.",
                        style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Text(if (task.inFollowUp)
                    "Venda Fechada e Sem Interesse registram o resultado. Tirar da régua apenas cancela as próximas etapas."
                else "Venda Fechada e Sem Interesse registram o resultado do follow-up.",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FollowUpActionButton("Venda Fechada", busyAction == "sale_closed", canAct && !pending,
                        Modifier.weight(1f)) { onEnd("sale_closed") }
                    FollowUpActionButton("Sem Interesse", busyAction == "not_interested", canAct && !pending,
                        Modifier.weight(1f)) { onEnd("not_interested") }
                }
                if (task.inFollowUp) TextButton(onClick = onRemove, enabled = canAct && !pending,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    if (busyAction == "remove") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("Tirar da régua")
                }
                if (accessMessage != null) Text(accessMessage,
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FollowUpActionButton(label: String, loading: Boolean, enabled: Boolean,
                                 modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)) {
        if (loading) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        else Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

private fun shortDate(value: String): String = runCatching {
    Instant.parse(value).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM"))
}.getOrDefault("—")

private fun nextStageLabel(stage: FollowUpNextStage): String {
    val date = stage.dueAt?.let { runCatching { Instant.parse(it).atZone(ZoneId.systemDefault()) }.getOrNull() }
    val whenText = when (date?.toLocalDate()) {
        LocalDate.now() -> "Hoje"
        LocalDate.now().plusDays(1) -> "Amanhã"
        null -> "—"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, dd/MM", Locale.forLanguageTag("pt-BR")))
    }
    val title = stage.title?.let { ", $it" }.orEmpty()
    val automatic = if (stage.autoSend && !stage.sendTime.isNullOrBlank())
        " (envio automático às ${stage.sendTime})" else ""
    return "Próxima etapa: $whenText$title$automatic."
}
