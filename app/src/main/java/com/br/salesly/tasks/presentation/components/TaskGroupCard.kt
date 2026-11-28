package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.TaskCustomerGroup
import com.br.salesly.tasks.domain.TaskItem

@Composable
internal fun TaskGroupCard(group: TaskCustomerGroup, modifier: Modifier = Modifier,
    onWhatsApp: (String) -> Unit = {}, onToggle: (TaskItem) -> Unit, onTask: (String) -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, Color(0xFFC8E5D6))
    ) {
        Column {
            group.tasks.forEachIndexed { index, task ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SaleslyTaskCard(task, grouped = true, onWhatsApp = onWhatsApp,
                    onToggle = { onToggle(task) }) { onTask(task.id) }
            }
        }
    }
}
