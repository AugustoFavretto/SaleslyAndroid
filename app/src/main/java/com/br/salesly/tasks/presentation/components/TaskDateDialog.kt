package com.br.salesly.tasks.presentation.components


import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.ZoneId

@Composable internal fun TaskDateDialog(title: String, requireReason: Boolean, onDismiss: () -> Unit,
                                    onConfirm: (String, String, Boolean) -> Unit) {
    var reason by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var valid by remember { mutableStateOf(true) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (requireReason) OutlinedTextField(reason, { reason = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(date, { date = it }, label = { Text("Data (AAAA-MM-DD)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(time, { time = it }, label = { Text("Hora (HH:mm), opcional") }, modifier = Modifier.fillMaxWidth())
            if (!valid) Text("Confira descrição, data e hora.", color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(onClick = {
        val iso = runCatching { LocalDateTime.parse("${date}T${time.ifBlank { "12:00" }}").atZone(ZoneId.systemDefault()).toInstant().toString() }.getOrNull()
        valid = iso != null && (!requireReason || reason.trim().length >= 5)
        if (valid && iso != null) onConfirm(reason, iso, time.isNotBlank())
    }) { Text("Salvar") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } })
}
