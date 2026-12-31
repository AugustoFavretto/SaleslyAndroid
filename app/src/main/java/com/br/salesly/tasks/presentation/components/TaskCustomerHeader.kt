package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.TaskCustomerGroup

@Composable
internal fun TaskCustomerHeader(group: TaskCustomerGroup, onCustomer: (String) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 66.dp)
                .then(if (group.id != "personal") Modifier.clickable { onCustomer(group.id) } else Modifier)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.PersonOutline, contentDescription = null, tint = SaleslyGreen)
            Column(Modifier.weight(1f)) {
                Text(group.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(if (group.id == "personal") "Tarefas sem cliente" else "Ver cliente",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (group.id == "personal") MaterialTheme.colorScheme.onSurfaceVariant else SaleslyGreen)
            }
            Text("${group.tasks.size} ${if (group.tasks.size == 1) "tarefa" else "tarefas"}",
                style = MaterialTheme.typography.labelMedium, color = SaleslyGreen,
                maxLines = 1)
        }
    }
}
