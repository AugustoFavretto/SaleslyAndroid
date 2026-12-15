package com.br.salesly.tasks.presentation

import com.br.salesly.tasks.data.TaskRepository
import com.br.salesly.tasks.data.TaskHttpException
import com.br.salesly.tasks.domain.TaskItem
import com.br.salesly.tasks.domain.TaskCounts
import com.br.salesly.tasks.domain.TaskCustomerOption
import com.br.salesly.tasks.domain.TaskScope
import com.br.salesly.tasks.domain.restoreTaskInOrder
import com.br.salesly.tasks.domain.canPerformFollowUpAction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal class TasksViewModel(private val repository: TaskRepository, private var myConsultantId: String,
    private val role: String = "consultor", tenantId: String = "",
    private val onTenantSwitched: (JSONObject, JSONObject, (Boolean) -> Unit) -> Unit = { _, _, done -> done(true) }): ViewModel() {
    private val mutable = MutableStateFlow(TasksState(myConsultantId = myConsultantId, tenantId = tenantId))
    val state = mutable.asStateFlow()
    private var detailGeneration = 0
    private var listGeneration = 0
    private var countsGeneration = 0
    private var feedbackSequence = 0L
    private var apiOrder: Map<String, Int> = emptyMap()
    private var overdueOrder: Map<String, Int> = emptyMap()
    private val pendingListTaskIds = mutableSetOf<String>()
    private var customerSearchJob: Job? = null
    private var customerSearchGeneration = 0
    private var activityGeneration = 0
    private var selectorGeneration = 0
    private fun scope(state: TasksState = mutable.value) = TaskScope(role, state.scopeSelection)

    fun loadSelectors() {
        if (role !in setOf("empresa", "master")) return
        val generation = ++selectorGeneration
        val tenant = mutable.value.tenantId
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.consultantSummaries(role) } }
                .onSuccess { consultants -> if (generation == selectorGeneration && tenant == mutable.value.tenantId)
                    mutable.update { it.copy(consultants = consultants, selectorError = null) } }
                .onFailure { failure -> if (generation == selectorGeneration) mutable.update { it.copy(selectorError = failure.message) } }
            if (role == "master") loadCompanies()
        }
    }
    fun loadCompanies() {
        if (role != "master") return
        val generation = selectorGeneration
        val tenant = mutable.value.tenantId
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.companies() } }
                .onSuccess { companies -> if (generation == selectorGeneration && tenant == mutable.value.tenantId)
                    mutable.update { it.copy(companies = companies, selectorError = null) } }
                .onFailure { failure -> if (generation == selectorGeneration) mutable.update { it.copy(selectorError = failure.message) } }
        }
    }
    fun selectScope(selection: String) {
        if (role !in setOf("empresa", "master") || selection == mutable.value.scopeSelection) return
        listGeneration++; countsGeneration++; activityGeneration++
        mutable.update { it.copy(scopeSelection = selection, items = emptyList(), overduePreview = emptyList(), counts = null,
            activities = emptyList(), responseSeconds = null, page = 0, totalPages = 1, error = null) }
        refresh()
    }
    fun switchTenant(tenantId: String) {
        if (role != "master" || tenantId == mutable.value.tenantId || mutable.value.tenantLoading) return
        listGeneration++; countsGeneration++; activityGeneration++; selectorGeneration++
        mutable.update { it.copy(tenantLoading = true, items = emptyList(), overduePreview = emptyList(), counts = null,
            activities = emptyList(), responseSeconds = null, consultants = emptyList(), companies = emptyList(),
            scopeSelection = "mine", selected = null, page = 0, totalPages = 1, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.switchTenant(tenantId) } }
                .onSuccess { (user, tokens) -> onTenantSwitched(user, tokens) { synced ->
                    if (synced) myConsultantId = user.optString("consultantId")
                    mutable.update { it.copy(tenantId = if (synced) user.optString("tenantId") else it.tenantId,
                        myConsultantId = if (synced) myConsultantId else it.myConsultantId,
                        tenantLoading = false, error = if (synced) null else "Não foi possível sincronizar a empresa com o painel") }
                    loadSelectors(); if (synced) refresh()
                } }
                .onFailure { failure -> mutable.update { it.copy(tenantLoading = false, error = failure.message ?: "Não foi possível trocar de empresa") }; loadSelectors(); refresh() }
        }
    }

    fun beginCreate() { mutable.update { it.copy(createError = null, customerSearchError = null, customerOptions = emptyList()) } }

    fun openList() { detailGeneration++; mutable.update { it.copy(selected = null) }; refresh() }
    fun openDetail(id: String) {
        val generation = ++detailGeneration
        mutable.update { it.copy(loading = true, error = null, selected = null, messages = emptyList(), conversationError = null, privateConversation = false, conversationLoading = true,
            aiEnabled = null, aiTrackingBusy = false,
            others = emptyList(), othersPage = 0, othersTotalPages = 1, othersLoading = false, othersError = null,
            consultantName = null, consultantNameError = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.get(id) } }
                .onSuccess { task -> if (generation == detailGeneration) showDetail(task) }
                .onFailure { failure -> if (generation == detailGeneration) mutable.update { it.copy(loading = false, error = failure.message ?: "Não foi possível carregar a tarefa") } }
        }
    }
    fun openLoadedDetail(task: TaskItem) {
        detailGeneration++
        showDetail(task)
    }

    private fun showDetail(task: TaskItem) {
        mutable.update { it.copy(selected = task, loading = false, error = null,
            aiEnabled = task.customerAiEnabled, aiTrackingBusy = false,
            draft = if (it.selected?.id == task.id) it.draft else task.suggestion.orEmpty(),
            suggestionText = task.suggestion.takeUnless { _ -> task.suggestionWasSent },
            messages = emptyList(), conversationError = null, privateConversation = false, conversationLoading = true,
            others = emptyList(), othersPage = 0, othersTotalPages = 1, othersLoading = false, othersError = null,
            consultantName = null, consultantNameError = null) }
        loadOthers(task, 1)
        loadConversation(task)
        if (task.consultantId != myConsultantId) loadConsultantName(task.consultantId)
    }
    private fun refreshCurrentDetail(id: String) {
        val generation = ++detailGeneration
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.get(id) } }
                .onSuccess { task -> if (generation == detailGeneration && mutable.value.selected?.id == id) showDetail(task) }
                .onFailure { failure -> if (generation == detailGeneration && mutable.value.selected?.id == id)
                    mutable.update { it.copy(error = failure.message ?: "Não foi possível atualizar o detalhe da tarefa") } }
        }
    }
    private fun loadOthers(task: TaskItem, page: Int) {
        val id = task.customerId ?: return
        mutable.update { it.copy(othersLoading = true, othersError = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.others(id, page) } }
                .onSuccess { result -> mutable.update { if (it.selected?.id != task.id) it else it.copy(
                    others = (if (page == 1) emptyList() else it.others) + result.items.filter { other -> other.id != task.id },
                    othersPage = page, othersTotalPages = result.totalPages, othersLoading = false) } }
                .onFailure { failure -> mutable.update { if (it.selected?.id != task.id) it else it.copy(othersLoading = false,
                    othersError = failure.message ?: "Não foi possível carregar outras tarefas") } }
        }
    }
    fun loadMoreOthers() {
        val state = mutable.value
        val task = state.selected ?: return
        if (!state.othersLoading && state.othersPage < state.othersTotalPages) loadOthers(task, state.othersPage + 1)
    }
    private fun loadConversation(task: TaskItem) {
        val id = task.customerId ?: run { mutable.update { it.copy(conversationLoading = false) }; return }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val customer = repository.customer(id)
                val messages = repository.messages(id)
                val recent = (0 until messages.length()).map { messages.getJSONObject(it) }
                    .sortedWith(compareBy<JSONObject> { it.optString("sentAt") }.thenBy { it.optString("id") })
                    .takeLast(10).map { it.optString("direction") to it.optString("content") }
                (customer.optBoolean("aiEnabled") to recent)
            } }.onSuccess { (aiEnabled, messages) -> mutable.update { if (it.selected?.id != task.id) it else it.copy(
                aiEnabled = aiEnabled, messages = messages, conversationError = null, conversationLoading = false) } }
                .onFailure { failure -> mutable.update {
                    if (it.selected?.id != task.id) return@update it
                    val private = failure is TaskHttpException && failure.status in setOf(403, 404)
                    it.copy(privateConversation = private, conversationLoading = false,
                        conversationError = if (private) "Você não tem acesso às conversas privadas de outros consultores."
                        else failure.message ?: "Não foi possível carregar a conversa")
                } }
        }
    }
    private fun loadConsultantName(id: String) {
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.consultantName(id) } }
                .onSuccess { name -> mutable.update { if (it.selected?.consultantId != id) it else it.copy(consultantName = name, consultantNameError = null) } }
                .onFailure { failure -> mutable.update { if (it.selected?.consultantId != id) it else it.copy(consultantNameError = failure.message ?: "Não foi possível identificar o responsável") } }
        }
    }
    fun retryConsultantName() { mutable.value.selected?.consultantId?.let(::loadConsultantName) }

    fun toggleAiTracking() {
        val current = mutable.value
        val task = current.selected ?: return
        val customerId = task.customerId ?: return
        val enabled = current.aiEnabled ?: return
        if (current.busy || current.aiTrackingBusy || current.privateConversation || current.conversationLoading) return
        mutable.update { it.copy(aiTrackingBusy = true, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.aiTracking(customerId, !enabled) } }
                .onSuccess { updated ->
                    mutable.update { state -> if (state.selected?.id != task.id) state else state.copy(
                        aiEnabled = updated, aiTrackingBusy = false,
                        selected = state.selected.copy(customerAiEnabled = updated),
                        messages = if (updated) state.messages else emptyList(),
                        conversationLoading = true, conversationError = null,
                        items = state.items.map { if (it.customerId == customerId) it.copy(customerAiEnabled = updated) else it },
                        overduePreview = state.overduePreview.map { if (it.customerId == customerId) it.copy(customerAiEnabled = updated) else it }
                    ) }
                    if (mutable.value.selected?.id == task.id) {
                        showFeedback(if (updated) "Salete voltou a escutar ${task.customerName}."
                            else "Salete parou de escutar ${task.customerName}.", true)
                        mutable.value.selected?.let(::loadConversation)
                    }
                }.onFailure { failure ->
                    mutable.update { if (it.selected?.id != task.id) it else it.copy(
                        aiTrackingBusy = false, error = failure.message ?: "Não foi possível alterar a escuta da Salete") }
                }
        }
    }
    fun setFilter(value: String) { mutable.update { it.copy(filter = value, completed = false, selectedDate = null) }; refresh() }
    fun selectDate(date: LocalDate) {
        val customDate = date.takeUnless { it == LocalDate.now() || it == mutable.value.selectedDate }
        mutable.update { it.copy(
            selectedDate = customDate, filter = if (customDate == null) "hoje" else "todas",
            completed = false, items = emptyList(), overduePreview = emptyList(), page = 0, totalPages = 1
        ) }
        refresh()
    }
    fun setFollowUp(value: String) { mutable.update { it.copy(followUp = value) }; refresh() }
    fun setCompleted(value: Boolean) { mutable.update { it.copy(completed = value, selectedDate = null) }; refresh() }
    fun setActivities(value: Boolean) { mutable.update { it.copy(showActivities = value) }; if (value) loadActivity() }
    fun setDraft(value: String) { mutable.update { it.copy(draft = value) } }
    fun setConfirmation(value: Boolean) { mutable.update { it.copy(confirmation = value) } }
    fun refresh() = loadPage(1)
    fun refreshFromSwipe() { if (!mutable.value.loading) loadPage(1, fromSwipe = true) }
    fun loadNext() { val s = mutable.value; if (!s.loading && s.page < s.totalPages) loadPage(s.page + 1) }
    private fun loadActivity() {
        val generation = ++activityGeneration
        val selection = scope()
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val timeline = repository.timeline(selection)
                val activities = (0 until timeline.length()).map { timeline.getJSONObject(it) }
                    .map { it.optString("description") to it.optString("createdAt") }
                val seconds = repository.responseTime(selection).optJSONObject("overall")?.optInt("averageResponseTimeSeconds")
                activities to seconds
            } }.onSuccess { (activities, seconds) -> if (generation == activityGeneration) mutable.update { it.copy(activities = activities, responseSeconds = seconds) } }
                .onFailure { failure -> if (generation == activityGeneration) mutable.update { it.copy(error = failure.message ?: "Não foi possível carregar atividades") } }
        }
    }
    private fun loadPage(page: Int, fromSwipe: Boolean = false) {
        if (page == 1) listGeneration++
        val generation = listGeneration
        val snapshot = mutable.value
        if (snapshot.tenantLoading) return
        val selection = scope(snapshot)
        mutable.update { it.copy(loading = true, refreshing = fromSwipe, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val result = snapshot.selectedDate?.let {
                    repository.listForDate(it, snapshot.followUp, ZoneId.systemDefault(), selection)
                } ?: repository.list(snapshot.filter, snapshot.followUp, snapshot.completed, page, selection)
                val counts = repository.counts(snapshot.followUp, selection)
                val overdue = if (page == 1 && snapshot.selectedDate == null && snapshot.filter == "hoje" && !snapshot.completed)
                    runCatching { repository.list("atrasados", snapshot.followUp, false, 1, selection).items.take(2) }.getOrDefault(emptyList())
                else emptyList()
                Triple(result, counts, overdue)
            } }.onSuccess { (result, counts, overdue) -> if (generation == listGeneration) {
                val loaded = if (page == 1) result.items else mutable.value.items + result.items
                apiOrder = loaded.mapIndexed { index, task -> task.id to index }.toMap()
                if (page == 1) overdueOrder = overdue.mapIndexed { index, task -> task.id to index }.toMap()
                mutable.update {
                    it.copy(items = loaded.filterNot { task -> task.id in pendingListTaskIds },
                        counts = counts,
                        overduePreview = if (page == 1) overdue.filterNot { task -> task.id in pendingListTaskIds } else it.overduePreview,
                        page = result.page, totalPages = result.totalPages, loading = false, refreshing = false)
                }
            } }.onFailure { failure -> if (generation == listGeneration) mutable.update { it.copy(loading = false, refreshing = false, error = failure.message ?: "Não foi possível carregar as tarefas") } }
        }
        if (page == 1 && snapshot.showActivities) loadActivity()
    }
    fun toggleTaskFromList(task: TaskItem) {
        if (task.consultantId != myConsultantId) return
        if (!pendingListTaskIds.add(task.id)) return
        val before = mutable.value
        val selectionAtStart = before.scopeSelection
        val tenantAtStart = before.tenantId
        val originalItems = before.items.firstOrNull { it.id == task.id }
        val originalPreview = before.overduePreview.firstOrNull { it.id == task.id }
        val originalOrder = apiOrder
        val originalOverdueOrder = overdueOrder
        mutable.update { state -> state.copy(
            items = state.items.filterNot { it.id == task.id },
            overduePreview = state.overduePreview.filterNot { it.id == task.id }
        ) }
        viewModelScope.launch {
            val targetStatus = if (task.done) "pending" else "done"
            runCatching { withContext(Dispatchers.IO) {
                repository.update(task.id, JSONObject().put("status", targetStatus))
            } }.onSuccess {
                pendingListTaskIds.remove(task.id)
                if (mutable.value.scopeSelection != selectionAtStart || mutable.value.tenantId != tenantAtStart) return@onSuccess
                // A response from a refresh started before this PATCH must not restore stale data.
                listGeneration++
                mutable.update { state -> state.copy(loading = false, refreshing = false) }
                showFeedback(if (task.done) "Tarefa reaberta!" else "Tarefa concluída!", true)
                val countRequest = ++countsGeneration
                runCatching { withContext(Dispatchers.IO) { repository.counts(mutable.value.followUp, scope()) } }
                    .onSuccess { counts -> if (countRequest == countsGeneration) mutable.update { state -> state.copy(counts = counts) } }
            }.onFailure {
                pendingListTaskIds.remove(task.id)
                if (mutable.value.scopeSelection != selectionAtStart || mutable.value.tenantId != tenantAtStart) return@onFailure
                mutable.update { state ->
                    if (state.filter != before.filter || state.followUp != before.followUp ||
                        state.completed != before.completed || state.selectedDate != before.selectedDate) state
                    else state.copy(
                        items = originalItems?.let { restoreTaskInOrder(state.items, it, originalOrder) } ?: state.items,
                        overduePreview = originalPreview?.let { restoreTaskInOrder(state.overduePreview, it, originalOverdueOrder) } ?: state.overduePreview
                    )
                }
                showFeedback(if (task.done) "Não foi possível reabrir. A tarefa foi restaurada."
                    else "Não foi possível concluir. A tarefa foi restaurada.", false)
            }
        }
    }
    private fun showFeedback(message: String, success: Boolean) {
        mutable.update { it.copy(feedback = TaskFeedback(++feedbackSequence, message, success)) }
    }
    fun clearFeedback(id: Long) {
        mutable.update { if (it.feedback?.id == id) it.copy(feedback = null) else it }
    }
    fun mutate(successMessage: String? = null, failureMessage: String? = null,
               operation: (TaskRepository, TaskItem) -> Unit) {
        val task = mutable.value.selected ?: return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { operation(repository, task) } }
                .onSuccess {
                    mutable.update { it.copy(busy = false, confirmation = false) }
                    if (successMessage != null) showFeedback(successMessage, true)
                    openDetail(task.id); refresh()
                }
                .onFailure { failure ->
                    mutable.update { it.copy(busy = false, error = failure.message ?: "Não foi possível concluir a ação") }
                    if (failureMessage != null) showFeedback(failureMessage, false)
                }
        }
    }
    fun complete() {
        val task = mutable.value.selected ?: return
        if (task.consultantId != myConsultantId && mutable.value.consultantName == null) {
            retryConsultantName(); return
        }
        if (!task.done && task.consultantId != myConsultantId && !mutable.value.confirmation) {
            setConfirmation(true); return
        }
        mutate(operation = { repo, item ->
            repo.update(item.id, JSONObject().put("status", if (item.done) "pending" else "done"))
        }, successMessage = if (task.done) "Tarefa reaberta!" else "Tarefa concluída!",
            failureMessage = if (task.done) "Não foi possível reabrir a tarefa." else "Não foi possível concluir a tarefa.")
    }
    fun send() {
        if (mutable.value.privateConversation || mutable.value.conversationLoading) return
        if (mutable.value.selected?.channelWindowClosed == true) return
        val text = mutable.value.draft.trim()
        if (text.isBlank()) return
        val isSuggestion = mutable.value.suggestionText == text
        mutate { repo, task -> repo.send(task.id, text, isSuggestion) }
    }
    fun searchCustomers(search: String) {
        customerSearchJob?.cancel()
        val generation = ++customerSearchGeneration
        mutable.update { it.copy(customerSearchLoading = true, customerSearchError = null) }
        customerSearchJob = viewModelScope.launch {
            delay(250)
            runCatching { withContext(Dispatchers.IO) { repository.searchCustomers(search) } }
                .onSuccess { results -> if (generation == customerSearchGeneration) mutable.update {
                    it.copy(customerOptions = results, customerSearchLoading = false)
                } }
                .onFailure { failure -> if (generation == customerSearchGeneration) mutable.update {
                    it.copy(customerSearchLoading = false, customerSearchError = failure.message ?: "Não foi possível buscar clientes")
                } }
        }
    }
    fun createTask(reason: String, dueAt: String, timeConfirmed: Boolean, customerId: String?) {
        if (mutable.value.busy) return
        mutable.update { it.copy(busy = true, createError = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val payload = JSONObject().put("type", "followup").put("reason", reason.trim())
                    .put("dueAt", dueAt).put("timeConfirmed", timeConfirmed).put("priority", "alta")
                if (customerId != null) payload.put("customerId", customerId)
                repository.create(payload)
            } }.onSuccess { mutable.update { it.copy(busy = false, createVersion = it.createVersion + 1) }; refresh() }
                .onFailure { failure -> mutable.update { it.copy(busy = false, createError = failure.message ?: "Não foi possível criar a tarefa") } }
        }
    }
    fun reschedule(dueAt: String, timeConfirmed: Boolean) {
        mutate { repo, task -> repo.update(task.id, JSONObject().put("dueAt", dueAt).put("timeConfirmed", timeConfirmed)) }
    }
    fun addToCalendar() { mutate { repo, task -> repo.calendar(task.id) } }
    private fun actionableFollowUpTask(removing: Boolean): TaskItem? {
        val state = mutable.value
        val task = state.selected ?: return null
        if (!canPerformFollowUpAction(task, removing, state.busy, state.privateConversation,
                state.conversationLoading)) return null
        return task
    }
    fun endFollowUp(outcome: String) {
        if (outcome !in setOf("sale_closed", "not_interested")) return
        val task = actionableFollowUpTask(removing = false) ?: return
        mutable.update { it.copy(busy = true, followUpPendingAction = outcome, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.endFollowUp(task.id, outcome) } }
                .onSuccess {
                    mutable.update { it.copy(busy = false, followUpPendingAction = null) }
                    showFeedback("Follow-up do cliente encerrado.", true)
                    if (mutable.value.selected?.id == task.id) {
                        mutable.update { it.copy(selected = task.copy(isFollowUpWorkflow = false)) }
                        refreshCurrentDetail(task.id)
                    }
                    refresh()
                }.onFailure { failure ->
                    mutable.update { it.copy(busy = false, followUpPendingAction = null,
                        error = failure.message ?: "Não foi possível encerrar o follow-up.") }
                    showFeedback("Não foi possível encerrar o follow-up.", false)
                }
        }
    }
    fun removeFromRoster() {
        val task = actionableFollowUpTask(removing = true) ?: return
        val customerId = task.customerId ?: return
        mutable.update { it.copy(busy = true, followUpPendingAction = "remove", error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.removeFollowUp(customerId) } }
                .onSuccess {
                    mutable.update { it.copy(busy = false, followUpPendingAction = null) }
                    showFeedback("${task.customerName} saiu da régua. Etapas abertas canceladas.", true)
                    if (mutable.value.selected?.id == task.id) openList() else refresh()
                }.onFailure { failure ->
                    mutable.update { it.copy(busy = false, followUpPendingAction = null,
                        error = failure.message ?: "Não foi possível tirar o cliente da régua.") }
                    showFeedback("Não foi possível tirar o cliente da régua.", false)
                }
        }
    }
    fun schedule(at: String) {
        if (mutable.value.privateConversation || mutable.value.conversationLoading) return
        val windowEnd = mutable.value.selected?.channelWindowEnd
        if (mutable.value.selected?.channelWindowClosed == true ||
            (windowEnd != null && runCatching { Instant.parse(at).isAfter(windowEnd) }.getOrDefault(true))) {
            mutable.update { it.copy(error = "O agendamento deve ocorrer dentro da janela de resposta do canal.") }
            return
        }
        val text = mutable.value.draft.trim()
        if (text.isNotEmpty()) mutate { repo, task -> repo.schedule(task.id, text, at) }
    }
    fun generate() {
        val task = mutable.value.selected ?: return
        if (mutable.value.privateConversation || mutable.value.conversationLoading) return
        mutable.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repository.generate(task.id, JSONObject().put("taskId", task.id)) } }
                .onSuccess { text -> mutable.update { it.copy(busy = false, draft = text, suggestionText = text) } }
                .onFailure { failure -> mutable.update { it.copy(busy = false, error = failure.message ?: "Não foi possível gerar a sugestão") } }
        }
    }
}
