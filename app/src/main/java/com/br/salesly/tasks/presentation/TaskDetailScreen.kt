package com.br.salesly.tasks.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.presentation.components.*
import com.br.salesly.tasks.domain.canPerformFollowUpAction
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun TaskDetailContent(state: TasksState, vm: TasksViewModel, onExternal: (String) -> Unit) {
    val task = state.selected ?: return
    val channel = when (task.channel) { "instagram" -> "Instagram"; "messenger" -> "Messenger"; else -> "WhatsApp" }
    val channelLink = when (task.channel) {
        "instagram" -> task.customerUsername?.trim()?.removePrefix("@")?.takeIf(String::isNotBlank)
            ?.let { "https://ig.me/m/${Uri.encode(it)}" } ?: "https://www.instagram.com/direct/inbox/"
        "messenger" -> "https://business.facebook.com/latest/inbox"
        else -> task.whatsAppUrl
    }
    val windowNotice = if (task.channelWindowClosed) "A janela de resposta do $channel terminou. Abra o canal para continuar a conversa."
        else task.channelWindowEnd?.let { "Janela de resposta até " +
            it.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm")) }
    var rescheduling by remember(task.id) { mutableStateOf(false) }
    var scheduling by remember(task.id) { mutableStateOf(false) }
    var calendarConfirm by remember(task.id) { mutableStateOf(false) }
    var followUpConfirm by remember(task.id) { mutableStateOf<String?>(null) }
    val colors = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TaskDetailSummary(task, state.busy, state.aiEnabled,
            listeningBusy = state.aiTrackingBusy,
            listeningAvailable = !state.privateConversation && !state.conversationLoading,
            onToggleListening = vm::toggleAiTracking,
            onComplete = vm::complete, onReschedule = { rescheduling = true }, onCalendar = { calendarConfirm = true })
        state.error?.let { ErrorRow(it) { vm.openDetail(task.id) } }
        state.consultantNameError?.let { ErrorRow(it, vm::retryConsultantName) }

        if (task.customerId != null) {
            TaskFollowUpCard(task, state.followUpPendingAction,
                canAct = canPerformFollowUpAction(task, false, state.busy,
                    state.privateConversation, state.conversationLoading),
                accessMessage = if (state.privateConversation) "Ações indisponíveis para esta conversa."
                    else if (state.conversationLoading) "Verificando acesso à conversa…" else null,
                onEnd = { outcome -> followUpConfirm = outcome },
                onRemove = { followUpConfirm = "remove" })
            TaskConversationCard(task.customerName, channel, channelLink, state.messages,
                state.conversationLoading, state.conversationError, state.privateConversation,
                windowNotice, onExternal) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = state.draft, onValueChange = vm::setDraft,
                        placeholder = { Text("Escreva uma mensagem") },
                        modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5,
                        shape = RoundedCornerShape(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = vm::generate, enabled = !state.busy,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Outlined.AutoAwesome, null, Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp)); Text("Sugerir com IA")
                        }
                        IconButton(onClick = vm::send,
                            enabled = !state.busy && state.draft.isNotBlank() && !task.channelWindowClosed,
                            modifier = Modifier.size(48.dp).background(SaleslyGreen, CircleShape)) {
                            Icon(Icons.AutoMirrored.Outlined.Send, "Enviar mensagem", tint = Color.White)
                        }
                    }
                    TextButton(onClick = { scheduling = true }, enabled = state.draft.isNotBlank() && !task.channelWindowClosed,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Agendar mensagem") }
                }
            }
            DetailSection("Outras tarefas do cliente") {
                if (state.othersLoading && state.others.isEmpty()) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                if (state.others.isEmpty() && !state.othersLoading && state.othersError == null)
                    Text("Nenhuma outra tarefa ativa", color = colors.onSurfaceVariant)
                state.othersError?.let { ErrorRow(it) { vm.loadMoreOthers() } }
                state.others.forEach { other ->
                    TextButton(onClick = { vm.openDetail(other.id) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(other.reason, Modifier.fillMaxWidth(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (state.othersPage < state.othersTotalPages) TextButton(onClick = vm::loadMoreOthers,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Carregar mais tarefas") }
            }
        }
    }
    if (state.confirmation) AlertDialog(onDismissRequest = { vm.setConfirmation(false) }, title = { Text("Concluir tarefa de outro consultor?") },
        text = { Text("Responsável: ${state.consultantName}. Deseja continuar e concluir a tarefa?") },
        confirmButton = { TextButton(onClick = vm::complete, enabled = state.consultantName != null) { Text("Sim, concluir tarefa") } },
        dismissButton = { TextButton(onClick = { vm.setConfirmation(false) }) { Text("Cancelar") } })
    if (rescheduling) TaskDateDialog("Adiar tarefa", requireReason = false, onDismiss = { rescheduling = false }) { _, at, confirmed ->
        vm.reschedule(at, confirmed); rescheduling = false
    }
    if (scheduling) TaskDateDialog("Agendar mensagem", requireReason = false, onDismiss = { scheduling = false }) { _, at, _ ->
        vm.schedule(at); scheduling = false
    }
    if (calendarConfirm) AlertDialog(onDismissRequest = { calendarConfirm = false }, title = { Text("Adicionar ao Google Calendar?") },
        confirmButton = { TextButton(onClick = { calendarConfirm = false; vm.addToCalendar() }) { Text("Adicionar") } },
        dismissButton = { TextButton(onClick = { calendarConfirm = false }) { Text("Cancelar") } })
    followUpConfirm?.let { outcome ->
        val removing = outcome == "remove"
        val label = when (outcome) { "sale_closed" -> "Venda Fechada"; "not_interested" -> "Sem Interesse"; else -> "Tirar da régua" }
        AlertDialog(onDismissRequest = { if (!state.busy) followUpConfirm = null },
            title = { Text("Confirmar $label?") },
            text = { Text(if (removing) "As próximas etapas de ${task.customerName} serão canceladas. Esta ação não registra um resultado de venda."
                else "Este resultado será registrado no follow-up de ${task.customerName}.") },
            confirmButton = { TextButton(onClick = {
                if (!state.busy && !state.privateConversation && !state.conversationLoading) {
                    followUpConfirm = null
                    if (removing) vm.removeFromRoster() else vm.endFollowUp(outcome)
                }
            }, enabled = !state.busy && !state.privateConversation && !state.conversationLoading) { Text("Confirmar") } },
            dismissButton = { TextButton(onClick = { followUpConfirm = null }, enabled = !state.busy) { Text("Cancelar") } })
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().border(1.dp, colors.outlineVariant, RoundedCornerShape(18.dp))
        .background(colors.surface, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        content()
    }
}
