package com.br.salesly.tasks.data

internal class TaskHttpException(val status: Int, message: String): Exception(message)

/** Uses the existing app's published API origin and the existing bearer/refresh contracts. */
