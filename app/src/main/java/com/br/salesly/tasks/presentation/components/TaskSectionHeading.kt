package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun TaskSectionHeading(title: String, trailing: String, onTrailing: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (onTrailing == null) Text(trailing, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else TextButton(onClick = onTrailing, modifier = Modifier.heightIn(min = 48.dp)) { Text(trailing, color = SaleslyGreen) }
    }
}
