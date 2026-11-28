package com.br.salesly.tasks.domain

internal data class TaskPage(val items: List<TaskItem>, val page: Int, val totalPages: Int)
