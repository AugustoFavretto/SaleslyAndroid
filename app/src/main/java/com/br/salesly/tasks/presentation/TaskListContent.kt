package com.br.salesly.tasks.presentation

import com.br.salesly.tasks.domain.groupTasksByCustomer
import com.br.salesly.tasks.domain.TaskItem

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

import com.br.salesly.tasks.presentation.components.*
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun TaskListContent(state: TasksState, vm: TasksViewModel, userName: String, companyName: String,
    onWeb: (String) -> Unit, onExternal: (String) -> Unit) {
    var creating by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var confirmTask by remember { mutableStateOf<TaskItem?>(null) }
    val requestToggle: (TaskItem) -> Unit = { task ->
        if (!task.done && task.consultantId != state.myConsultantId) confirmTask = task
        else vm.toggleTaskFromList(task)
    }
    val visible = remember(state.items, search) {
        if (search.isBlank()) state.items else state.items.filter {
            it.reason.contains(search, ignoreCase = true) || it.customerName.contains(search, ignoreCase = true)
        }
    }
    val groups = remember(visible) { groupTasksByCustomer(visible) }
    val overdueGroups = remember(state.overduePreview) { groupTasksByCustomer(state.overduePreview) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = vm::refreshFromSwipe, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp)) {
                item { ListBlock { TasksBrandHeader(userName) } }
                item { ListBlock { TasksTitleBar(companyName, searching, onSearch = { searching = !searching; if (!searching) search = "" }, onSettings = { settings = true }) } }
                if (searching) item {
                    ListBlock { OutlinedTextField(search, { search = it }, label = { Text("Buscar nas tarefas carregadas") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                }
                item { ListBlock { TasksWeekStrip(state.selectedDate ?: LocalDate.now().takeIf { state.filter == "hoje" && !state.completed }, vm::selectDate) } }
                item { ListBlock { TaskCountTabs(state.counts, if (state.selectedDate == null) state.filter else "", state.completed, vm::setFilter) } }
                if (state.completed) item { ListBlock { Text("Concluídas", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) } }
                if (state.error != null) item { ListBlock { ErrorRow(state.error, vm::refresh) } }
                if (state.loading && !state.refreshing && state.items.isEmpty()) item { ListBlock { Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } } }
                if (state.showActivities) {
                    item { ListBlock { Text("Atividades", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) } }
                    state.responseSeconds?.let { seconds -> item { ListBlock { Text("Tempo médio de resposta: ${seconds / 60} min") } } }
                    items(state.activities) { (description, date) -> ListBlock { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(14.dp)) { Text(description); Text(date.take(16)) } } } }
                } else {
                    if (state.selectedDate != null && !searching) {
                        val heading = state.selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))).replaceFirstChar { it.uppercase() }
                        item { ListBlock { TaskSectionHeading(heading, "${visible.size} ${if (visible.size == 1) "tarefa" else "tarefas"}") } }
                    } else if (state.filter == "hoje" && !state.completed && !searching) {
                        val heading = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", Locale.forLanguageTag("pt-BR"))).replaceFirstChar { it.uppercase() }
                        val todayCount = state.counts?.today ?: visible.size
                        item { ListBlock { TaskSectionHeading(heading, "$todayCount ${if (todayCount == 1) "tarefa" else "tarefas"}") } }
                    }
                    groups.forEach { group ->
                        stickyHeader(key = "customer-${group.id}") {
                            TaskCustomerHeader(group) { id -> onWeb("/app/customers/$id") }
                        }
                        item(key = "group-${group.id}") {
                            TaskGroupCard(group, modifier = Modifier.padding(bottom = 12.dp), onWhatsApp = onExternal,
                                onToggle = requestToggle, onTask = vm::openDetail)
                        }
                    }
                    if (state.page < state.totalPages) item { ListBlock {
                        OutlinedButton(onClick = vm::loadNext, enabled = !state.loading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(if (state.loading) "Carregando…" else "Carregar mais") }
                    }
                    }
                    if (state.selectedDate == null && state.filter == "hoje" && !state.completed && !searching && state.overduePreview.isNotEmpty()) {
                        stickyHeader(key = "overdue-section") {
                            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.padding(bottom = 12.dp)) {
                                TaskSectionHeading("Pendências anteriores", "Ver todas") { vm.setFilter("atrasados") }
                            }
                        }
                        overdueGroups.forEach { group ->
                            stickyHeader(key = "overdue-customer-${group.id}") {
                                TaskCustomerHeader(group) { id -> onWeb("/app/customers/$id") }
                            }
                            item(key = "overdue-group-${group.id}") {
                                TaskGroupCard(group, modifier = Modifier.padding(bottom = 12.dp), onWhatsApp = onExternal,
                                    onToggle = requestToggle, onTask = vm::openDetail)
                            }
                        }
                    }
                    if (visible.isEmpty() && state.overduePreview.isEmpty() && !state.loading && state.error == null)
                        item { ListBlock { Text(if (state.selectedDate == null) "Nenhuma tarefa neste filtro" else "Nenhuma tarefa nesta data", modifier = Modifier.padding(vertical = 32.dp)) } }
                }
            }
        }
        if (!keyboardVisible) {
            FloatingActionButton(onClick = { vm.beginCreate(); creating = true }, shape = CircleShape, containerColor = SaleslyGreen, contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(56.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Criar tarefa", modifier = Modifier.size(32.dp))
            }
        }
    }
    confirmTask?.let { task ->
        AlertDialog(onDismissRequest = { confirmTask = null },
            title = { Text("Concluir tarefa de outro consultor?") },
            text = { Text("Você está concluindo uma tarefa atribuída a outro consultor: ${task.reason}") },
            confirmButton = { TextButton(onClick = {
                confirmTask = null
                vm.toggleTaskFromList(task, confirmedOtherConsultant = true)
            }) { Text("Concluir tarefa") } },
            dismissButton = { TextButton(onClick = { confirmTask = null }) { Text("Cancelar") } })
    }
    if (settings) TasksFilterSheet(state, vm, onDismiss = { settings = false })
    if (creating) NewTaskSheet(state, vm, onDismiss = { creating = false })
}

@Composable
private fun ListBlock(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) { content() }
}
