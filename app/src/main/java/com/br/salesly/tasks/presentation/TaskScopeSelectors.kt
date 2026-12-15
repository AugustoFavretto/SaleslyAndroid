package com.br.salesly.tasks.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun TaskScopeSelectors(state: TasksState, role: String, userName: String, companyName: String, vm: TasksViewModel) {
    var scopeOpen by remember { mutableStateOf(false) }
    var companyOpen by remember { mutableStateOf(false) }
    var search by remember(scopeOpen, companyOpen) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (role == "master") {
            OutlinedButton(onClick = { vm.loadCompanies(); companyOpen = true }, enabled = !state.tenantLoading) {
                Text(if (state.tenantLoading) "Trocando empresa…" else state.companies.firstOrNull { it.id == state.tenantId }?.name ?: companyName)
                Text("  ▾")
            }
        }
        OutlinedButton(onClick = { scopeOpen = true }, enabled = !state.tenantLoading) {
            Text(when (state.scopeSelection) {
                "mine" -> "Minhas tarefas"
                "team" -> "Todo o time"
                else -> state.consultants.firstOrNull { it.id == state.scopeSelection }?.name ?: "Consultor"
            })
            Text("  ▾")
        }
        if (state.tenantLoading) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.selectorError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
    if (scopeOpen) AlertDialog(onDismissRequest = { scopeOpen = false },
        title = { Text("Tarefas de") },
        text = {
            Column {
                OutlinedTextField(search, { search = it }, label = { Text("Buscar consultor") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item { SelectorRow("Minhas tarefas", state.scopeSelection == "mine") { vm.selectScope("mine"); scopeOpen = false } }
                    item { SelectorRow("Todo o time", state.scopeSelection == "team") { vm.selectScope("team"); scopeOpen = false } }
                    items(state.consultants.filter { it.name.contains(search, ignoreCase = true) }, key = { it.id }) { consultant ->
                        SelectorRow(consultant.name, state.scopeSelection == consultant.id,
                            "${consultant.tasksOverdue} atrasadas · ${consultant.activeCustomers} clientes") {
                            vm.selectScope(consultant.id); scopeOpen = false
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { scopeOpen = false }) { Text("Fechar") } })
    if (companyOpen) AlertDialog(onDismissRequest = { companyOpen = false },
        title = { Text("Selecionar empresa") },
        text = {
            Column {
                OutlinedTextField(search, { search = it }, label = { Text("Buscar empresa") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(state.companies.filter { it.name.contains(search, ignoreCase = true) }, key = { it.id }) { company ->
                        SelectorRow(company.name, state.tenantId == company.id) {
                            companyOpen = false; vm.switchTenant(company.id)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { companyOpen = false }) { Text("Fechar") } })
}

@Composable
private fun SelectorRow(label: String, selected: Boolean, detail: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            detail?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }
        if (selected) Text("✓", color = MaterialTheme.colorScheme.primary)
    }
}
