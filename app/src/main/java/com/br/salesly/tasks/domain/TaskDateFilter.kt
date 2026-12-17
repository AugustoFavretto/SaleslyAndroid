package com.br.salesly.tasks.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun TaskItem.isDueOn(date: LocalDate, zone: ZoneId): Boolean =
    (hasDueDate == true) && runCatching {
        Instant.parse(dueAt).atZone(zone).toLocalDate() == date
    }.getOrDefault(false)
