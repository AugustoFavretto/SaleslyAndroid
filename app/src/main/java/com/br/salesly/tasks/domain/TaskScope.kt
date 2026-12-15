package com.br.salesly.tasks.domain

internal data class TaskScope(val role: String, val selection: String = "mine") {
    val query: String get() = when {
        selection == "mine" -> "&scope=mine"
        selection == "team" && role == "empresa" -> "&scope=team"
        selection == "team" -> ""
        role == "empresa" -> "&scope=team&consultantId=${java.net.URLEncoder.encode(selection, "UTF-8")}"
        else -> "&consultantId=${java.net.URLEncoder.encode(selection, "UTF-8")}"
    }
}

internal data class ConsultantSummary(val id: String, val name: String, val tasksOverdue: Int, val activeCustomers: Int)
internal data class TenantOption(val id: String, val name: String)
