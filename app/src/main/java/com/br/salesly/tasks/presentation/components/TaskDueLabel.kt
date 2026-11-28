package com.br.salesly.tasks.presentation.components

import com.br.salesly.tasks.domain.TaskItem

import java.time.ZoneId
import java.time.Instant
import java.time.format.DateTimeFormatter

internal fun dueLabel(task: TaskItem): String {
    if (!task.dateConfirmed) return "Data a confirmar"
    return runCatching {
        val due = Instant.parse(task.dueAt).atZone(ZoneId.systemDefault())
        due.format(DateTimeFormatter.ofPattern(if (task.timeConfirmed) "dd/MM/yyyy 'às' HH:mm" else "dd/MM/yyyy"))
    }.getOrDefault(task.dueAt)
}
