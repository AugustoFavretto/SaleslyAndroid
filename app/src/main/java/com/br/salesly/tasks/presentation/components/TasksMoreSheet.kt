package com.br.salesly.tasks.presentation.components

import com.br.salesly.tasks.domain.NativeTaskMenu
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration

internal fun menuIcon(path: String): ImageVector = when (path) {
    "/app/tasks" -> Icons.Outlined.Home
    "/app/customers", "/app/consultants" -> Icons.Outlined.PeopleOutline
    "/app/suggestions", "/app/auto-attendance" -> Icons.Outlined.AutoAwesome
    "/app/scheduled-messages" -> Icons.Outlined.Schedule
    "/app/follow-up-cadence" -> Icons.Outlined.Repeat
    "/app/metrics" -> Icons.Outlined.BarChart
    "/app/company" -> Icons.Outlined.Business
    "/app/subscriptions-admin" -> Icons.Outlined.CreditCard
    else -> Icons.Outlined.Settings
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TasksMoreSheet(role: String, consultantId: String, name: String, onDismiss: () -> Unit, onNavigate: (String) -> Unit, onLogout: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.9f
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight).verticalScroll(rememberScrollState())) {
        Text("Mais no Salesly", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        val grouped = NativeTaskMenu.items(role, consultantId).groupBy { it.section }
        grouped.forEach { (section, items) ->
            if (section != "principal") {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(section.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
            }
            items.forEach { item ->
                Row(Modifier.fillMaxWidth().clickable { onNavigate(item.path) }.heightIn(min = 52.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(menuIcon(item.path), contentDescription = null, tint = SaleslyGreen)
                    Spacer(Modifier.width(16.dp))
                    Text(item.label, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 12.dp))
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = onLogout, modifier = Modifier.heightIn(min = 48.dp)) { Icon(Icons.AutoMirrored.Outlined.Logout, null); Spacer(Modifier.width(6.dp)); Text("Sair") }
        }
        }
    }
}
