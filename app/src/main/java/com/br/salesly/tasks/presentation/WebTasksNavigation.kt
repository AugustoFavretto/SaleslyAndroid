package com.br.salesly.tasks.presentation

import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import com.br.salesly.tasks.presentation.components.SaleslyTasksTheme
import com.br.salesly.tasks.presentation.components.TasksBottomBar
import com.br.salesly.tasks.presentation.components.TasksMoreSheet

/** The same native navigation remains available while an authenticated web page is visible. */
@Composable
internal fun WebTasksNavigation(
    path: String,
    role: String,
    consultantId: String,
    userName: String,
    moreOpen: Boolean,
    onTasks: () -> Unit,
    onScheduled: () -> Unit,
    onSalete: () -> Unit,
    onMore: () -> Unit,
    onDismissMore: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    darkTheme: Boolean = false
) {
    SaleslyTasksTheme(darkTheme) {
        if (WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
            TasksBottomBar(
                selected = when {
                    path.startsWith("/app/tasks") -> "tasks"
                    path.startsWith("/app/scheduled-messages") -> "scheduled"
                    else -> ""
                },
                onTasks = onTasks,
                onScheduled = onScheduled,
                onSalete = onSalete,
                onMore = onMore
            )
        }
        if (moreOpen) TasksMoreSheet(role, consultantId, userName, onDismissMore, onNavigate, onLogout)
    }
}
