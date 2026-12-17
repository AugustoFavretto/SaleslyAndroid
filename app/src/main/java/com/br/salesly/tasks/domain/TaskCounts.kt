package com.br.salesly.tasks.domain

internal data class TaskCounts(val today: Int, val overdue: Int, val all: Int, val done: Int, val noDate: Int = 0)
