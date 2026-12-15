package com.br.salesly.tasks.domain

internal data class TaskCustomerGroup(
    val id: String,
    val name: String,
    val tasks: List<TaskItem>
)

/** Preserve the API order of both customers and tasks, as the web list does. */
internal fun groupTasksByCustomer(tasks: List<TaskItem>, byConsultant: Boolean = false): List<TaskCustomerGroup> {
    val grouped = linkedMapOf<String, MutableList<TaskItem>>()
    tasks.forEach { task ->
        val customer = task.customerId ?: "personal"
        val key = if (byConsultant) "${task.consultantId}:$customer" else customer
        grouped.getOrPut(key) { mutableListOf() }.add(task)
    }
    return grouped.map { (id, items) ->
        TaskCustomerGroup(
            id = items.first().customerId ?: "personal",
            name = if (items.first().customerId == null) "Tarefas pessoais" else items.first().customerName.ifBlank { "Cliente" },
            tasks = items
        )
    }
}
