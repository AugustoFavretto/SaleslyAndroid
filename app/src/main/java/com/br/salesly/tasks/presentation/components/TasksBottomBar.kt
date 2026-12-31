package com.br.salesly.tasks.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

@Composable
internal fun TasksBottomBar(onTasks: () -> Unit, onScheduled: () -> Unit, onSalete: () -> Unit, onMore: () -> Unit, selected: String = "tasks") {
    Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
        NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0)) {
            NavigationBarItem(selected == "tasks", onTasks, icon = { Icon(Icons.Outlined.CheckBox, null) }, label = { Text("Tarefas") },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = SaleslyGreen, selectedTextColor = SaleslyGreen,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer))
            NavigationBarItem(selected == "scheduled", onScheduled, icon = { Icon(Icons.Outlined.CalendarMonth, null) }, label = { Text("Agendadas") },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = SaleslyGreen, selectedTextColor = SaleslyGreen,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer))
            NavigationBarItem(selected == "salete", onSalete, icon = { Icon(Icons.Outlined.AutoAwesome, null) }, label = { Text("Salete") },
                colors = NavigationBarItemDefaults.colors(selectedIconColor = SaleslyGreen, selectedTextColor = SaleslyGreen,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer))
            NavigationBarItem(false, onMore, icon = { Icon(Icons.Outlined.MoreHoriz, null) }, label = { Text("Mais") })
        }
    }
}
