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
internal fun TaskListContent(state: TasksState, vm: TasksViewModel, userName: String, companyName: String, role: String,
    onWeb: (String) -> Unit, onExternal: (String) -> Unit, creating: Boolean, onCreatingChanged: (Boolean) -> Unit) {
    var settings by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    val requestToggle: (TaskItem) -> Unit = { task ->
        if (task.consultantId != state.myConsultantId) onWeb("${if (role == "empresa") "/app/team-home/tasks" else "/app/tasks"}/${java.net.URLEncoder.encode(task.id, "UTF-8")}")
        else vm.toggleTaskFromList(task)
    }
    val openTask: (String) -> Unit = { id ->
        val task = state.items.firstOrNull { it.id == id } ?: state.overduePreview.firstOrNull { it.id == id }
        if (task != null && task.consultantId != state.myConsultantId)
            onWeb("${if (role == "empresa") "/app/team-home/tasks" else "/app/tasks"}/${java.net.URLEncoder.encode(id, "UTF-8")}")
        else vm.openDetail(id)
    }
    val visible = remember(state.items, search) {
        if (search.isBlank()) state.items else state.items.filter {
            it.reason.contains(search, ignoreCase = true) || it.customerName.contains(search, ignoreCase = true)
        }
    }
    val byConsultant = state.scopeSelection == "team"
    val groups = remember(visible, byConsultant, state.consultants) { groupTasksByCustomer(visible, byConsultant).map { group ->
        if (!byConsultant) group else group.copy(name = "${state.consultants.firstOrNull { it.id == group.tasks.first().consultantId }?.name ?: "Consultor"} · ${group.name}")
    } }
    val overdueGroups = remember(state.overduePreview, byConsultant, state.consultants) { groupTasksByCustomer(state.overduePreview, byConsultant).map { group ->
        if (!byConsultant) group else group.copy(name = "${state.consultants.firstOrNull { it.id == group.tasks.first().consultantId }?.name ?: "Consultor"} · ${group.name}")
    } }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Box(Modifier.fillMaxSize()) {
        PullToRefreshBox(isRefreshing = state.refreshing, onRefresh = vm::refreshFromSwipe, modifier = Modifier.fillMaxSize()) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp)) {
                item { ListBlock { TasksBrandHeader(userName) } }
                item { ListBlock { TasksTitleBar(if (state.tenantLoading) "Carregando empresa…" else companyName, searching, onSearch = { searching = !searching; if (!searching) search = "" }, onSettings = { settings = true }) } }
                if (role == "empresa" || role == "master") item { ListBlock {
                    TaskScopeSelectors(state, role, userName, companyName, vm)
                } }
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
                        stickyHeader(key = "customer-${group.tasks.first().consultantId}-${group.id}") {
                            TaskCustomerHeader(group) { id -> onWeb("/app/customers/$id") }
                        }
                        item(key = "group-${group.tasks.first().consultantId}-${group.id}") {
                            TaskGroupCard(group, modifier = Modifier.padding(bottom = 12.dp), onWhatsApp = onExternal,
                                onToggle = requestToggle, onTask = openTask)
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
                            stickyHeader(key = "overdue-customer-${group.tasks.first().consultantId}-${group.id}") {
                                TaskCustomerHeader(group) { id -> onWeb("/app/customers/$id") }
                            }
                            item(key = "overdue-group-${group.tasks.first().consultantId}-${group.id}") {
                                TaskGroupCard(group, modifier = Modifier.padding(bottom = 12.dp), onWhatsApp = onExternal,
                                    onToggle = requestToggle, onTask = openTask)
                            }
                        }
                    }
                    if (visible.isEmpty() && state.overduePreview.isEmpty() && !state.loading && state.error == null)
                        item { ListBlock { Text(if (state.selectedDate == null) "Nenhuma tarefa neste filtro" else "Nenhuma tarefa nesta data", modifier = Modifier.padding(vertical = 32.dp)) } }
                }
            }
        }
        if (!keyboardVisible) {
            FloatingActionButton(onClick = { vm.beginCreate(); onCreatingChanged(true) }, shape = CircleShape, containerColor = SaleslyGreen, contentColor = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).size(56.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Criar tarefa", modifier = Modifier.size(32.dp))
            }
        }
    }
    if (settings) TasksFilterSheet(state, vm, onDismiss = { settings = false })
    if (creating) NewTaskSheet(state, vm, onDismiss = { onCreatingChanged(false) })
}

@Composable
private fun ListBlock(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp)) { content() }
}
