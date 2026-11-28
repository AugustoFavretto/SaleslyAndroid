package com.br.salesly.tasks.domain

/** Restores a failed optimistic mutation at its original API position. */
internal fun restoreTaskInOrder(
    current: List<TaskItem>,
    task: TaskItem,
    apiOrder: Map<String, Int>
): List<TaskItem> {
    if (current.any { it.id == task.id }) return current
    val position = apiOrder[task.id] ?: return current
    val insertion = current.indexOfFirst { (apiOrder[it.id] ?: Int.MAX_VALUE) > position }
        .takeIf { it >= 0 } ?: current.size
    return current.toMutableList().apply { add(insertion, task) }
}
