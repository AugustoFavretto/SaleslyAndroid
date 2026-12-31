package com.br.salesly.tasks.presentation

import com.br.salesly.tasks.domain.TaskCounts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

import com.br.salesly.tasks.presentation.components.*
import com.br.salesly.salete.presentation.SaleteScreen
import com.br.salesly.salete.presentation.SaleteViewModel
@Composable
internal fun NativeTasksScreen(
    viewModel: TasksViewModel,
    saleteViewModel: SaleteViewModel,
    selectedSection: String,
    onSelectSection: (String) -> Unit,
    onCloseSalete: () -> Unit,
    creatingTask: Boolean,
    onCreatingTaskChanged: (Boolean) -> Unit,
    userName: String,
    companyName: String,
    role: String,
    consultantId: String,
    onWeb: (String) -> Unit,
    onExternal: (String) -> Unit,
    onLogout: () -> Unit,
    darkTheme: Boolean = false
) {
    val state by viewModel.state.collectAsState()
    val navController = rememberNavController()
    var moreOpen by remember { mutableStateOf(false) }
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val feedback = state.feedback
    LaunchedEffect(selectedSection, creatingTask) {
        if (selectedSection == "salete" || creatingTask) moreOpen = false
    }
    LaunchedEffect(feedback?.id) {
        if (feedback != null) {
            delay(4000)
            viewModel.clearFeedback(feedback.id)
        }
    }
    LaunchedEffect(state.selected?.id) {
        val id = state.selected?.id
        if (id == null) navController.popBackStack("list", false)
        else navController.navigate("detail/$id") {
            popUpTo("list")
            launchSingleTop = true
        }
    }
    SaleslyTasksTheme(darkTheme) {
      Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!keyboardVisible && selectedSection != "salete") {
                    TasksBottomBar(
                        onTasks = { onSelectSection("tasks"); if (state.selected != null) viewModel.openList() else viewModel.refresh() },
                        onScheduled = { onWeb("/app/scheduled-messages") },
                        onSalete = { onSelectSection("salete") },
                        onMore = { moreOpen = true },
                        selected = "tasks"
                    )
                }
            }
        ) { insets ->
          Box(Modifier.fillMaxSize().padding(insets)) {
            NavHost(navController, startDestination = "list", modifier = Modifier.fillMaxSize()) {
                composable("list") {
                    TaskListContent(state, viewModel, userName, companyName, role, onWeb, onExternal,
                        creatingTask, onCreatingTaskChanged)
                }
                composable("detail/{id}") {
                    Column {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = viewModel::openList, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Voltar para tarefas")
                            }
                            Text("Detalhe da tarefa", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        }
                        if (state.selected == null) {
                            if (state.loading) CircularProgressIndicator(Modifier.padding(24.dp))
                            state.error?.let { ErrorRow(it) { viewModel.openDetail(navController.currentBackStackEntry?.arguments?.getString("id").orEmpty()) } }
                        } else TaskDetailContent(state, viewModel, onExternal)
                    }
                }
            }
            if (feedback != null) TaskFeedbackToast(feedback, Modifier.align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
          }
        }
        if (selectedSection == "salete") SaleteScreen(saleteViewModel, onCloseSalete)
        if (moreOpen) TasksMoreSheet(role, consultantId, userName, onDismiss = { moreOpen = false }, onNavigate = { path ->
            moreOpen = false
            if (path == "/app/tasks") { onSelectSection("tasks"); viewModel.openList() } else onWeb(path)
        }, onLogout = { moreOpen = false; onLogout() })
      }
    }
}
