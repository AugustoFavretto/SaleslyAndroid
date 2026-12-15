package com.br.salesly.tasks.presentation

import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.tasks.domain.TaskCounts
import com.br.salesly.tasks.domain.TaskCustomerOption
import com.br.salesly.tasks.domain.ConsultantSummary
import com.br.salesly.tasks.domain.TenantOption
import java.time.LocalDate

internal data class TasksState(
    val items: List<TaskItem> = emptyList(), val counts: TaskCounts? = null,
    val overduePreview: List<TaskItem> = emptyList(),
    val filter: String = "hoje", val followUp: String = "all", val completed: Boolean = false,
    val selectedDate: LocalDate? = null,
    val page: Int = 0, val totalPages: Int = 1, val selected: TaskItem? = null,
    val others: List<TaskItem> = emptyList(), val loading: Boolean = false, val refreshing: Boolean = false,
    val error: String? = null, val busy: Boolean = false, val draft: String = "",
    val suggestionText: String? = null,
    val customerOptions: List<TaskCustomerOption> = emptyList(),
    val customerSearchLoading: Boolean = false, val customerSearchError: String? = null,
    val createError: String? = null, val createVersion: Int = 0,
    val confirmation: Boolean = false, val myConsultantId: String = "",
    val messages: List<Pair<String, String>> = emptyList(), val conversationError: String? = null,
    val privateConversation: Boolean = false, val conversationLoading: Boolean = false,
    val aiEnabled: Boolean? = null, val aiTrackingBusy: Boolean = false,
    val activities: List<Pair<String, String>> = emptyList(), val responseSeconds: Int? = null,
    val showActivities: Boolean = false, val othersPage: Int = 0, val othersTotalPages: Int = 1,
    val othersLoading: Boolean = false, val othersError: String? = null,
    val consultantName: String? = null, val consultantNameError: String? = null,
    val feedback: TaskFeedback? = null, val followUpPendingAction: String? = null,
    val scopeSelection: String = "mine", val consultants: List<ConsultantSummary> = emptyList(),
    val companies: List<TenantOption> = emptyList(), val tenantId: String = "",
    val tenantLoading: Boolean = false, val selectorError: String? = null
)
