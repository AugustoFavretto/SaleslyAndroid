package com.br.salesly

import com.br.salesly.tasks.presentation.components.*

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.br.salesly.tasks.domain.TaskCounts
import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.tasks.domain.groupTasksByCustomer
import com.br.salesly.tasks.presentation.*
import java.time.Instant

/** Instrumentation-only fixture for checking compact widths, font scale and dark mode. */
class TaskLayoutPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkTheme = intent.getBooleanExtra("dark_theme", false)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT) { darkTheme }
        )
        val today = Instant.now().toString()
        val yesterday = Instant.now().minusSeconds(172800).toString()
        fun task(id: String, reason: String, customer: String, due: String) = TaskItem(
            id, "customer-$id", customer, "consultant-1", reason, due, due,
            true, true, "pending", "alta", "whatsapp", null, false, null, "Em negociação", null, null, false
        )
        val todayTasks = listOf(task("1", "Retomar proposta", "Kauê Costa", today),
            task("2", "Confirmar reunião com cliente", "Mariana Costa", today))
        val overdue = listOf(task("3", "Enviar orçamento", "Carlos Oliveira", yesterday))
        setContent {
            var moreOpen by remember { mutableStateOf(false) }
            SaleslyTasksTheme(darkTheme = darkTheme) {
                Scaffold(modifier = Modifier.background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.systemBars),
                    bottomBar = { TasksBottomBar({}, {}, {}, { moreOpen = true }) },
                    floatingActionButton = { FloatingActionButton(onClick = {}, shape = CircleShape, containerColor = SaleslyGreen) { Text("+") } }) { padding ->
                    LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { TasksBrandHeader("Augusto Favretto") }
                        item { TasksTitleBar("Consultoria", false, {}, {}) }
                        item { TasksWeekStrip(java.time.LocalDate.now(), {}) }
                        item { TaskCountTabs(TaskCounts(2, 15, 22, 5), "hoje", false, {}) }
                        item { TaskSectionHeading("Hoje", "2 tarefas") }
                        groupTasksByCustomer(todayTasks).forEach { group ->
                            item { TaskCustomerHeader(group) {} }
                            item { TaskGroupCard(group, onToggle = {}) {} }
                        }
                        item { TaskSectionHeading("Pendências anteriores", "Ver todas", {}) }
                        groupTasksByCustomer(overdue).forEach { group ->
                            item { TaskCustomerHeader(group) {} }
                            item { TaskGroupCard(group, onToggle = {}) {} }
                        }
                    }
                }
                if (moreOpen) TasksMoreSheet("gestor", "consultant-1", "Augusto Favretto", { moreOpen = false }, {}, {})
            }
        }
    }
}
