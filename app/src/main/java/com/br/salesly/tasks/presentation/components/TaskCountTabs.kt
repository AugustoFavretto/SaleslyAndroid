package com.br.salesly.tasks.presentation.components

import com.br.salesly.tasks.domain.TaskCounts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun TaskCountTabs(counts: TaskCounts?, selected: String, completed: Boolean, onSelect: (String) -> Unit) {
    val tabs = listOf(Triple("hoje", "Hoje", counts?.today), Triple("sem_data", "Sem data", counts?.noDate), Triple("atrasados", "Atrasadas", counts?.overdue), Triple("todas", "Todas", counts?.all))
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.Bottom) {
        tabs.forEachIndexed { index, (key, label, count) ->
            val active = selected == key && !completed
            Column(Modifier.weight(1f).clickable { onSelect(key) }.heightIn(min = 48.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                Text("$label ${count ?: "—"}", maxLines = 2, style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (active) MaterialTheme.colorScheme.onBackground else if (key == "atrasados") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)).background(if (active) SaleslyGreen else Color.Transparent))
            }
            if (index < tabs.lastIndex) VerticalDivider(Modifier.height(24.dp).padding(bottom = 9.dp), color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}
