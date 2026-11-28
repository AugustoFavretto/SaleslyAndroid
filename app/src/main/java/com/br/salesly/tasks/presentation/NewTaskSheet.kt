package com.br.salesly.tasks.presentation

import com.br.salesly.tasks.presentation.components.*

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.TaskCustomerOption
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewTaskSheet(state: TasksState, vm: TasksViewModel, onDismiss: () -> Unit) {
    var personal by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf<TaskCustomerOption?>(null) }
    var reason by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var time by remember { mutableStateOf("09:00") }
    var timeConfirmed by remember { mutableStateOf(true) }
    var invalid by remember { mutableStateOf(false) }
    val initialVersion = remember { state.createVersion }
    LaunchedEffect(Unit) { vm.searchCustomers("") }
    LaunchedEffect(state.createVersion) { if (state.createVersion != initialVersion) onDismiss() }
    ModalBottomSheet(onDismissRequest = { if (!state.busy) onDismiss() }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(0.9f).verticalScroll(rememberScrollState()).imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Nova tarefa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Cliente", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !personal, onClick = { personal = false; vm.searchCustomers(search) },
                    label = { Text("Cliente") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = personal, onClick = { personal = true; customer = null; search = "" },
                    label = { Text("Tarefa pessoal") }, modifier = Modifier.heightIn(min = 48.dp))
            }
            if (!personal) {
                OutlinedTextField(search, { search = it; customer = null; vm.searchCustomers(it) },
                    label = { Text("Buscar cliente") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                customer?.let { selected ->
                    Text("Selecionado: ${selected.name}", color = SaleslyGreen, style = MaterialTheme.typography.bodyMedium)
                } ?: run {
                    if (state.customerSearchLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
                    state.customerSearchError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (!state.customerSearchLoading && state.customerOptions.isEmpty() && state.customerSearchError == null)
                        Text("Nenhum cliente encontrado", style = MaterialTheme.typography.bodySmall)
                    state.customerOptions.forEach { option ->
                        Column(Modifier.fillMaxWidth().clickable { customer = option; search = option.name }
                            .heightIn(min = 48.dp).padding(vertical = 8.dp)) {
                            Text(option.name, fontWeight = FontWeight.Medium)
                            val subtitle = listOfNotNull(option.phone, option.company).joinToString(" · ")
                            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            OutlinedTextField(reason, { reason = it }, label = { Text("Descrição da tarefa") }, minLines = 2,
                modifier = Modifier.fillMaxWidth())
            OutlinedTextField(date, { date = it }, label = { Text("Data (AAAA-MM-DD)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Horário confirmado", modifier = Modifier.weight(1f))
                Switch(checked = timeConfirmed, onCheckedChange = { timeConfirmed = it })
            }
            if (timeConfirmed) OutlinedTextField(time, { time = it }, label = { Text("Hora (HH:mm)") }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            if (invalid) Text("Selecione um cliente ou tarefa pessoal e confira descrição, data e hora.",
                color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            state.createError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                val dueAt = runCatching {
                    LocalDateTime.parse("${date}T${if (timeConfirmed) time else "12:00"}")
                        .atZone(ZoneId.systemDefault()).toInstant().toString()
                }.getOrNull()
                invalid = (!personal && customer == null) || reason.trim().length < 5 || dueAt == null
                if (!invalid && dueAt != null) vm.createTask(reason, dueAt, timeConfirmed, customer?.id)
            }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (state.busy) "Criando…" else "Criar tarefa")
            }
        }
    }
}
