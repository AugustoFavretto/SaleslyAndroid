package com.br.salesly.tasks.domain

internal data class TaskCustomerGroup(
    val id: String,
    val name: String,
    val tasks: List<TaskItem>
)

/** Preserve the API order of both customers and tasks, as the web list does. */
internal fun groupTasksByCustomer(tasks: List<TaskItem>): List<TaskCustomerGroup> {
    val grouped = linkedMapOf<String, MutableList<TaskItem>>()
    tasks.forEach { task -> grouped.getOrPut(task.customerId ?: "personal") { mutableListOf() }.add(task) }
    return grouped.map { (id, items) ->
        TaskCustomerGroup(
            id = id,
            name = if (id == "personal") "Tarefas pessoais" else items.first().customerName.ifBlank { "Cliente" },
            tasks = items
        )
    }
}
