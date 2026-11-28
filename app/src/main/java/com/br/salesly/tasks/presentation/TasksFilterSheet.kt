package com.br.salesly.tasks.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksFilterSheet(state: TasksState, vm: TasksViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.9f
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Exibição das tarefas", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Follow-up", style = MaterialTheme.typography.titleMedium)
            listOf("all" to "Todas", "without" to "Sem follow-up", "only" to "Somente follow-up").forEach { (key, label) ->
                FilterChip(selected = state.followUp == key, onClick = { vm.setFollowUp(key) }, label = { Text(label) }, modifier = Modifier.heightIn(min = 48.dp))
            }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar concluídas", modifier = Modifier.weight(1f))
                Switch(checked = state.completed, onCheckedChange = vm::setCompleted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mostrar atividades", modifier = Modifier.weight(1f))
                Switch(checked = state.showActivities, onCheckedChange = vm::setActivities)
            }
            Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Aplicar") }
        }
    }
}
