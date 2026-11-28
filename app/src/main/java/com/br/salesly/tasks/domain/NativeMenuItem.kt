package com.br.salesly.tasks.domain


/** Mirrors DashboardSidebar's route order and exact role gates for the native task roles. */
internal data class NativeMenuItem(val label: String, val path: String, val section: String = "principal")
